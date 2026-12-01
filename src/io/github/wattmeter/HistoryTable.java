package io.github.wattmeter;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Bordered table: date, per-cell qmax, sum, FCC, SOH, cycles. */
final class HistoryTable extends View {

    private static final float[] FRACTIONS = {0.27f, 0.12f, 0.12f, 0.13f, 0.12f, 0.10f, 0.14f};

    private List<CellsHistoryFile.Row> rows;
    private String[] headers;

    private final Paint grid = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint headerText = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cellText = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rowAlt = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint background = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint headerBg = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final SimpleDateFormat fmt = new SimpleDateFormat("dd.MM", Locale.getDefault());

    HistoryTable(Context c, AttributeSet attrs) {
        super(c, attrs);
        grid.setStyle(Paint.Style.STROKE);
        grid.setStrokeWidth(dp(1));
        grid.setColor(0x1FFFFFFF);
        headerText.setColor(0xFFC9CBD1);
        headerText.setTextSize(dp(10.5f));
        headerText.setFakeBoldText(true);
        cellText.setColor(0xFFE6E8EE);
        cellText.setTypeface(android.graphics.Typeface.MONOSPACE);
        cellText.setTextSize(dp(11.5f));
        rowAlt.setColor(0x08FFFFFF);
        background.setColor(0xFF23252C);
        headerBg.setColor(0xFF2C2F37);
    }

    void setData(List<CellsHistoryFile.Row> rows, String[] headers) {
        this.rows = rows;
        this.headers = headers;
        requestLayout();
        invalidate();
    }

    private float rowH() {
        return dp(28);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int count = (rows == null ? 0 : rows.size()) + 1;
        int height = (int) (rowH() * count) + (int) dp(2);
        int width = resolveSize(getSuggestedMinimumWidth(), widthSpec);
        setMeasuredDimension(width, Math.max(height, (int) rowH()));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (headers == null) return;
        float w = getWidth();
        float rh = rowH();
        int dataCount = rows == null ? 0 : rows.size();
        float totalH = (dataCount + 1) * rh;

        float[] xs = new float[FRACTIONS.length + 1];
        xs[0] = 0;
        for (int i = 0; i < FRACTIONS.length; i++) {
            xs[i + 1] = xs[i] + w * FRACTIONS[i];
        }

        android.graphics.Path clip = new android.graphics.Path();
        clip.addRoundRect(0, 0, w, totalH, dp(14), dp(14),
                android.graphics.Path.Direction.CW);
        canvas.save();
        canvas.clipPath(clip);

        canvas.drawRect(0, 0, w, totalH, background);
        canvas.drawRect(0, 0, w, rh, headerBg);
        for (int i = 1; i <= dataCount; i++) {
            if (i % 2 == 0) {
                canvas.drawRect(0, i * rh, w, (i + 1) * rh, rowAlt);
            }
        }

        for (int i = 0; i <= dataCount; i++) {
            float top = i * rh;
            String[] cells;
            Paint paint;
            if (i == 0) {
                cells = headers;
                paint = headerText;
            } else {
                cells = rowCells(rows.get(i - 1));
                paint = cellText;
            }
            for (int col = 0; col < cells.length && col < FRACTIONS.length; col++) {
                float left = xs[col];
                float right = xs[col + 1];
                String text = cells[col] == null ? "" : cells[col];
                float tx;
                if (i == 0) {
                    tx = (left + right - paint.measureText(text)) / 2f;
                } else if (col == 0) {
                    tx = left + dp(6);
                } else {
                    tx = right - dp(6) - paint.measureText(text);
                }
                canvas.drawText(text, tx, top + rh / 2f + dp(3.8f), paint);
            }
        }

        for (float x : xs) {
            canvas.drawLine(x, 0, x, totalH, grid);
        }
        for (int i = 0; i <= dataCount + 1; i++) {
            float y = Math.min(i * rh, totalH);
            canvas.drawLine(0, y, w, y, grid);
        }
        canvas.restore();
    }

    private String[] rowCells(CellsHistoryFile.Row r) {
        return new String[]{
                fmt.format(new Date(r.ms)) + " " + TimeFmt.time(getContext(), r.ms),
                String.valueOf(r.q1),
                String.valueOf(r.q2),
                String.valueOf(r.q1 + r.q2),
                String.valueOf(r.fcc),
                String.valueOf(r.soh),
                r.cycles > 0 ? String.valueOf(r.cycles) : "—"
        };
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }
}
