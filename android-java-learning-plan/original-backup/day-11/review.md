# 第十一天作业批改与参考答案

## 评分维度（满分 100）

| 维度 | 权重 | 评分标准 |
|------|------|----------|
| MeasureSpec 日志分析 | 15% | 能正确分解 mode 和 size；对 `ScrollView` 的 `UNSPECIFIED` 和 `ConstraintLayout` 的 `EXACTLY` 解释准确。 |
| performTraversals 源码 | 15% | 流程图包含关键节点；`mDirty` 和 `scheduleTraversals` 的标注正确；对避免重复遍历的机制解释清晰。 |
| 圆角矩形自定义 View | 15% | 正确处理 padding 和 `wrap_content`；`Path` 缓存逻辑正确；XML 属性支持完整。 |
| invalidate vs requestLayout | 15% | 实验对比数据完整；对两种 API 的适用场景分析到位。 |
| FlowLayout 实现 | 15% | 测量和布局逻辑正确，尊重 margin 和 padding；`wrap_content` 支持完整。 |
| 设计与场景题 | 25% | RecyclerView 嵌套问题分析深入；动画优化策略合理；CircleProgressTextView 代码健壮。 |

---

## 逐题讲解

### 第 1 题：MeasureSpec 解码与日志分析

**参考答案：**

`ScrollView` 在垂直方向上传递给子视图的 `MeasureSpec` 是 `UNSPECIFIED`，因为 `ScrollView` 的设计目标是允许子视图在垂直方向上无限扩展。如果 `ScrollView` 给子视图传递 `AT_MOST` 或 `EXACTLY`，子视图会被限制在 `ScrollView` 的可见高度内，无法滚动。因此，`ScrollView` 在垂直方向上使用 `UNSPECIFIED`，让子视图根据自己的内容决定完整高度。

`ConstraintLayout` 通常传递 `EXACTLY`，因为它的约束求解器在测量阶段就已经确定了每个子视图的精确位置和尺寸。一旦约束被完全解析，`ConstraintLayout` 就知道每个子视图应该占据多大的空间，因此会给子视图传递 `EXACTLY` 模式的 `MeasureSpec`。

**核心思路分析：**
- `UNSPECIFIED` 不表示"不关心"，而是表示"无上限"，常见于可滚动容器。
- `EXACTLY` 表示父容器已经确定了子视图的最终尺寸，子视图应严格遵守。

**常见错误：**
- 认为 `ScrollView` 传递 `UNSPECIFIED` 是因为测量逻辑有 bug，实际上这是其功能设计的必然结果。
- 混淆 `AT_MOST` 与 `UNSPECIFIED` 的语义，认为 `ScrollView` 应该传递 `AT_MOST`。

---

### 第 2 题：ViewRootImpl.performTraversals()

**参考答案：**

`performTraversals()` 的核心流程：
1. `relayoutWindow()`：与 WindowManager 协商窗口尺寸和 Surface。
2. `performMeasure()`：调用 `mView.measure()`，触发整个视图树的测量。
3. `performLayout()`：调用 `mView.layout()`，触发整个视图树的布局。
4. `performDraw()`：调用 `mView.draw()`，触发绘制。

`mDirty` 是一个 `Rect`，用于记录需要重绘的脏区域。在 `performDraw()` 中，框架会根据 `mDirty` 对 Canvas 进行裁剪，只重绘发生变化的部分。`scheduleTraversals()` 在以下情况会被再次调用：
- 当前遍历被跳过（如窗口尚未准备好）；
- 在遍历过程中有新的 `requestLayout()` 或 `invalidate()` 被调用；
- 动画需要下一帧继续绘制。

避免重复遍历的机制：`ViewRootImpl` 使用了一个 `mTraversalScheduled` 标志位。当 `scheduleTraversals()` 被调用时，它会检查该标志位，如果已经为 `true`，则不会重复向 `Choreographer` 注册 `TraversalRunnable`。这样，同一帧内的多次 `requestLayout()` / `invalidate()` 只会触发一次遍历。

