# 第十四天：周末项目 — 自定义折线图 View（支持动画、多数据系列、触摸 tooltip）

## 学习目标

- 综合运用自定义 View 的测量、绘制、动画和触摸处理知识，完成一个生产级别的图表组件。
- 掌握多数据系列的管理、坐标映射、路径缓存以及动画进度的控制。
- 理解高性能自定义组件的 API 设计原则，包括状态管理、内存优化和线程安全。
- 通过完整的项目实践，巩固前五天（Day 09 ~ Day 13）所学的 Activity 生命周期、Service、View 绘制、动画和事件分发知识。

## 核心概念

### 一、项目架构与数据模型

一个生产级别的自定义图表组件，首先需要清晰的数据模型和职责分离：

- **DataSeries**：描述一个数据系列，包含数据点列表（`List<DataPoint>`）、系列名称、线条颜色、线条宽度、是否显示数据点等属性。数据点应使用不可变对象或防御性拷贝，防止外部修改破坏内部缓存。
- **DataPoint**：描述单个数据点，通常包含 `x` 和 `y` 两个浮点数值。如果支持时间轴，x 可以是时间戳；如果支持分类轴，x 可以是索引或字符串。
- **LineChartView**：核心自定义 View，负责测量、布局（无子视图时主要是自身尺寸计算）、绘制和触摸交互。它持有 `List<DataSeries>` 和坐标映射参数（minX, maxX, minY, maxY）。

API 设计建议：
```java
public class LineChartView extends View {
    public void setData(List<DataSeries> data);
    public void setAxisBounds(float minX, float maxX, float minY, float maxY);
    public void animateChart();
    public void clearData();
}
```

### 二、坐标映射：数据空间到屏幕空间

折线图的核心是将抽象的数据坐标转换为屏幕上的像素坐标。假设绘图区域（排除 padding）的宽为 `chartWidth`，高为 `chartHeight`，则映射公式为：

```java
float sx = paddingLeft + (x - minX) / (maxX - minX) * chartWidth;
float sy = paddingTop + chartHeight - (y - minY) / (maxY - minY) * chartHeight;
```

注意 y 轴是向下增长的，因此需要用 `chartHeight - ...` 进行翻转。所有数据点在 `onSizeChanged()` 或 `setData()` 时应预先计算并缓存屏幕坐标，避免在 `onDraw()` 中重复进行浮点运算。

### 三、路径缓存与动画策略

为了性能，`Path` 对象应在数据变化时创建一次，然后在 `onDraw()` 中复用。但动画要求路径是"逐渐绘制"的，这可以通过两种方式实现：

1. **按数据点裁剪**：根据动画进度 `progress`（0f ~ 1f），只绘制 x 坐标小于 `minX + (maxX - minX) * progress` 的数据点之间的线段。这种方式简单，但不够平滑（进度跳跃时可能跳过某些点）。
2. **PathMeasure 分段**：使用 `PathMeasure.getSegment(0, pathLength * progress, dstPath, true)` 提取路径的一部分。这种方式平滑且精确，但 `PathMeasure` 不支持多条独立路径（每个系列需要独立的 `PathMeasure`）。

对于多数据系列，推荐为每个系列维护独立的 `Path` 和 `PathMeasure`，在 `onDraw()` 中根据统一的 `progress` 分别提取并绘制。

### 四、触摸交互与 tooltip 定位

触摸交互的核心是"找到离触摸点最近的数据点"：

1. 在 `onTouchEvent()` 的 `ACTION_DOWN` 和 `ACTION_MOVE` 中，将触摸的屏幕 x 坐标反映射回数据空间（或直接在屏幕空间比较）。
2. 遍历所有系列的屏幕坐标点，找到 x 方向距离最小的点。
3. 记录该点的系列索引和数据点索引。
4. 调用 `invalidate()` 触发重绘，在 `onDraw()` 中绘制 tooltip（高亮圆点 + 文本标签）。

为了提升性能，可以使用二分查找代替线性遍历，尤其是当数据点数量很大时（如 >1000 个点）。

Tooltip 的绘制需要注意文本对齐和边界裁剪：
- 使用 `Paint.getTextBounds()` 计算文本宽度和高度。
- 如果 tooltip 靠近视图边缘，应自动调整位置（如从上方显示改为下方显示），避免文本被裁剪。

### 五、性能优化与最佳实践

