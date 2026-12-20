package io.github.wattmeter;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;

/**
 * Offline check of the cell history file writer.
 *
 * Covers the process-wide write lock, old five-column files, newest-first
 * loading and the duplicate throttle. No Android, no device access.
 */
public final class CellsHistoryTest {

    private static int failures;
    private static final List<File> TEMP_DIRS = new ArrayList<>();

    public static void main(String[] args) throws Exception {
        emptyFileGetsHeaderAndRow();
        duplicateIsThrottled();
        oldFiveColumnFileStillLoads();
        oldSixColumnHeaderIsUpgraded();
        loadReturnsNewestFirstAndHonorsLimit();
        loadAllReturnsOldestFirst();
        partialTrailingLineIsIgnored();
        concurrentWritersKeepEveryRow();
        cleanup();

        if (failures == 0) {
            System.out.println("ALL PASS");
        } else {
            System.out.println(failures + " FAILURE(S)");
            System.exit(1);
        }
    }

    private static void emptyFileGetsHeaderAndRow() throws Exception {
        File f = tempFile();
        CellsHistoryFile.record(f, 1000, 2400, 2410, 4300, 91, 120,
                17, 9876543, 5000);
        List<String> lines = Files.readAllLines(f.toPath());
        check("header written", CellsHistoryFile.HEADER, lines.get(0));
        check("one data row", 2, lines.size());

        List<CellsHistoryFile.Row> rows = CellsHistoryFile.load(f, 10);
        check("one loaded row", 1, rows.size());
        CellsHistoryFile.Row r = rows.get(0);
        check("row time", 1000, r.ms);
        check("row q1", 2400, r.q1);
        check("row q2", 2410, r.q2);
        check("row fcc", 4300, r.fcc);
        check("row soh", 91, r.soh);
        check("row cycles", 120, r.cycles);
        check("row sample age", 17, r.sampleAgeSec);
        check("row dmesg uptime ms", 9876543, r.dmesgUptimeMs);
        check("row design", 5000, r.design);
    }

    private static void duplicateIsThrottled() throws Exception {
        File f = tempFile();
        CellsHistoryFile.record(f, 1000, 2400, 2410, 4300, 91, 120);
        CellsHistoryFile.record(f, 2000, 2401, 2409, 4310, 91, 121);
        check("near duplicate ignored", 1, CellsHistoryFile.load(f, 10).size());

        CellsHistoryFile.record(f, 3000, 2402, 2410, 4311, 91, 122);
        check("changed row appended", 2, CellsHistoryFile.load(f, 10).size());
    }

    private static void oldFiveColumnFileStillLoads() throws Exception {
        File f = tempFile();
        Files.write(f.toPath(), Arrays.asList(
                "epoch_ms,qmax1,qmax2,fcc,soh",
                "1000,2400,2410,4300,91",
                "2000,2401,2411,4311,91"));

        List<CellsHistoryFile.Row> before = CellsHistoryFile.load(f, 10);
        check("old rows load", 2, before.size());
        check("old rows have no cycles", -1, before.get(0).cycles);

        CellsHistoryFile.record(f, 3000, 2500, 2510, 4400, 92, 121,
                3, 3000000, 5000);
        List<CellsHistoryFile.Row> after = CellsHistoryFile.load(f, 10);
        check("new row appended", 3, after.size());
        check("new row cycles", 121, after.get(0).cycles);
        check("legacy header upgraded", CellsHistoryFile.HEADER,
                Files.readAllLines(f.toPath()).get(0));
        List<CellsHistoryFile.Row> migrated = CellsHistoryFile.loadAll(f);
        check("legacy row diagnostics absent", -1, migrated.get(0).sampleAgeSec);
        check("new row diagnostics kept", 5000, migrated.get(2).design);
    }

    private static void oldSixColumnHeaderIsUpgraded() throws Exception {
        File f = tempFile();
        Files.write(f.toPath(), Arrays.asList(
                "epoch_ms,qmax1,qmax2,fcc,soh,cycles",
                "1000,2400,2410,4300,91,120"));
        CellsHistoryFile.record(f, 2000, 2500, 2510, 4400, 92, 121,
                8, 7654321, 5000);

        List<String> lines = Files.readAllLines(f.toPath());
        check("six-column header upgraded", CellsHistoryFile.HEADER, lines.get(0));
        List<CellsHistoryFile.Row> rows = CellsHistoryFile.loadAll(f);
        check("old six-column row retained", 2, rows.size());
        check("old six-column diagnostic missing", -1, rows.get(0).design);
        check("new six-column file row has age", 8, rows.get(1).sampleAgeSec);
    }