**核心思路分析：**
- `performTraversals` 是单线程、按帧调度的，同一帧内的多次请求会被合并。
- `mDirty` 的累积机制使得多个 `invalidate()` 调用可以合并为一次重绘。

**常见错误：**
- 认为每次 `requestLayout()` 都会立即触发一次遍历，忽略了 `Choreographer` 的帧调度合并机制。
- 遗漏 `mTraversalScheduled` 在避免重复注册中的作用。

---

### 第 3 题：带 Padding 和 wrap_content 的圆角矩形

**参考答案代码骨架：**

```java
public class RoundedRectangleView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rectF = new RectF();
    private float cornerRadius;
    private int fillColor;

    public RoundedRectangleView(Context context, AttributeSet attrs) {
        super(context, attrs);
        TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.RoundedRectangleView);
        cornerRadius = a.getDimension(R.styleable.RoundedRectangleView_cornerRadius, 24f);
        fillColor = a.getColor(R.styleable.RoundedRectangleView_fillColor, Color.BLUE);
        a.recycle();
        paint.setColor(fillColor);
        paint.setStyle(Paint.Style.FILL);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int minWidth = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 120,
                getResources().getDisplayMetrics());
        int minHeight = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 80,
                getResources().getDisplayMetrics());
        int w = resolveSize(minWidth, widthMeasureSpec);
        int h = resolveSize(minHeight, heightMeasureSpec);
        setMeasuredDimension(w, h);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        rectF.set(getPaddingLeft(), getPaddingTop(),
                w - getPaddingRight(), h - getPaddingBottom());
        path.reset();
        path.addRoundRect(rectF, cornerRadius, cornerRadius, Path.Direction.CW);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        canvas.drawPath(path, paint);
    }
}
```

**核心思路分析：**
- `onMeasure()` 中使用 `resolveSize()` 处理 `wrap_content`，确保在 `AT_MOST` 和 `EXACTLY` 模式下都能返回正确尺寸。
- `onSizeChanged()` 中缓存 `Path`，避免 `onDraw()` 中的对象分配和几何计算。
- `rectF` 考虑了 padding，确保绘制内容不会紧贴边缘。

**常见错误：**
- 在 `onMeasure()` 中直接使用 `MeasureSpec.getSize()`，导致 `wrap_content` 失效。
- 在 `onDraw()` 中 `new Path()` 或 `new Paint()`。
- 没有处理 padding，导致 XML 中设置的 `android:padding` 无效。

---

### 第 4 题：Layout 与 Invalidate 的性能对比

**参考答案：**

实验结果预期：路径 A（`invalidate()`）的帧时间稳定在 16ms 以内，CPU 占用较低；路径 B（`requestLayout()`）的帧时间会明显更高（可能达到 30ms 或更多），CPU 占用也更高。

原因：`invalidate()` 只将视图标记为 dirty，触发 `performDraw()` 中的重绘，跳过了 `performMeasure()` 和 `performLayout()`。而 `requestLayout()` 会重新执行完整的 measure → layout → draw 流程，对于复杂的视图树，measure 和 layout 的开销远大于单纯的 draw。

适用场景：
- 使用 `invalidate()`：视觉属性变化（如颜色、透明度、路径形状、圆角半径、进度值）。
- 使用 `requestLayout()`：尺寸或位置变化（如宽高改变、子视图排列改变、文本换行导致高度变化）。

**常见错误：**
- 认为 `requestLayout()` 和 `invalidate()` 性能差异不大，实际上在复杂布局中差异可达数倍。
- 在纯视觉动画中使用了 `requestLayout()`，导致不必要的 measure/layout 开销。

---

### 第 5 题：简化版 FlowLayout

**参考答案代码骨架：**

