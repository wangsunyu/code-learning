# 第十一天 课后练习

## 1. MeasureSpec 解码与日志分析

编写一个工具类 `MeasureSpecLogger`，能够将任意 `MeasureSpec` 分解为 mode 和 size。然后创建一个自定义 `ViewGroup`，在其 `onMeasure()` 中打印自身接收到的 `MeasureSpec`，以及它为每个子视图生成的 `MeasureSpec`。将该 ViewGroup 分别放入 `LinearLayout`（垂直方向）、`ConstraintLayout` 和 `ScrollView` 中运行。请解释：为什么 `ScrollView` 在垂直方向上传递给子视图的 `MeasureSpec` 是 `UNSPECIFIED`？`ConstraintLayout` 为什么通常传递 `EXACTLY`？

## 2. 源码阅读：ViewRootImpl.performTraversals()

打开 AOSP `ViewRootImpl.java`，阅读 `performTraversals()` 方法。请绘制一张从 `relayoutWindow()` 到 `performMeasure()`、`performLayout()`、`performDraw()` 的流程图。图中需要标出 `mDirty` 是在哪里被使用的，以及 `scheduleTraversals()` 在什么情况下会被再次调用。结合源码解释：如果一次遍历中同时调用了 `requestLayout()` 和 `invalidate()`，框架是如何避免重复遍历的？

## 3. 自定义 View 实战：带 Padding 和 wrap_content 的圆角矩形

实现一个 `RoundedRectangleView`，要求：
- 绘制一个纯色圆角矩形；
- 正确处理 `padding`，绘制区域应在 padding 之内；
- 支持 `wrap_content`，此时默认最小尺寸为 120dp x 80dp；
- 在 `onSizeChanged()` 中缓存 `Path`，避免在 `onDraw()` 中重建；
- 编写对应的 `attrs.xml`，支持通过 XML 设置圆角半径和填充颜色。

## 4. Layout 与 Invalidate 的性能对比实验

创建一个自定义 View，包含一个可动画化的属性（如圆的半径）。实现两种动画路径：
- 路径 A：每帧改变半径值并调用 `invalidate()`；
- 路径 B：每帧改变半径值并调用 `requestLayout()`。

使用 Android Studio CPU Profiler 或 Systrace 对比两种路径的帧时间和 CPU 占用。请解释实验结果，并说明在什么场景下应该使用 `invalidate()`，在什么场景下必须使用 `requestLayout()`。

## 5. 自定义 ViewGroup：简化版 FlowLayout

实现一个 `SimpleFlowLayout`，将子视图从左到右排列，当一行放不下时自动换行。要求：
- 使用 `measureChildWithMargins()` 测量子视图，尊重 margin；
- 在 `onLayout()` 中为每个子视图分配正确的位置；
- 不支持使用任何内置的布局辅助类（如 `LinearLayout`、`FlexboxLayout`）；
- 支持 `padding` 和 `wrap_content`。

## 6. 设计分析题：RecyclerView 嵌套 ScrollView 的测量冲突

在实际开发中，将 `RecyclerView` 直接放入 `ScrollView` 中会导致 `RecyclerView` 一次性测量出所有子视图的高度，从而失去复用机制。请分析：
- 为什么 `ScrollView` 会导致 `RecyclerView` 的 `onMeasure()` 被调用两次（或更多次）？
- 如果必须在可滚动容器中使用 `RecyclerView`，有哪些替代方案（至少两种）？
- 从自定义 ViewGroup 的角度，如何设计一个能够支持嵌套 `RecyclerView` 且不破坏其复用机制的容器？

## 7. 场景思考题：复杂动画中的 requestLayout 优化

假设你正在开发一个图表组件，当用户切换数据系列时，图表的 Y 轴刻度标签宽度可能会发生变化，从而需要重新计算整个图表的布局。同时，折线的绘制路径也会变化。请设计一个策略，使得：
- Y 轴标签宽度变化时，只触发一次 `requestLayout()`；
- 折线的入场动画（从左到右绘制）只通过 `invalidate()` 驱动；
- 避免在动画过程中因为数据频繁更新而反复调用 `requestLayout()`。

## 8. 编码题：自适应文本大小的圆形进度条

编写一个自定义 View `CircleProgressTextView`，要求：
- 外观为一个圆环进度条，中间显示百分比文本；
- 圆环颜色、背景圆环颜色、文本颜色、圆环宽度均支持 XML 属性配置；
- 文本大小应自适应圆的内接矩形，确保文本不会超出圆的边界；
- 进度变化时只调用 `invalidate()`，不使用 `requestLayout()`；
- 提供 `setProgress(float progress)` 公共方法，progress 范围为 0.0f ~ 1.0f。
