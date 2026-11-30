package io.github.wattmeter;

import java.util.Arrays;

/**
 * Decides when a chart line should break instead of connecting two samples.
 *
 * A reboot or a service stop leaves a real no-data interval. The power bars
 * already show empty buckets, but a level line drawn through the gap looks
 * like a continuous measurement. The threshold is relative to the normal
 * sampling interval so a dense charge series breaks at a short outage while a
 * sparse discharge series only breaks at a proportionally larger one.
 */
final class ChartGap {

    /** Never break for a gap shorter than this; normal samples stay connected. */
    private static final double MIN_GAP_MINUTES = 1.0;

    private ChartGap() {
    }

    /**
     * @param times  point times in minutes, ascending
     * @param stride chart subsampling step; only every stride-th point is drawn
     * @return the gap in minutes above which the line should start a new segment
     */
    static double threshold(double[] times, int stride) {
        if (times == null) return Double.MAX_VALUE;
        int step = Math.max(1, stride);
        int n = times.length;
        if (n <= step * 2) return Double.MAX_VALUE;

        double[] gaps = new double[(n - 1) / step];
        int count = 0;
        for (int i = 0; i + step < n; i += step) {
            double gap = times[i + step] - times[i];
            if (gap > 0) gaps[count++] = gap;
        }
        if (count == 0) return Double.MAX_VALUE;

        Arrays.sort(gaps, 0, count);
        double median = gaps[count / 2];
        return Math.max(MIN_GAP_MINUTES, median * 3.0);
    }
}
