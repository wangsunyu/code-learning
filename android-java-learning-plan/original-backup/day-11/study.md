# 第十一天：View 绘制流程 — MeasureSpec → Measure → Layout → Draw，自定义 View 基础

## 学习目标

- 深入掌握 View 绘制管道的完整序列：MeasureSpec 的生成与传播、Measure 的递归测量、Layout 的位置分配、Draw 的绘制执行。
- 理解 `onMeasure()`、`onLayout()`、`onDraw()` 三者之间的协作关系，以及 View 与 ViewGroup 在测量和布局中的职责差异。
- 能够独立开发一个生产级别的自定义 View，正确处理尺寸计算、padding、wrap_content 支持以及对象缓存。
- 建立从应用层 `setContentView()` 到 `ViewRootImpl.performTraversals()` 的完整认知链路。

## 核心概念

### 一、MeasureSpec：父视图对子视图的约束契约

`MeasureSpec` 是一个 32 位整型值，高 2 位表示测量模式（Mode），低 30 位表示尺寸大小（Size）。它由父视图根据自己的 `MeasureSpec` 和子视图的 `LayoutParams` 共同计算得出，代表了父视图对子视图的尺寸期望。

三种测量模式：

- **EXACTLY**：父视图已经确定了子视图的精确尺寸。通常对应 `match_parent` 或具体的像素/dp 值。
- **AT_MOST**：父视图允许子视图在不超过给定上限的范围内自由决定尺寸。通常对应 `wrap_content`。
- **UNSPECIFIED**：父视图对子视图的尺寸没有任何限制。通常出现在 `ScrollView` 的滚动方向上，或某些特殊容器的测量中。

`MeasureSpec` 的生成逻辑集中在 `ViewGroup.getChildMeasureSpec()` 中。该方法根据父视图的 Mode 和 Size，以及子视图的 `LayoutParams.width/height`，生成子视图的 `MeasureSpec`。理解这个方法的决策表是掌握自定义 ViewGroup 测量的关键。

### 二、onMeasure()：每个视图必须完成的尺寸申报

`onMeasure(int widthMeasureSpec, int heightMeasureSpec)` 是所有 View 子类必须实现（或继承默认行为）的方法。它的核心职责是：根据传入的 `MeasureSpec`，计算出视图自身的宽度和高度，并通过 `setMeasuredDimension(int, int)` 将结果上报给父视图。

对于自定义 View：
- 如果支持 `wrap_content`，必须在 `AT_MOST` 模式下返回一个合理的默认尺寸，而不是直接使用 `MeasureSpec.getSize()`，否则 `wrap_content` 会表现得像 `match_parent`。
- 可以使用 `View.resolveSizeAndState()` 或 `resolveSize()` 来辅助计算最终尺寸。

对于自定义 ViewGroup：
- 需要先调用 `measureChild()` 或 `measureChildWithMargins()` 来测量所有子视图。
- 然后根据子视图的测量结果和自身的布局策略，计算出自己的总尺寸。
- 最后调用 `setMeasuredDimension()` 完成申报。

### 三、onLayout()：ViewGroup 的位置分配职责

`onLayout(boolean changed, int l, int t, int r, int b)` 是 `ViewGroup` 的核心布局方法。它的职责是根据测量阶段确定的尺寸，为每个子视图分配具体的左上角和右下角坐标（即调用 `child.layout(left, top, right, bottom)`）。

纯 View（非 ViewGroup）通常不需要实现 `onLayout()`，除非它需要管理内部的虚拟子元素。`onLayout()` 的调用时机在 `onMeasure()` 之后、`onDraw()` 之前。

需要注意的是，`layout()` 方法会更新视图的 `mLeft`、`mTop`、`mRight`、`mBottom` 四个字段，这些字段决定了 `getWidth()` 和 `getHeight()` 的返回值。因此，在 `onMeasure()` 中不应该使用 `getWidth()` 或 `getHeight()`，而应该使用 `getMeasuredWidth()` 和 `getMeasuredHeight()`。

### 四、onDraw()：Canvas 上的内容绘制