- **对象缓存**：`Paint`、`Path`、`PathMeasure`、`RectF`、`PointF` 都应作为实例字段缓存。
- **避免在 onDraw() 中分配对象**：包括 `new Paint()`、`new Path()`、`new String()`（字符串拼接应使用 `StringBuilder` 或预格式化）。
- **使用 StaticLayout 或缓存文本位图**：如果轴标签较多，可以考虑使用 `StaticLayout` 预渲染文本，或者将轴标签缓存为 Bitmap。
- **局部重绘**：如果只有 tooltip 位置变化，可以尝试使用 `invalidate(Rect)` 只重绘 tooltip 区域。但在复杂场景下，直接 `invalidate()` 通常更简单且不易出错。
- **线程安全**：`setData()` 必须在主线程调用。如果数据在后台线程生成，应通过 `post()` 或 `runOnUiThread()` 切回主线程后再调用。

## 源码分析

### 一、LineChartView 的 onMeasure() 设计

```java
@Override
protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
    int minWidth = (int) (200 * getResources().getDisplayMetrics().density);
    int minHeight = (int) (150 * getResources().getDisplayMetrics().density);
    int w = resolveSize(minWidth + getPaddingLeft() + getPaddingRight(), widthMeasureSpec);
    int h = resolveSize(minHeight + getPaddingTop() + getPaddingBottom(), heightMeasureSpec);
    setMeasuredDimension(w, h);
}
```

这里的关键是：当 XML 中使用 `wrap_content` 时，`resolveSize()` 会返回 `minWidth` / `minHeight`；当使用 `match_parent` 或固定尺寸时，会返回父视图给定的尺寸。padding 被加到最小尺寸上，确保绘制区域不会为 0。

### 二、坐标预计算与 Path 构建

```java
private void buildPaths() {
    paths.clear();
    pathMeasures.clear();
    for (DataSeries series : data) {
        Path path = new Path();
        List<PointF> points = series.getScreenPoints();
        if (points.size() > 0) {
            path.moveTo(points.get(0).x, points.get(0).y);
            for (int i = 1; i < points.size(); i++) {
                path.lineTo(points.get(i).x, points.get(i).y);
            }
        }
        paths.add(path);
        pathMeasures.add(new PathMeasure(path, false));
    }
}
```

这段代码在 `setData()` 或 `onSizeChanged()` 时调用一次，将每个系列的屏幕坐标点连接成 `Path`，并创建对应的 `PathMeasure`。

### 三、动画驱动的 onDraw()

```java
@Override
protected void onDraw(Canvas canvas) {
    // 1. 绘制坐标轴
    drawAxes(canvas);
    // 2. 根据动画进度绘制每个系列
    for (int i = 0; i < paths.size(); i++) {
        PathMeasure pm = pathMeasures.get(i);
        float length = pm.getLength();
        Path dst = new Path(); // 注意：这里为了简化示例在 onDraw 中 new Path，生产代码应缓存
        pm.getSegment(0, length * animationProgress, dst, true);
        canvas.drawPath(dst, seriesPaints.get(i));
    }
    // 3. 绘制 tooltip
    if (highlightedPoint != null) {
        drawTooltip(canvas, highlightedPoint);
    }
}
```

**生产优化**：`dst` Path 不应在 `onDraw()` 中创建。可以为每个系列预分配一个 `Path` 字段，在 `onDraw()` 中先 `reset()` 再 `getSegment()`。

### 四、触摸事件中的最近点查找

```java
private void findNearestPoint(float touchX) {
    float minDistance = Float.MAX_VALUE;
    for (int s = 0; s < data.size(); s++) {
        List<PointF> points = data.get(s).getScreenPoints();
        for (int i = 0; i < points.size(); i++) {
            float dx = Math.abs(points.get(i).x - touchX);
            if (dx < minDistance) {
                minDistance = dx;
                highlightedSeries = s;
                highlightedIndex = i;
            }
        }
    }
}
```

对于大数据量场景，可以改为二分查找：由于数据点按 x 坐标有序排列，可以使用 `Collections.binarySearch()` 或自定义二分查找快速定位最近的点。

## 最佳实践

