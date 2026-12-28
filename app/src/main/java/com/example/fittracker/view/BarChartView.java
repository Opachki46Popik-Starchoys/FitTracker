package com.example.fittracker.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.fittracker.R;

import java.util.List;
import java.util.Locale;

/** Простая столбчатая диаграмма, нарисованная на Canvas (без сторонних библиотек). */
public class BarChartView extends View {
    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    private float[] values = new float[0];
    private String[] labels = new String[0];
    private boolean relativeBaseline;

    public BarChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        barPaint.setColor(ContextCompat.getColor(context, R.color.chart_bar));
        textPaint.setColor(ContextCompat.getColor(context, R.color.chart_text));
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTextSize(sp(10));
    }

    /**
     * @param relativeBaseline true — шкала начинается чуть ниже минимума (удобно для веса,
     *                         где значения близки друг к другу); false — шкала от нуля.
     */
    public void setData(List<Float> newValues, List<String> newLabels, boolean relativeBaseline) {
        values = new float[newValues.size()];
        labels = new String[newLabels.size()];
        for (int i = 0; i < values.length; i++) {
            values[i] = newValues.get(i);
            labels[i] = newLabels.get(i);
        }
        this.relativeBaseline = relativeBaseline;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int n = values.length;
        if (n == 0) {
            return;
        }
        float labelHeight = dp(18);
        float topPadding = dp(16);
        float chartHeight = getHeight() - labelHeight - topPadding;
        if (chartHeight <= 0) {
            return;
        }

        float max = values[0];
        float min = values[0];
        for (float v : values) {
            max = Math.max(max, v);
            min = Math.min(min, v);
        }
        float lo = relativeBaseline ? Math.max(0f, min - (max - min) * 0.5f - 0.5f) : 0f;
        float hi = max <= lo ? lo + 1f : max;

        float slot = (float) getWidth() / n;
        float barWidth = slot * 0.6f;
        boolean showValues = slot > dp(34);

        for (int i = 0; i < n; i++) {
            float fraction = (values[i] - lo) / (hi - lo);
            float barHeight = Math.max(dp(2), chartHeight * fraction);
            float left = i * slot + (slot - barWidth) / 2f;
            float bottom = topPadding + chartHeight;
            rect.set(left, bottom - barHeight, left + barWidth, bottom);
            canvas.drawRoundRect(rect, dp(3), dp(3), barPaint);

            float cx = i * slot + slot / 2f;
            canvas.drawText(labels[i], cx, getHeight() - dp(4), textPaint);
            if (showValues) {
                String text = values[i] == Math.round(values[i])
                        ? String.valueOf(Math.round(values[i]))
                        : String.format(Locale.getDefault(), "%.1f", values[i]);
                canvas.drawText(text, cx, bottom - barHeight - dp(3), textPaint);
            }
        }
    }

    private float dp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    private float sp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, getResources().getDisplayMetrics());
    }
}