`onDraw(Canvas canvas)` 是视图内容绘制的核心回调。`Canvas` 对象由上层提供，已经被裁剪到视图的可见区域内。开发者可以在 Canvas 上绘制各种图形、文本、位图等。

`View.draw(Canvas)` 方法是框架调用的入口，它比 `onDraw()` 更加底层。`draw()` 方法执行一个 7 步的绘制序列：
1. 绘制背景（`drawBackground()`）
2. 保存 Canvas 层（如果需要）
3. 绘制内容（`onDraw()`）
4. 绘制子视图（`dispatchDraw()`，仅 ViewGroup）
5. 绘制 fading edges
6. 绘制装饰（如滚动条、焦点高亮）
7. 恢复 Canvas 层

自定义 View 的 `onDraw()` 只需要关注第 3 步。但需要注意：
- 必须尊重 `getPaddingLeft/Right/Top/Bottom()`，在绘制时进行相应的偏移。
- 绝对不要在 `onDraw()` 中分配对象（如 `new Paint()`、`new Path()`、`new Rect()`），这会触发 GC，导致帧率抖动（jank）。
- 对于依赖于视图最终尺寸的复杂几何计算，应该在 `onSizeChanged()` 中进行，并将结果缓存起来。

### 五、RequestLayout() 与 Invalidate() 的区别

- **`requestLayout()`**：表示视图的尺寸或位置可能发生了变化，需要重新执行完整的 measure → layout → draw 流程。调用后，该视图会沿着父视图链向上传播，直到 `ViewRootImpl`，然后在下一个 VSYNC 信号到来时触发 `performTraversals()`。
- **`invalidate()`**：表示视图的内容（视觉表现）发生了变化，但尺寸和位置不变。调用后，该视图会被标记为"dirty"（脏区域），在下一个 draw 阶段只会重绘该视图，而跳过 measure 和 layout，开销远小于 `requestLayout()`。

在动画中，如果只是改变颜色、透明度、路径形状等视觉属性，应该只调用 `invalidate()`；如果改变了视图的尺寸或子视图的排列方式，才需要调用 `requestLayout()`。

## 源码分析

### 一、View.measure() 与 mPrivateFlags 的防护机制

在 `View.java` 中，`measure()` 方法负责执行实际的测量工作：

```java
public final void measure(int widthMeasureSpec, int heightMeasureSpec) {
    // 1. 如果当前视图已强制布局，或 MeasureSpec 发生了变化，才需要重新测量
    final boolean forceLayout = (mPrivateFlags & PFLAG_FORCE_LAYOUT) == PFLAG_FORCE_LAYOUT;
    final boolean needsLayout = specChanged || forceLayout;
    if (needsLayout) {
        // 2. 清除已测量标志
        mPrivateFlags &= ~PFLAG_MEASURED_DIMENSION_SET;
        // 3. 调用 onMeasure()
        onMeasure(widthMeasureSpec, heightMeasureSpec);
        // 4. 检查子类是否调用了 setMeasuredDimension()
        if ((mPrivateFlags & PFLAG_MEASURED_DIMENSION_SET) != PFLAG_MEASURED_DIMENSION_SET) {
            throw new IllegalStateException("onMeasure() did not set the measured dimension");
        }
        mPrivateFlags |= PFLAG_LAYOUT_REQUIRED;
    }
}
```

`mPrivateFlags` 是一个位掩码，用于跟踪视图的各种状态。`PFLAG_FORCE_LAYOUT` 在 `forceLayout()` 或 `requestLayout()` 时被设置；`PFLAG_MEASURED_DIMENSION_SET` 在 `setMeasuredDimension()` 中被设置。这个机制确保了：
- 同一个视图在同一个遍历周期内不会被重复测量（除非强制要求）。
- 如果子类忘记调用 `setMeasuredDimension()`，框架会立即抛出 `IllegalStateException`。

### 二、ViewGroup.measureChildWithMargins() 的 Spec 合成逻辑

