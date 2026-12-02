package io.github.wattmeter;

/** Offline check of the chart bucket aggregation. Pure Java. */
public final class SparkSeriesTest {

    private static int failures;

    public static void main(String[] args) {
        emptyIsSafe();
        singlePoint();
        averagesAndPeak();
        clockRollbackIsSafe();
        bucketCap();
        if (failures == 0) {
            System.out.println("ALL PASS");
        } else {
            System.out.println(failures + " FAILURE(S)");
            System.exit(1);
        }
    }

    private static void emptyIsSafe() {
        SparkSeries.Buckets b = SparkSeries.build(new double[0], new float[0], 160);
        check("empty count", 0, b.count);
        check("empty peak", 0.0, b.peak);
        check("empty samples", 0, b.samples.length);
    }

    private static void singlePoint() {
        SparkSeries.Buckets b = SparkSeries.build(
                new double[]{10}, new float[]{5}, 160);
        check("single count", 1, b.count);
        check("single duration", 0.05, b.duration);
        check("single power", 5.0, b.power[0]);
        check("single samples", 1, b.samples[0]);
        check("single peak", 5.0, b.peak);
    }

    private static void averagesAndPeak() {
        SparkSeries.Buckets b = SparkSeries.build(
                new double[]{0, 1, 2, 3},
                new float[]{1, 2, 3, 4}, 2);
        check("average count", 2, b.count);
        check("average t0", 0.0, b.t0);
        check("average t1", 3.0, b.t1);
        check("average bucket0", 2.0, b.power[0]);
        check("average bucket1", 4.0, b.power[1]);
        check("average samples0", 3, b.samples[0]);
        check("average samples1", 1, b.samples[1]);
        check("average peak", 4.0, b.peak);
    }

    private static void clockRollbackIsSafe() {
        SparkSeries.Buckets b = SparkSeries.build(
                new double[]{5, 1, 3},
                new float[]{5, 1, 3}, 3);
        check("rollback t0", 1.0, b.t0);
        check("rollback t1", 5.0, b.t1);
        check("rollback peak", 5.0, b.peak);
        int sum = 0;
        for (int n : b.samples) sum += n;
        check("rollback samples", 3, sum);
    }

    private static void bucketCap() {
        double[] t = {0, 1, 2, 3, 4};
        float[] w = {1, 2, 3, 4, 5};
        SparkSeries.Buckets b = SparkSeries.build(t, w, 2);
        check("cap count", 2, b.count);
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
