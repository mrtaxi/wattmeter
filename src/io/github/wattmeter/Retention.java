package io.github.wattmeter;

import android.content.Context;

import java.io.File;

/**
 * Deletes old session CSV files. Health history under files/history and the
 * settings file are never touched, and the session that is being written is
 * always kept.
 *
 * Opening and deleting session files is serialized with
 * {@link SessionLog#FILE_LOCK}, so a new session cannot appear between the
 * active-file snapshot and the deletion loop, and a cleanup launched before a
 * policy change applies the current policy when it finally runs.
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
        if (Prefs.retentionDays(c) <= 0) return;
        long now = System.currentTimeMillis();
        if (now - Prefs.lastCleanup(c) < DAY_MS) return;
        Prefs.setLastCleanup(c, now);
        final Context app = c.getApplicationContext();
        new Thread(new Runnable() {
            @Override
            public void run() {
                deleteByPolicy(app);
            }
        }, "retention").start();
    }

    /**
     * Deletes sessions older than the policy in force when the deletion lock
     * is acquired. A cleanup queued before the user selected "forever" sees
     * zero days and does nothing.
     */
    static int deleteByPolicy(Context c) {
        synchronized (SessionLog.FILE_LOCK) {
            int days = Prefs.retentionDays(c);
            if (days <= 0) return 0;
            long cutoff = System.currentTimeMillis() - days * DAY_MS;
            return deleteLocked(c, cutoff, false, days);
        }
    }

    /** Manual purge: every session goes except the one being written now. */
    static int cleanAllButCurrent(Context c) {
        synchronized (SessionLog.FILE_LOCK) {
            return deleteLocked(c, 0, true, 0);
        }
    }

    private static int deleteLocked(Context c, long cutoff, boolean all, int days) {
        File active = SessionLog.activeFile();
        File[] list = SessionStore.dir(c).listFiles();
        int deleted = 0;
        if (list != null) {
            for (File f : list) {
                if (!f.isFile() || !f.getName().endsWith(".csv")) continue;
                if (active != null && active.equals(f)) continue;
                if (!all) {
                    // Stop if the policy changed while the loop was running;
                    // the new cleanup (or "forever") owns the rest.
                    if (Prefs.retentionDays(c) != days) break;
                    if (f.lastModified() >= cutoff) continue;
                }
                if (f.delete()) deleted++;
            }
        }
        return deleted;
    }
}
