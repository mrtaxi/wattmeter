package io.github.wattmeter;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import java.util.List;

/** A 24-hour ribbon: charge segments in lime, discharge in grey, now at the right edge. */
final class RibbonView extends View {

    private List<DayTimelineBuilder.Segment> segments;
    private long nowMs;

    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint charge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint discharge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint marker = new Paint(Paint.ANTI_ALIAS_FLAG);

    RibbonView(Context c, AttributeSet attrs) {
        super(c, attrs);
        track.setColor(0xFF2A2C33);
        charge.setColor(0xFFA3E635);
        discharge.setColor(0xFF6E7278);
        text.setColor(0xFF8A8F98);
        text.setTextSize(dp(8));
        marker.setColor(0xFFFFFFFF);
        marker.setStrokeWidth(dp(1.4f));
    }

    void setData(List<DayTimelineBuilder.Segment> segments, long nowMs) {
        this.segments = segments;
        this.nowMs = nowMs;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        float top = dp(3);
        float barH = dp(10);
        float from = nowMs - 24 * 3600_000L;

        canvas.drawRoundRect(0, top, w, top + barH, dp(5), dp(5), track);

        if (segments != null) {
            for (DayTimelineBuilder.Segment s : segments) {
                float x1 = w * (s.start - from) / (24f * 3600_000L);
                float x2 = w * (s.end - from) / (24f * 3600_000L);
                x1 = Math.max(0, Math.min(w, x1));
                x2 = Math.max(0, Math.min(w, x2));
                if (x2 - x1 < dp(2.5f)) x2 = x1 + dp(2.5f);
                canvas.drawRect(x1, top, x2, top + barH, s.charging ? charge : discharge);
            }
        }

        canvas.drawLine(w - dp(1), top - dp(2), w - dp(1), top + barH + dp(2), marker);

        String[] labels = {"24", "18", "12", "6", getResources().getString(R.string.now_label)};
        for (int i = 0; i < labels.length; i++) {
            float x = w * i / 4f;
            float tw = text.measureText(labels[i]);
            float tx = Math.max(0, Math.min(w - tw, x - tw / 2f));
            canvas.drawText(labels[i], tx, h - dp(1), text);
        }
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }
}
