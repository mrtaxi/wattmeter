package io.github.wattmeter;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;

/**
 * Starts the monitor when the charger is connected, including while the app is
 * in the background.
 *
 * Android 8+ does not deliver manifest ACTION_POWER_CONNECTED to a background
 * app, so this persisted, charging-constrained job is the fallback. It ignores
 * wantRunning on purpose: the user's "start on charger" setting is explicit and
 * applies after a manual Stop. The started service is a foreground service and
 * shows the normal monitor notification.
 *
 * When the app is stopped while unplugged, the job gets a short override
 * deadline so the first check is not left to normal JobScheduler batching. If
 * that check happens before the cable is plugged, it reschedules a
 * charging-only job instead of polling every two minutes.
 */
public class ChargingJob extends JobService {

    static final int JOB_ID = 1002;

    /** Reschedule a fresh fast check; used on Stop, power toggle and resume. */
    static void ensure(Context c) {
        JobScheduler js = c.getSystemService(JobScheduler.class);
        if (js == null) return;
        if (!Prefs.powerStart(c)) {
            js.cancel(JOB_ID);
            return;
        }
        // Replace a previous slow job so the next stop gets the short deadline.
        js.cancel(JOB_ID);
        schedule(c, js, true);
    }

    /** After a deadline check without a cable, wait for charging without polling. */
    private static void ensureSlow(Context c) {
        JobScheduler js = c.getSystemService(JobScheduler.class);
        if (js == null) return;
        if (!Prefs.powerStart(c)) {
            js.cancel(JOB_ID);
            return;
        }
        schedule(c, js, false);
    }

    private static void schedule(Context c, JobScheduler js, boolean fast) {
        JobInfo.Builder b = new JobInfo.Builder(JOB_ID,
                new ComponentName(c, ChargingJob.class))
                .setRequiresCharging(true)
                .setPersisted(true)
                .setPriority(JobInfo.PRIORITY_HIGH);
        if (fast && !isPlugged(c)) {
            b.setOverrideDeadline(2 * 60_000L);
        }
        try {
            js.schedule(b.build());
        } catch (Throwable ignored) {
        }
    }

    private static boolean isPlugged(Context c) {
        Intent b = c.registerReceiver(null,
                new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        return b != null
                && b.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
    }

    static void cancel(Context c) {
        JobScheduler js = c.getSystemService(JobScheduler.class);
        if (js != null) js.cancel(JOB_ID);
    }

    @Override
    public boolean onStartJob(JobParameters params) {
        Prefs.setLastChargingJob(this, System.currentTimeMillis());
        if (!Prefs.powerStart(this)) {
            Prefs.setLastChargingResult(this, "power_off");
            return false;
        }
        if (MonitorService.alive) {
            Prefs.setLastChargingResult(this, "alive");
            return false;
        }
        if (!isPlugged(this)) {
            // The short deadline can fire before the cable is inserted.
            Prefs.setLastChargingResult(this, "not_plugged");
            ensureSlow(this);
            return false;
        }
        try {
            startForegroundService(new Intent(this, MonitorService.class));
            Prefs.setLastChargingResult(this, "started");
        } catch (Throwable t) {
            // The job normally has a temporary allowlist; if the OEM still
            // refuses, leave a user-initiated prompt instead of failing silently.
            Prefs.setLastChargingResult(this, "failed");
            Notify.showBootPrompt(this);
        }
        return false;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return true;
    }
}
