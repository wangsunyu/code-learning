# 第十四天作业批改与参考答案

## 评分维度（满分 100）

| 维度 | 权重 | 评分标准 |
|------|------|----------|
| 折线图实现 | 30% | 功能完整（多系列、坐标轴、动画、tooltip、padding、wrap_content）；代码结构清晰。 |
| API 设计文档 | 10% | 模型选择有合理依据；输入验证和线程安全策略明确；实时数据扩展思路可行。 |
| 性能审计 | 15% | 使用 Profiler/Systrace 进行了实际测试；掉帧原因分析准确；优化措施有效。 |
| 源码阅读 | 10% | 对 ACTION_DOWN 返回值和 mFirstTouchTarget 变化的源码引用准确。 |
| Tooltip 平滑动画 | 15% | 动画逻辑正确，可中断；仅使用 invalidate() 驱动。 |
| 设计与场景题 | 20% | 缩放平移设计合理；大数据降采样策略正确；BarChartView 代码健壮。 |

---

## 逐题讲解

### 第 1 题：完成折线图 View 的核心实现

**参考答案核心结构：**

```java
public class LineChartView extends View {
    private List<DataSeries> data = new ArrayList<>();
    private List<Paint> seriesPaints = new ArrayList<>();
    private List<Path> paths = new ArrayList<>();
    private List<PathMeasure> pathMeasures = new ArrayList<>();
    private List<Path> drawPaths = new ArrayList<>();
    private float animationProgress = 1f;
    private ValueAnimator animator;
    private float minX, maxX, minY, maxY;
    private int highlightSeries = -1;
    private int highlightIndex = -1;

    // ... 构造函数、初始化 Paint、设置数据、坐标映射

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int minWidth = (int) (200 * getResources().getDisplayMetrics().density);
        int minHeight = (int) (150 * getResources().getDisplayMetrics().density);
        int w = resolveSize(minWidth + getPaddingLeft() + getPaddingRight(), widthMeasureSpec);
        int h = resolveSize(minHeight + getPaddingTop() + getPaddingBottom(), heightMeasureSpec);
        setMeasuredDimension(w, h);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        rebuildPaths();
    }

    private void rebuildPaths() {
        paths.clear();
        pathMeasures.clear();
        drawPaths.clear();
        for (DataSeries series : data) {
            Path path = new Path();
            List<PointF> pts = mapToScreen(series);
            if (!pts.isEmpty()) {
                path.moveTo(pts.get(0).x, pts.get(0).y);
                for (int i = 1; i < pts.size(); i++) {
                    path.lineTo(pts.get(i).x, pts.get(i).y);
                }
            }
            paths.add(path);
            pathMeasures.add(new PathMeasure(path, false));
            drawPaths.add(new Path());
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        drawAxes(canvas);
        for (int i = 0; i < paths.size(); i++) {
            PathMeasure pm = pathMeasures.get(i);
            float len = pm.getLength();
            Path dst = drawPaths.get(i);
            dst.reset();
            if (len > 0) {
                pm.getSegment(0, len * animationProgress, dst, true);
            }
            canvas.drawPath(dst, seriesPaints.get(i));
        }
        if (highlightSeries >= 0 && highlightIndex >= 0) {
            drawTooltip(canvas);
        }
    }

    // ... onTouchEvent, findNearestPoint, animateChart 等
}
```

**核心思路分析：**
- `rebuildPaths()` 在数据变更或尺寸变更时调用一次，将数据映射为屏幕坐标并构建 Path。
- `drawPaths` 列表为每个系列预分配了 `Path`，在 `onDraw()` 中只调用 `reset()` 和 `getSegment()`，避免对象分配。
- `onMeasure()` 中使用 `resolveSize()` 确保 `wrap_content` 时有合理的默认尺寸。

**常见错误：**
- 在 `onDraw()` 中 `new Path()` 用于接收 `getSegment()` 结果，导致每帧都分配对象。
- 没有处理 `padding`，导致轴线和折线紧贴视图边缘。
- `setData()` 中没有调用 `requestLayout()` 或 `invalidate()`，导致新数据不显示。

---

