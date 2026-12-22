package com.example.iotlab;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 直近の値を折れ線グラフで描く、簡単な自作View
 * (ライブラリを使わず、Canvas に線を引いているだけ)
 * 使い方: chart.addPoint(24.3f); を呼ぶたびに点が1つ増え、右へ流れていく。
 */
public class LineChartView extends View {

    private static final int MAX_POINTS = 60;   // 表示する点の数(直近60個)

    private final List<Float> values = new ArrayList<>();
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float threshold = Float.NaN;   // しきい値の線(なければ描かない)

    public LineChartView(Context context, AttributeSet attrs) {
        super(context, attrs);
        linePaint.setColor(Color.rgb(224, 49, 49));
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(5);
        gridPaint.setColor(Color.rgb(200, 200, 200));
        gridPaint.setStrokeWidth(2);
        textPaint.setColor(Color.rgb(100, 100, 100));
        textPaint.setTextSize(30);
    }

    /** 点を1つ追加して描き直す */
    public void addPoint(float value) {
        values.add(value);
        if (values.size() > MAX_POINTS) {
            values.remove(0);   // 古い点を捨てる
        }
        invalidate();   // 「描き直して」と Android に頼む → onDraw が呼ばれる
    }

    /** しきい値の横線を引く(例: 28℃) */
    public void setThreshold(float value) {
        threshold = value;
        invalidate();
    }

    public void clear() {
        values.clear();
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        float left = 90;
        float pad = 20;
        canvas.drawLine(left, pad, left, h - pad, gridPaint);
        canvas.drawLine(left, h - pad, w - pad, h - pad, gridPaint);
        if (values.size() < 2) {
            canvas.drawText("データを待っています…", left + 20, h / 2, textPaint);
            return;
        }

        // 縦軸の範囲(最小〜最大に少し余裕を持たせる)
        float min = Float.MAX_VALUE;
        float max = -Float.MAX_VALUE;
        for (float v : values) {
            min = Math.min(min, v);
            max = Math.max(max, v);
        }
        if (!Float.isNaN(threshold)) {
            min = Math.min(min, threshold);
            max = Math.max(max, threshold);
        }
        min -= 1;
        max += 1;

        float stepX = (w - left - pad) / (MAX_POINTS - 1);
        Path path = new Path();
        for (int i = 0; i < values.size(); i++) {
            float x = left + i * stepX;
            float y = toY(values.get(i), min, max, h, pad);
            if (i == 0) {
                path.moveTo(x, y);
            } else {
                path.lineTo(x, y);
            }
        }
        canvas.drawPath(path, linePaint);

        if (!Float.isNaN(threshold)) {
            float ty = toY(threshold, min, max, h, pad);
            canvas.drawLine(left, ty, w - pad, ty, gridPaint);
            canvas.drawText(String.format(Locale.JAPAN, "%.0f", threshold), 10, ty + 10, textPaint);
        }
        canvas.drawText(String.format(Locale.JAPAN, "%.1f", max), 10, pad + 20, textPaint);
        canvas.drawText(String.format(Locale.JAPAN, "%.1f", min), 10, h - pad, textPaint);
    }

    private float toY(float v, float min, float max, float h, float pad) {
        return h - pad - (v - min) / (max - min) * (h - 2 * pad);
    }
}
