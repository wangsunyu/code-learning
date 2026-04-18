package com.example.day12;

import android.animation.ObjectAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.SweepGradient;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/**
 * Custom view that draws an animated gradient arc (progress ring).
 */
public class GradientArcView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private float sweepAngle = 0f;
    private final int defaultSizePx;

    public GradientArcView(Context context) {
        this(context, null);
    }

    public GradientArcView(Context context, AttributeSet attrs) {
        super(context, attrs);
        defaultSizePx = (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 200f, context.getResources().getDisplayMetrics()
        );
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 16f, context.getResources().getDisplayMetrics()
        ));
        paint.setStrokeCap(Paint.Cap.ROUND);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        float padding = paint.getStrokeWidth() / 2f;
        rect.set(padding, padding, w - padding, h - padding);
        int[] colors = {0xFF2196F3, 0xFF4CAF50, 0xFF2196F3};
        float[] positions = {0f, 0.5f, 1f};
        paint.setShader(new SweepGradient(w / 2f, h / 2f, colors, positions));
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = resolveSize(defaultSizePx, widthMeasureSpec);
        int height = resolveSize(defaultSizePx, heightMeasureSpec);
        setMeasuredDimension(width, height);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawArc(rect, -90f, sweepAngle, false, paint);
    }

    public void setSweepAngle(float angle) {
        this.sweepAngle = angle;
        invalidate();
    }

    public float getSweepAngle() {
        return sweepAngle;
    }

    public void animateTo(float targetAngle) {
        ObjectAnimator animator = ObjectAnimator.ofFloat(this, "sweepAngle", 0f, targetAngle);
        animator.setDuration(1000);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.start();
    }
}
