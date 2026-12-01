package io.github.wattmeter;

import java.util.ArrayDeque;
import java.util.Locale;

/**
 * Turns raw platform readings into physical values.
 *
 * The platform's CURRENT_NOW cannot be trusted as pack current: on OPLUS
 * hardware it reports the bus side while the charge pump is active, which
 * makes it about half of the real pack current. The coulomb counter is
 * reliable, so the engine calibrates against its slope:
 *
 *     c = |dQ/dt in A| / |CURRENT_NOW|
 *
 * Calibration is per mode, because the pump only works while charging:
 * discharge gives roughly half the factor that charging does.
 *
 * No Android dependencies: this class is unit tested on recorded CSV.
 */
public final class PowerEngine {

    /** Fallbacks before calibration settles; refined per device on first sample. */
    public static final double DEFAULT_MA = 0.001;   // A per raw unit (mA, 1:1)
    public static final double DEFAULT_UA = 1e-6;    // A per raw unit (uA, 1:1)
    // Android documents CURRENT_NOW in uA; starting in uA avoids a 1000x
    // over-report on devices that really use uA. mA-only devices under-report
    // until the calibration window settles, which is visible as a provisional
    // value instead of a chart-breaking spike.
    public static final double DEFAULT_CHARGING = DEFAULT_UA;
    public static final double DEFAULT_DISCHARGING = DEFAULT_UA;

    /** Anything above this is treated as a bad sample, not a real phone load. */
    public static final double MAX_POWER_W = 300.0;

    /** Accepted range for a calibration factor (A per raw current unit). */
    private static final double MIN_FACTOR = 1e-7;
    private static final double MAX_FACTOR = 0.1;

    /**
     * Range of a believable factor. Microamp and milliamp devices, and the 2x
     * charge-pump bus current, all fall inside it; power itself is limited
     * separately by {@link #MAX_POWER_W}. Calibration and restore share this
     * check so the two can never disagree.
     */
    private static boolean plausibleFactor(double factor) {
        return factor >= MIN_FACTOR && factor <= MAX_FACTOR;
    }

    public static boolean plausible(double watts) {
        return !Double.isNaN(watts) && !Double.isInfinite(watts)
                && Math.abs(watts) <= MAX_POWER_W;
    }

    private static final long WINDOW_MS = 180_000L;
    private static final long MIN_SPAN_MS = 60_000L;
    private static final int MIN_STEPS = 4;

    /** Reset EMA when a new calibration moves the factor by this much. */
    private static final double EMA_FACTOR_RESET_TOLERANCE = 0.10;
    /** One counter step may not dominate the whole window. */
    private static final double MAX_STEP_FRACTION = 0.4;
    /** Allow a one-unit counter jitter without rejecting the window. */
    private static final double STEP_DIRECTION_SLACK = 1.0;

    private final ArrayDeque<Snapshot> window = new ArrayDeque<>();

    private double factorCharging = DEFAULT_CHARGING;
    private double factorDischarging = DEFAULT_DISCHARGING;
    private boolean calibratedCharging;
    private boolean calibratedDischarging;
    private boolean unitsKnown;

    private double emaPowerW;
    private boolean hasPower;
    private long lastElapsedMs;
    private boolean hasSample;
    private double avgPowerW;
    private boolean avgValid;
    private boolean lastCharging;

