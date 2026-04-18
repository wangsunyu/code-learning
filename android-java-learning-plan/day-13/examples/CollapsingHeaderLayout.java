package com.example.day13;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.LinearLayout;
import android.widget.ValueAnimator;

import androidx.core.view.NestedScrollingParent;
import androidx.core.view.ViewCompat;

/**
 * 自定义 NestedScrollingParent：可折叠头部容器。
 * 内部放置 RecyclerView 时，向上滚动折叠头部，向下滚动展开头部，Fling 也同步响应。
 */
public class CollapsingHeaderLayout extends LinearLayout implements NestedScrollingParent {

    private View header;
    private int maxHeaderHeight;
    private int minHeaderHeight;
    private int currentHeaderHeight;
    private ValueAnimator heightAnimator;

    public CollapsingHeaderLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
        setOrientation(VERTICAL);
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        if (getChildCount() > 0) {
            header = getChildAt(0);
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (maxHeaderHeight == 0 && header != null) {
            maxHeaderHeight = header.getMeasuredHeight();
            minHeaderHeight = maxHeaderHeight / 4;
            currentHeaderHeight = maxHeaderHeight;
        }
    }

    @Override
    public boolean onStartNestedScroll(View child, View target, int nestedScrollAxes) {
        return (nestedScrollAxes & ViewCompat.SCROLL_AXIS_VERTICAL) != 0;
    }

    @Override
    public void onNestedPreScroll(View target, int dx, int dy, int[] consumed) {
        if (dy > 0 && currentHeaderHeight > minHeaderHeight) {
            int consume = Math.min(dy, currentHeaderHeight - minHeaderHeight);
            currentHeaderHeight -= consume;
            consumed[1] = consume;
            updateHeaderHeight();
        } else if (dy < 0 && !target.canScrollVertically(-1)) {
            int consume = Math.min(-dy, maxHeaderHeight - currentHeaderHeight);
            currentHeaderHeight += consume;
            consumed[1] = consume;
            updateHeaderHeight();
        }
    }

    @Override
    public void onNestedScroll(View target, int dxConsumed, int dyConsumed,
                               int dxUnconsumed, int dyUnconsumed) {
    }

    @Override
    public void onStopNestedScroll(View target) {
    }

    @Override
    public boolean onNestedPreFling(View target, float velocityX, float velocityY) {
        if (velocityY < 0 && !target.canScrollVertically(-1)) {
            animateHeaderTo(maxHeaderHeight);
            return true;
        }
        return false;
    }

    @Override
    public boolean onNestedFling(View target, float velocityX, float velocityY, boolean consumed) {
        if (velocityY > 0 && currentHeaderHeight > minHeaderHeight) {
            animateHeaderTo(minHeaderHeight);
            return true;
        }
        return false;
    }

    @Override
    public void onNestedScrollAccepted(View child, View target, int nestedScrollAxes) {
    }

    @Override
    public int getNestedScrollAxes() {
        return ViewCompat.SCROLL_AXIS_VERTICAL;
    }

    private void updateHeaderHeight() {
        if (header == null) return;
        ViewGroup.LayoutParams lp = header.getLayoutParams();
        if (lp.height != currentHeaderHeight) {
            lp.height = currentHeaderHeight;
            header.setLayoutParams(lp);
        }
    }

    private void animateHeaderTo(int targetHeight) {
        if (heightAnimator != null && heightAnimator.isRunning()) {
            heightAnimator.cancel();
        }
        heightAnimator = ValueAnimator.ofInt(currentHeaderHeight, targetHeight);
        heightAnimator.setDuration(250);
        heightAnimator.setInterpolator(new DecelerateInterpolator());
        heightAnimator.addUpdateListener(animation -> {
            currentHeaderHeight = (int) animation.getAnimatedValue();
            updateHeaderHeight();
        });
        heightAnimator.start();
    }
}
