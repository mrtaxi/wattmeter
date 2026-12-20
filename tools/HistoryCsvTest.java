package io.github.wattmeter;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Offline check of the friendly full-history CSV formatter. Pure Java. */
public final class HistoryCsvTest {

    private static int failures;
    private static final List<File> TEMP_DIRS = new ArrayList<>();

    public static void main(String[] args) throws Exception {
        headerAndRows();
        localOffsetFormatting();
        legacyMissingCyclesExportsEmptyField();
        zeroCyclesExportsEmptyField();
        emptyHistoryStillHasHeaderOnly();
        writeCreatesParentAndFile();
        cleanup();

        if (failures == 0) {
            System.out.println("ALL PASS");
        } else {
            System.out.println(failures + " FAILURE(S)");
            System.exit(1);
        }
    }

    private static void headerAndRows() {
        CellsHistoryFile.Row a = new CellsHistoryFile.Row(0, 2482, 2472,
                4346, 87, 1176, 12, 99900123, 5000);
        CellsHistoryFile.Row b = new CellsHistoryFile.Row(1000, 10, 15, 20, 30, 5);
        String csv = HistoryCsv.format(Arrays.asList(a, b), ZoneOffset.UTC);
        List<String> lines = Arrays.asList(csv.split("\n", -1));
        check("header", HistoryCsv.HEADER, lines.get(0));
        check("first row",
                "1970-01-01T00:00:00Z,0,2482,2472,4954,4346,87,1176,12,99900123,5000",
                lines.get(1));
        check("second row",
                "1970-01-01T00:00:01Z,1000,10,15,25,20,30,5,,,",
                lines.get(2));
        check("row order preserved", 2, lines.size() - 2);
        check("header exact fields", 11,
                HistoryCsv.HEADER.split(",", -1).length);
    }

    private static void localOffsetFormatting() {
        CellsHistoryFile.Row r = new CellsHistoryFile.Row(0, 1, 2, 3, 4, 5);
        String csv = HistoryCsv.format(Arrays.asList(r), ZoneOffset.ofHours(2));
        String[] lines = csv.split("\n", -1);
        check("offset time", "1970-01-01T02:00:00+02:00,0,1,2,3,3,4,5,,,", lines[1]);
    }

    private static void legacyMissingCyclesExportsEmptyField() {
        CellsHistoryFile.Row r = new CellsHistoryFile.Row(0, 1, 2, 3, 4, -1);
        String csv = HistoryCsv.format(Arrays.asList(r), ZoneOffset.UTC);
        String[] lines = csv.split("\n", -1);
        check("missing cycles and diagnostics empty",
                "1970-01-01T00:00:00Z,0,1,2,3,3,4,,,,", lines[1]);
    }

    private static void zeroCyclesExportsEmptyField() {
        CellsHistoryFile.Row r = new CellsHistoryFile.Row(0, 1, 2, 3, 4, 0);
        String csv = HistoryCsv.format(Arrays.asList(r), ZoneOffset.UTC);
        String[] lines = csv.split("\n", -1);
        check("zero cycles and diagnostics empty",
                "1970-01-01T00:00:00Z,0,1,2,3,3,4,,,,", lines[1]);
    }

    private static void emptyHistoryStillHasHeaderOnly() {
        String csv = HistoryCsv.format(new ArrayList<>(), ZoneOffset.UTC);
        check("empty format", HistoryCsv.HEADER + "\n", csv);
        String nullCsv = HistoryCsv.format(null, ZoneOffset.UTC);
        check("null format", HistoryCsv.HEADER + "\n", nullCsv);
    }

    private static void writeCreatesParentAndFile() throws Exception {
        File dir = Files.createTempDirectory("wattmeter-history-csv").toFile();
        TEMP_DIRS.add(dir);
        File out = new File(new File(dir, "nested"), "history.csv");
        CellsHistoryFile.Row r = new CellsHistoryFile.Row(1000, 7, 8, 9, 10, 11);
        HistoryCsv.write(out, Arrays.asList(r), ZoneOffset.UTC);
        List<String> lines = Files.readAllLines(out.toPath(), StandardCharsets.UTF_8);
        check("written header", HistoryCsv.HEADER, lines.get(0));
        check("written row", "1970-01-01T00:00:01Z,1000,7,8,15,9,10,11,,,",
                lines.get(1));
        check("written line count", 2, lines.size());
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

    private static void check(String name, int expected, int actual) {
        if (expected == actual) {
            System.out.println("PASS " + name + " -> " + actual);
        } else {
            failures++;
            System.out.println("FAIL " + name + " expected " + expected + " got " + actual);
        }
    }

    private static void check(String name, String expected, String actual) {
        if (expected.equals(actual)) {
            System.out.println("PASS " + name + " -> " + actual);
        } else {
            failures++;
            System.out.println("FAIL " + name + " expected " + expected + " got " + actual);
        }
    }
}
