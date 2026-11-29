package io.github.wattmeter;

import android.content.Context;

import java.io.File;

/**
 * Deletes old session CSV files. Health history under files/history and the
 * settings file are never touched, and the session that is being written is
 * always kept.
 */
final class Retention {

    static final long DAY_MS = 24L * 3600_000L;
    static final int MIN_DAYS = 1;
    static final int MAX_DAYS = 365;

    static final class Stats {
        final long bytes;
        final int files;
        final long oldestMs;

        Stats(long bytes, int files, long oldestMs) {
            this.bytes = bytes;
            this.files = files;
            this.oldestMs = oldestMs;
        }
    }

    private Retention() {
    }

    static Stats stats(Context c) {
        long bytes = 0;
        int files = 0;
        long oldest = 0;
        File[] list = SessionStore.dir(c).listFiles();
        if (list != null) {
            for (File f : list) {
                if (!f.isFile() || !f.getName().endsWith(".csv")) continue;
                bytes += f.length();
                files++;
                long m = f.lastModified();
                if (oldest == 0 || m < oldest) oldest = m;
            }
        }
        return new Stats(bytes, files, oldest);
    }

    /**
     * Cheap once-a-day check, safe to call from a 5 s tick: it reads one
     * preference and only spawns a worker when a day has passed.
     */
    static void maybeClean(final Context c) {
        final int days = Prefs.retentionDays(c);
        if (days <= 0) return;
        long now = System.currentTimeMillis();
        if (now - Prefs.lastCleanup(c) < DAY_MS) return;
        Prefs.setLastCleanup(c, now);
        final Context app = c.getApplicationContext();
        final long cutoff = now - days * DAY_MS;
        new Thread(new Runnable() {
            @Override
            public void run() {
                deleteOlderThan(app, cutoff);
            }
        }, "retention").start();
    }

    static int deleteOlderThan(Context c, long cutoff) {
        File active = SessionLog.activeFile();
        File[] list = SessionStore.dir(c).listFiles();
        int deleted = 0;
        if (list != null) {
            for (File f : list) {
                if (!f.isFile() || !f.getName().endsWith(".csv")) continue;
                if (active != null && active.equals(f)) continue;
                if (f.lastModified() >= cutoff) continue;
                if (f.delete()) deleted++;
            }
        }
        return deleted;
    }

    /** Manual purge: every session goes except the one being written now. */
    static int cleanAllButCurrent(Context c) {
        File active = SessionLog.activeFile();
        File[] list = SessionStore.dir(c).listFiles();
        int deleted = 0;
        if (list != null) {
            for (File f : list) {
                if (!f.isFile() || !f.getName().endsWith(".csv")) continue;
                if (active != null && active.equals(f)) continue;
                if (f.delete()) deleted++;
            }
        }
        return deleted;
    }
}
