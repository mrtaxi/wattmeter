package io.github.wattmeter;

/** Numeric summary used for the chart accessibility description. Pure Java. */
final class ChartSummary {

    static final class Summary {
        final int socMin;
        final int socMax;
        final double durationMinutes;
        final double peakWatts;

        Summary(int socMin, int socMax, double durationMinutes, double peakWatts) {
            this.socMin = socMin;
            this.socMax = socMax;
            this.durationMinutes = durationMinutes;
            this.peakWatts = peakWatts;
        }
    }

    private ChartSummary() {
    }

    static Summary build(int[] soc, double durationMinutes, double peakWatts) {
        if (soc == null || soc.length == 0) {
            return new Summary(0, 0, durationMinutes, peakWatts);
        }
        int lo = 100;
        int hi = 0;
        for (int value : soc) {
            lo = Math.min(lo, value);
            hi = Math.max(hi, value);
        }
        return new Summary(lo, hi, durationMinutes, peakWatts);
    }
}
