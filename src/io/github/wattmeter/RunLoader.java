package io.github.wattmeter;

import android.content.Context;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.List;

/**
 * Android wrapper around {@link RunBuilder}: reads the session files and
 * converts the selected run into chart points.
 */
final class RunLoader {

    static final class Result {
        final List<SessionStore.Point> points;
        final boolean plugged;
        final String lastFile;
        final long lastEpochMs;

        Result(List<SessionStore.Point> points, boolean plugged,
               String lastFile, long lastEpochMs) {
            this.points = points;
            this.plugged = plugged;
            this.lastFile = lastFile;
            this.lastEpochMs = lastEpochMs;
        }

        static Result empty(boolean plugged) {
            return new Result(new ArrayList<SessionStore.Point>(), plugged, null, 0);
        }
    }

    private static final long MAX_AGE_MS = 7L * 24 * 3600_000L;

    private RunLoader() {
    }

    static Result load(Context c, long nowMs, boolean plugged) {
        long from = nowMs - MAX_AGE_MS;
        File[] files = SessionStore.dir(c).listFiles();
        if (files == null) return Result.empty(plugged);

        List<RunBuilder.Row> rows = new ArrayList<>();
        for (File f : files) {
            if (!f.isFile() || !f.getName().endsWith(".csv")) continue;
            if (f.lastModified() < from) continue;
            read(f, rows);
        }

        RunBuilder.Result built = RunBuilder.build(rows, from, plugged);
        List<SessionStore.Point> points = new ArrayList<>();
        long base = built.startEpochMs;
        for (RunBuilder.Point point : built.points) {
            points.add(new SessionStore.Point(
                    (point.epochMs - base) / 60000.0,
                    point.epochMs, point.soc, point.watts));
        }
        return new Result(points, built.plugged, built.lastFile, built.lastEpochMs);
    }

    private static void read(File f, List<RunBuilder.Row> out) {
        try (BufferedReader r = new BufferedReader(new FileReader(f))) {
            String header = r.readLine();
            boolean hasTrusted = SessionRow.hasTrustedHeader(header);
            String line;
            while ((line = r.readLine()) != null) {
                SessionRow row = SessionRow.parse(line, hasTrusted);
                if (row == null) continue;
                out.add(new RunBuilder.Row(row.epochMs, row.soc, row.charging,
                        row.plugged, row.trusted, row.powerW, f.getName()));
            }
        } catch (Exception ignored) {
        }
    }
}
