package com.example.day12;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.PointF;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;
import androidx.annotation.Nullable;

/**
 * 路径描边动画 View：沿三次贝塞尔曲线移动圆点。
 * 演示 PathMeasure、ValueAnimator 与 invalidate() 的组合使用。
 */
public class PathTraceView extends View {

    private final Path path = new Path();
    private final PathMeasure pathMeasure = new PathMeasure();
    private final Paint pathPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[] pos = new float[2];
    private final float[] tan = new float[2];
    private PointF currentPoint = new PointF();
    private ValueAnimator animator;

    public PathTraceView(Context context) {
        this(context, null);
    }

    public PathTraceView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        pathPaint.setStyle(Paint.Style.STROKE);
        pathPaint.setStrokeWidth(8f);
        pathPaint.setColor(0xFF9C27B0);
        dotPaint.setColor(0xFFFF9800);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        path.reset();
        path.moveTo(w * 0.1f, h * 0.8f);
        path.cubicTo(w * 0.3f, h * 0.1f, w * 0.7f, h * 0.9f, w * 0.9f, h * 0.2f);
        pathMeasure.setPath(path, false);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawPath(path, pathPaint);
        canvas.drawCircle(currentPoint.x, currentPoint.y, 16f, dotPaint);
    }

    public void startAnimation() {
        if (animator != null && animator.isRunning()) {
            animator.cancel();
        }
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(2000);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(animation -> {
            float fraction = (float) animation.getAnimatedValue();
            float length = pathMeasure.getLength();
            pathMeasure.getPosTan(length * fraction, pos, tan);
            currentPoint.set(pos[0], pos[1]);
            invalidate();
        });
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
}