```java
protected void measureChildWithMargins(View child,
        int parentWidthMeasureSpec, int widthUsed,
        int parentHeightMeasureSpec, int heightUsed) {
    final MarginLayoutParams lp = (MarginLayoutParams) child.getLayoutParams();
    final int childWidthMeasureSpec = getChildMeasureSpec(parentWidthMeasureSpec,
            mPaddingLeft + mPaddingRight + lp.leftMargin + lp.rightMargin + widthUsed,
            lp.width);
    final int childHeightMeasureSpec = getChildMeasureSpec(parentHeightMeasureSpec,
            mPaddingTop + mPaddingBottom + lp.topMargin + lp.bottomMargin + heightUsed,
            lp.height);
    child.measure(childWidthMeasureSpec, childHeightMeasureSpec);
}
```

这个方法展示了父视图在测量子视图时，如何将自身的 padding、子视图的 margin 以及已使用的空间（`widthUsed` / `heightUsed`）从可用空间中扣除，然后再根据子视图的 `LayoutParams` 生成合适的 `MeasureSpec`。

### 三、ViewRootImpl.performTraversals()：绘制管道的总调度

`ViewRootImpl` 是视图层级与 WindowManager 之间的桥梁。它的 `performTraversals()` 方法是整个 measure → layout → draw 流程的顶层 orchestrator：

```java
private void performTraversals() {
    // 1. 是否需要重新测量？
    boolean layoutRequested = mLayoutRequested && !mStopped;
    if (layoutRequested) {
        // 2. 执行测量
        performMeasure(childWidthMeasureSpec, childHeightMeasureSpec);
    }
    // 3. 是否需要重新布局？
    if (layoutRequested) {
        // 4. 执行布局
        performLayout(lp, desiredWindowWidth, desiredWindowHeight);
    }
    // 5. 是否需要重新绘制？
    if (!cancelDraw && !newSurface) {
        // 6. 执行绘制
        performDraw();
    } else {
        // 如果窗口尚未准备好，安排下一次遍历
        scheduleTraversals();
    }
}
```

`scheduleTraversals()` 会将一个 `TraversalRunnable` 投递到 `Choreographer` 中，等待下一个 VSYNC 信号。这意味着 `requestLayout()` 和 `invalidate()` 都不会立即执行，而是被批量收集到下一个帧中处理，从而避免频繁的重复绘制。

### 四、ViewGroup.dispatchDraw() 与子视图绘制顺序

`ViewGroup.dispatchDraw(Canvas canvas)` 负责绘制所有子视图。默认情况下，子视图按照它们在父视图中的添加顺序绘制，即索引从小到大。但由于触摸事件是从后往前（z-index 从高到低）遍历的，某些容器（如 `RelativeLayout`）可能会调整绘制顺序以匹配触摸事件的预期行为。

`clipChildren` 和 `clipToPadding` 是两个影响绘制的重要属性：
- `clipChildren="false"`：允许子视图绘制到父视图的边界之外。
- `clipToPadding="false"`：允许子视图绘制到父视图的 padding 区域内。

这两个属性在实现卡片滑动、画廊效果时非常有用。

## 最佳实践

1. **在 onMeasure() 和 onDraw() 中始终考虑 padding**：自定义 View 如果不处理 padding，会导致在 XML 中设置的 `android:padding` 完全失效，影响布局的灵活性。
2. **缓存 Paint、Path、RectF 等对象作为实例字段**：在 `onDraw()` 中创建对象会触发 GC，造成帧率不稳定。应在构造函数或 `onSizeChanged()` 中初始化并复用这些对象。
3. **使用 resolveSizeAndState() 处理 wrap_content**：不要直接将 `MeasureSpec.getSize()` 作为最终尺寸返回，而应根据 `MeasureSpec.getMode()` 决定是返回精确尺寸、受限尺寸还是默认尺寸。
4. **在 onSizeChanged() 中预计算依赖于最终尺寸的几何数据**：例如圆角矩形的 Path、饼图的扇形角度、折线图的坐标映射等。这样可以避免在 `onDraw()` 中进行重复计算。
5. **视觉变化调用 invalidate()，尺寸变化调用 requestLayout()**：错误地使用 `requestLayout()` 驱动纯视觉动画（如透明度变化、半径变化）会导致每帧都执行 measure 和 layout，严重浪费 CPU 资源。
6. **自定义 ViewGroup 测量子视图时不要忘记 margin**：使用 `measureChildWithMargins()` 而不是 `measureChild()`，否则在 XML 中设置的 `android:layout_margin` 会被忽略。
7. **避免在 onLayout() 中调用子视图的 requestLayout()**：这可能导致父视图进入无限布局循环。如果需要根据子视图尺寸调整布局，应在 `onMeasure()` 中完成计算。
8. **理解 getMeasuredWidth() 与 getWidth() 的区别**：前者在 `onMeasure()` 之后有效，后者在 `onLayout()` 之后有效。在错误的生命周期阶段使用会导致获取到 0 或旧值。

