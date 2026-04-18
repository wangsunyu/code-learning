# 第十四天 课后练习

## 1. 完成折线图 View 的核心实现

实现 `LineChartView`，满足以下全部功能需求：
- 支持至少两个数据系列，每个系列可配置独立的线条颜色、线条宽度和点标记样式；
- 绘制 X 轴和 Y 轴，支持通过代码配置轴的最小/最大值（`setAxisBounds`）；
- 绘制折线连接数据点，使用 `Path` 和 `Canvas.drawPath()`；
- 实现从左到右的入场动画（1 秒内线条逐渐展开），使用 `ValueAnimator` 驱动；
- 支持触摸显示 tooltip：当用户触摸图表时，找到离触摸点 X 坐标最近的数据点，绘制高亮圆点和文本标签；
- 正确处理 `padding` 和 `wrap_content`（默认最小尺寸 200dp x 150dp）；
- 所有 `Paint`、`Path`、`PathMeasure` 对象必须缓存，禁止在 `onDraw()` 中新建对象。

## 2. API 设计文档

为你的 `LineChartView` 撰写一份 300 字左右的设计文档，内容包含：
- 为什么选择 `List<DataSeries>` 作为数据输入模型？它的优缺点是什么？
- 你如何处理无效输入（如空列表、数据点数量不一致、包含 `NaN` 或 `Infinity` 的值）？
- 你的组件是否线程安全？对调用者有什么约束（如必须在主线程调用 `setData`）？
- 如果未来需要支持实时数据流（每秒追加新数据点），当前的架构需要做哪些调整？

## 3. 性能审计与优化

使用 Android Studio CPU Profiler 和 Systrace 对你的 `LineChartView` 进行性能测试，测试场景包括：
- 播放入场动画时的帧时间；
- 用户手指在图表上快速滑动以移动 tooltip 时的帧时间。

请提交测试截图或日志，并分析：
- 是否出现了掉帧？如果出现了，根因是什么？
- 你采取了哪些优化措施（如对象缓存、二分查找、局部重绘）？优化前后的数据对比如何？

## 4. 源码阅读：View.onTouchEvent() 与 ViewGroup.dispatchTouchEvent()

阅读 AOSP `View.java` 的 `onTouchEvent()` 和 `ViewGroup.java` 的 `dispatchTouchEvent()`（Android 14.0 源码），回答以下问题：
- 为什么一个 View 必须在 `onTouchEvent(ACTION_DOWN)` 中返回 `true`，才能收到后续的 `ACTION_MOVE` 事件？请引用源码中的具体逻辑。
- 在 `ViewGroup.dispatchTouchEvent()` 中，当父视图决定拦截 `ACTION_MOVE` 时，`mFirstTouchTarget` 会发生什么变化？子视图会收到什么事件？

## 5. Tooltip 平滑吸附动画

扩展你的 `LineChartView`，实现以下交互增强：
- 当用户抬起手指（`ACTION_UP`）时，tooltip 不是立即消失，而是平滑动画到最近的数据点位置；
- 动画过程中如果用户再次触摸图表，应能立即中断当前动画并响应新的触摸；
- 动画仅通过 `invalidate()` 驱动，不使用 `requestLayout()`。

## 6. 设计分析题：支持双指缩放与平移

假设你需要为 `LineChartView` 添加手势缩放（双指）和平移（单指）功能。请分析：
- 如何在 `onDraw()` 中根据当前的缩放比例 `scaleX` 和平移偏移 `translateX` 调整数据点到屏幕坐标的映射？
- 当用户放大到只显示部分数据时，如何优化绘制性能，避免绘制不可见区域的数据点和路径？
- 缩放和平移状态下，tooltip 的最近点查找逻辑需要做哪些调整？

## 7. 场景思考题：大数据量下的降采样策略

你的折线图需要显示 10 万个数据点，而屏幕宽度只有 1080 像素。请分析：
- 直接绘制 10 万个点会有什么问题（CPU、GPU、内存）？
- 介绍一种降采样算法（如 LTTB 或简单的均匀采样），说明它的核心思想和适用场景；
- 在你的 `LineChartView` 中，你会将降采样逻辑放在哪一层（数据层、View 层、还是独立的 Renderer 层）？为什么？

## 8. 编码题：带数据标签的柱状图 View

基于今天所学的自定义 View 知识，编写一个 `BarChartView`，要求：
- 接收 `List<BarData>`，每个数据包含类别名称和数值；
- 绘制一组垂直柱状图，柱子宽度自适应可用空间；
- 在柱子顶部绘制数值标签，在 X 轴下方绘制类别名称；
- 支持柱子从底部向上生长的入场动画；
- 正确处理 `padding` 和 `wrap_content`；
- 所有 Paint 和 Path 对象缓存，不在 `onDraw()` 中新建对象。
