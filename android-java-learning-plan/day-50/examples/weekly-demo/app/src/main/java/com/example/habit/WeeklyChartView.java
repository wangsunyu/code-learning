package com.example.habit;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import androidx.core.content.ContextCompat;

public class WeeklyChartView extends View {

    private final Paint barPaint;
    private final Paint textPaint;
    private final Paint bgPaint;
    private final RectF rect = new RectF();
    private float[] data = new float[7];
    private float[] animatedValues = new float[7];
    private final String[] days = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};
    private ValueAnimator animator;

    public WeeklyChartView(Context context) {
        this(context, null);
    }

    public WeeklyChartView(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public WeeklyChartView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);

        barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        barPaint.setColor(ContextCompat.getColor(context, R.color.purple_500));

        textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(ContextCompat.getColor(context, R.color.black));
        textPaint.setTextSize(32f);
        textPaint.setTextAlign(Paint.Align.CENTER);

        bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        bgPaint.setColor(Color.parseColor("#E0E0E0"));
    }

    public void setData(float[] values) {
        if (values != null && values.length == 7) {
            System.arraycopy(values, 0, data, 0, 7);
            startAnimation();
        }
    }

    private void startAnimation() {
        if (animator != null && animator.isRunning()) {
            animator.cancel();
        }
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(800);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.addUpdateListener(animation -> {
            float fraction = (float) animation.getAnimatedValue();
            for (int i = 0; i < 7; i++) {
                animatedValues[i] = data[i] * fraction;
            }
            invalidate();
        });
        animator.start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float width = getWidth();
        float height = getHeight();
        float padding = 40f;
        float barWidth = (width - padding * 2) / 7f * 0.6f;
        float spacing = (width - padding * 2) / 7f;
        float chartHeight = height - padding * 2 - 50f;
        float bottom = height - padding - 50f;

        for (int i = 0; i < 7; i++) {
            float x = padding + spacing * i + spacing / 2f;

            // Background bar
            rect.set(x - barWidth / 2f, bottom - chartHeight, x + barWidth / 2f, bottom);
            canvas.drawRoundRect(rect, 8f, 8f, bgPaint);

            // Animated bar
            float barHeight = chartHeight * animatedValues[i];
            rect.set(x - barWidth / 2f, bottom - barHeight, x + barWidth / 2f, bottom);
            canvas.drawRoundRect(rect, 8f, 8f, barPaint);

            // Day label
            canvas.drawText(days[i], x, height - padding + 10f, textPaint);
        }
    }
}
