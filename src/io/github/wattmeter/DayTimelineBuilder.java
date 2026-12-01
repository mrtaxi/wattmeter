package io.github.wattmeter;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Builds charge/discharge segments for the last 24 hours from session files.
 *
 * Kept free of Android types so the ordering and merge rules can be tested on
 * a desktop JVM. Files and rows may arrive out of order, so the final segment
 * list is sorted before merging and the merged end is never allowed to move
 * backwards.
 */
final class DayTimelineBuilder {

    static final class Segment {
        final long start;
        final long end;
        final boolean charging;

        Segment(long start, long end, boolean charging) {
            this.start = start;
            this.end = end;
            this.charging = charging;
        }
    }

    private static final long GAP_MS = 5 * 60_000L;
    private static final long MERGE_MS = 60_000L;

    private static final Comparator<Segment> ORDER = new Comparator<Segment>() {
        @Override
        public int compare(Segment a, Segment b) {
            int c = Long.compare(a.start, b.start);
            if (c != 0) return c;
            c = Long.compare(a.end, b.end);
            if (c != 0) return c;
            return Boolean.compare(a.charging, b.charging);
        }
    };

    private DayTimelineBuilder() {
    }

    static List<Segment> build(File dir, long nowMs) {
        long from = nowMs - 24 * 3600_000L;
        List<Segment> out = new ArrayList<>();
        File[] files = dir.listFiles();
        if (files == null) return out;

        for (File f : files) {
            if (!f.isFile() || !f.getName().endsWith(".csv")) continue;
            if (f.lastModified() < from - 3600_000L) continue;
            collect(f, from, nowMs, out);
        }
        return merge(out);
    }

    private static void collect(File f, long from, long nowMs, List<Segment> out) {
        long segStart = -1;
        long prevMs = -1;
        boolean segCharging = false;
        boolean has = false;

        try (BufferedReader r = new BufferedReader(new FileReader(f))) {
            String line = r.readLine(); // header
            while ((line = r.readLine()) != null) {
                String[] v = line.split(",");
                if (v.length < 8) continue;
                long ms;
                boolean charging;
                try {
                    ms = Long.parseLong(v[1].trim());
                    charging = "1".equals(v[7].trim());
                } catch (NumberFormatException e) {
                    continue;
                }
                if (!has) {
                    segStart = ms;
                    segCharging = charging;
                    has = true;
                } else if (charging != segCharging || ms - prevMs > GAP_MS) {
                    add(out, segStart, prevMs, segCharging, from, nowMs);
                    segStart = ms;
                    segCharging = charging;
                }
                prevMs = ms;
            }
            if (has) add(out, segStart, prevMs, segCharging, from, nowMs);
        } catch (Exception ignored) {
        }
    }

    private static void add(List<Segment> out, long start, long end,
                            boolean charging, long from, long nowMs) {
        long s = Math.max(start, from);
        long e = Math.min(end, nowMs);
        if (e - s < 30_000L) return; // ignore blips
        out.add(new Segment(s, e, charging));
    }

    /** Sorts by time, then merges touching segments without shrinking ends. */
    static List<Segment> merge(List<Segment> in) {
        List<Segment> sorted = new ArrayList<>(in);
        Collections.sort(sorted, ORDER);
        List<Segment> out = new ArrayList<>();
        for (Segment s : sorted) {
            if (!out.isEmpty()) {
                Segment last = out.get(out.size() - 1);
                if (last.charging == s.charging && s.start - last.end < MERGE_MS) {
                    long end = Math.max(last.end, s.end);
                    out.set(out.size() - 1,
                            new Segment(last.start, end, last.charging));
                    continue;
                }
            }
            out.add(s);
        }
        return out;
    }
}
