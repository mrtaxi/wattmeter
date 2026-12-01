package io.github.wattmeter;

/**
 * Maps a chart sample time to a bar bucket without ever returning an index
 * outside the array.
 *
 * A wall-clock change can put a sample before the series start or after its
 * end. Both cases must clamp: a negative bucket index used to crash the chart
 * when the clock was moved back.
 */
final class ChartBucket {

    private ChartBucket() {
    }

    /**
     * @param t       sample time in minutes
     * @param t0      one end of the series range
     * @param t1      the other end; the arguments do not need to be ordered
     * @param buckets number of buckets, must be positive for a useful result
     * @return an index in {@code [0, buckets - 1]}
     */
    static int index(double t, double t0, double t1, int buckets) {
        if (buckets <= 0) return 0;
        double lo = Math.min(t0, t1);
        double hi = Math.max(t0, t1);
        double duration = Math.max(0.05, hi - lo);
        double normalized = (t - lo) / duration;
        if (normalized <= 0) return 0;
        if (normalized >= 1) return buckets - 1;
        int i = (int) (normalized * (buckets - 1));
        return Math.max(0, Math.min(buckets - 1, i));
    }
}
