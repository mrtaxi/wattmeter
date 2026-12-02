package io.github.wattmeter;

import java.util.Locale;

/** Time-axis step and labels for the session chart. Pure Java, testable. */
final class SparkAxis {

    private static final double[] STEPS = {1, 2, 5, 10, 15, 30, 60, 120, 240, 360, 720};

    static final class Axis {
        final boolean hours;
        final double span;
        final double step;
        final double[] fractions;
        final String[] labels;

        Axis(boolean hours, double span, double step,
             double[] fractions, String[] labels) {
            this.hours = hours;
            this.span = span;
            this.step = step;
            this.fractions = fractions;
            this.labels = labels;
        }
    }

    private SparkAxis() {
    }

    static Axis build(double durationMinutes) {
        double duration = Math.max(0, durationMinutes);
        boolean hours = duration > 60;
        double span = hours ? duration / 60.0 : duration;
        double step = STEPS[STEPS.length - 1];
        for (double candidate : STEPS) {
            if (span / candidate <= 6) {
                step = candidate;
                break;
            }
        }
        int count = span <= 0 ? 1
                : (int) Math.floor(span / step + 1e-9) + 1;
        double[] fractions = new double[count];
        String[] labels = new String[count];
        for (int i = 0; i < count; i++) {
            double t = i * step;
            fractions[i] = span <= 0 ? 0 : t / span;
            labels[i] = String.format(Locale.US,
                    t % 1 == 0 ? "%.0f" : "%.1f", t);
        }
        return new Axis(hours, span, step, fractions, labels);
    }
}
