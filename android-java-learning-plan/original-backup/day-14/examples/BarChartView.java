package com.example.day14;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 自定义柱状图 View：支持数据标签、从底部向上生长的入场动画。
 * 所有 Paint 对象缓存，不在 onDraw() 中新建对象。
 */
public class BarChartView extends View {

    public static final class BarData {
        public final String category;
        public final float value;
        public final int color;

        public BarData(String category, float value, int color) {
            this.category = category;
            this.value = value;
            this.color = color;
        }
    }

    private final List<BarData> data = new ArrayList<>();
    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint axisPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float animationProgress = 1f;
    private ValueAnimator animator;
    private final int defaultSizePx;

    public BarChartView(Context context) {
        this(context, null);
    }

    public BarChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        defaultSizePx = (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 150f, context.getResources().getDisplayMetrics()
        );
        labelPaint.setColor(0xFF333333);
        labelPaint.setTextSize(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP, 12f, context.getResources().getDisplayMetrics()
        ));
        labelPaint.setTextAlign(Paint.Align.CENTER);
        axisPaint.setColor(0xFFCCCCCC);
        axisPaint.setStrokeWidth(4f);
    }

    public void setData(List<BarData> list) {
        this.data.clear();
        if (list != null) {
            this.data.addAll(list);
        }
        requestLayout();
        invalidate();
    }

    public void startAnimation() {
        if (animator != null && animator.isRunning()) {
            animator.cancel();
        }
        animationProgress = 0f;
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(800);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.addUpdateListener(a -> {
            animationProgress = (float) a.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int w = resolveSize(defaultSizePx + getPaddingLeft() + getPaddingRight(), widthMeasureSpec);
        int h = resolveSize(defaultSizePx + getPaddingTop() + getPaddingBottom(), heightMeasureSpec);
        setMeasuredDimension(w, h);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (data.isEmpty()) return;

        float left = getPaddingLeft();
        float top = getPaddingTop();
        float right = getWidth() - getPaddingRight();
        float bottom = getHeight() - getPaddingBottom();
        float chartWidth = right - left;
        float chartHeight = bottom - top;

        // 绘制 X 轴
        canvas.drawLine(left, bottom, right, bottom, axisPaint);

        float maxValue = getMaxValue();
        float groupWidth = chartWidth / data.size();
        float barWidth = groupWidth * 0.6f;
        float gap = groupWidth * 0.4f;

        for (int i = 0; i < data.size(); i++) {
            BarData d = data.get(i);
            float barHeight = (d.value / maxValue) * chartHeight * animationProgress;
            float l = left + i * groupWidth + gap / 2f;
            float t = bottom - barHeight;
            float r = l + barWidth;
            float b = bottom;

            barPaint.setColor(d.color);
            canvas.drawRect(l, t, r, b, barPaint);

            // 数值标签
            canvas.drawText(String.valueOf((int) d.value), (l + r) / 2f, t - 8f, labelPaint);
            // 类别名称
            canvas.drawText(d.category, (l + r) / 2f, b + labelPaint.getTextSize() + 8f, labelPaint);
        }
    }

    private float getMaxValue() {
        float max = 0f;
        for (BarData d : data) {
            max = Math.max(max, d.value);
        }
        return max == 0f ? 1f : max;
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (animator != null) {
            animator.cancel();
            animator = null;
        }
    }
}
