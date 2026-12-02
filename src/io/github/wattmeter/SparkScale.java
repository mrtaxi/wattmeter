package io.github.wattmeter;

import java.util.Locale;

/** Power-axis ceiling and labels, kept separate from the Android View. */
final class SparkScale {

    private static final float[] STEPS = {2f, 5f, 10f, 20f, 40f, 60f, 80f, 120f, 160f, 200f};

    private SparkScale() {
    }

    /** Smallest "round" ceiling that fits the peak, so sessions stay comparable. */
    static float niceCeiling(float peak) {
        for (float step : STEPS) {
            if (peak <= step) return step;
        }
        return (float) (Math.ceil(peak / 100.0) * 100.0);
    }

    /** Five labels from 0 to the ceiling; decimals below 8 W. */
    static String[] powerLabels(float ceiling) {
        boolean fractional = ceiling < 8;
        String[] labels = new String[5];
        for (int i = 0; i < labels.length; i++) {
            float value = ceiling * i / 4f;
            labels[i] = String.format(Locale.US,
                    fractional ? "%.1f" : "%.0f", value);
        }
        return labels;
    }

    static String[] percentLabels() {
        return new String[]{"0", "25", "50", "75", "100"};
    }
}