### 第 2 题：API 设计文档

**参考答案：**

选择 `List<DataSeries>` 作为输入模型的原因：
- **有序性**：折线图的系列通常有明确的绘制顺序（如底层网格 → 数据线 → 高亮层），List 保证了顺序可控。
- **简单性**：相比 Map 或其他复杂结构，List 的遍历和索引访问更加直观，且与主流图表库（MPAndroidChart）的设计一致。
- **灵活性**：每个 `DataSeries` 可以独立配置颜色、宽度、点样式，符合多系列图表的需求。

缺点：
- 系列数量很多时，线性遍历所有系列查找最近点的时间复杂度为 O(s * n)，需要优化。

无效输入处理：
- 空列表或 null：抛出 `IllegalArgumentException` 或清空图表。
- `NaN` / `Infinity`：在 `setData()` 时过滤掉无效点，并在日志中发出警告。
- 数据点数量不一致：不同系列的点数量可以不同，这是折线图的常见场景（如某些系列数据缺失）。

线程安全：
- 组件不是线程安全的。Android 的 View 系统本身就是单线程的，所有 `setData()`、`animateChart()` 等操作必须在主线程调用。如果数据在后台生成，应通过 `post()` 切回主线程。

实时数据流扩展：
- 需要引入数据窗口机制（如只保留最近 N 个点），避免内存无限增长。
- `setData()` 改为 `addPoint(seriesIndex, point)`，内部只做增量更新（如 `path.lineTo()`），而不是每次都重建所有 Path。
- 考虑使用 `SurfaceView` 或独立渲染线程，以应对高频更新。

**常见错误：**
- 认为自定义 View 应该内部做线程同步，实际上 Android View 系统禁止从非主线程访问。
- 没有考虑实时数据流的内存和性能问题。

---

### 第 3 题：性能审计与优化

**参考答案：**

常见掉帧原因及优化措施：

1. **对象分配导致的 GC 抖动**：
   - 现象：Systrace 中频繁出现 `GC_FOR_ALLOC`。
   - 根因：`onDraw()` 中 `new Path()` 或 `new Paint()`。
   - 优化：预分配 `Path` 和 `Paint` 字段，在 `onDraw()` 中复用。

2. **线性查找最近点导致主线程阻塞**：
   - 现象：快速滑动 tooltip 时，帧时间偶尔超过 16ms。
   - 根因：数据点数量大（如 >500），每次触摸都线性遍历所有点。
   - 优化：使用二分查找定位最近的 x 坐标。由于数据点按 x 有序排列，查找复杂度从 O(n) 降到 O(log n)。

3. **全量重绘导致的 GPU 负载**：
   - 现象：即使只有 tooltip 移动，整个图表都被重绘。
   - 优化：尝试使用 `invalidate(Rect)` 只重绘 tooltip 区域。但由于折线图背景复杂，实际收益可能有限。更实际的优化是减少 tooltip 触发频率（如只在 x 方向跨越半个点间距时才更新）。

**常见错误：**
- 只关注代码逻辑优化，没有使用 Profiler 或 Systrace 进行实际测量。
- 优化措施与实际问题不匹配（如对没有对象分配的场景做对象缓存）。

---

### 第 4 题：源码阅读

**参考答案：**

在 `View.java` 的 `dispatchTouchEvent()` 中：

```java
if (onFilterTouchEventForSecurity(event)) {
    if ((mViewFlags & ENABLED_MASK) == ENABLED && handleScrollBarDragging(event)) {
        result = true;
    }
    // ...
    if (!result && onTouchEvent(event)) {
        result = true;
    }
}
```

但真正决定后续事件是否分发的逻辑在 `ViewGroup.dispatchTouchEvent()` 中。当 `ViewGroup` 将事件分发给子视图时：

```java
if (child == null) {
    handled = super.dispatchTouchEvent(transformedEvent);
} else {
    handled = child.dispatchTouchEvent(transformedEvent);
}
```

