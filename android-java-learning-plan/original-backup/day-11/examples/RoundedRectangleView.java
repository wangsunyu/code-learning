package com.example.day11;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

/**
 * A custom View that draws a rounded rectangle, respecting padding and
 * caching geometry in onSizeChanged(). Production-ready: no allocations in onDraw().
 */
public class RoundedRectangleView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();
    private float cornerRadius = 48f; // dp, should be scaled in real code

    public RoundedRectangleView(Context context) {
        super(context);
        init();
    }

    public RoundedRectangleView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public RoundedRectangleView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        paint.setColor(0xFF3DDC84); // Android green
        paint.setStyle(Paint.Style.FILL);
        cornerRadius *= getResources().getDisplayMetrics().density;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int desiredWidth = (int) (160 * getResources().getDisplayMetrics().density);
        int desiredHeight = (int) (96 * getResources().getDisplayMetrics().density);
        int width = resolveSize(desiredWidth + getPaddingLeft() + getPaddingRight(), widthMeasureSpec);
        int height = resolveSize(desiredHeight + getPaddingTop() + getPaddingBottom(), heightMeasureSpec);
        setMeasuredDimension(width, height);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        // Rebuild the path only when dimensions change.
        rect.set(
                getPaddingLeft(),
                getPaddingTop(),
                w - getPaddingRight(),
                h - getPaddingBottom()
        );
        path.reset();
        path.addRoundRect(rect, cornerRadius, cornerRadius, Path.Direction.CW);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawPath(path, paint);
    }
}