## 常见坑点

1. **忘记调用 setMeasuredDimension() 导致崩溃**：自定义 View 的 `onMeasure()` 必须以 `setMeasuredDimension()` 结尾，否则会抛出 `IllegalStateException`。
2. **AT_MOST 模式下直接返回 MeasureSpec.getSize()**：这会让 `wrap_content` 表现得像 `match_parent`，因为子视图没有根据自己的内容计算合理尺寸。
3. **在 onDraw() 中 new Paint() 或 new Path()**：每次绘制都创建对象会频繁触发 GC，导致明显的卡顿。Systrace 上可以看到大量的 `GC_CONCURRENT` 或 `GC_FOR_ALLOC` 事件。
4. **在 onMeasure() 中使用 getWidth() / getHeight()**：这两个值在 measure 阶段尚未被赋值（它们是在 `layout()` 中设置的），此时读取会返回 0。
5. **在 onDraw() 或 onLayout() 中调用 requestLayout()**：如果条件控制不当，会导致父视图不断重新布局，形成无限循环，最终触发 `StackOverflowError` 或 ANR。
6. **忽略 LayoutParams 的 margin**：自定义 ViewGroup 如果直接使用 `measureChild()` 而不是 `measureChildWithMargins()`，会导致子视图的 margin 被吞掉，布局结果与预期不符。
7. **没有处理 UNSPECIFIED 模式**：某些父视图（如 `ScrollView`）在滚动方向上会传递 `UNSPECIFIED`。如果自定义 View 在这种情况下没有返回合理的默认高度，可能会导致内容无法显示或高度为 0。
8. **在 onDraw() 中使用 getWidth() 而不考虑 padding**：这会导致绘制内容紧贴视图边缘，忽略了 XML 中设置的 padding。

## 知识延伸

- **硬件加速与软件绘制**：Android 3.0 引入了硬件加速，默认情况下所有 View 的绘制操作都会被记录到 DisplayList 中，然后在 `RenderThread` 上执行。某些 Canvas 操作（如 `drawPicture()`、带抗锯齿的 `clipPath()`）在硬件加速下不被支持，会自动回退到软件层。可以通过 `View.LAYER_TYPE_SOFTWARE` 强制使用软件绘制。
- **ViewOverlay 与动画**：`ViewOverlay` 允许在视图上方绘制额外的内容，而不影响视图本身的布局。这在实现共享元素过渡、拖拽阴影等效果时非常有用。
- **RecyclerView 的测量优化**：`RecyclerView` 在 `onMeasure()` 中采用了一种特殊的"预布局"策略，它会根据传入的 `MeasureSpec` 提前创建并测量一定数量的子视图，以便快速确定自身的尺寸。理解这一点有助于解释为什么 `RecyclerView` 在某些嵌套场景下会出现测量异常。
- **ConstraintLayout 的测量机制**：`ConstraintLayout` 使用约束求解器（Constraint Solver）在一次遍历中同时完成所有子视图的测量和布局。它避免了传统嵌套 LinearLayout 带来的多次测量问题，是复杂布局的性能首选。
- **Compose 的测量与布局**：Jetpack Compose 虽然采用了声明式 UI 范式，但其底层的测量和布局概念（如 `MeasurePolicy`、`Layout`）与 View 系统是一脉相承的。掌握 View 系统的 MeasureSpec 和 Layout 有助于更快地理解 Compose 的布局原理。
