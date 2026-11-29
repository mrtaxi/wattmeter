package io.github.wattmeter;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;

/**
 * Periodic watchdog: every 15 minutes, if the user wants the monitor running
 * and the service is not alive, start it again.
 *
 * A running job puts the app on a temporary allowlist, so a foreground-service
 * start from here is allowed. With root the start also goes through a root
 * shell as a fallback. This is the honest alternative to activity/alarm tricks.
 */
public class WatchdogJob extends JobService {

    static final int JOB_ID = 1001;

    static void ensure(Context c) {
        JobScheduler js = c.getSystemService(JobScheduler.class);
        if (js == null) return;
        if (!Prefs.watchdog(c)) {
            js.cancel(JOB_ID);
            return;
        }
        if (js.getPendingJob(JOB_ID) != null) return;
        JobInfo info = new JobInfo.Builder(JOB_ID, new ComponentName(c, WatchdogJob.class))
                .setPeriodic(15 * 60_000L)
                .setPersisted(true)
                .build();
        try {
            js.schedule(info);
        } catch (Throwable ignored) {
        }
    }

    @Override
    public boolean onStartJob(JobParameters params) {
        if (!Prefs.watchdog(this) || !Prefs.wantRunning(this)) return false;
        if (MonitorService.alive) return false;

        Prefs.setLastWatchdog(this, System.currentTimeMillis());
        try {
            startForegroundService(new Intent(this, MonitorService.class));
        } catch (Throwable t) {
            if (RootReader.canRoot()) {
                RootReader.startService(this);
            }
        }
        return false;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return true;
    }
}
