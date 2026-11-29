package io.github.wattmeter;

/**
 * One battery reading. Units are the raw ones reported by the platform:
 * voltage in mV, current in whatever the driver uses (mA or uA, bus or pack),
 * charge counter in whatever the gauge uses (uAh on this device).
 */
public final class Snapshot {

    public final long timeMs;
    public final int voltageMv;
    public final int currentRaw;
    public final int chargeRaw;
    public final int levelPct;
    public final int tempTenths;
    public final boolean charging;
    public final boolean plugged;

    public Snapshot(long timeMs, int voltageMv, int currentRaw, int chargeRaw,
                    int levelPct, int tempTenths, boolean charging, boolean plugged) {
        this.timeMs = timeMs;
        this.voltageMv = voltageMv;
        this.currentRaw = currentRaw;
        this.chargeRaw = chargeRaw;
        this.levelPct = levelPct;
        this.tempTenths = tempTenths;
        this.charging = charging;
        this.plugged = plugged;
    }

    public boolean valid() {
        return voltageMv > 1000 && voltageMv < 10000
                && currentRaw != Integer.MIN_VALUE
                && chargeRaw != Integer.MIN_VALUE;
    }
}
