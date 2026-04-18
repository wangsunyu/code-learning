# 第十二天作业批改与参考答案

## 评分维度（满分 100）

| 维度 | 权重 | 评分标准 |
|------|------|----------|
| Canvas 变换实验 | 15% | `save`/`restore` 使用正确，Skew 变换应用到位；帧时间分析合理；配对关系解释准确。 |
| Path 布尔运算 | 15% | 四种 `Path.Op` 的效果解释正确，场景讨论有深度。 |
| Choreographer 源码 | 15% | VSYNC 传递链路描述准确；动画回调位置及原因解释清晰；丢帧处理机制正确。 |
| HSV 颜色插值 | 15% | `TypeEvaluator` 实现正确；从 `start()` 到 `evaluate()` 的源码链路描述完整。 |
| 硬件加速回退 | 15% | 回退原因解释到位；修复方案切实可行；性能影响最小化策略合理。 |
| 设计与场景题 | 25% | 饼图动画策略合理；Matrix 分析深入；PathTraceView 代码健壮且符合要求。 |

---

## 逐题讲解

### 第 1 题：Canvas 变换实验

**参考答案：**

`Canvas.save()` 会将当前的变换矩阵（Matrix）和裁剪区域（Clip）压入一个栈中。后续的 `rotate()`、`scale()`、`translate()`、`skew()` 等操作只会影响栈顶的状态。`Canvas.restore()` 则将栈顶状态弹出，恢复到 `save()` 之前的矩阵和裁剪区域。如果 `restore()` 次数多于 `save()`，会抛出 `IllegalStateException`（"Underflow in restore"）；如果 `save()` 后没有对应的 `restore()`，会导致后续绘制使用错误的变换状态，产生不可预期的视觉结果。

在自定义 View 的 `onDraw()` 中，建议对每个需要独立变换的图形采用 `save() → transform → draw → restore` 的模式，这样可以确保各个图形之间互不干扰。

**核心思路分析：**
- Canvas 的状态栈是后进先出（LIFO）的，必须严格配对。
- 复杂的变换组合应优先考虑 `Matrix`，因为它可以在 `onSizeChanged()` 中预计算，减少 `onDraw()` 中的状态切换开销。

**常见错误：**
- `save()` 和 `restore()` 没有一一对应，导致后续图形的变换矩阵混乱。
- 在 `onDraw()` 中创建 `Matrix` 对象，而不是作为字段缓存。

---

### 第 2 题：Path 布尔运算

**参考答案：**

- `Path.Op.INTERSECT`：保留两个路径的交集部分（重叠区域）。
- `Path.Op.DIFFERENCE`：保留第一个路径中不属于第二个路径的部分（从第一个路径中"挖去"第二个路径）。
- `Path.Op.UNION`：保留两个路径的并集（合并后的整体轮廓）。
- `Path.Op.XOR`：保留两个路径的对称差集（即只属于其中一个路径的部分，去掉交集）。

**适用场景：**
- `INTERSECT`：实现图形的重叠高亮、 spotlight 效果、裁剪遮罩。
- `DIFFERENCE`：实现镂空效果（如从矩形中挖去一个圆形孔洞）。
- `UNION`：将多个简单图形合并为一个复杂图形，用于统一填充或描边。
- `XOR`：实现非重叠区域的合并，常用于布尔建模工具。

**核心思路分析：**
- `Path.op()` 的底层由 Skia 的 `SkPathOp` 实现，算法复杂度较高，不适合在动画的每帧中调用。应在数据或尺寸变化时计算一次并缓存结果。

**常见错误：**
- 在 `onDraw()` 中动态调用 `Path.op()`，导致每帧都进行复杂的几何运算，帧率暴跌。
- 使用未闭合的路径进行布尔运算，结果可能为空或不符合预期。

---

### 第 3 题：Choreographer.doFrame()

**参考答案：**

VSYNC 信号由显示硬件产生，经过 SurfaceFlinger 调度后，通过 `DisplayEventReceiver`（一个 JNI 封装）传递到应用进程。`DisplayEventReceiver` 在 native 层通过 `Looper` 监听文件描述符，当 VSYNC 到来时，向主线程消息队列投递一个消息，最终调用 `Choreographer.doFrame()`。

`CALLBACK_ANIMATION` 在回调队列中位于 `CALLBACK_INPUT` 之后、`CALLBACK_TRAVERSAL` 之前。这样设计的目的是：动画可以在视图遍历（measure/layout/draw）之前更新视图的属性（如 `translationX`、`alpha`），确保这些变化能够在同一帧的绘制中立即生效。如果动画回调放在遍历之后，动画的更新就会延迟到下一帧，导致视觉上的"滞后一帧"问题。

