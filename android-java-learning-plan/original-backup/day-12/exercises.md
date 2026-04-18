# 第十二天 课后练习

## 1. Canvas 变换实验

创建一个自定义 View，使用 `Canvas.save()`、`Canvas.rotate()`、`Canvas.scale()`、`Canvas.restore()` 绘制一个由多个几何图形组成的图案（如放射状的花朵或齿轮）。在其中至少一个图形上应用 `Matrix` 的 `setSkew()` 变换。使用 Systrace 或 Android Studio Profiler 验证该 View 的帧时间是否稳定在 16ms 以内。请说明 `save()` 与 `restore()` 的配对关系为什么必须一一对应。

## 2. Path 布尔运算实战

使用 `Path.op()` 计算两个重叠形状（例如一个圆形和一个旋转的矩形）的交集（`Path.Op.INTERSECT`）。将原始形状用低透明度（alpha=80）绘制，将交集结果用高透明度（alpha=255）绘制。请解释 `Path.Op.DIFFERENCE`、`Path.Op.UNION`、`Path.Op.XOR` 分别会产生什么效果，并讨论在什么场景下应该使用哪种操作。

## 3. 源码阅读：Choreographer.doFrame()

打开 AOSP `Choreographer.java`，阅读 `doFrame(long frameTimeNanos, int frame)` 方法。请用 300 字左右的篇幅，详细解释：
- VSYNC 信号是如何从 SurfaceFlinger 传递到 `Choreographer` 的？
- `CALLBACK_ANIMATION` 在回调队列中处于什么位置？为什么动画回调要在 `CALLBACK_TRAVERSAL` 之前执行？
- 如果一个动画回调的处理时间超过了帧间隔，框架会如何处理？对用户体验有什么影响？

## 4. 属性动画深度实践：HSV 颜色插值

实现一个自定义 `TypeEvaluator`，能够在 HSV 色彩空间中对颜色进行插值（而不是在 RGB 空间中直接插值，因为 RGB 插值会导致色相过渡不自然）。使用 `ObjectAnimator.ofObject()` 将一个 View 的背景色从红色平滑过渡到绿色，再过渡到蓝色。请结合源码解释：`ObjectAnimator.start()` → `ValueAnimator.doAnimationFrame()` → `TypeEvaluator.evaluate()` 的完整调用链路。

## 5. 硬件加速回退诊断与修复

创建一个自定义 View，使用 `Canvas.drawPicture()` 或带抗锯齿的 `Canvas.clipPath()` 绘制内容。运行 `adb shell dumpsys gfxinfo <package>`，观察 "View hierarchy" 输出中是否有 "SW"（Software）标记。请解释：
- 为什么这些操作会触发软件层回退？
- 如何重构代码以保持在硬件加速路径上？
- 如果必须使用软件层操作，如何最小化其对性能的影响？

## 6. 设计分析题：复杂图表的入场动画策略

你正在开发一个饼图组件，需要在数据加载完成后播放一个从 0° 到 360° 的展开动画。请设计动画方案，满足以下要求：
- 动画过程中饼图的扇区颜色、标签位置不能发生 measure/layout；
- 支持在动画播放过程中用户点击某个扇区，高亮该扇区（如向外偏移）；
- 动画被取消或中断时，饼图应停留在当前进度，而不是跳变到 0% 或 100%；
- 请说明你会使用哪些属性动画 API，以及如何在 `onDraw()` 中根据动画进度计算每个扇区的绘制角度。

## 7. 场景思考题：Matrix 在图片编辑中的应用

假设你正在开发一个图片编辑器，支持用户对图片进行缩放、旋转、平移操作。用户可能先放大图片，再旋转 90°，然后再平移。请分析：
- 如果使用 `Matrix.postScale()` + `Matrix.postRotate()` + `Matrix.postTranslate()`，最终的变换结果是否符合用户的直观预期？为什么？
- 如果用户双指捏合缩放时，要求以双指中心点为缩放中心，应该如何设置 `Matrix.setScale()` 的参数？
- 当用户完成编辑后，你如何将当前的 `Matrix` 变换应用到原始 `Bitmap` 上以生成最终输出？

## 8. 编码题：路径描边动画 View

编写一个自定义 View `PathTraceView`，要求：
- 接收一个 `Path` 对象作为输入；
- 支持播放"路径逐渐描绘出来"的动画效果（类似手写签名动画）；
- 动画仅通过 `invalidate()` 驱动，不使用 `requestLayout()`；
- 提供 `setPath(Path path)` 和 `startTraceAnimation(long duration)` 公共方法；
- 在 `onDetachedFromWindow()` 中正确取消动画并释放资源。