```java
public class SimpleFlowLayout extends ViewGroup {
    public SimpleFlowLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int widthMode = MeasureSpec.getMode(widthMeasureSpec);
        int height = MeasureSpec.getSize(heightMeasureSpec);
        int heightMode = MeasureSpec.getMode(heightMeasureSpec);

        int lineWidth = getPaddingLeft();
        int lineHeight = 0;
        int totalWidth = 0;
        int totalHeight = getPaddingTop();

        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            measureChildWithMargins(child, widthMeasureSpec, 0, heightMeasureSpec, 0);
            MarginLayoutParams lp = (MarginLayoutParams) child.getLayoutParams();
            int childWidth = child.getMeasuredWidth() + lp.leftMargin + lp.rightMargin;
            int childHeight = child.getMeasuredHeight() + lp.topMargin + lp.bottomMargin;

            if (lineWidth + childWidth > width - getPaddingRight() && i > 0) {
                totalWidth = Math.max(totalWidth, lineWidth);
                totalHeight += lineHeight;
                lineWidth = getPaddingLeft() + childWidth;
                lineHeight = childHeight;
            } else {
                lineWidth += childWidth;
                lineHeight = Math.max(lineHeight, childHeight);
            }
        }
        totalWidth = Math.max(totalWidth, lineWidth) + getPaddingRight();
        totalHeight += lineHeight + getPaddingBottom();

        setMeasuredDimension(
                resolveSize(totalWidth, widthMeasureSpec),
                resolveSize(totalHeight, heightMeasureSpec)
        );
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int x = getPaddingLeft();
        int y = getPaddingTop();
        int lineHeight = 0;

        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            MarginLayoutParams lp = (MarginLayoutParams) child.getLayoutParams();
            int childWidth = child.getMeasuredWidth() + lp.leftMargin + lp.rightMargin;
            int childHeight = child.getMeasuredHeight() + lp.topMargin + lp.bottomMargin;

            if (x + childWidth > getWidth() - getPaddingRight() && i > 0) {
                x = getPaddingLeft();
                y += lineHeight;
                lineHeight = 0;
            }
            child.layout(x + lp.leftMargin, y + lp.topMargin,
                    x + lp.leftMargin + child.getMeasuredWidth(),
                    y + lp.topMargin + child.getMeasuredHeight());
            x += childWidth;
            lineHeight = Math.max(lineHeight, childHeight);
        }
    }

    @Override
    public LayoutParams generateLayoutParams(AttributeSet attrs) {
        return new MarginLayoutParams(getContext(), attrs);
    }
}
```

**核心思路分析：**
- 测量阶段需要两次遍历：第一次确定每行的高度和总高度，第二次（隐含在 `measureChildWithMargins` 中）测量子视图。
- 布局阶段按照测量阶段计算出的换行点分配位置。

**常见错误：**
- 使用 `measureChild()` 而不是 `measureChildWithMargins()`，导致 margin 被忽略。
- 忘记加上 padding，导致内容紧贴父视图边缘。
- `onMeasure()` 中没有处理 `UNSPECIFIED` 模式，导致在某些容器中高度为 0。

---

### 第 6 题：RecyclerView 嵌套 ScrollView 的测量冲突

**参考答案：**

`ScrollView` 在垂直方向上给子视图传递 `UNSPECIFIED` 的 `MeasureSpec`。`RecyclerView` 收到 `UNSPECIFIED` 后，会认为自己可以无限高，于是会一次性创建并测量所有子视图（相当于 `ListView` 的 `measureAllChildren`），从而完全失去 ViewHolder 的复用机制。此外，`ScrollView` 本身会在 `onMeasure()` 中对子视图进行两次测量（第一次确定自身是否需要滚动条，第二次确定最终尺寸），这进一步加剧了性能问题。

替代方案：
1. **使用 `NestedScrollView` + `RecyclerView` 并设置 `recyclerView.setNestedScrollingEnabled(false)`**：让 `NestedScrollView` 统一处理滚动，`RecyclerView` 只负责绘制可见区域。但这种方式仍有性能损耗，不适合超长列表。
2. **移除 `ScrollView`，将其他内容作为 `RecyclerView` 的 Header 或 Footer**：通过 `ConcatAdapter` 或自定义 `ViewHolder` 类型，将页面上的其他内容整合到 `RecyclerView` 中，从根本上消除嵌套滚动。
3. **使用 `CoordinatorLayout`**：通过 `AppBarLayout` 和 `RecyclerView` 的配合，实现头部折叠和列表滚动的协同效果。

