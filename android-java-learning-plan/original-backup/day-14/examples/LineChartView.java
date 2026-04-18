package com.example.day14;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import androidx.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 自定义折线图 View：支持多数据系列、入场动画、触摸 tooltip。
 * 生产级实现：所有 Paint 和 Path 均缓存，不在 onDraw() 中新建对象。
 */
public class LineChartView extends View {

    public static final class DataSeries {
        public final List<Point> points;
        public final int color;
        public final String label;

        public DataSeries(List<Point> points, int color, String label) {
            this.points = Collections.unmodifiableList(new ArrayList<>(points));
            this.color = color;
            this.label = label;
        }
    }

    public static final class Point {
        public final float x;
        public final float y;

        public Point(float x, float y) {
            this.x = x;
            this.y = y;
        }
    }

    private final List<DataSeries> dataSeries = new ArrayList<>();
    private final List<Path> seriesPaths = new ArrayList<>();
    private final List<Paint> seriesPaints = new ArrayList<>();
    private final Paint axisPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tooltipPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tooltipTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private float minX = 0f, maxX = 1f, minY = 0f, maxY = 1f;
    private float animationProgress = 1f;
    private ValueAnimator entranceAnimator;

    private float tooltipX = Float.NaN;
    private float tooltipY = Float.NaN;
    private String tooltipLabel = null;
    private ValueAnimator tooltipAnimator;

    private final int defaultSizePx;
    private final int paddingMin;

    public LineChartView(Context context) {
        this(context, null);
    }

    public LineChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        defaultSizePx = (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 200f, context.getResources().getDisplayMetrics()
        );
        paddingMin = (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 16f, context.getResources().getDisplayMetrics()
        );

        axisPaint.setColor(0xFFCCCCCC);
        axisPaint.setStrokeWidth(4f);

        tooltipPaint.setColor(0xFF333333);
        tooltipPaint.setStyle(Paint.Style.FILL);

