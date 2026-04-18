package com.example.day11;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

/**
 * A custom view that draws a centered solid square.
 * Correctly handles EXACTLY, AT_MOST, and UNSPECIFIED MeasureSpecs.
 */
public class SquareView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int defaultSizePx;

    public SquareView(Context context) {
        this(context, null);
    }

    public SquareView(Context context, AttributeSet attrs) {
        super(context, attrs);
        defaultSizePx = (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 48f, context.getResources().getDisplayMetrics()
        );
        paint.setColor(0xFF2196F3); // Material Blue 500
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int widthMode = MeasureSpec.getMode(widthMeasureSpec);
        int widthSize = MeasureSpec.getSize(widthMeasureSpec);
        int heightMode = MeasureSpec.getMode(heightMeasureSpec);
        int heightSize = MeasureSpec.getSize(heightMeasureSpec);

        int width = resolveSize(defaultSizePx, widthMeasureSpec);
        int height = resolveSize(defaultSizePx, heightMeasureSpec);

        // For a square, pick the smaller dimension to ensure we fit in both directions.
        int size = Math.min(width, height);
        setMeasuredDimension(size, size);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int size = Math.min(getWidth(), getHeight());
        float left = (getWidth() - size) / 2f;
        float top = (getHeight() - size) / 2f;
        float right = left + size;
        float bottom = top + size;
        canvas.drawRect(left, top, right, bottom, paint);
    }
}
