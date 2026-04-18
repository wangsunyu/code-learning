# 第十二天：自定义 View 进阶 — Canvas/Paint/Path/Matrix，属性动画底层原理

## 学习目标

- 全面掌握 Android 2D 绘图工具包：Canvas 的图层管理、Paint 的滤镜与效果、Path 的布尔运算、Matrix 的变换矩阵。
- 深入理解硬件加速对绘制操作的影响，以及如何诊断和规避不支持的操作。
- 阅读属性动画框架的源码，理解 ValueAnimator、ObjectAnimator、Choreographer 的协作机制。
- 掌握 RenderThread 与 DisplayList 的基本原理，建立从 Java 层动画到屏幕像素的完整链路认知。

## 核心概念

### 一、Canvas：绘制的舞台与图层管理

Canvas 本身不是位图，而是一个绘制命令的封装器。在软件渲染模式下，它包装了 Skia 的 `SkCanvas`；在硬件加速模式下，它包装了 `DisplayListCanvas`（或 `RecordingCanvas`），用于将绘制命令记录到 DisplayList 中，供 `RenderThread` 回放。

Canvas 提供了丰富的状态管理 API：
- `save()` / `restore()`：保存和恢复 Canvas 的当前变换矩阵和裁剪区域。嵌套使用时必须一一对应。
- `saveLayer()`：保存当前状态并创建一个新的离屏缓冲区（layer）。所有后续绘制操作都在这个 layer 上进行，直到调用 `restore()`。`saveLayer()` 开销较大，应谨慎使用。
- `clipRect()` / `clipPath()` / `clipOutRect()`：设置裁剪区域，超出区域的内容不会被绘制。
- `translate()` / `rotate()` / `scale()` / `skew()` / `concat(Matrix)`：对 Canvas 的变换矩阵进行操作。变换是累积的，顺序非常重要（矩阵乘法不满足交换律）。

在硬件加速下，某些 Canvas 操作不被原生支持（如带抗锯齿的 `clipPath()`、`drawVertices()` 配合特定 Shader），系统会自动将该 View 回退到软件层绘制，或者抛出警告。可以通过 `Canvas.isHardwareAccelerated()` 检查当前是否处于硬件加速模式。

### 二、Paint：绘制状态的集大成者

Paint 控制了绘制的视觉表现，是一个高度状态化的对象。关键属性包括：
- **Color / Style / StrokeWidth**：基础颜色、填充/描边模式、描边宽度。
- **Shader**：着色器，包括 `LinearGradient`（线性渐变）、`RadialGradient`（径向渐变）、`SweepGradient`（扫描渐变）、`BitmapShader`（位图平铺）。
- **Xfermode / BlendMode**：控制源像素与目标像素的混合方式。经典的 `PorterDuff.Mode` 提供了 16 种混合规则（如 SRC_IN、DST_IN、CLEAR、OVERLAY）。
- **MaskFilter**：滤镜效果，如 `BlurMaskFilter`（模糊阴影）。注意：部分 MaskFilter 在硬件加速下不被支持。
- **PathEffect**：路径效果，如 `CornerPathEffect`（圆角路径）、`DashPathEffect`（虚线）、`PathDashPathEffect`（自定义图案虚线）。
- **FilterBitmap**：控制位图缩放时是否使用双线性过滤。绘制未缩放的位图时建议关闭以节省性能；绘制缩放的位图时必须开启以避免锯齿。

由于 Paint 是状态化的，在 `onDraw()` 中频繁修改 Paint 属性（如 `setColor()`）是允许的，但创建新的 Paint 对象是绝对禁止的。

### 三、Path：矢量几何的容器与操作

Path 是 Android 2D 绘图中描述复杂矢量图形的核心类。它支持：
- **基本图形**：`addRect()`、`addOval()`、`addCircle()`、`addArc()`、`addRoundRect()`。
- **贝塞尔曲线**：`quadTo()`（二次贝塞尔）、`cubicTo()`（三次贝塞尔）。
- **布尔运算**：`op(Path, Path.Op)` 支持 `DIFFERENCE`（差集）、`INTERSECT`（交集）、`UNION`（并集）、`XOR`（异或）、`REVERSE_DIFFERENCE`（反向差集）。这是实现复杂裁剪和形状组合的强大工具。
- **路径测量**：`PathMeasure` 可以沿着 Path 的长度进行采样，获取任意位置的坐标和切线方向。`getSegment()` 可以提取路径的一部分。

