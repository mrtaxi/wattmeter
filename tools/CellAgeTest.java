package io.github.wattmeter;

/**
 * Offline check of cell sample age calculation.
 *
 * Pure Java: no Android, no device access. Run from the repository root:
 *
 *   javac --release 8 -d tools/classes \
 *       src/io/github/wattmeter/CellAge.java tools/CellAgeTest.java
 *   java -cp tools/classes io.github.wattmeter.CellAgeTest
 */
public final class CellAgeTest {

    private static int failures;

    public static void main(String[] args) {
        normalAge();
        fractionalAgeTruncates();
        missingUptime();
        missingTimestamp();
        futureTimestampClampsToZero();
        zeroAge();

        if (failures == 0) {
            System.out.println("ALL PASS");
        } else {
            System.out.println(failures + " FAILURE(S)");
            System.exit(1);
        }
    }

    private static void normalAge() {
        check("normal age", 60L, CellAge.seconds(100.5, 40.2));
    }

    private static void fractionalAgeTruncates() {
        check("fractional age", 60L, CellAge.seconds(100.9, 40.2));
    }

    private static void missingUptime() {
        check("missing uptime", -1L, CellAge.seconds(-1, 40));
    }

    private static void missingTimestamp() {
        check("missing timestamp", -1L, CellAge.seconds(100, -1));
    }

    private static void futureTimestampClampsToZero() {
        check("future timestamp", 0L, CellAge.seconds(100, 120));
    }

    private static void zeroAge() {
        check("zero age", 0L, CellAge.seconds(100, 100));
    }

    private static void check(String name, long expected, long actual) {
        if (expected == actual) {
            System.out.println("PASS " + name + " -> " + actual);
        } else {
            failures++;
            System.out.println("FAIL " + name + " expected " + expected + " got " + actual);
        }
    }
}
