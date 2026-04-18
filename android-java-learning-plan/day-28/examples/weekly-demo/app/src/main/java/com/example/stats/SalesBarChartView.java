package com.example.stats;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import java.util.ArrayList;
import java.util.List;

public class SalesBarChartView extends View {

    private final Paint barPaint;
    private final Paint textPaint;
    private final Paint axisPaint;
    private final Paint labelPaint;

    private List<SalesData> dataList = new ArrayList<>();
    private float[] animatedHeights;
    private int maxSales = 1;

    private final float barWidthDp = 32f;
    private final float barSpacingDp = 16f;
    private final float topMarginDp = 40f;
    private final float bottomMarginDp = 32f;
    private final float sideMarginDp = 24f;

    private float barWidthPx;
    private float barSpacingPx;
    private float topMarginPx;
    private float bottomMarginPx;
    private float sideMarginPx;

    private final int[] barColors = {
            Color.parseColor("#4CAF50"),
            Color.parseColor("#2196F3"),
            Color.parseColor("#FF9800"),
            Color.parseColor("#9C27B0"),
            Color.parseColor("#F44336"),
            Color.parseColor("#00BCD4"),
            Color.parseColor("#E91E63")
    };

    public SalesBarChartView(Context context) {
        this(context, null);
    }

    public SalesBarChartView(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public SalesBarChartView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);

        barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        barPaint.setStyle(Paint.Style.FILL);

        textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(Color.DKGRAY);
        textPaint.setTextSize(dpToPx(12f));
        textPaint.setTextAlign(Paint.Align.CENTER);

        axisPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        axisPaint.setColor(Color.LTGRAY);
        axisPaint.setStrokeWidth(dpToPx(1f));

        labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        labelPaint.setColor(Color.BLACK);
        labelPaint.setTextSize(dpToPx(11f));
        labelPaint.setTextAlign(Paint.Align.CENTER);

        barWidthPx = dpToPx(barWidthDp);
        barSpacingPx = dpToPx(barSpacingDp);
        topMarginPx = dpToPx(topMarginDp);
        bottomMarginPx = dpToPx(bottomMarginDp);
        sideMarginPx = dpToPx(sideMarginDp);
    }

    public void setData(List<SalesData> data) {
        this.dataList = data != null ? data : new ArrayList<SalesData>();
        this.maxSales = Math.max(MockSalesData.getMaxSales(this.dataList), 1);
        this.animatedHeights = new float[this.dataList.size()];
        for (int i = 0; i < animatedHeights.length; i++) {
            animatedHeights[i] = 0f;
        }
        invalidate();
        startAnimation();
    }

    private void startAnimation() {
        if (dataList.isEmpty()) return;
        ValueAnimator animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(1000);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                float fraction = animation.getAnimatedFraction();
                float chartHeight = getHeight() - topMarginPx - bottomMarginPx;
                for (int i = 0; i < dataList.size(); i++) {
                    float targetHeight = (dataList.get(i).getAmount() / (float) maxSales) * chartHeight;
                    animatedHeights[i] = targetHeight * fraction;
                }
                invalidate();
            }
        });
        animator.start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        if (dataList.isEmpty()) return;

        float width = getWidth();
        float height = getHeight();
        float chartHeight = height - topMarginPx - bottomMarginPx;

        // Draw baseline
        float baselineY = height - bottomMarginPx;
        canvas.drawLine(sideMarginPx, baselineY, width - sideMarginPx, baselineY, axisPaint);

        float totalBarWidth = dataList.size() * barWidthPx + (dataList.size() - 1) * barSpacingPx;
        float startX = (width - totalBarWidth) / 2f;

        for (int i = 0; i < dataList.size(); i++) {
            SalesData data = dataList.get(i);
            float barHeight = animatedHeights[i];
            float left = startX + i * (barWidthPx + barSpacingPx);
            float top = baselineY - barHeight;
            float right = left + barWidthPx;
            float bottom = baselineY;

            // Draw bar with rounded top corners
            barPaint.setColor(barColors[i % barColors.length]);
            RectF rect = new RectF(left, top, right, bottom);
            float radius = dpToPx(4f);
            canvas.drawRoundRect(rect, radius, radius, barPaint);

            // Draw value label on top of bar
            if (barHeight > dpToPx(16f)) {
                String valueText = String.valueOf(data.getAmount());
                canvas.drawText(valueText, left + barWidthPx / 2f, top - dpToPx(4f), labelPaint);
            }

            // Draw day label below bar
            canvas.drawText(data.getDay(), left + barWidthPx / 2f, baselineY + dpToPx(16f), textPaint);
        }
    }

    private float dpToPx(float dp) {
        return dp * getContext().getResources().getDisplayMetrics().density;
    }
}
