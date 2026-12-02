package io.github.wattmeter;

/** Offline check of the chart accessibility summary data. Pure Java. */
public final class ChartSummaryTest {

    private static int failures;

    public static void main(String[] args) {
        emptyIsSafe();
        singlePoint();
        rangeAndValues();
        if (failures == 0) {
            System.out.println("ALL PASS");
        } else {
            System.out.println(failures + " FAILURE(S)");
            System.exit(1);
        }
    }

    private static void emptyIsSafe() {
        ChartSummary.Summary s = ChartSummary.build(null, 12.5, 3.0);
        check("empty min", 0, s.socMin);
        check("empty max", 0, s.socMax);
        check("empty duration", 12.5, s.durationMinutes);
        check("empty peak", 3.0, s.peakWatts);
    }

    private static void singlePoint() {
        ChartSummary.Summary s = ChartSummary.build(new int[]{42}, 0.05, 1.9);
        check("single min", 42, s.socMin);
        check("single max", 42, s.socMax);
    }

    private static void rangeAndValues() {
        ChartSummary.Summary s = ChartSummary.build(
                new int[]{26, 100, 48}, 38.9, 46.2);
        check("range min", 26, s.socMin);
        check("range max", 100, s.socMax);
        check("range duration", 38.9, s.durationMinutes);
        check("range peak", 46.2, s.peakWatts);
    }

    private static void check(String name, int expected, int actual) {
        if (expected == actual) {
            System.out.println("PASS " + name + " -> " + actual);
        } else {
            failures++;
            System.out.println("FAIL " + name + " expected " + expected + " got " + actual);
        }
    }

    private static void check(String name, double expected, double actual) {
        if (Math.abs(expected - actual) < 1e-9) {
            System.out.println("PASS " + name + " -> " + actual);
        } else {
            failures++;
            System.out.println("FAIL " + name + " expected " + expected + " got " + actual);
        }
    }
}
