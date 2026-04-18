package com.example.day13;

import android.animation.ValueAnimator;
import android.content.Context;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;

/**
 * 带边缘回弹效果的自定义垂直滚动容器。
 * 滚动到边界时内容按阻尼系数跟随手指，抬起后平滑回弹。
 */
public class BounceScrollView extends ViewGroup {

    private float lastY;
    private int touchSlop;
    private float offsetY = 0f;
    private ValueAnimator bounceAnimator;
    private boolean isDragging = false;

    public BounceScrollView(Context context, AttributeSet attrs) {
        super(context, attrs);
        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent ev) {
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                lastY = ev.getY();
                isDragging = false;
                if (bounceAnimator != null && bounceAnimator.isRunning()) {
                    bounceAnimator.cancel();
                }
                break;
            case MotionEvent.ACTION_MOVE:
                float dy = ev.getY() - lastY;
                if (!isDragging && Math.abs(dy) > touchSlop) {
                    isDragging = true;
                    return true;
                }
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                isDragging = false;
                break;
        }
        return super.onInterceptTouchEvent(ev);
    }

    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                lastY = ev.getY();
                if (bounceAnimator != null && bounceAnimator.isRunning()) {
                    bounceAnimator.cancel();
                }
                return true;
            case MotionEvent.ACTION_MOVE:
                float dy = ev.getY() - lastY;
                lastY = ev.getY();
                float newOffset = offsetY - dy;
                int range = getScrollRange();
                if (newOffset < 0) {
                    newOffset = dy * 0.4f;
                } else if (newOffset > range) {
                    newOffset = range - dy * 0.4f;
                }
                offsetY = newOffset;
                requestLayout();
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                isDragging = false;
                startBounceAnimation();
                break;
        }
        return true;
    }

    private int getScrollRange() {
        if (getChildCount() == 0) return 0;
        return Math.max(0, getChildAt(0).getMeasuredHeight() - getHeight());
    }

    private void startBounceAnimation() {
        int range = getScrollRange();
        float target = Math.max(0, Math.min(offsetY, range));
        if (offsetY == target) return;
        bounceAnimator = ValueAnimator.ofFloat(offsetY, target);
        bounceAnimator.setDuration(300);
        bounceAnimator.setInterpolator(new DecelerateInterpolator());
        bounceAnimator.addUpdateListener(animation -> {
            offsetY = (float) animation.getAnimatedValue();
            requestLayout();
        });
        bounceAnimator.start();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        for (int i = 0; i < getChildCount(); i++) {
            measureChild(getChildAt(i), widthMeasureSpec, heightMeasureSpec);
        }
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        if (getChildCount() > 0) {
            View child = getChildAt(0);
            child.layout(0, (int) -offsetY, child.getMeasuredWidth(), (int) (-offsetY + child.getMeasuredHeight()));
        }
    }
}