如果子视图的 `dispatchTouchEvent()`（最终是 `onTouchEvent()`）返回 `false`，`ViewGroup` 会认为该子视图没有消费事件，不会将其记录为 `mFirstTouchTarget`。后续事件（MOVE、UP）会直接跳过该子视图。因此，View 必须在 ACTION_DOWN 时返回 `true`，才能被加入目标列表。

当父视图拦截 ACTION_MOVE 时：
- `intercepted = true`
- `dispatchTransformedTouchEvent(ev, cancelChild, target.child, ...)` 中 `cancelChild = true`
- 子视图收到 `ACTION_CANCEL`
- `mFirstTouchTarget` 被从链表中移除（`mFirstTouchTarget = next`）
- 后续事件直接交给父视图的 `onTouchEvent()`

**常见错误：**
- 只解释了现象，没有引用源码中的 `mFirstTouchTarget` 和 `cancelChild` 逻辑。
- 混淆 `View.dispatchTouchEvent` 与 `ViewGroup.dispatchTouchEvent` 的职责。

---

### 第 5 题：Tooltip 平滑吸附动画

**参考答案代码骨架：**

```java
private ValueAnimator tooltipAnimator;
private float tooltipX; // 当前 tooltip 的 X 坐标

private void animateTooltipTo(float targetX) {
    if (tooltipAnimator != null && tooltipAnimator.isRunning()) {
        tooltipAnimator.cancel();
    }
    tooltipAnimator = ValueAnimator.ofFloat(tooltipX, targetX);
    tooltipAnimator.setDuration(150);
    tooltipAnimator.setInterpolator(new DecelerateInterpolator());
    tooltipAnimator.addUpdateListener(a -> {
        tooltipX = (float) a.getAnimatedValue();
        invalidate();
    });
    tooltipAnimator.start();
}

@Override
public boolean onTouchEvent(MotionEvent event) {
    switch (event.getActionMasked()) {
        case MotionEvent.ACTION_DOWN:
        case MotionEvent.ACTION_MOVE:
            if (tooltipAnimator != null) tooltipAnimator.cancel();
            findNearestPoint(event.getX());
            tooltipX = getHighlightX();
            invalidate();
            return true;
        case MotionEvent.ACTION_UP:
            float targetX = getHighlightX();
            animateTooltipTo(targetX);
            return true;
        case MotionEvent.ACTION_CANCEL:
            if (tooltipAnimator != null) tooltipAnimator.cancel();
            highlightSeries = -1;
            invalidate();
            break;
    }
    return super.onTouchEvent(event);
}
```

**核心思路分析：**
- 使用 `ValueAnimator` 驱动 `tooltipX` 的平滑过渡，每帧只调用 `invalidate()`。
- 新的触摸事件（DOWN/MOVE）会立即取消正在运行的 tooltip 动画，确保交互响应性。

**常见错误：**
- 在动画过程中没有处理新的触摸事件，导致用户触摸时 tooltip 仍在旧位置动画。
- 使用 `requestLayout()` 驱动 tooltip 动画。

---

### 第 6 题：支持双指缩放与平移

**参考答案：**

坐标映射调整：
```java
float visibleMinX = minX + translateX / scaleX;
float visibleMaxX = visibleMinX + (maxX - minX) / scaleX;
float sx = paddingLeft + (x - visibleMinX) / (visibleMaxX - visibleMinX) * chartWidth;
```

优化不可见区域绘制：
- 在 `rebuildPaths()` 时，只将 `visibleMinX` 到 `visibleMaxX` 范围内的数据点加入 `Path`。对于范围外的点，可以用 `moveTo()` 直接跳转到可见区域的起点，避免绘制不可见线段。
- 或者，在 `onDraw()` 中使用 `canvas.clipRect(clipBounds)` 设置裁剪区域，让 GPU 自动丢弃范围外的绘制命令。

Tooltip 最近点查找调整：
- 反映射触摸点的屏幕 x 坐标到数据空间时，需要考虑 `translateX` 和 `scaleX`：
```java
float touchDataX = visibleMinX + (touchX - paddingLeft) / chartWidth * (visibleMaxX - visibleMinX);
```
- 然后在可见数据范围内使用二分查找定位最近点。