    public void add(Snapshot s) {
        if (!s.valid()) return;

        if (Math.abs((double) s.currentRaw) > 20_000) {
            // A phone drawing more than 20 A is implausible, so this confirms
            // microamps. Low samples are ambiguous and must not latch mA.
            unitsKnown = true;
        }

        boolean modeChanged = hasSample && s.charging != lastCharging;
        lastCharging = s.charging;

        if (modeChanged) {
            // Do not smooth across a mode change and do not trust the old
            // window. The factor for the new mode may still be provisional.
            window.clear();
            avgValid = false;
            emaPowerW = 0;
            hasPower = false;
        }

        // Recalibrate before turning the sample into watts: the first sample
        // that establishes a factor must use that factor, not the fallback
        // that happened to be in place when it arrived.
        double factorBefore = factor(s.charging);
        boolean wasCalibrated = s.charging ? calibratedCharging : calibratedDischarging;
        boolean scaleChanged = false;
        if (s.hasChargeCounter()) {
            window.addLast(s);
            while (!window.isEmpty()
                    && s.elapsedMs - window.peekFirst().elapsedMs > WINDOW_MS) {
                window.removeFirst();
            }
            recalibrate();
            double factorAfter = factor(s.charging);
            boolean nowCalibrated = s.charging ? calibratedCharging : calibratedDischarging;
            scaleChanged = nowCalibrated
                    && (!wasCalibrated || relativeChange(factorBefore, factorAfter)
                            > EMA_FACTOR_RESET_TOLERANCE);
        } else {
            // Display can continue from current/voltage, but a missing counter
            // must not poison the calibration window or keep stale samples.
            window.clear();
            avgValid = false;
        }

        double instant = powerW(s);
        if (plausible(instant)) {
            if (modeChanged || scaleChanged || !hasPower || !hasSample
                    || s.elapsedMs <= lastElapsedMs) {
                // Start a fresh EMA after a mode or scale change, or after a
                // time-base rollback. Blending across them would mix values
                // computed with incompatible factors.
                emaPowerW = instant;
            } else {
                double dtSec = (s.elapsedMs - lastElapsedMs) / 1000.0;
                double alpha = 1.0 - Math.exp(-dtSec / 12.0);
                emaPowerW = emaPowerW == 0
                        ? instant
                        : emaPowerW + alpha * (instant - emaPowerW);
            }
            hasPower = true;
        } else {
            // Keep the raw sample for calibration, but never show or record a
            // wild value. The next plausible sample restores the display.
            emaPowerW = 0;
            avgValid = false;
            hasPower = false;
        }
        lastElapsedMs = s.elapsedMs;
        hasSample = true;
    }

    private static double relativeChange(double before, double after) {
        if (before <= 0) return after > 0 ? 1 : 0;
        return Math.abs(after - before) / before;
    }

    /** Instantaneous power, smoothed; positive means charging. */
    public double getPowerW() {
        return emaPowerW;
    }

    /** False until the first sample has been turned into watts. */
    public boolean hasPower() {
        return hasPower;
    }

    /** Mean power over the calibration window, derived from the counter. */
    public double getAveragePowerW() {
        return avgValid ? avgPowerW : emaPowerW;
    }

    public double getBatteryCurrentA() {
        Snapshot s = window.peekLast();
        if (s == null) return 0;
        return factor(s.charging) * Math.abs(s.currentRaw);
    }

    public boolean isCalibrated() {
        return hasSample
                && (lastCharging ? calibratedCharging : calibratedDischarging);
    }

    public double getFactor() {
        return hasSample ? factor(lastCharging) : 0;
    }

    public double getFactorCharging() {
        return factorCharging;
    }

    public double getFactorDischarging() {
        return factorDischarging;
    }

    public boolean isCalibratedCharging() {
        return calibratedCharging;
    }

    public boolean isCalibratedDischarging() {
        return calibratedDischarging;
    }

    /**
     * Restores factors captured in an earlier process, so a service restart
     * does not fall back to the provisional defaults for the first window.
     * Only a positive, in-range factor is accepted; anything else leaves the
     * default in place and the engine calibrates from scratch.
     */
    public void restore(double charging, double discharging,
                        boolean chargingCalibrated, boolean dischargingCalibrated) {
        if (!calibratedCharging && chargingCalibrated && plausibleFactor(charging)) {
            factorCharging = charging;
            calibratedCharging = true;
        }
        if (!calibratedDischarging && dischargingCalibrated && plausibleFactor(discharging)) {
            factorDischarging = discharging;
            calibratedDischarging = true;
        }
    }

    public boolean unitsKnown() {
        return unitsKnown;
    }

    /**
     * True when the power of the current mode can be plotted: the factor was
     * calibrated for that mode, or the unit was confirmed by a large raw
     * sample and the default 1:1 microamp factor is still in use on discharge.
     *
     * A calibration does not confirm the unit by itself: on a milliamp device
     * the default stays wrong for the other, still uncalibrated mode. The
     * default is also unsafe while charging on a microamp device with a charge
     * pump, where the reported current can differ from the battery current by
     * the pump ratio; that mode has to calibrate before its rows are plotted.
     */
    public boolean isTrusted() {
        if (!hasSample) return false;
        boolean calibrated = lastCharging ? calibratedCharging : calibratedDischarging;
        if (calibrated) return true;
        // The 1:1 microamp default is exact on discharge: there is no charge
        // pump between the battery and the gauge. While charging, a pump can
        // scale the reported current, so only a real calibration is trusted.
        return !lastCharging && unitsKnown && getFactor() == DEFAULT_UA;
    }

