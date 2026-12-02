package io.github.wattmeter;

/** Offline check of the time-axis step and labels. Pure Java. */
public final class SparkAxisTest {

    private static int failures;

    public static void main(String[] args) {
        zeroDuration();
        fiveMinutes();
        thirtyEightMinutes();
        oneHourTwo();
        twelveHours();
        if (failures == 0) {
            System.out.println("ALL PASS");
        } else {
            System.out.println(failures + " FAILURE(S)");
            System.exit(1);
        }
    }

    private static void zeroDuration() {
        SparkAxis.Axis a = SparkAxis.build(0);
        check("zero hours", false, a.hours);
        check("zero step", 1.0, a.step);
        check("zero labels", 1, a.labels.length);
        check("zero label", "0", a.labels[0]);
        check("zero fraction", 0.0, a.fractions[0]);
    }

    private static void fiveMinutes() {
        SparkAxis.Axis a = SparkAxis.build(5);
        check("five hours", false, a.hours);
        check("five step", 1.0, a.step);
        check("five labels", 6, a.labels.length);
        check("five first", "0", a.labels[0]);
        check("five last", "5", a.labels[5]);
    }

    private static void thirtyEightMinutes() {
        SparkAxis.Axis a = SparkAxis.build(38.9);
        check("38 hours", false, a.hours);
        check("38 step", 10.0, a.step);
        check("38 labels", 4, a.labels.length);
        check("38 first", "0", a.labels[0]);
        check("38 last", "30", a.labels[3]);
    }

    private static void oneHourTwo() {
        SparkAxis.Axis a = SparkAxis.build(62);
        check("62 hours", true, a.hours);
        check("62 step", 1.0, a.step);
        check("62 labels", 2, a.labels.length);
        check("62 first", "0", a.labels[0]);
        check("62 last", "1", a.labels[1]);
        check("62 fraction", 1.0 / (62.0 / 60.0), a.fractions[1]);
    }

    private static void twelveHours() {
        SparkAxis.Axis a = SparkAxis.build(720);
        check("720 hours", true, a.hours);
        check("720 step", 2.0, a.step);
        check("720 labels", 7, a.labels.length);
        check("720 first", "0", a.labels[0]);
        check("720 last", "12", a.labels[6]);
    }

    private static void check(String name, boolean expected, boolean actual) {
        if (expected == actual) {
            System.out.println("PASS " + name + " -> " + actual);
        } else {
            failures++;
            System.out.println("FAIL " + name + " expected " + expected + " got " + actual);
        }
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

    private static void check(String name, String expected, String actual) {
        if (expected.equals(actual)) {
            System.out.println("PASS " + name + " -> " + actual);
        } else {
            failures++;
            System.out.println("FAIL " + name + " expected " + expected + " got " + actual);
        }
    }
}