**常见错误：**
- 缩放和平移时没有更新坐标映射，导致 tooltip 定位偏移。
- 仍然绘制所有数据点，没有做任何可见性裁剪。

---

### 第 7 题：大数据量下的降采样策略

**参考答案：**

直接绘制 10 万个点的问题：
- **CPU**：构建 10 万个点的 `Path` 和 `PathMeasure` 非常耗时。
- **GPU**：即使屏幕只有 1080 像素宽，GPU 仍需要处理 10 万个顶点的绘制命令，顶点着色器负载极高。
- **内存**：缓存 10 万个 `PointF` 对象需要数 MB 内存。

LTTB（Largest Triangle Three Buckets）降采样：
- 核心思想：将数据分成若干个 bucket，每个 bucket 中选择一个"代表性"点，使得该点与前一个已选点和后一个 bucket 的平均点构成的三角形面积最大。这样可以保留数据的峰值、谷值和拐点。
- 适用场景：需要保持视觉形状的科学数据、股票 K 线、传感器数据。
- 不适用场景：每个点都有独立标签或必须精确显示的场景。

降采样逻辑放置的层级：
- 推荐放在**独立的 DataProcessor / Renderer 层**，而不是 View 层或原始数据层。
- 原因：View 层不应关心数据算法；数据层不应关心屏幕像素宽度。独立的 Processor 层可以根据 `chartWidth` 和 `scaleX` 动态计算需要的采样点数，并执行降采样。

**常见错误：**
- 将降采样硬编码在 View 的 `onDraw()` 中，导致职责混乱。
- 使用简单的均匀采样（每 N 个点取一个），导致峰值和谷值丢失，折线形状严重失真。

---

### 第 8 题：带数据标签的柱状图 View

**参考答案代码骨架：**

```java
public class BarChartView extends View {
    private List<BarData> data = new ArrayList<>();
    private Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Paint axisPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float animationProgress = 0f;
    private ValueAnimator animator;

    public void setData(List<BarData> data) {
        this.data = new ArrayList<>(data);
        requestLayout();
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int minSize = (int) (120 * getResources().getDisplayMetrics().density);
        int w = resolveSize(minSize + getPaddingLeft() + getPaddingRight(), widthMeasureSpec);
        int h = resolveSize(minSize + getPaddingTop() + getPaddingBottom(), heightMeasureSpec);
        setMeasuredDimension(w, h);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float chartWidth = getWidth() - getPaddingLeft() - getPaddingRight();
        float chartHeight = getHeight() - getPaddingTop() - getPaddingBottom();
        float barWidth = chartWidth / data.size() * 0.6f;
        float gap = chartWidth / data.size() * 0.4f;
        float maxValue = getMaxValue();

        for (int i = 0; i < data.size(); i++) {
            BarData d = data.get(i);
            float left = getPaddingLeft() + i * (barWidth + gap) + gap / 2f;
            float barHeight = (d.value / maxValue) * chartHeight * animationProgress;
            float top = getPaddingTop() + chartHeight - barHeight;
            float right = left + barWidth;
            float bottom = getPaddingTop() + chartHeight;

            barPaint.setColor(d.color);
            canvas.drawRect(left, top, right, bottom, barPaint);

            // 数值标签
            String valueText = String.valueOf((int) d.value);
            canvas.drawText(valueText, (left + right) / 2f, top - 8f, labelPaint);

            // 类别名称
            canvas.drawText(d.category, (left + right) / 2f, bottom + labelPaint.getTextSize() + 8f, labelPaint);
        }
    }

    public void startAnimation() {
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(800);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.addUpdateListener(a -> {
            animationProgress = (float) a.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }
}
```

**核心思路分析：**
- 柱子宽度和间距根据数据数量和可用宽度动态计算。
- 入场动画通过 `animationProgress` 控制柱子高度从 0 增长到实际高度，只调用 `invalidate()`。
- `Paint` 对象在构造函数中初始化并缓存。

**常见错误：**
- 在 `onDraw()` 中 `new Paint()` 或 `new RectF()`。
- 没有处理 `padding`，导致柱子紧贴边缘。
- 动画使用 `requestLayout()` 驱动，导致性能问题。
