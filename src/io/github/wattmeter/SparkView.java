package io.github.wattmeter;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import java.util.List;

/**
 * Session chart with two axes.
 *
 * X is the session time. The left axis is power (bars, lime); the right axis
 * is the charge level (line, orange). Two scales on one canvas are only safe
 * when each axis is colour-coded to its series and the scales differ, which
 * is why the power ceiling never equals the 0-100 range of the level axis by
 * accident: it comes from the "round" ladder or the fixed 100 W setting.
 *
 * Data-dependent work is cached in {@link #setPoints}; onDraw only draws the
 * cached buckets, path and labels.
 */
final class SparkView extends View {

    private List<SessionStore.Point> points;
    private double gapLimit = Double.MAX_VALUE;
    private SparkSeries.Buckets series;
    private SparkAxis.Axis timeAxis;
    private float ceiling;
    private String[] powerLabels;
    private final String[] percentLabels;
    private final String wattsLabel;
    private final String unitHours;
    private final String unitMinutes;

    private float left;
    private float right;
    private float top;
    private float bottom;
    private float w;
    private float h;
    private float slot;
    private float barWidth;
    private float labelCenter;
    private float topBaseline;
    private float timeBaseline;
    private float unitBaseline;
    private boolean geometryDirty = true;

    private final Paint bar = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint grid = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textLeft = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textRight = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textTime = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path level = new Path();

    SparkView(Context c, AttributeSet attrs) {
        super(c, attrs);
        bar.setStyle(Paint.Style.FILL);
        bar.setColor(0xFFA3E635);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeWidth(dp(2.5f));
        line.setStrokeCap(Paint.Cap.ROUND);
        line.setStrokeJoin(Paint.Join.ROUND);
        line.setColor(0xFFFF8A00);
        grid.setStyle(Paint.Style.STROKE);
        grid.setStrokeWidth(dp(1));
        grid.setColor(0x14FFFFFF);
        textLeft.setColor(0xFFA3E635);
        textLeft.setTextSize(sp(9));
        textLeft.setTextAlign(Paint.Align.RIGHT);
        textRight.setColor(0xFFFF8A00);
        textRight.setTextSize(sp(9));
        textRight.setTextAlign(Paint.Align.LEFT);
        textTime.setColor(0xFF8A8F98);
        textTime.setTextSize(sp(9));
        textTime.setTextAlign(Paint.Align.CENTER);
        wattsLabel = getResources().getString(R.string.axis_watts);
        unitHours = getResources().getString(R.string.unit_hours);
        unitMinutes = getResources().getString(R.string.unit_minutes);
        percentLabels = SparkScale.percentLabels();
        setFocusable(true);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    }

    void setPoints(List<SessionStore.Point> pts, float fixedCeiling) {
        points = pts;
        int n = pts == null ? 0 : pts.size();
        double[] times = new double[n];
        float[] watts = new float[n];
        int[] soc = new int[n];
        for (int i = 0; i < n; i++) {
            SessionStore.Point p = pts.get(i);
            times[i] = p.t;
            watts[i] = p.watts;
            soc[i] = p.soc;
        }
        series = SparkSeries.build(times, watts, 160);
        gapLimit = gapLimit(times);
        ceiling = fixedCeiling > 0
                ? fixedCeiling
                : SparkScale.niceCeiling((float) series.peak);
        powerLabels = SparkScale.powerLabels(ceiling);
        timeAxis = SparkAxis.build(series.duration);
        if (n == 0) {
            setContentDescription(null);
        } else {
            ChartSummary.Summary summary = ChartSummary.build(
                    soc, series.duration, series.peak);
            String duration = summary.durationMinutes >= 60
                    ? getResources().getString(R.string.dur_hour,
                            summary.durationMinutes / 60.0)
                    : getResources().getString(R.string.dur_min,
                            summary.durationMinutes);
            setContentDescription(getResources().getString(
                    R.string.chart_summary, summary.socMin, summary.socMax,
                    duration, summary.peakWatts));
        }
        geometryDirty = true;
        invalidate();
    }

    /** Only every stride-th point is drawn, so only those times matter. */
    private static double gapLimit(double[] times) {
        int n = times == null ? 0 : times.length;
        if (n == 0) return Double.MAX_VALUE;
        int stride = stride(n);
        int m = (n + stride - 1) / stride;
        double[] drawn = new double[m];
        for (int i = 0, j = 0; i < n; i += stride) {
            drawn[j++] = times[i];
        }
        return ChartGap.threshold(drawn, 1);
    }

