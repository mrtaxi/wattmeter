package io.github.wattmeter;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Bordered table: date, per-cell qmax, sum, FCC, SOH, cycles. */
final class HistoryTable extends View {

    private static final int COLUMNS = 7;

    private List<CellsHistoryFile.Row> rows;
    private String[] headers;
    private String[][] cellRows;
    private float[] xs;
    private Path clip;
    private final float rowHeight;
    private final float baseHeaderSize;
    private final float baseCellSize;
    private float headerOffset;
    private float cellOffset;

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
        headerText.setFakeBoldText(true);
        cellText.setColor(0xFFE6E8EE);
        cellText.setTypeface(android.graphics.Typeface.MONOSPACE);
        rowAlt.setColor(0x08FFFFFF);
        background.setColor(0xFF23252C);
        headerBg.setColor(0xFF2C2F37);

        baseHeaderSize = sp(10.5f);
        baseCellSize = sp(11.5f);
        headerText.setTextSize(baseHeaderSize);
        cellText.setTextSize(baseCellSize);
        rowHeight = HistoryLayout.rowHeight(dp(28),
                textHeight(headerText), textHeight(cellText), dp(8));
        headerOffset = centerOffset(headerText);
        cellOffset = centerOffset(cellText);
        setFocusable(true);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    }

    void setData(List<CellsHistoryFile.Row> rows, String[] headers) {
        this.rows = rows;
        this.headers = headers;
        int n = rows == null ? 0 : rows.size();
        cellRows = new String[n][];
        for (int i = 0; i < n; i++) {
            CellsHistoryFile.Row row = rows.get(i);
            cellRows[i] = HistoryCells.row(row,
                    fmt.format(new Date(row.ms)),
                    TimeFmt.time(getContext(), row.ms));
        }
        if (n == 0) {
            setContentDescription(getResources().getString(
                    R.string.history_summary_empty));
        } else {
            String[] latest = cellRows[0];
            setContentDescription(getResources().getString(
                    R.string.history_summary, n,
                    latest[0], latest[1], latest[2], latest[3],
                    latest[4], latest[5], latest[6]));
        }
        xs = null;
        clip = null;
        requestLayout();
        invalidate();
    }

    private float rowH() {
        return rowHeight;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        xs = null;
        clip = null;
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int count = (rows == null ? 0 : rows.size()) + 1;
        int height = (int) (rowH() * count) + (int) dp(2);
        int width = resolveSize(getSuggestedMinimumWidth(), widthSpec);
        setMeasuredDimension(width, Math.max(height, (int) rowH()));
    }

    private void ensureGeometry(float w, float totalH) {
        if (xs == null) {
            headerText.setTextSize(baseHeaderSize);
            cellText.setTextSize(baseCellSize);
            int columns = Math.min(COLUMNS,
                    headers == null ? 0 : headers.length);
            float[] required = new float[columns];
            for (int col = 0; col < columns; col++) {
                float max = headerText.measureText(headers[col]);
                for (String[] cells : cellRows) {
                    if (cells != null && col < cells.length) {
                        max = Math.max(max, cellText.measureText(cells[col]));
                    }
                }
                required[col] = max + dp(12);
            }
            HistoryLayout.Fit fit = HistoryLayout.fit(required, w);
            if (fit.textScale < 1f) {
                headerText.setTextSize(baseHeaderSize * fit.textScale);
                cellText.setTextSize(baseCellSize * fit.textScale);
            }
            headerOffset = centerOffset(headerText);
            cellOffset = centerOffset(cellText);
            xs = new float[fit.widths.length + 1];
            xs[0] = 0;
            for (int i = 0; i < fit.widths.length; i++) {
                xs[i + 1] = xs[i] + fit.widths[i];
            }
        }
        if (clip == null) {
            clip = new Path();
            clip.addRoundRect(0, 0, w, totalH, dp(14), dp(14),
                    Path.Direction.CW);
        }
    }

    private static float centerOffset(Paint paint) {
        Paint.FontMetrics fm = paint.getFontMetrics();
        return -(fm.ascent + fm.descent) / 2f;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (headers == null) return;
        float w = getWidth();
        if (w <= 0) return;
        float rh = rowH();
        int dataCount = rows == null ? 0 : rows.size();
        float totalH = (dataCount + 1) * rh;
        ensureGeometry(w, totalH);
        if (xs == null || clip == null) return;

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
            String[] cells = i == 0 ? headers : cellRows[i - 1];
            if (cells == null) continue;
            Paint paint = i == 0 ? headerText : cellText;
            float baseline = top + rh / 2f + (i == 0 ? headerOffset : cellOffset);
            for (int col = 0; col < cells.length && col < xs.length - 1; col++) {
                float left = xs[col];
                float right = xs[col + 1];
                String text = cells[col] == null ? "" : cells[col];
                float tx;
                if (i == 0) {
                    paint.setTextAlign(Paint.Align.CENTER);
                    tx = (left + right) / 2f;
                } else if (col == 0) {
                    paint.setTextAlign(Paint.Align.LEFT);
                    tx = left + dp(6);
                } else {
                    paint.setTextAlign(Paint.Align.RIGHT);
                    tx = right - dp(6);
                }
                canvas.drawText(text, tx, baseline, paint);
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

    private static float textHeight(Paint paint) {
        Paint.FontMetrics fm = paint.getFontMetrics();
        return fm.bottom - fm.top;
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    private float sp(float v) {
        return v * getResources().getDisplayMetrics().scaledDensity;
    }
}
