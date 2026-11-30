package io.github.wattmeter;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Keeps the last calibrated factors between processes.
 *
 * The engine lives in memory, and both the service and the activity create
 * their own instance, so without this a restart spends the first 60-180 s on
 * provisional values and the screen and the notification disagree.
 *
 * Only a calibrated factor is written, so an uncalibrated session never
 * replaces a good value with a default. If the Activity has calibrated a mode
 * itself, its factor is written on pause like the service's: both are real
 * measurements and the last writer wins.
 */
final class CalibrationStore {

    private static final String FILE = "settings";
    private static final String K_CHARGING = "factor_charging";
    private static final String K_DISCHARGING = "factor_discharging";

    /** A change smaller than this relative amount is not worth a disk write. */
    private static final double SAVE_TOLERANCE = 0.01;

    private CalibrationStore() {
    }

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    static boolean isFactorKey(String key) {
        return K_CHARGING.equals(key) || K_DISCHARGING.equals(key);
    }

    static void register(Context c, SharedPreferences.OnSharedPreferenceChangeListener l) {
        prefs(c).registerOnSharedPreferenceChangeListener(l);
    }

    static void unregister(Context c, SharedPreferences.OnSharedPreferenceChangeListener l) {
        prefs(c).unregisterOnSharedPreferenceChangeListener(l);
    }

    static void seed(PowerEngine engine, Context c) {
        SharedPreferences p = prefs(c);
        double charging = read(p, K_CHARGING);
        double discharging = read(p, K_DISCHARGING);
        engine.restore(charging, discharging, charging > 0, discharging > 0);
    }

    static void save(PowerEngine engine, Context c) {
        SharedPreferences p = prefs(c);
        SharedPreferences.Editor e = p.edit();
        boolean changed = false;
        if (engine.isCalibratedCharging()) {
            changed |= put(e, p, K_CHARGING, engine.getFactorCharging());
        }
        if (engine.isCalibratedDischarging()) {
            changed |= put(e, p, K_DISCHARGING, engine.getFactorDischarging());
        }
        if (changed) e.apply();
    }

    private static double read(SharedPreferences p, String key) {
        String s = p.getString(key, null);
        if (s == null) return 0;
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /**
     * Writes on the first calibration and afterwards only when the factor has
     * moved by more than {@link #SAVE_TOLERANCE}. The engine recomputes it on
     * every sample, so an exact comparison would touch the disk and wake the
     * Activity listener on every 5 s tick.
     */
    private static boolean put(SharedPreferences.Editor e, SharedPreferences p,
                               String key, double value) {
        String stored = p.getString(key, null);
        if (stored != null) {
            try {
                double previous = Double.parseDouble(stored);
                if (previous > 0
                        && Math.abs(value - previous) <= previous * SAVE_TOLERANCE) {
                    return false;
                }
            } catch (NumberFormatException ignored) {
            }
        }
        e.putString(key, Double.toString(value));
        return true;
    }
}