    private static int stride(int n) {
        return Math.max(1, n / 400);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        geometryDirty = true;
    }

    private void ensureGeometry() {
        if (!geometryDirty) return;
        geometryDirty = false;
        if (series == null || series.count == 0 || points == null || points.isEmpty()) {
            return;
        }

        Paint.FontMetrics fm = textLeft.getFontMetrics();
        float textH = fm.bottom - fm.top;
        float leftPad = Math.max(dp(30), maxTextWidth(textLeft, powerLabels) + dp(8));
        float rightPad = Math.max(dp(32),
                textRight.measureText(percentLabels[percentLabels.length - 1]) + dp(8));
        float topPad = Math.max(dp(24), textH + dp(6));
        float bottomPad = Math.max(dp(32), textH * 2 + dp(12));

        left = leftPad;
        right = getWidth() - rightPad;
        top = topPad;
        bottom = getHeight() - bottomPad;
        w = right - left;
        h = bottom - top;
        if (w <= 0 || h <= 0) return;

        labelCenter = -(fm.ascent + fm.descent) / 2f;
        topBaseline = Math.max(-fm.top, dp(10));
        timeBaseline = bottom + dp(2) - fm.top;
        unitBaseline = timeBaseline + textH + dp(2);

        level.reset();
        int n = points.size();
        int stride = stride(n);
        boolean started = false;
        double previousT = Double.NaN;
        for (int i = 0; i < n; i += stride) {
            SessionStore.Point p = points.get(i);
            float x = left + (float) (w * (p.t - series.t0) / series.duration);
            float y = top + h * (1 - Math.min(100, Math.max(0, p.soc)) / 100f);
            if (!started) {
                level.moveTo(x, y);
                started = true;
            } else if (!Double.isNaN(previousT) && p.t - previousT > gapLimit) {
                level.moveTo(x, y);
            } else {
                level.lineTo(x, y);
            }
            previousT = p.t;
        }

        slot = w / series.count;
        barWidth = Math.min(dp(18), Math.max(dp(1), slot * 0.62f));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int n = points == null ? 0 : points.size();
        if (n == 0 || series == null || series.count == 0) return;
        ensureGeometry();
        if (w <= 0 || h <= 0) return;

        for (int q = 1; q <= 4; q++) {
            float y = bottom - h * q / 4f;
            canvas.drawLine(left, y, right, y, grid);
        }
        canvas.drawLine(left, bottom, right, bottom, grid);

        for (int i = 0; i < series.count; i++) {
            if (series.samples[i] == 0) continue;
            float bh = (float) (h * Math.min(1, series.power[i] / ceiling));
            float x = left + slot * (i + 0.5f);
            canvas.drawRect(x - barWidth / 2f, bottom - bh,
                    x + barWidth / 2f, bottom, bar);
        }

        canvas.drawPath(level, line);

        canvas.drawText(wattsLabel, left - dp(6), topBaseline, textLeft);
        canvas.drawText("%", right + dp(6), topBaseline, textRight);

        for (int q = 0; q <= 4; q++) {
            float y = bottom - h * q / 4f;
            canvas.drawText(powerLabels[q], left - dp(6), y + labelCenter, textLeft);
            canvas.drawText(percentLabels[q], right + dp(6), y + labelCenter, textRight);
        }

        float tw = right - left;
        for (int i = 0; i < timeAxis.labels.length; i++) {
            float x = left + tw * (float) timeAxis.fractions[i];
            canvas.drawLine(x, bottom, x, bottom + dp(4), textTime);
            canvas.drawText(timeAxis.labels[i], x, timeBaseline, textTime);
        }
        String unit = timeAxis.hours ? unitHours : unitMinutes;
        canvas.drawText(unit, left + tw / 2f, unitBaseline, textTime);
    }

    private static float maxTextWidth(Paint paint, String[] labels) {
        float max = 0;
        if (labels != null) {
            for (String label : labels) {
                max = Math.max(max, paint.measureText(label));
            }
        }
        return max;
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    private float sp(float v) {
        return v * getResources().getDisplayMetrics().scaledDensity;
    }
}