Path 的创建成本较高，应在 `onSizeChanged()` 或数据变更时创建并缓存，在 `onDraw()` 中直接绘制。

### 四、Matrix：3x3 变换矩阵

Matrix 是一个 3x3 的浮点数组，用于描述二维空间中的几何变换：
- **平移（Translate）**：`setTranslate(dx, dy)`
- **缩放（Scale）**：`setScale(sx, sy, px, py)`，支持以指定点为中心缩放
- **旋转（Rotate）**：`setRotate(degrees, px, py)`，支持以指定点为中心旋转
- **倾斜（Skew）**：`setSkew(kx, ky, px, py)`

Matrix 的乘法顺序非常重要。`preXxx()` 表示在现有矩阵之前乘上新矩阵（即新变换先执行），`postXxx()` 表示在现有矩阵之后乘上新矩阵（即新变换后执行）。例如：先平移再旋转，与先旋转再平移，结果完全不同。

Matrix 不仅可以应用于 Canvas（`canvas.concat(matrix)`），也可以应用于 Path（`path.transform(matrix)`）和 Bitmap（`Bitmap.createBitmap(bitmap, 0, 0, width, height, matrix, true)`）。

### 五、属性动画框架：ValueAnimator 与 ObjectAnimator

属性动画是 Android 3.0 引入的动画框架，相比补间动画（Tween Animation），它能够真正改变对象的属性值，而不仅仅是视觉上的变换。

**ValueAnimator** 是属性动画的核心引擎。它不直接操作任何对象，而是随着时间的推移计算出一系列值（如 0f ~ 1f），并通过 `AnimatorUpdateListener` 回调给外部。关键方法：
- `setDuration(long)`：设置动画时长。
- `setInterpolator(TimeInterpolator)`：设置插值器，控制值随时间变化的速率曲线。
- `setEvaluator(TypeEvaluator)`：设置求值器，控制如何在起始值和结束值之间进行插值（如 `ArgbEvaluator` 用于颜色插值）。
- `start()`：启动动画，向 `Choreographer` 注册动画回调。

**ObjectAnimator** 是 ValueAnimator 的子类，它通过反射调用目标对象的 setter 方法，自动将计算出的值应用到对象属性上。例如：
```java
ObjectAnimator.ofFloat(view, "translationX", 0f, 200f).setDuration(300).start();
```

为了提高性能，`ObjectAnimator` 在启动时会通过 `PropertyValuesHolder.setupSetterAndGetter()` 缓存反射得到的 `Method` 对象，避免每帧都进行反射查找。

### 六、Choreographer 与 VSYNC

`Choreographer` 是 Android 动画和视图更新的节拍器。它向 SurfaceFlinger 注册 VSYNC 信号接收器（`DisplayEventReceiver`），每当屏幕刷新时（通常是 60Hz 或 120Hz），`Choreographer.doFrame()` 就会被调用。

`doFrame()` 按照以下顺序处理回调队列：
1. **CALLBACK_INPUT**：处理输入事件（触摸、按键）。
2. **CALLBACK_ANIMATION**：处理动画回调（`ValueAnimator.doAnimationFrame()`）。
3. **CALLBACK_INSETS_ANIMATION**：处理插入动画（如键盘弹出）。
4. **CALLBACK_TRAVERSAL**：处理视图遍历（`ViewRootImpl.performTraversals()`）。

动画回调在遍历回调之前执行，这样动画可以在当前帧的 measure/layout/draw 之前更新视图属性，确保动画效果能够立即反映在屏幕上。如果某个回调的处理时间超过了帧间隔（如 16.6ms @ 60Hz），就会跳过下一个 VSYNC，导致丢帧。

### 七、RenderThread 与 DisplayList

从 Android 5.0 开始，硬件加速绘制引入了 `RenderThread`。主线程（UI 线程）不再直接向 GPU 提交绘制命令，而是将命令记录到 `DisplayList` 中。`RenderThread` 在后台读取 DisplayList 并将其转换为 OpenGL 命令提交给 GPU。

这种架构的好处是：
- 主线程的 `draw()` 调用非常轻量，只是记录命令。
- 即使主线程被阻塞，`RenderThread` 仍可以继续执行上一帧的 DisplayList，保持动画的流畅性（如属性动画、过渡动画）。

