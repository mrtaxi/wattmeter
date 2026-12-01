package io.github.wattmeter;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;

/**
 * Starts the monitor when the charger is connected, including while the app is
 * in the background.
 *
 * Android 8+ does not deliver manifest ACTION_POWER_CONNECTED to a background
 * app, so this persisted, charging-constrained job is the fallback. It ignores
 * wantRunning on purpose: the user's "start on charger" setting is explicit and
 * applies after a manual Stop. The started service is a foreground service and
 * shows the normal monitor notification.
 */
public class ChargingJob extends JobService {

    static final int JOB_ID = 1002;

    static void ensure(Context c) {
        JobScheduler js = c.getSystemService(JobScheduler.class);
        if (js == null) return;
        if (!Prefs.powerStart(c)) {
            js.cancel(JOB_ID);
            return;
        }
        if (js.getPendingJob(JOB_ID) != null) return;
        JobInfo info = new JobInfo.Builder(JOB_ID, new ComponentName(c, ChargingJob.class))
                .setRequiresCharging(true)
                .setPersisted(true)
                .build();
        try {
            js.schedule(info);
        } catch (Throwable ignored) {
        }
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
