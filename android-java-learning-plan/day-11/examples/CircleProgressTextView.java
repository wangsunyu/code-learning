package com.example.day11;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

/**
 * 自适应文本大小的圆形进度条。
 * 进度变化时仅调用 invalidate()，不使用 requestLayout()。
 */
public class CircleProgressTextView extends View {
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bgRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();
    private float progress;
    private float strokeWidth;

    public CircleProgressTextView(Context context) {
        this(context, null);
    }

    public CircleProgressTextView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context, attrs);
    }

    public CircleProgressTextView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context, attrs);
    }

    private void init(Context context, AttributeSet attrs) {
        // 实际项目中应从 attrs 读取，这里使用默认值演示
        int ringColor = Color.parseColor("#2196F3");
        int bgRingColor = Color.parseColor("#E0E0E0");
        int textColor = Color.parseColor("#212121");
        strokeWidth = 16f * context.getResources().getDisplayMetrics().density;

        ringPaint.setColor(ringColor);
        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeWidth(strokeWidth);
        ringPaint.setStrokeCap(Paint.Cap.ROUND);

        bgRingPaint.setColor(bgRingColor);
        bgRingPaint.setStyle(Paint.Style.STROKE);
        bgRingPaint.setStrokeWidth(strokeWidth);

        textPaint.setColor(textColor);
        textPaint.setTextAlign(Paint.Align.CENTER);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        float padding = strokeWidth / 2f + Math.max(getPaddingLeft(), getPaddingTop());
        oval.set(padding, padding, w - padding, h - padding);
        float diameter = Math.min(oval.width(), oval.height());
        textPaint.setTextSize(diameter * 0.3f);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        canvas.drawOval(oval, bgRingPaint);
        float sweep = 360f * progress;
        canvas.drawArc(oval, -90f, sweep, false, ringPaint);

        String text = (int) (progress * 100) + "%";
        Paint.FontMetrics fm = textPaint.getFontMetrics();
        float textY = oval.centerY() + (fm.descent - fm.ascent) / 2f - fm.descent;
        canvas.drawText(text, oval.centerX(), textY, textPaint);
    }

    public void setProgress(float p) {
        this.progress = Math.max(0f, Math.min(1f, p));
        invalidate();
    }

    public float getProgress() {
        return progress;
    }
}
