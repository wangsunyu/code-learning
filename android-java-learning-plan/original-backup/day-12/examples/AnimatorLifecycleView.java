package com.example.day12;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

/**
 * A View that demonstrates proper ValueAnimator lifecycle management:
 * start in onAttachedToWindow, cancel in onDetachedFromWindow.
 * Animates a circle radius using invalidate() (fast path, no layout).
 */
public class AnimatorLifecycleView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float radius = 0f;
    private ValueAnimator animator;

    public AnimatorLifecycleView(Context context) {
        super(context);
        init();
    }

    public AnimatorLifecycleView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        paint.setColor(0xFFFF5722);
        paint.setStyle(Paint.Style.FILL);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        animator = ObjectAnimator.ofFloat(this, "radius", 20f, 120f);
        animator.setDuration(1200L);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setRepeatMode(ValueAnimator.REVERSE);
        animator.setInterpolator(new LinearInterpolator());
        animator.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (animator != null) {
            animator.cancel();
            animator = null;
        }
    }

    // Property setter used by ObjectAnimator.
    @SuppressWarnings("unused")
    public void setRadius(float radius) {
        this.radius = radius;
        invalidate(); // fast path: no requestLayout
    }

    @SuppressWarnings("unused")
    public float getRadius() {
        return radius;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawCircle(getWidth() / 2f, getHeight() / 2f, radius, paint);
    }
}
