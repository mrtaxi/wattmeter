package io.github.wattmeter;

/** Offline check of the history row formatting. Pure Java. */
public final class HistoryCellsTest {

    private static int failures;

    public static void main(String[] args) {
        normalRow();
        zeroCycles();
        negativeCycles();
        sumsBothCells();
        if (failures == 0) {
            System.out.println("ALL PASS");
        } else {
            System.out.println(failures + " FAILURE(S)");
            System.exit(1);
        }
    }

    private static CellsHistoryFile.Row row(int q1, int q2, int fcc, int soh, int cycles) {
        return new CellsHistoryFile.Row(0, q1, q2, fcc, soh, cycles);
    }

    private static void normalRow() {
        String[] cells = HistoryCells.row(row(2482, 2472, 4346, 87, 1176),
                "02.12", "03:14");
        check("cells count", 7, cells.length);
        check("date", "02.12 03:14", cells[0]);
        check("q1", "2482", cells[1]);
        check("q2", "2472", cells[2]);
        check("sum", "4954", cells[3]);
        check("fcc", "4346", cells[4]);
        check("soh", "87", cells[5]);
        check("cycles", "1176", cells[6]);
    }

    private static void zeroCycles() {
        String[] cells = HistoryCells.row(row(1, 2, 3, 4, 0), "d", "t");
        check("zero cycles", "—", cells[6]);
    }

    private static void negativeCycles() {
        String[] cells = HistoryCells.row(row(1, 2, 3, 4, -1), "d", "t");
        check("negative cycles", "—", cells[6]);
    }

    private static void sumsBothCells() {
        String[] cells = HistoryCells.row(row(10, 15, 20, 30, 1), "d", "t");
        check("sum two cells", "25", cells[3]);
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