从自定义 ViewGroup 的角度，可以设计一个支持嵌套滚动的容器，实现 `NestedScrollingParent` 接口。在 `onNestedPreScroll()` 中消费掉容器的滚动偏移，然后将剩余的偏移传递给 `RecyclerView`，这样 `RecyclerView` 仍然在自己的可见区域内工作，保持复用机制。

**常见错误：**
- 简单地将 `RecyclerView` 的 `layout_height` 设为 `wrap_content`，这虽然能避免 `UNSPECIFIED`，但同样会导致所有子视图被创建。
- 没有提到 `ConcatAdapter` 这一现代 Android 推荐方案。

---

### 第 7 题：复杂动画中的 requestLayout 优化

**参考答案策略：**

1. **数据更新时先计算是否需要 layout**：在 `setData()` 方法中，先比较新旧数据的 Y 轴标签最大宽度。如果宽度变化超过阈值，则设置一个标志位 `needsLayout = true`；否则 `needsLayout = false`。
2. **延迟批量 requestLayout**：如果数据在短时间内连续更新多次（如从网络分批接收），使用 `Handler` 将 `requestLayout()` 延迟到 100ms 后执行。如果在这 100ms 内又有新的数据更新，取消之前的延迟任务并重新计时。这样可以将多次 layout 合并为一次。
3. **折线动画纯 invalidate 驱动**：折线的入场动画使用 `ValueAnimator` 驱动一个 `progress` 字段（0f ~ 1f），在 `onDraw()` 中根据 `progress` 决定绘制路径的哪一部分。每帧只调用 `invalidate()`。
4. **分离 layout 和 draw 的状态**：Y 轴标签宽度等影响布局的属性只在 `needsLayout` 为 true 时才触发 `requestLayout()`；折线路径等纯视觉属性只触发 `invalidate()`。

**常见错误：**
- 每次数据更新都直接调用 `requestLayout()`，没有进行批量合并。
- 将折线动画也放在 `requestLayout()` 中驱动，造成严重的性能浪费。

---

### 第 8 题：自适应文本大小的圆形进度条

**参考答案代码骨架：**

```java
public class CircleProgressTextView extends View {
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bgRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();
    private float progress;
    private float strokeWidth;

    public CircleProgressTextView(Context context, AttributeSet attrs) {
        super(context, attrs);
        TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.CircleProgressTextView);
        int ringColor = a.getColor(R.styleable.CircleProgressTextView_ringColor, Color.BLUE);
        int bgRingColor = a.getColor(R.styleable.CircleProgressTextView_bgRingColor, Color.LTGRAY);
        int textColor = a.getColor(R.styleable.CircleProgressTextView_textColor, Color.BLACK);
        strokeWidth = a.getDimension(R.styleable.CircleProgressTextView_ringWidth, 12f);
        a.recycle();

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
        float padding = strokeWidth / 2f + getPaddingLeft();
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
}
```

**核心思路分析：**
- `onSizeChanged()` 中根据圆的内接矩形直径计算文本大小（通常取直径的 30% 左右），确保文本不会溢出。
- `setProgress()` 只调用 `invalidate()`，符合纯视觉动画的性能最佳实践。
- `oval` 考虑了 `strokeWidth` 和 padding，确保圆环不会被裁剪。

**常见错误：**
- 在 `setProgress()` 中调用 `requestLayout()`，导致每帧都重新 measure/layout。
- 文本大小固定写死，没有根据圆的尺寸自适应，导致在大尺寸或小尺寸圆中显示不协调。
- 没有处理 `strokeWidth` 的裁剪问题，圆环边缘被截断。
