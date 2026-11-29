package io.github.wattmeter;

import java.util.ArrayDeque;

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
    public static final double DEFAULT_CHARGING = DEFAULT_MA;
    public static final double DEFAULT_DISCHARGING = DEFAULT_MA;

    private static final long WINDOW_MS = 180_000L;
    private static final long MIN_SPAN_MS = 60_000L;
    private static final int MIN_STEPS = 4;

    private final ArrayDeque<Snapshot> window = new ArrayDeque<>();

    private double factorCharging = DEFAULT_CHARGING;
    private double factorDischarging = DEFAULT_DISCHARGING;
    private boolean calibratedCharging;
    private boolean calibratedDischarging;
    private boolean unitsKnown;

    private double emaPowerW;
    private boolean hasPower;
    private long lastMs;
    private double avgPowerW;
    private boolean avgValid;
    private boolean lastCharging;

    public void add(Snapshot s) {
        if (!s.valid()) return;

        if (!unitsKnown) {
            // CURRENT_NOW is documented in uA but many drivers report mA.
            // A phone drawing more than 20 A is implausible, so a large value
            // means microamps; use the neutral 1:1 default until calibration.
            double raw = Math.abs((double) s.currentRaw);
            double f = raw > 20_000 ? DEFAULT_UA : DEFAULT_MA;
            if (!calibratedCharging) factorCharging = f;
            if (!calibratedDischarging) factorDischarging = f;
            unitsKnown = true;
        }

        boolean modeChanged = lastMs != 0 && s.charging != lastCharging;
        lastCharging = s.charging;

        if (modeChanged) {
            // do not smooth across a mode change and do not trust the old window
            window.clear();
            emaPowerW = powerW(s);
            avgValid = false;
            lastMs = s.timeMs;
        }

        if (!modeChanged && lastMs != 0 && s.timeMs > lastMs) {
            double dtSec = (s.timeMs - lastMs) / 1000.0;
            double instant = powerW(s);
            double alpha = 1.0 - Math.exp(-dtSec / 12.0);
            emaPowerW = emaPowerW == 0 ? instant : emaPowerW + alpha * (instant - emaPowerW);
        } else if (!modeChanged && lastMs == 0) {
            emaPowerW = powerW(s);
        }
        hasPower = true;
        lastMs = s.timeMs;

        window.addLast(s);
        while (!window.isEmpty() && s.timeMs - window.peekFirst().timeMs > WINDOW_MS) {
            window.removeFirst();
        }
        recalibrate();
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
        return lastMs == 0 ? false
                : (lastCharging ? calibratedCharging : calibratedDischarging);
    }

    public double getFactor() {
        return lastMs == 0 ? 0 : factor(lastCharging);
    }

    /** Calibration window length in seconds, for the "calibrating…" hint. */
    public long getWindowSeconds() {
        if (window.size() < 2) return 0;
        return (window.peekLast().timeMs - window.peekFirst().timeMs) / 1000;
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
        long span = last.timeMs - first.timeMs;
        if (span < MIN_SPAN_MS) return;

        double n = 0, sx = 0, sy = 0, sxx = 0, sxy = 0;
        double q0 = first.chargeRaw;
        double sumRaw = 0;
        int steps = 0;
        double prevQ = Double.NaN;

        for (Snapshot s : window) {
            double x = (s.timeMs - first.timeMs) / 1000.0;
            double y = s.chargeRaw - q0;
            if (!Double.isNaN(prevQ) && s.chargeRaw != prevQ) steps++;
            prevQ = s.chargeRaw;

            n++;
            sx += x;
            sy += y;
            sxx += x * x;
            sxy += x * y;
            sumRaw += Math.abs(s.currentRaw);
        }
        if (steps < MIN_STEPS) return;

        double denom = n * sxx - sx * sx;
        if (denom == 0) return;

        // slope in raw counter units per second
        double slope = (n * sxy - sx * sy) / denom;
        double meanRaw = sumRaw / n;
        if (meanRaw < 1) return;

        // counter is uAh on this device: 1 uAh/s = 3.6e-3 A
        double slopeA = Math.abs(slope) * 3.6e-3;
        double candidate = slopeA / meanRaw;
        if (candidate < 1e-7 || candidate > 0.1) return;

        boolean charging = last.charging;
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