如果动画回调的处理时间超过了帧间隔（如 16.6ms），`Choreographer` 会错过下一个 VSYNC 信号。框架会记录跳过的帧数（"Skipped X frames!"），动画在该帧不会更新，视觉上表现为卡顿或跳帧。如果这种情况频繁发生，用户体验会明显下降。

**核心思路分析：**
- `Choreographer` 的回调顺序是经过精心设计的，反映了 Android 渲染管线的数据依赖关系：输入 → 动画 → 遍历 → 绘制。
- 丢帧的本质是 CPU 无法在 VSYNC 间隔内完成所有回调处理，导致错过下一个信号。

**常见错误：**
- 认为 `Choreographer` 会主动"补帧"或加速回调，实际上它只能严格按 VSYNC 节拍执行。
- 混淆 `CALLBACK_ANIMATION` 与 `CALLBACK_TRAVERSAL` 的先后顺序及其设计原因。

---

### 第 4 题：HSV 颜色插值

**参考答案代码骨架：**

```java
public class HsvColorEvaluator implements TypeEvaluator<Integer> {
    private final float[] startHsv = new float[3];
    private final float[] endHsv = new float[3];
    private final float[] outHsv = new float[3];

    @Override
    public Integer evaluate(float fraction, Integer startValue, Integer endValue) {
        Color.colorToHSV(startValue, startHsv);
        Color.colorToHSV(endValue, endHsv);
        outHsv[0] = startHsv[0] + (endHsv[0] - startHsv[0]) * fraction;
        outHsv[1] = startHsv[1] + (endHsv[1] - startHsv[1]) * fraction;
        outHsv[2] = startHsv[2] + (endHsv[2] - startHsv[2]) * fraction;
        return Color.HSVToColor(outHsv);
    }
}
```

**源码调用链路：**
1. `ObjectAnimator.start()` → 调用 `ValueAnimator.start()`
2. `ValueAnimator.start()` → `AnimationHandler.addAnimationFrameCallback(this, ...)`
3. `Choreographer.doFrame()` → 调用 `ValueAnimator.doAnimationFrame(frameTime)`
4. `doAnimationFrame()` → `animateValue(fraction)`
5. `animateValue()` → `PropertyValuesHolder.calculateValue(fraction)`
6. `calculateValue()` → `mEvaluator.evaluate(fraction, startValue, endValue)`
7. 返回值通过反射调用目标对象的 setter（如 `view.setBackgroundColor(color)`）

**核心思路分析：**
- RGB 插值是在红、绿、蓝三个通道上独立线性插值，这会导致中间色偏灰或偏棕（如红到绿会经过黄色）。HSV 插值在色相环上进行，过渡更加自然。
- `ObjectAnimator` 通过 `PropertyValuesHolder` 缓存了 setter 方法的反射对象，因此每帧更新时反射开销很小。

**常见错误：**
- 在 `evaluate()` 中每次都 `new float[3]`，造成不必要的对象分配。
- 混淆 `TypeEvaluator` 与 `Interpolator` 的职责，前者负责值的插值计算，后者负责时间进度的曲线变换。

---

### 第 5 题：硬件加速回退诊断与修复

**参考答案：**

`Canvas.drawPicture()` 会触发软件层回退，因为硬件加速的 DisplayList 无法直接记录 `Picture` 对象中的矢量绘制命令（`Picture` 是一种自包含的绘制指令序列，与 DisplayList 的格式不兼容）。带抗锯齿的 `Canvas.clipPath()` 也会触发回退，因为早期的 GPU 驱动不支持在硬件层上执行带抗锯齿的路径裁剪。

**修复方案：**
- 将 `Picture` 的内容转换为 `VectorDrawable`，或在初始化时将其绘制到一个 `Bitmap` 上，然后在 `onDraw()` 中绘制该 Bitmap。
- 对于 `clipPath()`，如果不需要抗锯齿，可以关闭抗锯齿（但效果可能不佳）；更好的方案是使用 `clipOutRect()` 组合或 `Path.op()` 预计算裁剪后的路径。

**最小化性能影响：**
- 如果必须使用软件层操作，可以将该 View 的 `layerType` 设为 `LAYER_TYPE_SOFTWARE`，这样系统会明确知道该 View 使用软件层，不会尝试硬件加速，避免了反复的层切换开销。
- 尽量缩小使用软件层的 View 的范围，不要将整个 Activity 或大的容器设为软件层。

**常见错误：**
- 发现回退后没有采取任何措施，认为"能用就行"，忽略了在低端设备上的性能影响。
- 将整个 Activity 的窗口设为软件层（`android:hardwareAccelerated="false"`），导致所有 View 都失去硬件加速。

---

### 第 6 题：复杂图表的入场动画策略

**参考答案设计：**

