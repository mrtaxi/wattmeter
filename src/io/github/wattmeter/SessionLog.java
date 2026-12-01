package io.github.wattmeter;

import android.content.Context;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Appends power samples of one session to a CSV file.
 *
 * Each row ends with a `trusted` flag: 1 when the power is calibrated or used
 * a unit-confirmed default, 0 for a provisional value that charts must skip.
 * The file lives in the app's private storage and is shared through
 * {@link CsvProvider}, so no storage permission is needed.
 */
final class SessionLog {

    private final SimpleDateFormat iso = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
    private final SimpleDateFormat name = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US);

    private BufferedWriter out;
    private File file;
    private long lastWriteElapsed;
    private static volatile File active;

    /** File being written right now; retention must never delete it. */
    static File activeFile() {
        return active;
    }

    synchronized boolean isOpen() {
        return out != null;
    }

    synchronized File getFile() {
        return file;
    }

    synchronized void start(Context c) {
        if (out != null) return;
        File dir = new File(c.getFilesDir(), "sessions");
        if (!dir.exists() && !dir.mkdirs()) return;
        file = new File(dir, "session-" + name.format(new Date()) + ".csv");
        try {
            out = new BufferedWriter(new FileWriter(file, true));
            out.write(SessionRow.HEADER + "\n");
            out.flush();
            // Negative base so the first sample writes even at uptime 0.
            lastWriteElapsed = -1500;
            active = file;
        } catch (Exception e) {
            out = null;
        }
    }

    synchronized void add(Snapshot s, double powerW, boolean trusted) {
        if (out == null) return;
        if (!PowerEngine.plausible(powerW)) return;
        if (s.elapsedMs - lastWriteElapsed < 1500) return;
        lastWriteElapsed = s.elapsedMs;
        try {
            out.write(String.format(Locale.US, "%s,%d,%d,%d,%d,%d,%.1f,%d,%d,%.2f,%d%n",
                    iso.format(new Date(s.timeMs)), s.timeMs, s.levelPct, s.voltageMv,
                    s.currentRaw, s.chargeRaw, s.tempTenths / 10.0,
                    s.charging ? 1 : 0, s.plugged ? 1 : 0, powerW,
                    trusted ? 1 : 0));
            out.flush();
        } catch (Exception ignored) {
        }
    }

    synchronized void stop() {
        if (out == null) return;
        try {
            out.flush();
            out.close();
        } catch (Exception ignored) {
        }
        out = null;
        if (active != null && active.equals(file)) active = null;
    }
}