1. **数据模型使用不可变对象或防御性拷贝**：防止外部代码在动画播放过程中修改数据，导致路径缓存与实际数据不一致。
2. **在 onSizeChanged() 中重新计算坐标和路径**：当视图尺寸变化时（如旋转屏幕、分屏模式），必须重新执行坐标映射和 Path 构建。
3. **动画使用 ValueAnimator 驱动，只调用 invalidate()**： entrance 动画不应触发 measure 或 layout，确保 60fps 流畅度。
4. **Tooltip 文本使用 Paint.getTextBounds() 计算尺寸并做边界保护**：避免文本绘制到视图边界之外被裁剪。
5. **提供 clearData() 或 reset() 方法释放内存**：在 View 被移除或数据不再需要时，主动清空 `Path`、`PathMeasure` 和数据列表，帮助 GC 回收内存。
6. **XML 属性支持颜色和动画时长配置**：通过 `attrs.xml` 定义可配置属性，提升组件的复用性和可定制性。
7. **触摸交互中处理 ACTION_CANCEL**：当父视图拦截事件或系统弹窗出现时，应清除 tooltip 高亮状态，避免"卡死"的 tooltip 留在屏幕上。
8. **多系列时使用不同的 Paint 实例**：虽然 Paint 对象可以复用，但多系列通常有不同的颜色，可以为每个系列维护独立的 Paint，避免每帧频繁 `setColor()`。

## 常见坑点

1. **在 onDraw() 中重建 Path 导致 GC 抖动**：尤其是 `PathMeasure.getSegment()` 需要一个临时的 `Path` 来接收结果，如果在 `onDraw()` 中 `new Path()`，每帧都会触发对象分配。
2. **忘记处理 ACTION_CANCEL，导致 tooltip 卡死**：用户手指滑出视图边界或父视图拦截事件时，如果不处理 `ACTION_CANCEL`，tooltip 会永远停留在最后一个位置。
3. **wrap_content 时没有默认最小尺寸，导致视图折叠为 0**：自定义 View 的 `onMeasure()` 必须处理 `AT_MOST` 和 `UNSPECIFIED` 模式，返回合理的默认尺寸。
4. **动画使用 requestLayout() 驱动**： entrance 动画如果每帧都调用 `requestLayout()`，会导致 measure + layout + draw 的完整流程，帧率会严重下降。
5. **坐标映射时忽略 padding**：如果 `paddingLeft` / `paddingTop` 没有参与映射计算，绘制内容会紧贴视图边缘，与 XML 中设置的 padding 不一致。
6. **数据点过多时线性查找最近点导致主线程卡顿**：当数据系列很长时（如股票分时图有数千个点），`O(n)` 的查找会阻塞主线程。应使用二分查找或空间索引优化。
7. **setData() 在后台线程调用导致并发问题**：Android 的 View 系统是单线程的，所有与 View 状态相关的操作都应在主线程执行。
8. **PathMeasure.getSegment() 对空路径返回 false**：如果某个系列的数据点为空或只有一个点，`PathMeasure.getLength()` 为 0，此时 `getSegment()` 不会向 dst Path 写入任何内容，需要提前判断。

## 知识延伸

- **MPAndroidChart 的设计借鉴**：MPAndroidChart 是 Android 上最流行的图表库之一。它的核心设计包括 `DataSet`（数据系列）、`Renderer`（绘制器）、`ViewPortHandler`（视口管理）和 `Transformer`（坐标变换）。学习它的源码可以进一步理解如何将大型自定义 View 拆分为多个职责单一的对象。
- **SurfaceView 与 TextureView 的图表渲染**：对于需要极高刷新率的实时图表（如心电图、股票 K 线），可以考虑使用 `SurfaceView` 或 `TextureView` 在独立线程中渲染，绕过主线程的 Choreographer 限制。
- **Compose Canvas 的图表实现**：Jetpack Compose 提供了 `Canvas` Composable 和 `DrawScope`，其底层仍然是 Android 的 Skia/RenderThread。掌握 View 系统的 Canvas/Paint/Path 知识后，迁移到 Compose 的 `drawLine()`、`drawPath()` 等 API 非常容易。
- **数据降采样（Data Decimation）**：当数据点数量远超屏幕像素宽度时（如 10 万个点绘制在 1080px 宽的屏幕上），直接绘制所有点既浪费 CPU 又无法提升视觉效果。可以使用 LTTB（Largest Triangle Three Buckets）等降采样算法，在保持视觉形状的同时大幅减少绘制点数。
- **手势缩放与平移**：在折线图中添加双指缩放和单指平移是常见需求。这可以通过 `GestureDetector` 和 `ScaleGestureDetector` 实现，并在 `onDraw()` 中根据当前的 `scaleX`、`translateX` 动态调整坐标映射和裁剪区域。