1. **动画属性**：使用 `ValueAnimator` 驱动一个 `float sweepAngle`（0° ~ 360°）。该属性只影响绘制，不影响尺寸，因此每帧只调用 `invalidate()`。
2. **扇区绘制**：在 `onDraw()` 中，遍历每个扇区数据，计算其起始角度和结束角度。如果扇区的结束角度小于 `sweepAngle`，则完整绘制；如果部分覆盖，则只绘制覆盖的部分。
3. **点击高亮**：在 `onTouchEvent()` 中计算触摸点对应的角度，确定点击的扇区索引。高亮效果通过改变该扇区的 `Matrix` 变换（向外平移）实现，同样只调用 `invalidate()`。
4. **动画中断**：使用 `ValueAnimator.pause()` 或记录当前进度值。如果动画被取消，将 `sweepAngle` 设为当前值，不重置为 0。`ValueAnimator` 的 `AnimatorListenerAdapter.onAnimationCancel()` 可以获取当前进度。
5. **避免 layout**：所有动画和交互效果都通过 Canvas 变换或 Path 裁剪实现，绝不修改 `LayoutParams` 或调用 `requestLayout()`。

**常见错误：**
- 在动画过程中修改扇区的 `LayoutParams` 或调用 `requestLayout()`，导致每帧都执行 measure/layout。
- 动画取消后直接重置 `sweepAngle` 为 0，导致视觉跳变。

---

### 第 7 题：Matrix 在图片编辑中的应用

**参考答案：**

使用 `Matrix.postScale()` + `Matrix.postRotate()` + `Matrix.postTranslate()` 的结果是否符合预期，取决于操作的顺序。`postXxx()` 表示"在当前矩阵之后乘上"，即后执行的变换。如果代码顺序是 `postScale() → postRotate() → postTranslate()`，实际执行顺序是：先缩放、再旋转、最后平移。这通常符合用户的直观预期：用户先看到图片被放大，然后围绕中心旋转，最后再移动到某个位置。

双指捏合以双指中心点为缩放中心的实现：
```java
matrix.postScale(scaleFactor, scaleFactor, focusX, focusY);
```
其中 `focusX` 和 `focusY` 是双指中心点的坐标。`postScale(sx, sy, px, py)` 的内部实现是：先将坐标系平移到 `(px, py)`，执行缩放，再平移回去。

生成最终输出的 Bitmap：
```java
Bitmap output = Bitmap.createBitmap(source, 0, 0, source.getWidth(), source.getHeight(), matrix, true);
```
这会将 matrix 应用到原始 Bitmap 上，生成一个新的、已经变换后的 Bitmap。

**常见错误：**
- 混淆 `preXxx()` 和 `postXxx()` 的语义，导致变换顺序与预期相反。
- 双指缩放时以原点 `(0, 0)` 为中心，导致图片在缩放时偏离手指中心，用户体验很差。
- 使用 `canvas.drawBitmap(bitmap, matrix, paint)` 来"生成"最终 Bitmap，这只是在 Canvas 上绘制，并没有创建一个新的 Bitmap 对象。

---

### 第 8 题：路径描边动画 View

**参考答案代码骨架：**

```java
public class PathTraceView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private PathMeasure pathMeasure;
    private ValueAnimator animator;
    private float pathLength;
    private final Path drawPath = new Path();

    public PathTraceView(Context context, AttributeSet attrs) {
        super(context, attrs);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(8f);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setColor(Color.BLACK);
    }

    public void setPath(Path p) {
        this.path.set(p);
        this.pathMeasure = new PathMeasure(path, false);
        this.pathLength = pathMeasure.getLength();
        invalidate();
    }

    public void startTraceAnimation(long duration) {
        if (pathMeasure == null || pathLength == 0) return;
        if (animator != null && animator.isRunning()) animator.cancel();
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(duration);
        animator.addUpdateListener(animation -> {
            float fraction = (float) animation.getAnimatedValue();
            pathMeasure.getSegment(0f, pathLength * fraction, drawPath, true);
            invalidate();
        });
        animator.start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        canvas.drawPath(drawPath, paint);
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (animator != null) {
            animator.cancel();
            animator = null;
        }
    }
}
```

**核心思路分析：**
- `PathMeasure.getSegment(startD, stopD, dst, true)` 可以提取路径的一部分。`startD=0`、`stopD=pathLength * fraction` 实现了"逐渐描绘"的效果。
- `onDetachedFromWindow()` 中取消动画是防止内存泄漏的关键。
- 动画仅通过 `invalidate()` 驱动，符合性能最佳实践。

**常见错误：**
- 在 `onDraw()` 中动态创建 `PathMeasure` 或 `Path` 对象。
- 忘记处理 `PathMeasure.getSegment()` 对空路径返回 false 的情况。
- 没有在 `onDetachedFromWindow()` 中取消动画，导致 View 被移除后动画仍在运行。
