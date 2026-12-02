package io.github.wattmeter;

/**
 * Bucket aggregation for the session chart. Pure Java so the averaging and
 * peak logic can be tested without Android.
 *
 * The view calls this once when the data changes; onDraw only reads the cached
 * arrays.
 */
final class SparkSeries {

    static final class Buckets {
        final double t0;
        final double t1;
        final double duration;
        final int count;
        final double[] power;
        final int[] samples;
        final double peak;

        Buckets(double t0, double t1, double duration, int count,
                double[] power, int[] samples, double peak) {
            this.t0 = t0;
            this.t1 = t1;
            this.duration = duration;
            this.count = count;
            this.power = power;
            this.samples = samples;
            this.peak = peak;
        }
    }

    private SparkSeries() {
    }

    static Buckets build(double[] times, float[] watts, int maxBuckets) {
        int n = times == null || watts == null ? 0 : Math.min(times.length, watts.length);
        if (n == 0) return new Buckets(0, 0, 0, 0, new double[0], new int[0], 0);

        double t0 = times[0];
        double t1 = times[0];
        for (int i = 1; i < n; i++) {
            t0 = Math.min(t0, times[i]);
            t1 = Math.max(t1, times[i]);
        }
        double duration = Math.max(0.05, t1 - t0);
        int buckets = Math.min(n, Math.max(1, maxBuckets));
        double[] power = new double[buckets];
        int[] samples = new int[buckets];
        for (int i = 0; i < n; i++) {
            int index = ChartBucket.index(times[i], t0, t1, buckets);
            power[index] += watts[i];
            samples[index]++;
        }
        double peak = 0;
        for (int i = 0; i < buckets; i++) {
            if (samples[i] > 0) {
                power[i] /= samples[i];
                if (power[i] > peak) peak = power[i];
            }
        }
        return new Buckets(t0, t1, duration, buckets, power, samples, peak);
    }
}
