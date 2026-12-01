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
        dmesgTimestampWithPadding();
        dmesgTimestampWithoutPadding();
        dmesgTimestampMissing();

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

    private static void dmesgTimestampWithPadding() {
        check("timestamp with padding", 9423.120514,
                CellAge.timestamp("[ 9423.120514] bq28z610_get_battery_bcc_parameters"));
    }

    private static void dmesgTimestampWithoutPadding() {
        check("timestamp without padding", 9423.120514,
                CellAge.timestamp("[9423.120514] bq28z610_get_battery_bcc_parameters"));
    }

    private static void dmesgTimestampMissing() {
        check("timestamp missing", -1.0,
                CellAge.timestamp("bq28z610_get_battery_bcc_parameters"));
    }

    private static void check(String name, double expected, double actual) {
        if (Math.abs(expected - actual) < 1e-9) {
            System.out.println("PASS " + name + " -> " + actual);
        } else {
            failures++;
            System.out.println("FAIL " + name + " expected " + expected + " got " + actual);
        }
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
