package com.example.day11;

import android.content.Context;
import android.util.AttributeSet;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;

/**
 * 用于打印 MeasureSpec 的自定义 ViewGroup。
 * 将自身接收到的 MeasureSpec 以及为每个子视图生成的 MeasureSpec 输出到日志。
 */
public class MeasureSpecLoggerViewGroup extends ViewGroup {
    private static final String TAG = "MeasureSpecLogger";

    public MeasureSpecLoggerViewGroup(Context context) {
        super(context);
    }

    public MeasureSpecLoggerViewGroup(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        logMeasureSpec("self", widthMeasureSpec, heightMeasureSpec);
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            int childWidthSpec = getChildMeasureSpec(widthMeasureSpec,
                    getPaddingLeft() + getPaddingRight(), child.getLayoutParams().width);
            int childHeightSpec = getChildMeasureSpec(heightMeasureSpec,
                    getPaddingTop() + getPaddingBottom(), child.getLayoutParams().height);
            logMeasureSpec("child[" + i + "]", childWidthSpec, childHeightSpec);
            child.measure(childWidthSpec, childHeightSpec);
        }
        setMeasuredDimension(resolveSize(0, widthMeasureSpec), resolveSize(0, heightMeasureSpec));
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            child.layout(0, 0, child.getMeasuredWidth(), child.getMeasuredHeight());
        }
    }

    private void logMeasureSpec(String tag, int widthSpec, int heightSpec) {
        Log.d(TAG, tag + " width=" + MeasureSpec.toString(widthSpec)
                + " height=" + MeasureSpec.toString(heightSpec));
    }
}
