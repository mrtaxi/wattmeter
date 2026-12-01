package io.github.wattmeter;

import android.content.Context;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Reads recorded sessions for the charts and for sharing. */
final class SessionStore {

    static final class Point {
        final double t;    // minutes from the start of the series
        final long epochMs;
        final int soc;
        final float watts;

        Point(double t, long epochMs, int soc, float watts) {
            this.t = t;
            this.epochMs = epochMs;
            this.soc = soc;
            this.watts = watts;
        }
    }

    private SessionStore() {
    }

    static File dir(Context c) {
        return new File(c.getFilesDir(), "sessions");
    }

    static File latest(Context c) {
        File[] files = dir(c).listFiles();
        if (files == null) return null;
        File best = null;
        for (File f : files) {
            if (!f.isFile() || !f.getName().endsWith(".csv")) continue;
            if (best == null || f.lastModified() > best.lastModified()) best = f;
        }
        return best;
    }

    static List<Point> load(File f) {
        return load(f, -1);
    }

    /** Newest file that actually contains rows of the requested mode. */
    static List<Point> latestWith(Context c, int mode) {
        File[] files = dir(c).listFiles();
        if (files == null) return new ArrayList<>();
        java.util.Arrays.sort(files, new java.util.Comparator<File>() {
            @Override
            public int compare(File a, File b) {
                return Long.compare(b.lastModified(), a.lastModified());
            }
        });
        for (File f : files) {
            if (!f.isFile() || !f.getName().endsWith(".csv")) continue;
            List<Point> points = load(f, mode);
            if (!points.isEmpty()) return points;
        }
        return new ArrayList<>();
    }

    /**
     * Compact support report over the newest session files: row/mode counts,
     * the maximum-power row and up to a few outliers above the plausibility
     * threshold. It never dumps a whole session.
     */
    static String diagnostics(Context c, int maxFiles) {
        File[] files = dir(c).listFiles();
        if (files == null) return "none\n";
        List<File> list = new ArrayList<>();
        for (File f : files) {
            if (f.isFile() && f.getName().endsWith(".csv")) list.add(f);
        }
        list.sort(new java.util.Comparator<File>() {
            @Override
            public int compare(File a, File b) {
                return Long.compare(b.lastModified(), a.lastModified());
            }
        });

        StringBuilder out = new StringBuilder();
        int shown = 0;
        for (File f : list) {
            if (shown++ >= maxFiles) break;
            int rows = 0;
            int chargeRows = 0;
            int dischargeRows = 0;
            int trustedRows = 0;
            int untrustedRows = 0;
            int outliers = 0;
            double maxPower = -1;
            String maxRow = null;
            StringBuilder anomalyRows = new StringBuilder();

            try (BufferedReader r = new BufferedReader(new FileReader(f))) {
                String header = r.readLine();
                boolean hasTrusted = SessionRow.hasTrustedHeader(header);
                String line;
                while ((line = r.readLine()) != null) {
                    SessionRow row = SessionRow.parse(line, hasTrusted);
                    if (row == null) continue;
                    rows++;
                    if (row.trusted) trustedRows++;
                    else untrustedRows++;
                    if (row.charging) chargeRows++;
                    else dischargeRows++;
                    if (row.powerW > maxPower) {
                        maxPower = row.powerW;
                        maxRow = line;
                    }
                    if (row.powerW > PowerEngine.MAX_POWER_W) {
                        outliers++;
                        if (outliers <= 8) {
                            anomalyRows.append("outlier=").append(line).append('\n');
                        }
                    }
                }
            } catch (Exception e) {
                out.append("file=").append(f.getName())
                        .append(" read_error=").append(e).append('\n');
                continue;
            }

            out.append("file=").append(f.getName()).append('\n');
            out.append("rows=").append(rows)
                    .append(" charge_rows=").append(chargeRows)
                    .append(" discharge_rows=").append(dischargeRows).append('\n');
            out.append("trusted_rows=").append(trustedRows)
                    .append(" untrusted_rows=").append(untrustedRows).append('\n');
            out.append("max_power_w=")
                    .append(String.format(Locale.US, "%.3f", maxPower)).append('\n');
            if (maxRow != null) out.append("max_row=").append(maxRow).append('\n');
            out.append("outliers_over_")
                    .append((int) PowerEngine.MAX_POWER_W).append('=')
                    .append(outliers).append('\n');
            out.append(anomalyRows).append('\n');
        }
        return out.length() == 0 ? "none\n" : out.toString();
    }

    /** mode: 1 = charging rows, 0 = discharging rows, -1 = all. */
    static List<Point> load(File f, int mode) {
        List<Point> points = new ArrayList<>();
        if (f == null || !f.isFile()) return points;
        List<SessionRow> rows = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new FileReader(f))) {
            String header = r.readLine();
            boolean hasTrusted = SessionRow.hasTrustedHeader(header);
            String line;
            while ((line = r.readLine()) != null) {
                SessionRow row = SessionRow.parse(line, hasTrusted);
                if (row == null) continue;
                if (mode >= 0 && (row.charging ? 1 : 0) != mode) continue;
                if (!row.trusted) continue;
                if (!PowerEngine.plausible((float) row.powerW)) continue;
                rows.add(row);
            }
        } catch (Exception ignored) {
        }
        if (rows.isEmpty()) return points;
        // A wall-clock rollback can leave the file rows out of order. Sorting
        // before the series is built keeps Point.t non-negative and monotonic.
        Collections.sort(rows);
        long startMs = rows.get(0).epochMs;
        for (SessionRow row : rows) {
            points.add(new Point((row.epochMs - startMs) / 60000.0,
                    row.epochMs, row.soc, (float) row.powerW));
        }
        return points;
    }
}
