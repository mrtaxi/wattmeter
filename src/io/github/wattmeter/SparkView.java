package io.github.wattmeter;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import java.util.List;
import java.util.Locale;

/**
 * Session chart with two axes.
 *
 * X is the session time. The left axis is power (bars, lime); the right axis
 * is the charge level (line, orange). Two scales on one canvas are only safe
 * when each axis is colour-coded to its series and the scales differ, which
 * is why the power ceiling never equals the 0-100 range of the level axis by
 * accident: it comes from the "round" ladder or the fixed 100 W setting.
 */
final class SparkView extends View {

    private List<SessionStore.Point> points;
    private float fixedCeiling;
    /** Cached from setPoints: onDraw runs on every invalidation. */
    private double gapLimit = Double.MAX_VALUE;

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
        textLeft.setTextSize(dp(9));
        textRight.setColor(0xFFFF8A00);
        textRight.setTextSize(dp(9));
        textTime.setColor(0xFF8A8F98);
        textTime.setTextSize(dp(9));
    }

    void setPoints(List<SessionStore.Point> pts, float ceiling) {
        this.points = pts;
        this.fixedCeiling = ceiling;
        this.gapLimit = gapLimit(pts);
        invalidate();
    }

    /** Only every stride-th point is drawn, so only those times matter. */
    private static double gapLimit(List<SessionStore.Point> pts) {
        int n = pts == null ? 0 : pts.size();
        int stride = stride(n);
        int m = (n + stride - 1) / stride;
        double[] times = new double[m];
        for (int i = 0, j = 0; i < n; i += stride) {
            times[j++] = pts.get(i).t;
        }
        return ChartGap.threshold(times, 1);
    }

    private static int stride(int n) {
        return Math.max(1, n / 400);
    }

    /** Smallest "round" ceiling that fits the peak, so sessions stay comparable. */
    static float niceCeiling(float peak) {
        float[] steps = {2f, 5f, 10f, 20f, 40f, 60f, 80f, 120f, 160f, 200f};
        for (float s : steps) {
            if (peak <= s) return s;
        }
        return (float) (Math.ceil(peak / 100.0) * 100.0);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int n = points == null ? 0 : points.size();
        if (n == 0) return;

        float left = dp(30);
        float right = getWidth() - dp(32);
        float top = dp(24);
        float bottom = getHeight() - dp(32);
        float w = right - left;
        float h = bottom - top;
        if (w <= 0 || h <= 0) return;

        // Use the real range, not the first/last point: a clock change can
        // leave the series out of order.
        double t0 = points.get(0).t;
        double t1 = t0;
        for (SessionStore.Point p : points) {
            t0 = Math.min(t0, p.t);
            t1 = Math.max(t1, p.t);
        }
        double dur = Math.max(0.05, t1 - t0);

        int buckets = Math.min(n, 160);
        double[] power = new double[buckets];
        int[] count = new int[buckets];
        double peak = 0;
        for (SessionStore.Point p : points) {
            int i = ChartBucket.index(p.t, t0, t1, buckets);
            power[i] += p.watts;
            count[i]++;
        }
        for (int i = 0; i < buckets; i++) {
            if (count[i] > 0) {
                power[i] /= count[i];
                if (power[i] > peak) peak = power[i];
            }
        }
        float ceiling = fixedCeiling > 0 ? fixedCeiling : niceCeiling((float) peak);

        for (int q = 1; q <= 4; q++) {
            float y = bottom - h * q / 4f;
            canvas.drawLine(left, y, right, y, grid);
        }
        canvas.drawLine(left, bottom, right, bottom, grid);

        float slot = w / buckets;
        float bw = Math.min(dp(18), Math.max(dp(1), slot * 0.62f));
        for (int i = 0; i < buckets; i++) {
            if (count[i] == 0) continue;
            float bh = (float) (h * Math.min(1, power[i] / ceiling));
            float x = left + slot * (i + 0.5f);
            canvas.drawRect(x - bw / 2f, bottom - bh, x + bw / 2f, bottom, bar);
        }

        int stride = stride(n);

        level.reset();
        boolean started = false;
        double previousT = Double.NaN;
        for (int i = 0; i < n; i += stride) {
            SessionStore.Point p = points.get(i);
            float x = left + (float) (w * (p.t - t0) / dur);
            float y = top + h * (1 - Math.min(100, Math.max(0, p.soc)) / 100f);
            if (!started) {
                level.moveTo(x, y);
                started = true;
            } else if (!Double.isNaN(previousT) && p.t - previousT > gapLimit) {
                // A reboot or a service stop is a real gap, not a level change.
                level.moveTo(x, y);
            } else {
                level.lineTo(x, y);
            }
            previousT = p.t;
        }
        if (started) canvas.drawPath(level, line);

        String watts = getResources().getString(R.string.axis_watts);
        canvas.drawText(watts, left - dp(6) - textLeft.measureText(watts),
                dp(10), textLeft);
        canvas.drawText("%", right + dp(6), dp(10), textRight);

        boolean fractional = ceiling < 8;
        for (int q = 0; q <= 4; q++) {
            float y = bottom - h * q / 4f;
            String leftLabel = String.format(Locale.US, fractional ? "%.1f" : "%.0f",
                    ceiling * q / 4f);
            canvas.drawText(leftLabel, left - dp(6) - textLeft.measureText(leftLabel),
                    y + dp(3), textLeft);
            String rightLabel = String.valueOf(q * 25);
            canvas.drawText(rightLabel, right + dp(6), y + dp(3), textRight);
        }

        drawTimeAxis(canvas, left, right, bottom, dur);
    }

    private void drawTimeAxis(Canvas canvas, float left, float right, float bottom, double dur) {
        boolean hours = dur > 60;
        double span = hours ? dur / 60.0 : dur;
        double[] steps = {1, 2, 5, 10, 15, 30, 60, 120, 240, 360, 720};
        double step = steps[steps.length - 1];
        for (double s : steps) {
            if (span / s <= 6) {
                step = s;
                break;
            }
        }
        float w = right - left;
        for (double t = 0; t <= span + 1e-9; t += step) {
            float x = left + (float) (w * t / span);
            canvas.drawLine(x, bottom, x, bottom + dp(4), textTime);
            String label = String.format(Locale.US, t % 1 == 0 ? "%.0f" : "%.1f", t);
            canvas.drawText(label, x - textTime.measureText(label) / 2f,
                    bottom + dp(15), textTime);
        }
        String unit = hours
                ? getResources().getString(R.string.unit_hours)
                : getResources().getString(R.string.unit_minutes);
        canvas.drawText(unit, left + w / 2f - textTime.measureText(unit) / 2f,
                bottom + dp(27), textTime);
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }
}
