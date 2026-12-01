package io.github.wattmeter;

/**
 * Offline check of the chart gap threshold.
 *
 * Pure Java: no Android, no device access. Run from the repository root:
 *
 *   javac --release 8 -d tools/classes \
 *       src/io/github/wattmeter/ChartGap.java tools/ChartGapTest.java
 *   java -cp tools/classes io.github.wattmeter.ChartGapTest
 */
public final class ChartGapTest {

    private static int failures;

    public static void main(String[] args) {
        shortSeriesNeverBreaks();
        denseSeriesUsesOneMinuteFloor();
        rebootGapBreaksDenseSeries();
        sparseSeriesUsesRelativeThreshold();
        strideWidensTheThreshold();
        drawnSubsequenceMatchesStride();
        zeroAndDuplicateGapsAreIgnored();
        nullAndEmptyAreSafe();

        if (failures == 0) {
            System.out.println("ALL PASS");
        } else {
            System.out.println(failures + " FAILURE(S)");
            System.exit(1);
        }
    }

    private static void shortSeriesNeverBreaks() {
        check("short series", Double.MAX_VALUE,
                ChartGap.threshold(new double[]{0, 1, 2}, 2));
    }

    private static void denseSeriesUsesOneMinuteFloor() {
        // 6 s samples: 3 x median is 18 s, but the floor is 1 min.
        check("dense series floor", 1.0,
                ChartGap.threshold(new double[]{0, 0.1, 0.2, 0.3, 0.4}, 1));
    }

    private static void rebootGapBreaksDenseSeries() {
        // 6 s samples around a 1.4 min reboot gap.
        double threshold = ChartGap.threshold(
                new double[]{0, 0.1, 0.2, 0.3, 1.7, 1.8, 1.9}, 1);
        check("dense gap threshold", 1.0, threshold);
        check("dense gap detected", true, 1.4 > threshold);
    }

    private static void sparseSeriesUsesRelativeThreshold() {
        // 1 min samples: the threshold is 3 min, not the 1 min floor.
        double threshold = ChartGap.threshold(new double[]{0, 1, 2, 3, 4}, 1);
        check("sparse threshold", 3.0, threshold);
        check("sparse normal gap", false, 2.0 > threshold);
        check("sparse wide gap", true, 4.0 > threshold);
    }

    private static void strideWidensTheThreshold() {
        // 30 s samples, every third point drawn: 1.5 min between drawn points.
        double threshold = ChartGap.threshold(
                new double[]{0, 0.5, 1, 1.5, 2, 2.5, 3, 3.5}, 3);
        check("stride threshold", 4.5, threshold);
    }

    /**
     * SparkView caches the threshold from the drawn points only, with stride 1.
     * That must match the full series computed with the stride.
     */
    private static void drawnSubsequenceMatchesStride() {
        double[] all = {0, 0.5, 1, 1.5, 4, 4.5, 5, 5.5};
        int stride = 3;
        double[] drawn = new double[(all.length + stride - 1) / stride];
        for (int i = 0, j = 0; i < all.length; i += stride) {
            drawn[j++] = all[i];
        }
        check("drawn subsequence", ChartGap.threshold(all, stride),
                ChartGap.threshold(drawn, 1));
    }

    private static void zeroAndDuplicateGapsAreIgnored() {
        // Duplicate timestamps contribute no positive interval.
        double threshold = ChartGap.threshold(
                new double[]{0, 0, 0.1, 0.1, 0.2}, 1);
        check("duplicate timestamps", 1.0, threshold);
    }

    private static void nullAndEmptyAreSafe() {
        check("null times", Double.MAX_VALUE, ChartGap.threshold(null, 1));
        check("empty times", Double.MAX_VALUE, ChartGap.threshold(new double[0], 1));
    }

    private static void check(String name, double expected, double actual) {
        if (expected == actual
                || (Double.isInfinite(expected) && expected == actual)
                || Math.abs(expected - actual) < 1e-9) {
            System.out.println("PASS " + name + " -> " + actual);
        } else {
            failures++;
            System.out.println("FAIL " + name + " expected " + expected + " got " + actual);
        }
    }

    private static void check(String name, boolean expected, boolean actual) {
        if (expected == actual) {
            System.out.println("PASS " + name + " -> " + actual);
        } else {
            failures++;
            System.out.println("FAIL " + name + " expected " + expected + " got " + actual);
        }
    }
}
