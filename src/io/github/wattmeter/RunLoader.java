package io.github.wattmeter;

import android.content.Context;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Rebuilds the last meaningful run of one mode from the session files, so the
 * charts survive a process restart.
 *
 * A run is a continuous block of rows of the requested mode, bounded by rows
 * of the other mode (plugs) and by gaps. The most recent run is preferred, but
 * runs that cover less than 2 % of charge are skipped: a one-minute top-up at
 * 100 % is technically the latest run and would hide the real curve.
 */
final class RunLoader {

    private static final class Row {
        final long epoch;
        final boolean charging;
        final int soc;
        final float watts;

        Row(long epoch, boolean charging, int soc, float watts) {
            this.epoch = epoch;
            this.charging = charging;
            this.soc = soc;
            this.watts = watts;
        }
    }

    private static final long MAX_AGE_MS = 7L * 24 * 3600_000L;
    private static final int MIN_SPAN = 2;

    private RunLoader() {
    }

    static List<SessionStore.Point> load(Context c, long nowMs, boolean charging) {
        long from = nowMs - MAX_AGE_MS;
        File[] files = SessionStore.dir(c).listFiles();
        if (files == null) return new ArrayList<>();

        List<Row> rows = new ArrayList<>();
        for (File f : files) {
            if (!f.isFile() || !f.getName().endsWith(".csv")) continue;
            if (f.lastModified() < from) continue;
            read(f, from, rows);
        }
        if (rows.isEmpty()) return new ArrayList<>();

        Collections.sort(rows, new Comparator<Row>() {
            @Override
            public int compare(Row a, Row b) {
                return Long.compare(a.epoch, b.epoch);
            }
        });

        int bestStart = -1;
        int bestEnd = -1;
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i).charging != charging) continue;
            if (i > 0 && rows.get(i - 1).charging == charging) continue;
            int j = i;
            int lo = 100;
            int hi = 0;
            while (j < rows.size() && rows.get(j).charging == charging) {
                lo = Math.min(lo, rows.get(j).soc);
                hi = Math.max(hi, rows.get(j).soc);
                j++;
            }
            if (hi - lo >= MIN_SPAN) {
                bestStart = i;
                bestEnd = j - 1;
            }
            i = j;
        }
        if (bestStart < 0) {
            // no run wide enough: fall back to the very last one
            for (int i = rows.size() - 1; i >= 0 && bestStart < 0; i--) {
                if (rows.get(i).charging != charging) continue;
                int end = i;
                int start = i;
                while (start > 0 && rows.get(start - 1).charging == charging) start--;
                bestStart = start;
                bestEnd = end;
            }
        }
        if (bestStart < 0) return new ArrayList<>();

        long base = rows.get(bestStart).epoch;
        List<SessionStore.Point> out = new ArrayList<>();
        for (int i = bestStart; i <= bestEnd; i++) {
            Row r = rows.get(i);
            out.add(new SessionStore.Point((r.epoch - base) / 60000.0, r.epoch, r.soc, r.watts));
        }
        return out;
    }

    private static void read(File f, long from, List<Row> out) {
        try (BufferedReader r = new BufferedReader(new FileReader(f))) {
            String line = r.readLine(); // header
            while ((line = r.readLine()) != null) {
                String[] v = line.split(",");
                if (v.length < 10) continue;
                if (v.length >= 11 && "0".equals(v[10].trim())) continue;
                try {
                    long ms = Long.parseLong(v[1].trim());
                    if (ms < from) continue;
                    int soc = Integer.parseInt(v[2].trim());
                    boolean charging = "1".equals(v[7].trim());
                    float watts = (float) Math.abs(Double.parseDouble(v[9].trim()));
                    if (!PowerEngine.plausible(watts)) continue;
                    out.add(new Row(ms, charging, soc, watts));
                } catch (NumberFormatException ignored) {
                }
            }
        } catch (Exception ignored) {
        }
    }
}
