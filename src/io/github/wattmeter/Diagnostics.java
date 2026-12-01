package io.github.wattmeter;

import android.app.job.JobScheduler;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageInfo;
import android.os.BatteryManager;
import android.os.Build;
import android.os.PowerManager;

import java.io.File;
import java.io.FileWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Builds an allowlisted diagnostics report for device-support requests.
 * It contains device/build strings, public battery values, optional vendor
 * values, engine calibration state and app settings. Session data is limited
 * to a summary, the maximum-power row and a few outliers. The activity shows
 * an editable preview; raw vendor dmesg is optional and off by default.
 */
final class Diagnostics {

    static final class Report {
        final String text;
        final String rawDmesg;

        Report(String text, String rawDmesg) {
            this.text = text;
            this.rawDmesg = rawDmesg;
        }
    }

    private Diagnostics() {
    }

    static Report build(Context c) {
        StringBuilder sb = new StringBuilder(4096);
        SimpleDateFormat iso = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.US);
        sb.append("Wattmeter diagnostics\n");
        sb.append("# allowlisted fields; review the preview before sharing\n");
        sb.append("generated=").append(iso.format(new Date())).append('\n');

        try {
            PackageInfo pi = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            sb.append("app.version=").append(pi.versionName)
                    .append(" (").append(pi.versionCode).append(")\n");
        } catch (Exception e) {
            sb.append("app.version=unknown\n");
        }
        sb.append("app.package=").append(c.getPackageName()).append('\n');

        sb.append("device.manufacturer=").append(nullSafe(Build.MANUFACTURER)).append('\n');
        sb.append("device.model=").append(nullSafe(Build.MODEL)).append('\n');
        sb.append("device.device=").append(nullSafe(Build.DEVICE)).append('\n');
        sb.append("device.product=").append(nullSafe(Build.PRODUCT)).append('\n');
        sb.append("build.release=").append(nullSafe(Build.VERSION.RELEASE)).append('\n');
        sb.append("build.sdk=").append(Build.VERSION.SDK_INT).append('\n');
        sb.append("build.display=").append(nullSafe(Build.DISPLAY)).append('\n');
        sb.append("build.fingerprint=").append(nullSafe(Build.FINGERPRINT)).append('\n');
        sb.append("build.security_patch=").append(nullSafe(Build.VERSION.SECURITY_PATCH)).append('\n');

