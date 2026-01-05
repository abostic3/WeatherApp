package com.example.myapplication;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

public class DailyTempGraphView extends View {
    private List<Integer> temps = new ArrayList<>();
    private List<String> labels = new ArrayList<>();
    private int minY = 0, maxY = 100;
    private Paint gridPaint, textPaint, labelPaint, barPaint;
    private float density;

    public DailyTempGraphView(Context c) { super(c); init(c); }
    public DailyTempGraphView(Context c, AttributeSet a) { super(c,a); init(c); }
    public DailyTempGraphView(Context c, AttributeSet a, int d) { super(c,a,d); init(c); }

    private void init(Context c) {
        density = c.getResources().getDisplayMetrics().density;
        // Force software layer to avoid hwui native crashes observed earlier on some devices
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        gridPaint = new Paint(); gridPaint.setColor(Color.LTGRAY); gridPaint.setStrokeWidth(1f);
        textPaint = new Paint(); textPaint.setColor(Color.DKGRAY); textPaint.setTextSize(12f * density); textPaint.setAntiAlias(true);
        labelPaint = new Paint(); labelPaint.setColor(Color.DKGRAY); labelPaint.setTextSize(10f * density); labelPaint.setAntiAlias(true);
        barPaint = new Paint(); barPaint.setStyle(Paint.Style.FILL); barPaint.setAntiAlias(true); barPaint.setColor(Color.GRAY);
    }

    public void setData(List<Integer> temps, List<String> labels, int minY, int maxY) {
        this.temps = temps == null ? new ArrayList<>() : temps;
        this.labels = labels == null ? new ArrayList<>() : labels;
        this.minY = minY; this.maxY = maxY;
        requestLayout(); invalidate();
    }

    @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int count = Math.max(1, temps.size());
        int desiredHeight = (int)(144 * density);
        int desiredWidth = (int)(Math.max(300, count * 64 * density));
        int w = resolveSize(desiredWidth, widthMeasureSpec);
        int h = resolveSize(desiredHeight, heightMeasureSpec);
        setMeasuredDimension(w, h);
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        // Safe drawing: guard with try/catch and use simple primitives to avoid native renderer races
        try {
            int w = getWidth();
            int h = getHeight();
            canvas.drawColor(Color.TRANSPARENT);

            int paddingLeft = (int)(8 * density);
            int paddingRight = (int)(8 * density);
            int paddingTop = (int)(8 * density);
            int paddingBottom = (int)(20 * density);
            int usableW = Math.max(1, w - paddingLeft - paddingRight);
            int usableH = Math.max(1, h - paddingTop - paddingBottom);

            int n = Math.max(1, temps.size());
            float stepX = ((float)usableW) / n;
            float barW = Math.max(6f * density, stepX * 0.6f);

            final int COLOR_UP = Color.parseColor("#FF5722");
            final int COLOR_DOWN = Color.parseColor("#2196F3");
            int prevColor = COLOR_UP;

            // compute positions and draw bars
            float[] xs = new float[n];
            float[] ys = new float[n];
            for (int i = 0; i < n; i++) {
                float centerX = paddingLeft + stepX * i + stepX / 2f;
                xs[i] = centerX;
                int t = temps.get(i);
                float denom = Math.max(1, (maxY - minY));
                float ratio = (float)(t - minY) / denom;
                if (ratio < 0f) ratio = 0f; else if (ratio > 1f) ratio = 1f;
                float topY = paddingTop + (1f - ratio) * usableH;
                ys[i] = topY;
                // color logic: first red, rising => red, falling => blue, equal => previous color
                if (i == 0) { barPaint.setColor(COLOR_UP); prevColor = COLOR_UP; }
                else {
                    int prev = temps.get(i - 1);
                    if (t > prev) { barPaint.setColor(COLOR_UP); prevColor = COLOR_UP; }
                    else if (t < prev) { barPaint.setColor(COLOR_DOWN); prevColor = COLOR_DOWN; }
                    else { barPaint.setColor(prevColor); }
                }
                float left = centerX - barW / 2f;
                float right = centerX + barW / 2f;
                float bottom = paddingTop + usableH;
                canvas.drawRect(left, topY, right, bottom, barPaint);
                // temperature text above bar
                String tLabel = String.valueOf(t);
                float tW = textPaint.measureText(tLabel);
                float tY = topY - (4f * density);
                canvas.drawText(tLabel, centerX - tW / 2f, tY, textPaint);
            }

            // draw labels under bars
            for (int i = 0; i < n; i++) {
                String lbl = (i < labels.size() && labels.get(i) != null) ? labels.get(i) : "";
                float x = xs[i];
                float txtY = h - (paddingBottom / 2f) - ((labelPaint.descent() + labelPaint.ascent()) / 2f);
                float textW = labelPaint.measureText(lbl);
                canvas.drawText(lbl, x - textW / 2f, txtY, labelPaint);
            }

        } catch (Throwable t) {
            // swallow to avoid app crash from native renderer races; log for debugging
            t.printStackTrace();
        }
    }
}
