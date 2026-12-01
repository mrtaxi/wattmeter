package io.github.wattmeter;

import android.content.Context;

/** Small persisted settings holder. */
final class Prefs {

    private static final String FILE = "settings";
    private static final String KEY_ROOT = "root_vendor";
    private static final String KEY_FIXED = "fixed_scale";
    private static final String KEY_LOG_DISCHARGE = "log_discharge";
    private static final String KEY_WANT_RUNNING = "want_running";
    private static final String KEY_WATCHDOG = "watchdog";
    private static final String KEY_LAST_WD = "last_watchdog";
    private static final String KEY_LAST_START = "last_service_start";
    private static final String KEY_LAST_CHARGING = "last_charging_job";
    private static final String KEY_LAST_CHARGING_RESULT = "last_charging_result";
    private static final String KEY_POWER_START = "power_start";
    private static final String KEY_RETENTION_DAYS = "retention_days";
    private static final String KEY_LAST_CLEANUP = "last_cleanup";

    static final int DEFAULT_RETENTION_DAYS = 30;

    private Prefs() {
    }

    static boolean rootEnabled(Context c) {
        return c.getSharedPreferences(FILE, Context.MODE_PRIVATE)
                .getBoolean(KEY_ROOT, false);
    }

    static void setRootEnabled(Context c, boolean on) {
        c.getSharedPreferences(FILE, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_ROOT, on).apply();
    }

    static boolean fixedScale(Context c) {
        return c.getSharedPreferences(FILE, Context.MODE_PRIVATE)
                .getBoolean(KEY_FIXED, false);
    }

    static void setFixedScale(Context c, boolean on) {
        c.getSharedPreferences(FILE, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_FIXED, on).apply();
    }

    /** Whether discharge rows are written to the session CSV. */
    static boolean logDischarge(Context c) {
        return c.getSharedPreferences(FILE, Context.MODE_PRIVATE)
                .getBoolean(KEY_LOG_DISCHARGE, true);
    }

    static void setLogDischarge(Context c, boolean on) {
        c.getSharedPreferences(FILE, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_LOG_DISCHARGE, on).apply();
    }

    static boolean wantRunning(Context c) {
        return c.getSharedPreferences(FILE, Context.MODE_PRIVATE)
                .getBoolean(KEY_WANT_RUNNING, false);
    }

    static void setWantRunning(Context c, boolean on) {
        c.getSharedPreferences(FILE, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_WANT_RUNNING, on).apply();
    }

    static boolean watchdog(Context c) {
        return c.getSharedPreferences(FILE, Context.MODE_PRIVATE)
                .getBoolean(KEY_WATCHDOG, true);
    }

    static void setWatchdog(Context c, boolean on) {
        c.getSharedPreferences(FILE, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_WATCHDOG, on).apply();
    }

    static long lastWatchdog(Context c) {
        return c.getSharedPreferences(FILE, Context.MODE_PRIVATE)
                .getLong(KEY_LAST_WD, 0);
    }

    static void setLastWatchdog(Context c, long ms) {
        c.getSharedPreferences(FILE, Context.MODE_PRIVATE)
                .edit().putLong(KEY_LAST_WD, ms).apply();
    }

    static long lastServiceStart(Context c) {
        return c.getSharedPreferences(FILE, Context.MODE_PRIVATE)
                .getLong(KEY_LAST_START, 0);
    }

    static void setLastServiceStart(Context c, long ms) {
        c.getSharedPreferences(FILE, Context.MODE_PRIVATE)
                .edit().putLong(KEY_LAST_START, ms).apply();
    }

    static long lastChargingJob(Context c) {
        return c.getSharedPreferences(FILE, Context.MODE_PRIVATE)
                .getLong(KEY_LAST_CHARGING, 0);
    }

    static void setLastChargingJob(Context c, long ms) {
        c.getSharedPreferences(FILE, Context.MODE_PRIVATE)
                .edit().putLong(KEY_LAST_CHARGING, ms).apply();
    }

    static String lastChargingResult(Context c) {
        return c.getSharedPreferences(FILE, Context.MODE_PRIVATE)
                .getString(KEY_LAST_CHARGING_RESULT, "never");
    }

    static void setLastChargingResult(Context c, String result) {
        c.getSharedPreferences(FILE, Context.MODE_PRIVATE)
                .edit().putString(KEY_LAST_CHARGING_RESULT, result).apply();
    }

    static boolean powerStart(Context c) {
        return c.getSharedPreferences(FILE, Context.MODE_PRIVATE)
                .getBoolean(KEY_POWER_START, true);
    }

    static void setPowerStart(Context c, boolean on) {
        c.getSharedPreferences(FILE, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_POWER_START, on).apply();
    }

    /** Days to keep session files; 0 means keep forever. */
    static int retentionDays(Context c) {
        return c.getSharedPreferences(FILE, Context.MODE_PRIVATE)
                .getInt(KEY_RETENTION_DAYS, DEFAULT_RETENTION_DAYS);
    }

    static void setRetentionDays(Context c, int days) {
        c.getSharedPreferences(FILE, Context.MODE_PRIVATE)
                .edit().putInt(KEY_RETENTION_DAYS, days).apply();
    }

    static long lastCleanup(Context c) {
        return c.getSharedPreferences(FILE, Context.MODE_PRIVATE)
                .getLong(KEY_LAST_CLEANUP, 0);
    }

    static void setLastCleanup(Context c, long ms) {
        c.getSharedPreferences(FILE, Context.MODE_PRIVATE)
                .edit().putLong(KEY_LAST_CLEANUP, ms).apply();
    }
}