        Intent b = c.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (b != null) {
            append(sb, "battery.level", b.getIntExtra(BatteryManager.EXTRA_LEVEL, -1));
            append(sb, "battery.scale", b.getIntExtra(BatteryManager.EXTRA_SCALE, -1));
            append(sb, "battery.voltage_mv", b.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1));
            append(sb, "battery.temp_tenths_c", b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1));
            append(sb, "battery.status", b.getIntExtra(BatteryManager.EXTRA_STATUS, -1));
            append(sb, "battery.plugged", b.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1));
            append(sb, "battery.health", b.getIntExtra(BatteryManager.EXTRA_HEALTH, -1));
            sb.append("battery.technology=")
                    .append(nullSafe(b.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY))).append('\n');
        }

        BatteryManager bm = c.getSystemService(BatteryManager.class);
        if (bm != null) {
            append(sb, "battery.charge_counter",
                    bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER));
            append(sb, "battery.current_now",
                    bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW));
            append(sb, "battery.capacity",
                    bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY));
            int counter = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER);
            if (counter > 0) append(sb, "battery.remaining_mah", counter / 1000);
        }

        RootReader.Vendor vendor = null;
        boolean rootEnabled = Prefs.rootEnabled(c);
        sb.append("root.app_enabled=").append(rootEnabled).append('\n');
        if (rootEnabled) {
            boolean root = RootReader.canRoot();
            sb.append("root.su_available=").append(root).append('\n');
            if (root) {
                vendor = RootReader.read();
                appendVendor(sb, vendor);
            }
        } else {
            // Do not touch su when the user has the vendor reader switched off.
            sb.append("root.su_available=not checked (root off)\n");
        }

        sb.append("\n[engine]\n")
                .append(MonitorService.engineState).append('\n');

        sb.append("\n[settings]\n");
        sb.append("fixed_scale=").append(Prefs.fixedScale(c)).append('\n');
        sb.append("log_discharge=").append(Prefs.logDischarge(c)).append('\n');
        sb.append("watchdog=").append(Prefs.watchdog(c)).append('\n');
        sb.append("power_start=").append(Prefs.powerStart(c)).append('\n');
        sb.append("want_running=").append(Prefs.wantRunning(c)).append('\n');
        sb.append("retention_days=").append(Prefs.retentionDays(c)).append('\n');
        append(sb, "last_cleanup", Prefs.lastCleanup(c));
        append(sb, "last_service_start", Prefs.lastServiceStart(c));
        append(sb, "last_watchdog", Prefs.lastWatchdog(c));

        sb.append("\n[jobs]\n");
        JobScheduler js = c.getSystemService(JobScheduler.class);
        if (js != null) {
            sb.append("charging_pending=").append(
                    js.getPendingJob(ChargingJob.JOB_ID) != null).append('\n');
            sb.append("watchdog_pending=").append(
                    js.getPendingJob(WatchdogJob.JOB_ID) != null).append('\n');
        } else {
            sb.append("scheduler=unavailable\n");
        }
        PowerManager pm = c.getSystemService(PowerManager.class);
        sb.append("battery_optimization_ignored=").append(pm != null
                && pm.isIgnoringBatteryOptimizations(c.getPackageName())).append('\n');
        if (Build.VERSION.SDK_INT >= 28) {
            UsageStatsManager usm = c.getSystemService(UsageStatsManager.class);
            if (usm != null) {
                sb.append("app_standby_bucket=").append(usm.getAppStandbyBucket()).append('\n');
            }
        }
        sb.append("last_charging_run=").append(Prefs.lastChargingJob(c)).append('\n');
        sb.append("last_charging_result=").append(Prefs.lastChargingResult(c)).append('\n');

        Retention.Stats st = Retention.stats(c);
        sb.append("\n[sessions]\n");
        append(sb, "files", st.files);
        append(sb, "bytes", st.bytes);
        append(sb, "oldest_ms", st.oldestMs);
        sb.append('\n').append(SessionStore.diagnostics(c, 5));

        sb.append("\n[service]\n");
        sb.append("alive=").append(MonitorService.alive).append('\n');
        return new Report(sb.toString(), vendor == null ? null : vendor.cellsLine);
    }

    private static void appendVendor(StringBuilder sb, RootReader.Vendor v) {
        sb.append("\n[vendor]\n");
        sb.append("ok=").append(v.ok).append('\n');
        append(sb, "soh", v.soh);
        append(sb, "fcc", v.fcc);
        append(sb, "design", v.design);
        append(sb, "cycles", v.cycles);
        append(sb, "vooc", v.vooc);
        append(sb, "fast_type", v.fastType);
        append(sb, "bus_mv", v.busMv);
        append(sb, "charger_mv", v.chargerMv);
        append(sb, "qmax1", v.qmax1);
        append(sb, "qmax2", v.qmax2);
        append(sb, "cell1_mv", v.cell1Mv);
        append(sb, "cell2_mv", v.cell2Mv);
        append(sb, "bcc_current_ma", v.bccCurrentMa);
        append(sb, "bcc_cell1_mv", v.bccCell1Mv);
        append(sb, "bcc_cell2_mv", v.bccCell2Mv);
        sb.append("bcc_temp_c=").append(v.bccTempTenths / 10.0).append('\n');
        append(sb, "rm_mah", v.rmMah);
        append(sb, "charge_type", v.chargeType);
        append(sb, "sample_age_s", v.ageSec);
        if (v.error != null) sb.append("error=").append(v.error).append('\n');

        sb.append('\n').append(RootReader.rawDiagnostics()).append('\n');
    }

    private static final Object FILE_LOCK = new Object();
    private static final long REPORT_TTL_MS = 24L * 3600_000L;

    static File write(Context c, String text) {
        synchronized (FILE_LOCK) {
            cleanupLocked(c);
            File dir = new File(c.getNoBackupFilesDir(), "diagnostics");
            if (!dir.exists() && !dir.mkdirs()) return null;
            String name = "wattmeter-diagnostics-"
                    + new SimpleDateFormat("yyyyMMdd-HHmmss-SSS", Locale.US)
                            .format(new Date())
                    + ".txt";
            File f = new File(dir, name);
            try (FileWriter w = new FileWriter(f)) {
                w.write(text);
            } catch (Exception e) {
                return null;
            }
            return f;
        }
    }

    /** Removes legacy reports and reports older than one day. */
    static void cleanup(Context c) {
        synchronized (FILE_LOCK) {
            cleanupLocked(c);
        }
    }

    private static void cleanupLocked(Context c) {
        deleteFiles(new File(c.getFilesDir(), "diagnostics"));
        File dir = new File(c.getNoBackupFilesDir(), "diagnostics");
        File[] files = dir.listFiles();
        if (files == null) return;
        long cutoff = System.currentTimeMillis() - REPORT_TTL_MS;
        for (File f : files) {
            if (f.isFile() && f.lastModified() < cutoff) f.delete();
        }
    }

    private static void deleteFiles(File dir) {
        File[] files = dir.listFiles();
        if (files == null) return;
        for (File f : files) {
            if (f.isFile()) f.delete();
        }
    }

    private static void append(StringBuilder sb, String key, long value) {
        sb.append(key).append('=').append(value).append('\n');
    }

    private static String nullSafe(String s) {
        return s == null ? "" : s;
    }
}
