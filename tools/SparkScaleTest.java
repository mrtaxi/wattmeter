package io.github.wattmeter;

/** Offline check of the power-axis ceiling and labels. Pure Java. */
public final class SparkScaleTest {

    private static int failures;

    public static void main(String[] args) {
        ceilings();
        integerLabels();
        fractionalLabels();
        percentLabels();
        if (failures == 0) {
            System.out.println("ALL PASS");
        } else {
            System.out.println(failures + " FAILURE(S)");
            System.exit(1);
        }
    }

    private static void ceilings() {
        check("ceil 0", 2f, SparkScale.niceCeiling(0));
        check("ceil 1.9", 2f, SparkScale.niceCeiling(1.9f));
        check("ceil 2.1", 5f, SparkScale.niceCeiling(2.1f));
        check("ceil 39", 40f, SparkScale.niceCeiling(39));
        check("ceil 41", 60f, SparkScale.niceCeiling(41));
        check("ceil 200", 200f, SparkScale.niceCeiling(200));
        check("ceil 201", 300f, SparkScale.niceCeiling(201));
    }

    private static void integerLabels() {
        String[] labels = SparkScale.powerLabels(40f);
        check("labels count", 5, labels.length);
        check("label 0", "0", labels[0]);
        check("label 1", "10", labels[1]);
        check("label 2", "20", labels[2]);
        check("label 3", "30", labels[3]);
        check("label 4", "40", labels[4]);
    }

    private static void fractionalLabels() {
        String[] labels = SparkScale.powerLabels(2f);
        check("fractional 0", "0.0", labels[0]);
        check("fractional 1", "0.5", labels[1]);
        check("fractional 2", "1.0", labels[2]);
        check("fractional 3", "1.5", labels[3]);
        check("fractional 4", "2.0", labels[4]);
    }

    private static void percentLabels() {
        String[] labels = SparkScale.percentLabels();
        check("percent count", 5, labels.length);
        check("percent 0", "0", labels[0]);
        check("percent 1", "25", labels[1]);
        check("percent 2", "50", labels[2]);
        check("percent 3", "75", labels[3]);
        check("percent 4", "100", labels[4]);
    }

    private static void check(String name, float expected, float actual) {
        if (Math.abs(expected - actual) < 1e-6) {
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

    private static void check(String name, String expected, String actual) {
        if (expected.equals(actual)) {
            System.out.println("PASS " + name + " -> " + actual);
        } else {
            failures++;
            System.out.println("FAIL " + name + " expected " + expected + " got " + actual);
        }
    }
}
