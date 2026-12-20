package io.github.wattmeter;

import android.content.Context;

import java.io.File;
import java.text.SimpleDateFormat;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Writes a one-shot history CSV snapshot under no-backup storage. */
final class HistoryCsvExport {

    private static final Object FILE_LOCK = new Object();
    private static final long FILE_TTL_MS = 24L * 3600_000L;
    private static final String DIR = "history-export";

    private HistoryCsvExport() {
    }

    static File dir(Context c) {
        return new File(c.getNoBackupFilesDir(), DIR);
    }

    static File write(Context c, List<CellsHistoryFile.Row> rows) {
        if (rows == null || rows.isEmpty()) return null;
        synchronized (FILE_LOCK) {
            cleanupLocked(c);
            File d = dir(c);
            if (!d.exists() && !d.mkdirs()) return null;
            String name = "wattmeter-history-"
                    + new SimpleDateFormat("yyyyMMdd-HHmmss-SSS", Locale.US)
                            .format(new Date())
                    + ".csv";
            File out = new File(d, name);
            try {
                HistoryCsv.write(out, rows, ZoneId.systemDefault());
            } catch (Exception e) {
                out.delete();
                return null;
            }
            return out;
        }
    }

    static void cleanup(Context c) {
        synchronized (FILE_LOCK) {
            cleanupLocked(c);
        }
    }

    private static void cleanupLocked(Context c) {
        File[] files = dir(c).listFiles();
        if (files == null) return;
        long cutoff = System.currentTimeMillis() - FILE_TTL_MS;
        for (File f : files) {
            if (f.isFile() && f.lastModified() < cutoff) f.delete();
        }
    }
}