但这也意味着：如果某个 Canvas 操作在硬件加速下不被支持，系统必须将该 View 回退到软件层，这会中断 DisplayList 的记录，导致性能下降。

## 源码分析

### 一、ValueAnimator.start() 到 Choreographer 的链路

```java
@Override
public void start() {
    AnimationHandler animationHandler = getOrCreateAnimationHandler();
    animationHandler.addAnimationFrameCallback(this, ...);
}
```

`AnimationHandler` 是属性动画的全局调度器（单例）。`addAnimationFrameCallback()` 最终会调用：

```java
Choreographer.getInstance().postCallback(Choreographer.CALLBACK_ANIMATION, runnable, null);
```

当 VSYNC 到来时，`Choreographer.doFrame()` 调用 `runnable.run()`，进而触发 `ValueAnimator.doAnimationFrame()`：

```java
final boolean doAnimationFrame(long frameTime) {
    if (mStartTime < 0) {
        mStartTime = frameTime;
    }
    final long currentTime = frameTime - mStartTime;
    final float fraction = mDuration > 0 ? (float) currentTime / mDuration : 1f;
    mCurrentFraction = mInterpolator.getInterpolation(fraction);
    animateValue(mCurrentFraction);
    return mCurrentFraction >= 1f;
}
```

`animateValue()` 内部调用 `PropertyValuesHolder.calculateValue()`，再通过反射或 `Property.set()` 将值应用到目标对象上。

### 二、Choreographer.doFrame() 的回调队列处理

```java
void doFrame(long frameTimeNanos, int frame) {
    // 1. 处理输入回调
    doCallbacks(Choreographer.CALLBACK_INPUT, frameTimeNanos);
    // 2. 处理动画回调
    doCallbacks(Choreographer.CALLBACK_ANIMATION, frameTimeNanos);
    // 3. 处理遍历回调
    doCallbacks(Choreographer.CALLBACK_TRAVERSAL, frameTimeNanos);
    // 4. 如果还有剩余的回调，安排下一帧
    if (mCallbackQueues[CALLBACK_COMMIT].hasDueCallbacksLocked(frameTimeNanos)) {
        scheduleFrameLocked(frameTimeNanos);
    }
}
```

如果 `doCallbacks(CALLBACK_ANIMATION, ...)` 的处理时间超过了帧预算，下一个 VSYNC 信号到来时，`doFrame()` 可能还没有执行到 `CALLBACK_TRAVERSAL`，导致视图更新延迟一帧。Systrace 上表现为"skipped frames"警告。

### 三、ObjectAnimator 的反射缓存

```java
private void setupSetterAndGetter(Class targetClass) {
    mSetter = targetClass.getMethod(mPropertyName, float.class);
    mSetter.setAccessible(true);
}
```

`setupSetterAndGetter()` 在 `ObjectAnimator.start()` 时被调用一次，将 setter 方法的 `Method` 对象缓存到 `mSetter` 中。后续每帧更新时，直接调用 `mSetter.invoke(target, value)`，避免了重复的反射查找开销。

### 四、硬件加速回退的诊断

通过 `adb shell dumpsys gfxinfo <package>` 可以查看应用的硬件加速状态。输出中的 "View hierarchy" 部分会列出哪些 View 因为使用了不支持的 Canvas 操作而被迫使用软件层。常见的不支持操作包括：
- `Canvas.drawPicture()`
- `Canvas.clipPath(path, Region.Op.XOR)`（带 anti-aliasing）
- 某些 `Paint` 的 `MaskFilter` 效果

解决方法是：将这些操作绘制到一个软件层的 `Bitmap` 上，然后在硬件加速的 Canvas 中绘制这个 Bitmap。

## 最佳实践

