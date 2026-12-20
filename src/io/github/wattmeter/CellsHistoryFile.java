package io.github.wattmeter;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.OutputStreamWriter;
import java.io.RandomAccessFile;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * Append-only cell history file.
 *
 * Kept free of Android types so the parser and the write lock can be tested on
 * a desktop JVM. Old files have five columns and no cycles column; the reader
 * accepts older formats and appends diagnostic fields to new rows. Existing
 * headers are upgraded through a same-directory temporary file before append.
 */
final class CellsHistoryFile {

    static final String HEADER = "epoch_ms,qmax1,qmax2,fcc,soh,cycles,"
            + "sample_age_s,dmesg_uptime_ms,design_mah";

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
        final long sampleAgeSec;
        final long dmesgUptimeMs;
        final int design;

        Row(long ms, int q1, int q2, int fcc, int soh, int cycles) {
            this(ms, q1, q2, fcc, soh, cycles, -1, -1, -1);
        }

        Row(long ms, int q1, int q2, int fcc, int soh, int cycles,
            long sampleAgeSec, long dmesgUptimeMs, int design) {
            this.ms = ms;
            this.q1 = q1;
            this.q2 = q2;
            this.fcc = fcc;
            this.soh = soh;
            this.cycles = cycles;
            this.sampleAgeSec = sampleAgeSec;
            this.dmesgUptimeMs = dmesgUptimeMs;
            this.design = design;
        }
    }

    private CellsHistoryFile() {
    }

    static void record(File f, long ms, int q1, int q2, int fcc, int soh, int cycles) {
        record(f, ms, q1, q2, fcc, soh, cycles, -1, -1, -1);
    }

    static void record(File f, long ms, int q1, int q2, int fcc, int soh, int cycles,
                       long sampleAgeSec, long dmesgUptimeMs, int design) {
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
            if (f.isFile() && f.length() > 0) upgradeHeader(f);
            boolean header = f.length() == 0;
            boolean newline = !header && !endsWithNewline(f);
            try (FileWriter w = new FileWriter(f, true)) {
                if (header) w.write(HEADER + "\n");
                else if (newline) w.write("\n");
                w.write(ms + "," + q1 + "," + q2 + "," + fcc + "," + soh + ","
                        + cycles + "," + sampleAgeSec + "," + dmesgUptimeMs + ","
                        + design + "\n");
            } catch (Exception ignored) {
            }
        }
    }

    /** Upgrade only recognized legacy headers; leave unknown files untouched. */
    private static void upgradeHeader(File f) {
        File temp = null;
        try (BufferedReader in = new BufferedReader(new FileReader(f))) {
            String header = in.readLine();
            if (HEADER.equals(header)) return;
            if (!"epoch_ms,qmax1,qmax2,fcc,soh".equals(header)
                    && !"epoch_ms,qmax1,qmax2,fcc,soh,cycles".equals(header)) return;

            File dir = f.getParentFile();
            if (dir == null) return;
            temp = File.createTempFile("cells-history-", ".tmp", dir);
            try (BufferedWriter out = new BufferedWriter(new OutputStreamWriter(
                    new FileOutputStream(temp), "UTF-8"))) {
                out.write(HEADER);
                out.newLine();
                String line;
                while ((line = in.readLine()) != null) {
                    out.write(line);
                    out.newLine();
                }
            }
            try {
                Files.move(temp.toPath(), f.toPath(), StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp.toPath(), f.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
            temp = null;
        } catch (Exception ignored) {
            // Keep the original append-only file intact if migration cannot complete.
        } finally {
            if (temp != null) temp.delete();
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
                String[] v = line.split(",", -1);
                if (v.length < 5) continue;
                try {
                    int cycles = v.length >= 6
                            ? Integer.parseInt(v[5].trim()) : -1;
                    long sampleAgeSec = v.length >= 7 ? parseLong(v[6]) : -1;
                    long dmesgUptimeMs = v.length >= 8 ? parseLong(v[7]) : -1;
                    int design = v.length >= 9 ? parseInt(v[8]) : -1;
                    all.add(new Row(Long.parseLong(v[0].trim()),
                            Integer.parseInt(v[1].trim()),
                            Integer.parseInt(v[2].trim()),
                            Integer.parseInt(v[3].trim()),
                            Integer.parseInt(v[4].trim()),
                            cycles, sampleAgeSec, dmesgUptimeMs, design));
                } catch (NumberFormatException ignored) {
                }
            }
        } catch (Exception ignored) {
        }
        return all;
    }

    private static long parseLong(String value) {
        try {
            return Long.parseLong(value.trim());
        } catch (Exception ignored) {
            return -1;
        }
    }

    private static int parseInt(String value) {
        try {
            return Integer.parseInt(value.trim());
        } catch (Exception ignored) {
            return -1;
        }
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
