package io.github.wattmeter;

/**
 * One battery reading. Units are the raw ones reported by the platform:
 * voltage in mV, current in whatever the driver uses (mA or uA, bus or pack),
 * charge counter in whatever the gauge uses (uAh on this device).
 */
public final class Snapshot {

    /** Wall-clock time in epoch milliseconds; used for CSV and absolute display. */
    public final long timeMs;
    /** Monotonic uptime in milliseconds; used for every interval and window. */
    public final long elapsedMs;
    public final int voltageMv;
    public final int currentRaw;
    public final int chargeRaw;
    public final int levelPct;
    public final int tempTenths;
    public final boolean charging;
    public final boolean plugged;

    /**
     * Production constructor: wall-clock time for the CSV and monotonic time
     * for all intervals.
     */
    public Snapshot(long timeMs, long elapsedMs, int voltageMv, int currentRaw,
                    int chargeRaw, int levelPct, int tempTenths,
                    boolean charging, boolean plugged) {
        this.timeMs = timeMs;
        this.elapsedMs = elapsedMs;
        this.voltageMv = voltageMv;
        this.currentRaw = currentRaw;
        this.chargeRaw = chargeRaw;
        this.levelPct = levelPct;
        this.tempTenths = tempTenths;
        this.charging = charging;
        this.plugged = plugged;
    }

    /**
     * Test/local fallback: uses the wall-clock value as the monotonic one.
     * Production code must pass the platform's monotonic elapsed time.
     */
    public Snapshot(long timeMs, int voltageMv, int currentRaw, int chargeRaw,
                    int levelPct, int tempTenths, boolean charging, boolean plugged) {
        this(timeMs, timeMs, voltageMv, currentRaw, chargeRaw,
                levelPct, tempTenths, charging, plugged);
    }

    /**
     * Valid for showing power. The charge counter is optional: some devices do
     * not expose it, and the current/voltage estimate is still useful.
     */
    public boolean valid() {
        return voltageMv > 1000 && voltageMv < 10000
                && currentRaw != Integer.MIN_VALUE;
    }

    /** Calibration needs the counter; display does not. */
    public boolean hasChargeCounter() {
        return chargeRaw != Integer.MIN_VALUE;
    }
}
