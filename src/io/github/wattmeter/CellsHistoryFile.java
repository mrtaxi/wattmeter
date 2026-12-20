package io.github.wattmeter;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.List;

/**
 * Append-only cell history file.
 *
 * Kept free of Android types so the parser and the write lock can be tested on
 * a desktop JVM. Old files have five columns and no cycles column; the reader
 * accepts both formats and new rows always carry six columns, so no truncating
 * migration is needed.
 */
final class CellsHistoryFile {

    static final String HEADER = "epoch_ms,qmax1,qmax2,fcc,soh,cycles";

    /**
     * The activity and the service each write from their own worker thread.
     * Both live in the same process, so one static lock serializes them.
     */
    private static final Object LOCK = new Object();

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

    private CellsHistoryFile() {
    }

    static void record(File f, long ms, int q1, int q2, int fcc, int soh, int cycles) {
        synchronized (LOCK) {
            Row last = last(f);
            if (last != null
                    && Math.abs(last.q1 - q1) <= 1
                    && Math.abs(last.q2 - q2) <= 1
                    && Math.abs(last.fcc - fcc) <= 10
                    && last.soh == soh) {
                return;
            }
            File dir = f.getParentFile();
            if (dir != null && !dir.exists() && !dir.mkdirs()) return;
            boolean header = f.length() == 0;
            boolean newline = !header && !endsWithNewline(f);
            try (FileWriter w = new FileWriter(f, true)) {
                if (header) w.write(HEADER + "\n");
                else if (newline) w.write("\n");
                w.write(ms + "," + q1 + "," + q2 + "," + fcc + "," + soh + ","
                        + cycles + "\n");
            } catch (Exception ignored) {
            }
        }
    }

    /** Newest first, at most {@code limit} rows. */
    static List<Row> load(File f, int limit) {
        synchronized (LOCK) {
            List<Row> all = parseRows(f);
            List<Row> out = new ArrayList<>();
            for (int i = all.size() - 1; i >= 0 && out.size() < limit; i--) {
                out.add(all.get(i));
            }
            return out;
        }
    }

    /** All rows in append order (oldest first). */
    static List<Row> loadAll(File f) {
        synchronized (LOCK) {
            return parseRows(f);
        }
    }

    private static List<Row> parseRows(File f) {
        List<Row> all = new ArrayList<>();
        if (!f.isFile()) return all;
        try (BufferedReader r = new BufferedReader(new FileReader(f))) {
            String line;
            while ((line = r.readLine()) != null) {
                String[] v = line.split(",");
                if (v.length < 5) continue;
                try {
                    int cycles = v.length >= 6
                            ? Integer.parseInt(v[5].trim()) : -1;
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
        return all;
    }

    /** Keeps a crash-truncated last line separate from the next appended row. */
    private static boolean endsWithNewline(File f) {
        try (RandomAccessFile r = new RandomAccessFile(f, "r")) {
            long len = r.length();
            if (len == 0) return false;
            r.seek(len - 1);
            return r.read() == '\n';
        } catch (Exception e) {
            return true;
        }
    }

    private static Row last(File f) {
        List<Row> rows = load(f, 1);
        return rows.isEmpty() ? null : rows.get(0);
    }
}