    private static void loadReturnsNewestFirstAndHonorsLimit() throws Exception {
        File f = tempFile();
        for (int i = 0; i < 5; i++) {
            CellsHistoryFile.record(f, 1000 + i, 2400 + i * 10, 2500 + i * 10,
                    4300 + i * 100, 90, 100 + i);
        }

        List<CellsHistoryFile.Row> rows = CellsHistoryFile.load(f, 3);
        check("limit applied", 3, rows.size());
        check("newest row first", 2440, rows.get(0).q1);
        check("second newest row", 2430, rows.get(1).q1);
        check("third newest row", 2420, rows.get(2).q1);
    }

    private static void loadAllReturnsOldestFirst() throws Exception {
        File f = tempFile();
        Files.write(f.toPath(), Arrays.asList(
                "epoch_ms,qmax1,qmax2,fcc,soh",
                "1000,2400,2410,4300,91",
                "2000,2401,2411,4311,91,120"));
        List<CellsHistoryFile.Row> rows = CellsHistoryFile.loadAll(f);
        check("loadAll includes old and new", 2, rows.size());
        check("loadAll oldest first", 1000, rows.get(0).ms);
        check("loadAll legacy cycles", -1, rows.get(0).cycles);
        check("loadAll legacy diagnostics", -1, rows.get(0).sampleAgeSec);
        check("loadAll newest last", 2000, rows.get(1).ms);
        check("loadAll new cycles", 120, rows.get(1).cycles);
        check("loadAll missing file", 0,
                CellsHistoryFile.loadAll(new File(f.getParentFile(), "missing.csv")).size());
    }

    private static void partialTrailingLineIsIgnored() throws Exception {
        File f = tempFile();
        Files.write(f.toPath(), Arrays.asList(
                CellsHistoryFile.HEADER,
                "1000,2400,2410,4300,91,120",
                "2000,2410,2420"));
        check("partial line ignored", 1, CellsHistoryFile.load(f, 10).size());

        CellsHistoryFile.record(f, 3000, 2500, 2510, 4400, 92, 121);
        List<CellsHistoryFile.Row> rows = CellsHistoryFile.load(f, 10);
        check("append after partial line", 2, rows.size());
        check("new row is intact", 2500, rows.get(0).q1);
        check("partial row did not merge", 2400, rows.get(1).q1);
    }

    private static void concurrentWritersKeepEveryRow() throws Exception {
        final File f = tempFile();
        final int threads = 6;
        final int perThread = 40;
        final CountDownLatch start = new CountDownLatch(1);
        Thread[] workers = new Thread[threads];
        for (int t = 0; t < threads; t++) {
            final int base = t * perThread;
            workers[t] = new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        start.await();
                    } catch (InterruptedException e) {
                        return;
                    }
                    for (int i = 0; i < perThread; i++) {
                        int n = base + i;
                        CellsHistoryFile.record(f, 1000 + n, 2400 + n * 10,
                                5000 + n * 10, 4300, 91, 120);
                    }
                }
            }, "cells-writer-" + t);
            workers[t].start();
        }

        start.countDown();
        int alive = 0;
        for (Thread w : workers) {
            w.join(30_000);
            if (w.isAlive()) alive++;
        }
        check("all writers finished", 0, alive);

        List<CellsHistoryFile.Row> rows = CellsHistoryFile.load(f, 1000);
        check("all rows kept", threads * perThread, rows.size());
        Set<Integer> q1 = new HashSet<>();
        for (CellsHistoryFile.Row r : rows) q1.add(r.q1);
        check("no duplicate rows", threads * perThread, q1.size());
    }

    private static File tempFile() throws IOException {
        File dir = Files.createTempDirectory("wattmeter-cells").toFile();
        TEMP_DIRS.add(dir);
        return new File(dir, "cells.csv");
    }

    private static void cleanup() {
        for (File dir : TEMP_DIRS) delete(dir);
    }

    private static void delete(File f) {
        File[] children = f.listFiles();
        if (children != null) {
            for (File child : children) delete(child);
        }
        f.delete();
    }

    private static void check(String name, long expected, long actual) {
        if (expected == actual) {
            System.out.println("PASS " + name + " -> " + actual);
        } else {
            failures++;
            System.out.println("FAIL " + name + " expected " + expected
                    + " got " + actual);
        }
    }

    private static void check(String name, String expected, String actual) {
        if (expected.equals(actual)) {
            System.out.println("PASS " + name + " -> " + actual);
        } else {
            failures++;
            System.out.println("FAIL " + name + " expected " + expected
                    + " got " + actual);
        }
    }
}