1. **谨慎使用 canvas.saveLayer()**：`saveLayer()` 会分配离屏缓冲区，在低端 GPU 上开销很大。只有在必须使用 Xfermode 混合、或需要局部透明度时才使用。
2. **优先使用 Path.op() 进行复杂裁剪**：相比手动计算几何交集，`Path.op()` 更加高效且不易出错，能够利用 Skia 的底层优化。
3. **动画优先使用 translationX/Y、alpha、scaleX/Y 等变换属性**：这些属性属于"fast path"，不会触发 measure 和 layout，完全由 RenderThread 处理，性能最优。
4. **避免动画 layoutParams.width/height**：改变布局参数会触发 `requestLayout()`，导致每帧都执行 measure → layout → draw，帧率会严重下降。
5. **在 onDetachedFromWindow() 中取消动画**：未取消的动画会继续持有 View 的引用，并通过 Choreographer 注册回调，导致内存泄漏和持续的 CPU 消耗。
6. **使用 setDuration() 和 setInterpolator() 有意识地设计动画**：默认的 300ms 线性插值器往往显得机械。Material Design 推荐使用 `FastOutSlowInInterpolator` 作为进入动画，`FastOutLinearInInterpolator` 作为退出动画。
7. **诊断硬件加速问题时使用 Systrace 和 gfxinfo**：如果自定义 View 的绘制性能异常，首先检查是否因为不支持的操作触发了软件层回退。
8. **PathMeasure.getSegment() 需要 path 非空且已闭合（或设置 forceClosed）**：对于未闭合的路径，`getSegment()` 可能返回空结果或异常行为。

## 常见坑点

1. **在硬件加速下使用 drawPicture() 导致自动回退软件层**：`drawPicture()` 在硬件加速下不被支持，系统会静默地将整个 View 切换到软件层，导致性能骤降。
2. **使用 Xfermode 时目标 bitmap 不透明导致混合结果异常**：`PorterDuff.Mode` 的混合结果依赖于源和目标像素的 alpha 通道。如果目标不是透明背景，混合效果可能与预期不符。
3. **动画 layoutParams 属性导致严重掉帧**：如动画化 `layoutParams.width`，每帧都会触发 `requestLayout()`，对于复杂的视图树，帧时间可能飙升到 50ms 以上。
4. **从后台线程启动 ValueAnimator**：`ValueAnimator` 依赖于 `Choreographer`，而 `Choreographer` 需要与主线程的 Looper 绑定。从后台线程调用 `start()` 会抛出异常。
5. **PathMeasure.getSegment() 对空路径或开放路径返回异常结果**：如果 Path 没有任何内容，或者没有调用 `forceClosed`，`getSegment()` 可能返回 false 或空 Path。
6. **忘记 cancel() 动画导致内存泄漏**：当 View 被移除窗口时（如 RecyclerView 的 ViewHolder 复用），如果动画仍在运行，View 和 Animator 会相互引用，无法被 GC 回收。
7. **Paint 的 setFilterBitmap(false) 导致位图缩放模糊**：当绘制缩放的位图时，必须开启 `setFilterBitmap(true)`（默认即为 true），否则会出现明显的锯齿和像素化。
8. **Matrix 变换顺序错误导致结果不符合预期**：由于矩阵乘法不满足交换律，`preTranslate() + postRotate()` 与 `postTranslate() + preRotate()` 的结果完全不同。必须明确每一步变换的执行顺序。

## 知识延伸

- **VectorDrawable 的硬件加速渲染**：Android 5.0+ 的 `VectorDrawable` 在硬件加速下会被编译为 `RenderNode` 的绘制命令，避免了软件层的位图栅格化。但在低版本设备上，VectorDrawable 仍可能触发软件渲染。
- **Lottie 动画的性能优化**：Lottie 本质上是通过属性动画驱动 VectorDrawable 或 Canvas 的绘制。优化 Lottie 性能的关键在于减少图层数量、避免遮罩和 matte 效果、以及使用硬件加速。
- **MotionLayout 的底层实现**：`MotionLayout` 是 `ConstraintLayout` 的子类，它通过 `ConstraintSet` 和 `KeyFrameSet` 描述动画状态，底层仍然依赖 `ValueAnimator` 和 `Choreographer` 驱动。
- **RenderEffect 与模糊效果**：Android 12 引入了 `RenderEffect.createBlurEffect()`，允许开发者在硬件加速下直接应用高斯模糊，而无需使用 `Bitmap` + `RenderScript` 的复杂方案。
- **Jetpack Compose 的动画系统**：Compose 的动画（如 `animateFloatAsState`、`Animatable`）底层同样使用 `MonotonicFrameClock`（Compose 对 Choreographer 的封装）和 `SnapshotState` 驱动，与 View 系统的属性动画在原理上是一致的。
