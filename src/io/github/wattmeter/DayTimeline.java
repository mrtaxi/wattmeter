package io.github.wattmeter;

import android.content.Context;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.List;

/**
 * Builds charge/discharge segments for the last 24 hours from the session
 * files. Used by the ribbon above the charts so a past session is visibly
 * placed in time.
 */
final class DayTimeline {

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

    private DayTimeline() {
    }

    static List<Segment> build(Context c, long nowMs) {
        long from = nowMs - 24 * 3600_000L;
        List<Segment> out = new ArrayList<>();
        File[] files = SessionStore.dir(c).listFiles();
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

    private static List<Segment> merge(List<Segment> in) {
        List<Segment> out = new ArrayList<>();
        for (Segment s : in) {
            if (!out.isEmpty()) {
                Segment last = out.get(out.size() - 1);
                if (last.charging == s.charging && s.start - last.end < MERGE_MS) {
                    out.set(out.size() - 1, new Segment(last.start, s.end, last.charging));
                    continue;
                }
            }
            out.add(s);
        }
        return out;
    }
}