    /** Compact state for a support report; includes raw values and factors. */
    public String diagnostics(Snapshot s) {
        StringBuilder b = new StringBuilder();
        b.append("has_power=").append(hasPower).append('\n');
        b.append("power_w=").append(fmt(emaPowerW)).append('\n');
        b.append("average_w=").append(fmt(getAveragePowerW())).append('\n');
        b.append("current_a=").append(fmt(getBatteryCurrentA())).append('\n');
        b.append("factor_charging=").append(fmt(factorCharging)).append('\n');
        b.append("factor_discharging=").append(fmt(factorDischarging)).append('\n');
        b.append("calibrated_charging=").append(calibratedCharging).append('\n');
        b.append("calibrated_discharging=").append(calibratedDischarging).append('\n');
        b.append("unit_by_magnitude=").append(unitsKnown).append('\n');
        b.append("trusted=").append(isTrusted()).append('\n');
        b.append("window_s=").append(getWindowSeconds()).append('\n');
        b.append("raw_current=").append(s.currentRaw).append('\n');
        b.append("raw_charge=").append(s.chargeRaw).append('\n');
        b.append("voltage_mv=").append(s.voltageMv).append('\n');
        b.append("charging=").append(s.charging).append('\n');
        b.append("plugged=").append(s.plugged).append('\n');
        return b.toString();
    }

    private static String fmt(double value) {
        return String.format(Locale.US, "%.6f", value);
    }

    /** Calibration window length in seconds, for the "calibrating…" hint. */
    public long getWindowSeconds() {
        if (window.size() < 2) return 0;
        return (window.peekLast().elapsedMs - window.peekFirst().elapsedMs) / 1000;
    }

    // --------------------------------------------------------------- internals

    private double factor(boolean charging) {
        return charging ? factorCharging : factorDischarging;
    }

    private double powerW(Snapshot s) {
        double amps = factor(s.charging) * Math.abs(s.currentRaw);
        double volts = s.voltageMv / 1000.0;
        double p = amps * volts;
        if (s.charging) return p;
        return -p;
    }

    private void recalibrate() {
        if (window.size() < MIN_STEPS) return;

        Snapshot first = window.peekFirst();
        Snapshot last = window.peekLast();
        long span = last.elapsedMs - first.elapsedMs;
        if (span < MIN_SPAN_MS) return;

        boolean charging = last.charging;
        double n = 0, sx = 0, sy = 0, sxx = 0, sxy = 0;
        double q0 = first.chargeRaw;
        double sumRaw = 0;
        int steps = 0;
        double previous = Double.NaN;
        double maxStep = 0;

        for (Snapshot s : window) {
            if (!Double.isNaN(previous)) {
                double step = s.chargeRaw - previous;
                // A counter that moves against the current direction is a
                // gauge reset, not charge movement. Allow one raw unit of
                // jitter so a quantised counter does not block calibration.
                if (charging ? step < -STEP_DIRECTION_SLACK
                        : step > STEP_DIRECTION_SLACK) {
                    return;
                }
                maxStep = Math.max(maxStep, Math.abs(step));
                if (s.chargeRaw != previous) steps++;
            }
            previous = s.chargeRaw;

            double x = (s.elapsedMs - first.elapsedMs) / 1000.0;
            double y = s.chargeRaw - q0;

            n++;
            sx += x;
            sy += y;
            sxx += x * x;
            sxy += x * y;
            sumRaw += Math.abs(s.currentRaw);
        }
        if (steps < MIN_STEPS) return;

        // A single step that dominates the window is a gauge jump or a reset
        // in the expected direction, not a linear counter slope.
        double totalChange = Math.abs(last.chargeRaw - first.chargeRaw);
        if (totalChange <= 0) return;
        if (maxStep > totalChange * MAX_STEP_FRACTION) return;

        double denom = n * sxx - sx * sx;
        if (denom == 0) return;

        // slope in raw counter units per second
        double slope = (n * sxy - sx * sy) / denom;
        if (charging ? slope <= 0 : slope >= 0) return;

        double meanRaw = sumRaw / n;
        if (meanRaw < 1) return;

        // counter is uAh on this device: 1 uAh/s = 3.6e-3 A
        double slopeA = Math.abs(slope) * 3.6e-3;
        double candidate = slopeA / meanRaw;
        if (!plausibleFactor(candidate)) return;

        if (charging) {
            factorCharging = candidate;
            calibratedCharging = true;
        } else {
            factorDischarging = candidate;
            calibratedDischarging = true;
        }

        double volts = last.voltageMv / 1000.0;
        avgPowerW = (charging ? 1 : -1) * slopeA * volts;
        avgValid = true;
    }
}
