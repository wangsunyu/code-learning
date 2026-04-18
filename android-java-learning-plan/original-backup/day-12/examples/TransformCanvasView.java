package com.example.day12;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

/**
 * Demonstrates Canvas save/restore, rotation, and Matrix skew.
 * All Paint objects are cached; no allocations in onDraw().
 */
public class TransformCanvasView extends View {

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Matrix matrix = new Matrix();

    public TransformCanvasView(Context context) {
        super(context);
        init();
    }

    public TransformCanvasView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        fillPaint.setColor(0xFF6200EE);
        fillPaint.setStyle(Paint.Style.FILL);
        strokePaint.setColor(0xFF03DAC5);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(4f);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int cx = getWidth() / 2;
        int cy = getHeight() / 2;

        // Draw a rotated rectangle around the center.
        canvas.save();
        canvas.rotate(45f, cx, cy);
        rect.set(cx - 100, cy - 60, cx + 100, cy + 60);
        canvas.drawRect(rect, fillPaint);
        canvas.restore();

        // Draw a skewed oval using a Matrix.
        canvas.save();
        matrix.reset();
        matrix.postSkew(0.3f, 0f, cx, cy);
        canvas.concat(matrix);
        rect.set(cx - 120, cy - 80, cx + 120, cy + 80);
        canvas.drawOval(rect, strokePaint);
        canvas.restore();
    }
}
