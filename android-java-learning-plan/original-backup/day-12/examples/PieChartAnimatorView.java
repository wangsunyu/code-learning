package com.example.day12;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * 饼图入场动画 View：从 0° 到 360° 展开，支持点击高亮扇区。
 * 动画仅通过 invalidate() 驱动，不触发 measure/layout。
 */
public class PieChartAnimatorView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();
    private final List<Float> sweepAngles = new ArrayList<>();
    private final List<Integer> colors = new ArrayList<>();
    private float totalSweep = 0f;
    private int highlightIndex = -1;
    private ValueAnimator animator;

    public PieChartAnimatorView(Context context) {
        this(context, null);
    }

    public PieChartAnimatorView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        // 示例数据：三个扇区
        sweepAngles.add(120f);
        sweepAngles.add(150f);
        sweepAngles.add(90f);
        colors.add(0xFF2196F3);
        colors.add(0xFF4CAF50);
        colors.add(0xFFFF9800);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        float padding = 40f;
        oval.set(padding, padding, w - padding, h - padding);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float startAngle = -90f;
        for (int i = 0; i < sweepAngles.size(); i++) {
            float sweep = Math.min(sweepAngles.get(i), Math.max(0f, totalSweep - (startAngle + 90f)));
            if (sweep <= 0f) break;
            paint.setColor(colors.get(i));
            canvas.save();
            if (i == highlightIndex) {
                float mid = startAngle + sweep / 2f;
                double rad = Math.toRadians(mid);
                canvas.translate((float) Math.cos(rad) * 20f, (float) Math.sin(rad) * 20f);
            }
            canvas.drawArc(oval, startAngle, sweep, true, paint);
            canvas.restore();
            startAngle += sweepAngles.get(i);
        }
    }

    public void startEntranceAnimation() {
        if (animator != null && animator.isRunning()) animator.cancel();
        float total = 0f;
        for (float s : sweepAngles) total += s;
        animator = ValueAnimator.ofFloat(0f, total);
        animator.setDuration(1200);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.addUpdateListener(animation -> {
            totalSweep = (float) animation.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            float dx = event.getX() - oval.centerX();
            float dy = event.getY() - oval.centerY();
            float distance = (float) Math.hypot(dx, dy);
            if (distance > oval.width() / 2f) return false;
            float angle = (float) Math.toDegrees(Math.atan2(dy, dx));
            angle = (angle + 360f + 90f) % 360f;
            float acc = 0f;
            highlightIndex = -1;
            for (int i = 0; i < sweepAngles.size(); i++) {
                if (angle >= acc && angle < acc + sweepAngles.get(i)) {
                    highlightIndex = i;
                    break;
                }
                acc += sweepAngles.get(i);
            }
            invalidate();
            return true;
        }
        return super.onTouchEvent(event);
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
