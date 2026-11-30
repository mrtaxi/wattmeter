package io.github.wattmeter;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Keeps the last calibrated factors between processes.
 *
 * The engine lives in memory, and both the service and the activity create
 * their own instance, so without this a restart spends the first 60-180 s on
 * provisional values and the screen and the notification disagree. A stored
 * factor is only written while it is calibrated, so a short activity session
 * can never downgrade a good value captured by the service.
 */
final class CalibrationStore {

    private static final String FILE = "settings";
    private static final String K_CHARGING = "factor_charging";
    private static final String K_DISCHARGING = "factor_discharging";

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
        SharedPreferences p = c.getSharedPreferences(FILE, Context.MODE_PRIVATE);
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

    /** Writes only on a real change, so a 5 s tick stays cheap. */
    private static boolean put(SharedPreferences.Editor e, SharedPreferences p,
                               String key, double value) {
        String s = Double.toString(value);
        if (s.equals(p.getString(key, null))) return false;
        e.putString(key, s);
        return true;
    }
}
