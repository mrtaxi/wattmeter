package io.github.wattmeter;

/**
 * Offline check of the chart bucket guard.
 *
 * Pure Java: no Android, no device access. Run from the repository root:
 *
 *   javac --release 8 -d tools/classes \
 *       src/io/github/wattmeter/ChartBucket.java tools/ChartBucketTest.java
 *   java -cp tools/classes io.github.wattmeter.ChartBucketTest
 */
public final class ChartBucketTest {

    private static int failures;

    public static void main(String[] args) {
        negativeTimeClampsToFirst();
        aboveEndClampsToLast();
        startAndEndMapToEdges();
        middleMapsToBucket();
        reversedBoundsAreNormalized();
        zeroDurationStaysInRange();
        singleBucket();
        invalidBucketCount();
        tinyDurationStaysInRange();
        justInsideTheEdges();

        if (failures == 0) {
            System.out.println("ALL PASS");
        } else {
            System.out.println(failures + " FAILURE(S)");
            System.exit(1);
        }
    }

    private static void negativeTimeClampsToFirst() {
        check("negative time", 0, ChartBucket.index(-10, 0, 10, 5));
    }

    private static void aboveEndClampsToLast() {
        check("above end", 4, ChartBucket.index(20, 0, 10, 5));
    }

    private static void startAndEndMapToEdges() {
        check("start", 0, ChartBucket.index(0, 0, 10, 5));
        check("end", 4, ChartBucket.index(10, 0, 10, 5));
    }

    private static void middleMapsToBucket() {
        check("middle", 2, ChartBucket.index(5, 0, 10, 5));
        check("quarter", 1, ChartBucket.index(2.5, 0, 10, 5));
    }

    private static void reversedBoundsAreNormalized() {
        check("reversed bounds", 2, ChartBucket.index(5, 10, 0, 5));
    }

    private static void zeroDurationStaysInRange() {
        check("zero duration", 0, ChartBucket.index(5, 5, 5, 5));
    }

    private static void singleBucket() {
        check("single bucket", 0, ChartBucket.index(5, 0, 10, 1));
    }

    private static void invalidBucketCount() {
        check("zero buckets", 0, ChartBucket.index(5, 0, 10, 0));
    }

    private static void tinyDurationStaysInRange() {
        check("tiny duration", 0, ChartBucket.index(0.001, 0, 0.001, 5));
    }

    private static void justInsideTheEdges() {
        check("just above start", 0, ChartBucket.index(-0.001, 0, 10, 5));
        check("just below end", 4, ChartBucket.index(10.001, 0, 10, 5));
    }

    private static void check(String name, int expected, int actual) {
        if (expected == actual) {
            System.out.println("PASS " + name + " -> " + actual);
        } else {
            failures++;
            System.out.println("FAIL " + name + " expected " + expected + " got " + actual);
        }
    }
}
