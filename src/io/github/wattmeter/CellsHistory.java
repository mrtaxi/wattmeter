package io.github.wattmeter;

import android.content.Context;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.List;

/** Append-only history of cell capacity and health, one row per change. */
final class CellsHistory {

    static final class Row {
        final long ms;
        final int q1;
        final int q2;
        final int fcc;
        final int soh;
        final int cycles;

        Row(long ms, int q1, int q2, int fcc, int soh, int cycles) {
            this.ms = ms;
            this.q1 = q1;
            this.q2 = q2;
            this.fcc = fcc;
            this.soh = soh;
            this.cycles = cycles;
        }
    }

    private static final String NEW_HEADER = "epoch_ms,qmax1,qmax2,fcc,soh,cycles";

    private CellsHistory() {
    }

    private static File file(Context c) {
        return new File(new File(c.getFilesDir(), "history"), "cells.csv");
    }

    static void record(Context c, RootReader.Vendor v) {
        if (v == null || !v.ok || v.qmax1 <= 0 || v.qmax2 <= 0) return;
        File f = file(c);
        migrate(f, v.cycles);
        List<Row> rows = load(c, 1);
        if (!rows.isEmpty()) {
            Row last = rows.get(0);
            if (Math.abs(last.q1 - v.qmax1) <= 1
                    && Math.abs(last.q2 - v.qmax2) <= 1
                    && Math.abs(last.fcc - v.fcc) <= 10
                    && last.soh == v.soh) {
                return;
            }
        }
        File dir = f.getParentFile();
        if (dir != null && !dir.exists() && !dir.mkdirs()) return;
        try (FileWriter w = new FileWriter(f, true)) {
            if (f.length() == 0) w.write(NEW_HEADER + "\n");
            w.write(System.currentTimeMillis() + "," + v.qmax1 + "," + v.qmax2
                    + "," + v.fcc + "," + v.soh + "," + v.cycles + "\n");
        } catch (Exception ignored) {
        }
    }

    /** Adds the cycles column to files written by the previous version. */
    private static void migrate(File f, int cycles) {
        if (!f.isFile()) return;
        List<String> lines = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new FileReader(f))) {
            String line;
            while ((line = r.readLine()) != null) lines.add(line);
        } catch (Exception e) {
            return;
        }
        if (lines.isEmpty() || lines.get(0).contains("cycles")) return;
        if (cycles <= 0) return;
        try (FileWriter w = new FileWriter(f, false)) {
            w.write(NEW_HEADER + "\n");
            for (int i = 1; i < lines.size(); i++) {
                int c = (i == lines.size() - 1) ? cycles : -1;
                w.write(lines.get(i) + "," + c + "\n");
            }
        } catch (Exception ignored) {
        }
    }

    /** Newest first, at most {@code limit} rows. */
    static List<Row> load(Context c, int limit) {
        List<Row> all = new ArrayList<>();
        File f = file(c);
        if (!f.isFile()) return all;
        try (BufferedReader r = new BufferedReader(new FileReader(f))) {
            String line = r.readLine();
            while ((line = r.readLine()) != null) {
                String[] v = line.split(",");
                if (v.length < 5) continue;
                try {
                    int cycles = v.length >= 6 ? Integer.parseInt(v[5].trim()) : -1;
                    all.add(new Row(Long.parseLong(v[0].trim()),
                            Integer.parseInt(v[1].trim()),
                            Integer.parseInt(v[2].trim()),
                            Integer.parseInt(v[3].trim()),
                            Integer.parseInt(v[4].trim()),
                            cycles));
                } catch (NumberFormatException ignored) {
                }
            }
        } catch (Exception ignored) {
        }
        List<Row> out = new ArrayList<>();
        for (int i = all.size() - 1; i >= 0 && out.size() < limit; i--) {
            out.add(all.get(i));
        }
        return out;
    }
}
