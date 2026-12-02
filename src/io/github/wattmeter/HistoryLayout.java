package io.github.wattmeter;

/** Height and column fitting for the canvas history table. Pure Java. */
final class HistoryLayout {

    static final class Fit {
        final float[] widths;
        final float textScale;

        Fit(float[] widths, float textScale) {
            this.widths = widths;
            this.textScale = textScale;
        }
    }

    private HistoryLayout() {
    }

    static float rowHeight(float minHeight, float headerHeight,
                           float cellHeight, float padding) {
        return Math.max(minHeight, Math.max(headerHeight, cellHeight) + padding);
    }

    /**
     * Scales the required column widths to the available width. If the total
     * is wider than the view, {@code textScale} is below 1 so the caller can
     * shrink the text instead of letting columns overlap.
     */
    static Fit fit(float[] required, float width) {
        int n = required == null ? 0 : required.length;
        float[] widths = new float[n];
        float sum = 0;
        for (int i = 0; i < n; i++) {
            widths[i] = Math.max(0, required[i]);
            sum += widths[i];
        }
        if (n == 0 || sum <= 0 || width <= 0) {
            return new Fit(widths, 1f);
        }
        float scale = width / sum;
        for (int i = 0; i < n; i++) {
            widths[i] *= scale;
        }
        return new Fit(widths, Math.min(1f, scale));
    }
}
