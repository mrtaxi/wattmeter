package io.github.wattmeter;

import android.content.Context;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.List;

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

    /** mode: 1 = charging rows, 0 = discharging rows, -1 = all. */
    static List<Point> load(File f, int mode) {
        List<Point> points = new ArrayList<>();
        if (f == null || !f.isFile()) return points;
        long startMs = -1;
        try (BufferedReader r = new BufferedReader(new FileReader(f))) {
            String line = r.readLine(); // header
            while ((line = r.readLine()) != null) {
                String[] v = line.split(",");
                if (v.length < 10) continue;
                try {
                    int charging = Integer.parseInt(v[7].trim());
                    if (mode >= 0 && charging != mode) continue;
                    long ms = Long.parseLong(v[1].trim());
                    if (startMs < 0) startMs = ms;
                    int soc = Integer.parseInt(v[2].trim());
                    float watts = (float) Math.abs(Double.parseDouble(v[9].trim()));
                    points.add(new Point((ms - startMs) / 60000.0, ms, soc, watts));
                } catch (NumberFormatException ignored) {
                }
            }
        } catch (Exception ignored) {
        }
        return points;
    }
}