        tooltipTextPaint.setColor(0xFFFFFFFF);
        tooltipTextPaint.setTextSize(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP, 12f, context.getResources().getDisplayMetrics()
        ));
    }

    public void setData(List<DataSeries> seriesList) {
        if (seriesList == null) {
            throw new IllegalArgumentException("seriesList must not be null");
        }
        dataSeries.clear();
        seriesPaths.clear();
        seriesPaints.clear();

        for (DataSeries ds : seriesList) {
            if (ds == null || ds.points.isEmpty()) continue;
            dataSeries.add(ds);
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setColor(ds.color);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(8f);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            seriesPaints.add(paint);
            seriesPaths.add(new Path());
        }

        computeBounds();
        rebuildPaths();
        animationProgress = 1f;
        invalidate();
    }

    public void setAxisBounds(float minX, float maxX, float minY, float maxY) {
        this.minX = minX;
        this.maxX = maxX;
        this.minY = minY;
        this.maxY = maxY;
        rebuildPaths();
        invalidate();
    }

    public void animateChart() {
        if (entranceAnimator != null && entranceAnimator.isRunning()) {
            entranceAnimator.cancel();
        }
        animationProgress = 0f;
        entranceAnimator = ValueAnimator.ofFloat(0f, 1f);
        entranceAnimator.setDuration(1000);
        entranceAnimator.setInterpolator(new DecelerateInterpolator());
        entranceAnimator.addUpdateListener(anim -> {
            animationProgress = (float) anim.getAnimatedValue();
            invalidate();
        });
        entranceAnimator.start();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = resolveSize(defaultSizePx + getPaddingLeft() + getPaddingRight(), widthMeasureSpec);
        int height = resolveSize(defaultSizePx + getPaddingTop() + getPaddingBottom(), heightMeasureSpec);
        setMeasuredDimension(width, height);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        rebuildPaths();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (dataSeries.isEmpty()) return;

        float left = getPaddingLeft() + paddingMin;
        float top = getPaddingTop() + paddingMin;
        float right = getWidth() - getPaddingRight() - paddingMin;
        float bottom = getHeight() - getPaddingBottom() - paddingMin;
        float chartWidth = right - left;
        float chartHeight = bottom - top;

        // 绘制坐标轴
        canvas.drawLine(left, bottom, right, bottom, axisPaint);
        canvas.drawLine(left, top, left, bottom, axisPaint);

        // 按动画进度绘制折线
        float maxDrawX = left + chartWidth * animationProgress;
        for (int i = 0; i < dataSeries.size(); i++) {
            Path path = seriesPaths.get(i);
            canvas.save();
            canvas.clipRect(left, top, maxDrawX, bottom);
            canvas.drawPath(path, seriesPaints.get(i));
            canvas.restore();
        }

        // 绘制 tooltip
        if (!Float.isNaN(tooltipX)) {
            float sx = mapX(tooltipX, chartWidth) + left;
            float sy = mapY(tooltipY, chartHeight) + top;
            canvas.drawCircle(sx, sy, 12f, tooltipPaint);
            if (tooltipLabel != null) {
                float textWidth = tooltipTextPaint.measureText(tooltipLabel);
                float labelLeft = sx - textWidth / 2f - 8f;
                float labelTop = sy - 40f;
                float labelRight = sx + textWidth / 2f + 8f;
                float labelBottom = sy - 16f;
                canvas.drawRect(labelLeft, labelTop, labelRight, labelBottom, tooltipPaint);
                canvas.drawText(tooltipLabel, labelLeft + 8f, labelBottom - 6f, tooltipTextPaint);
            }
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (dataSeries.isEmpty()) return false;

        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_MOVE:
                if (tooltipAnimator != null && tooltipAnimator.isRunning()) {
                    tooltipAnimator.cancel();
                }
                updateTooltip(event.getX());
                return true;
            case MotionEvent.ACTION_UP:
                snapTooltip();
                return true;
            case MotionEvent.ACTION_CANCEL:
                if (tooltipAnimator != null && tooltipAnimator.isRunning()) {
                    tooltipAnimator.cancel();
                }
                tooltipX = Float.NaN;
                tooltipY = Float.NaN;
                tooltipLabel = null;
                invalidate();
                return true;
        }
        return super.onTouchEvent(event);
    }

    private void updateTooltip(float touchX) {
        float left = getPaddingLeft() + paddingMin;
        float right = getWidth() - getPaddingRight() - paddingMin;
        float chartWidth = right - left;
        float touchDataX = minX + (touchX - left) / chartWidth * (maxX - minX);

        float bestDist = Float.MAX_VALUE;
        DataSeries bestSeries = null;
        Point bestPoint = null;

        for (DataSeries ds : dataSeries) {
            for (Point p : ds.points) {
                float dist = Math.abs(p.x - touchDataX);
                if (dist < bestDist) {
                    bestDist = dist;
                    bestSeries = ds;
                    bestPoint = p;
                }
            }
        }

        if (bestPoint != null) {
            tooltipX = bestPoint.x;
            tooltipY = bestPoint.y;
            tooltipLabel = bestSeries != null ? bestSeries.label + ": " + bestPoint.y : null;
            invalidate();
        }
    }

    private void snapTooltip() {
        if (Float.isNaN(tooltipX)) return;
        float targetX = tooltipX;
        tooltipAnimator = ValueAnimator.ofFloat(tooltipX, targetX);
        tooltipAnimator.setDuration(200);
        tooltipAnimator.setInterpolator(new DecelerateInterpolator());
        tooltipAnimator.addUpdateListener(anim -> {
            // 可在此扩展 tooltip 的平滑位移动画
            invalidate();
        });
        tooltipAnimator.start();
    }

    private void computeBounds() {
        if (dataSeries.isEmpty()) return;
        minX = Float.MAX_VALUE;
        maxX = -Float.MAX_VALUE;
        minY = Float.MAX_VALUE;
        maxY = -Float.MAX_VALUE;
        for (DataSeries ds : dataSeries) {
            for (Point p : ds.points) {
                minX = Math.min(minX, p.x);
                maxX = Math.max(maxX, p.x);
                minY = Math.min(minY, p.y);
                maxY = Math.max(maxY, p.y);
            }
        }
        if (minX == maxX) maxX = minX + 1f;
        if (minY == maxY) maxY = minY + 1f;
    }

    private void rebuildPaths() {
        for (int i = 0; i < dataSeries.size(); i++) {
            DataSeries ds = dataSeries.get(i);
            Path path = seriesPaths.get(i);
            path.reset();
            boolean first = true;
            float chartWidth = Math.max(1f, getWidth() - getPaddingLeft() - getPaddingRight() - 2f * paddingMin);
            float chartHeight = Math.max(1f, getHeight() - getPaddingTop() - getPaddingBottom() - 2f * paddingMin);
            for (Point p : ds.points) {
                float sx = mapX(p.x, chartWidth);
                float sy = mapY(p.y, chartHeight);
                if (first) {
                    path.moveTo(sx, sy);
                    first = false;
                } else {
                    path.lineTo(sx, sy);
                }
            }
        }
    }

    private float mapX(float x, float chartWidth) {
        return (x - minX) / (maxX - minX) * chartWidth;
    }

    private float mapY(float y, float chartHeight) {
        return chartHeight - (y - minY) / (maxY - minY) * chartHeight;
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (entranceAnimator != null) {
            entranceAnimator.cancel();
            entranceAnimator = null;
        }
        if (tooltipAnimator != null) {
            tooltipAnimator.cancel();
            tooltipAnimator = null;
        }
    }
}
