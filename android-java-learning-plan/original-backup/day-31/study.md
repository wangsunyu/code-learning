# 第三十一天：UI 渲染优化（Overdraw、Hierarchy Viewer、ConstraintLayout、异步布局）

## 学习目标
1. 深入理解 Android 16 ms 帧预算的构成，掌握 Measure、Layout、Record、Execute 各阶段的耗时分析方法。
2. 熟练使用 GPU Overdraw 可视化、Layout Inspector 3D 视图和 Systrace 定位渲染浪费。
3. 掌握 `ConstraintLayout` 的线性求解器原理，理解它为何能替代嵌套 `LinearLayout` 和 `RelativeLayout`。
4. 学会安全地使用 `AsyncLayoutInflater`，避免生命周期竞争和视图泄漏。
5. 掌握 RecyclerView 预取（Prefetch）与异步 inflation 的结合，降低快速滑动时的掉帧率。

## 核心概念

### 一、帧流水线与 Vsync 机制
`Choreographer` 在每次 Vsync 信号到达时调度 `doFrame` 回调。一帧的完整渲染周期包括：
- **Input 处理**：触摸事件分发。
- **Animation**：属性动画、过渡动画更新。
- **Traversal**：`performMeasure()` → `performLayout()` → `performDraw()`。
- **Draw**：CPU 将 DisplayList 录制为渲染指令。
- **GPU Execution**：OpenGL/Vulkan 将指令提交到 GPU，最终合成到屏幕缓冲区。

如果上述任一阶段的总和超过 16.67 ms（60 fps），帧就会错过 Vsync 截止日期，用户感知为卡顿（jank）。Systrace 中 `Choreographer#doFrame` 下的各阶段切片是定位瓶颈的核心依据。

### 二、Overdraw：GPU 填充率浪费
Overdraw 指同一像素在一帧内被 GPU 多次写入的次数。例如：
- Activity 的 `windowBackground` 绘制一层全屏背景。
- 根 `FrameLayout` 又绘制一层背景色。
- 子 `CardView` 再绘制一层背景。
- 这三层重叠区域的像素被写入了 3 次，即 3x Overdraw。

在 1440p 屏幕（3,686,400 像素）上，每增加 1 层全屏 Overdraw，每帧需要额外传输约 14.7 MB（4 bytes/pixel）的 GPU 内存带宽。60 fps 下即 883 MB/s。对于低端 GPU，这很容易成为瓶颈。

优化手段：
- 移除冗余的 `android:windowBackground`（如果根 View 已有背景）。
- 使用 `<merge>` 消除多余的根布局节点。
- 使用 `clipRect` 和 `quickReject` 在自定义 View 的 `onDraw()` 中减少不必要的绘制区域。

### 三、Layout Inspector 与 Systrace 的协同
Layout Inspector 的 3D 视图可以直观展示 View 树的深度和节点数量，但它不显示实际耗时。Systrace 的 `performMeasure` / `performLayout` 切片显示实际耗时。两者的结合使用策略：
- 先用 Layout Inspector 识别深度过大（> 10）或节点过多（> 80）的屏幕。
- 再用 Systrace 验证这些深层节点是否确实在 Measure/Layout 阶段消耗了显著时间。
- 如果 Systrace 显示 Measure/Layout 很短（< 1 ms），则瓶颈在 Draw 或 GPU Execution，应转向 Overdraw 或 GPU 分析。

### 四、ConstraintLayout 的 Cassowary 求解器
`ConstraintLayout` 的核心是 `androidx.constraintlayout.core.LinearSystem`，它实现了 Cassowary 约束求解算法。整个布局过程分为一步：
1. 将所有子 View 的约束（上下左右、宽高比、链式分布）建模为线性方程组。
2. 求解器一次性计算出所有子 View 的位置和尺寸。
3. 将结果直接应用到子 View，无需递归调用 `measure()`。

对比 `LinearLayout` 的 `layout_weight`：
- `LinearLayout` 需要两次 measure pass：第一次用 `measureChildWithMargins(child, 0, 0)` 计算总权重；第二次根据剩余空间重新分配并再次 measure 每个 weighted child。
- 一个包含 10 个 weighted item 的列表，Measure 阶段可能触发 20 次 `measureChild`，主线程耗时 2-4 ms。
- `ConstraintLayout` 无论有多少约束，每个 child 只 measure 一次，复杂度为 O(1)（相对于嵌套层数）。

### 五、AsyncLayoutInflater 的安全使用
`AsyncLayoutInflater` 将 `LayoutInflater.inflate()` 委托给后台 `HandlerThread`。回调 `OnInflateFinishedListener` 在主线程执行。安全使用的核心规则：
- 在回调中检查宿主是否仍然存活（`Fragment.isAdded`、`Activity.isDestroyed` 为 false）。
- 如果宿主已销毁，丢弃 inflated view，不要 attach 到任何 parent。
- 某些 View（如 `WebView`、`EditText`）在 inflate 时会访问主线程 Looper，不应异步 inflate。

### 六、RecyclerView Prefetch 与异步 Inflation
RecyclerView 的 `GapWorker` 会在用户滑动时预取（prefetch）即将进入屏幕的 item。默认预取距离为当前可见项前后各 1 项。

结合 `AsyncLayoutInflater` 的优化策略：
- 自定义 `RecyclerView.RecycledViewPool`，在 `onCreateViewHolder()` 中使用 `AsyncLayoutInflater` 预创建 ViewHolder。
- 维护一个异步预创建 View 的缓存队列。当 `onCreateViewHolder()` 被调用时，优先从缓存队列中取已 inflation 完成的 view，避免在主线程同步 inflate。
- 预取距离可以扩展到 3-5 项，以覆盖快速 fling 场景。

## 源码分析

### ViewRootImpl.performTraversals()
```java
private void performTraversals() {
    // ...
    performMeasure(childWidthMeasureSpec, childHeightMeasureSpec);
    performLayout(lp, desiredWindowWidth, desiredWindowHeight);
    performDraw();
}
```
- `performMeasure` 触发从根 View 开始的递归测量。对于 `LinearLayout` with `layout_weight`，每个 weighted child 会被 `measureChildWithMargins` 调用两次。
- `performLayout` 触发递归布局，计算每个子 View 的左上角坐标。
- `performDraw` 构建 DisplayList 并提交到 RenderThread。
- 如果 `performMeasure` + `performLayout` 超过 5 ms，对于复杂屏幕就很容易在 16 ms 内无法完成剩余工作。

### ConstraintLayout.onMeasure()
```java
@Override
protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
    // ...
    mLayoutWidget.setWidth(widthSize);
    mLayoutWidget.setHeight(heightSize);
    mLayoutWidget.layout();
    // 将求解结果应用到子 View
    for (int i = 0; i < mConstraintHelpers.size(); i++) {
        mConstraintHelpers.get(i).updatePostLayout(this);
    }
    // ...
}
```
- `mLayoutWidget` 是 `ConstraintWidgetContainer`，内部维护 Cassowary 求解器。
- `layout()` 方法执行约束求解，一次性确定所有子 View 的宽、高、x、y。
- 求解完成后，直接调用子 View 的 `layout()`，不需要再次 `measure()`。这是 `ConstraintLayout` 性能优势的根本来源。

### AsyncLayoutInflater 的线程模型
```java
public AsyncLayoutInflater(Context context) {
    mInflater = new BasicInflater(LayoutInflater.from(context), context);
    mHandler = new Handler(mHandlerThread.getLooper());
}
```
- `BasicInflater` 是 `LayoutInflater` 的克隆，运行在 `mHandlerThread`（后台线程）上。
- `Factory2` 回调（如 AppCompat 的 View 创建）也在后台线程执行。
- `OnInflateFinishedListener` 通过 `new Handler(Looper.getMainLooper())` 将结果抛回主线程。

## 最佳实践
1. **优先审计背景层**：在 `setContentView()` 后，如果根 View 已经绘制背景，调用 `getWindow().setBackgroundDrawable(null)` 移除 window 背景，减少 1x Overdraw。
2. **扁平化优先于微优化**：将嵌套的 `LinearLayout` 和 `RelativeLayout` 替换为 `ConstraintLayout`。目标是将复杂屏幕的 View 树深度控制在 10 以内，节点数控制在 80 以内。
3. **使用 `<merge>` 和 `<ViewStub>`**：`<merge>` 消除冗余的根节点；`<ViewStub>` 延迟加载隐藏子树（如空状态页面、错误提示）。
4. **用 Systrace 验证，不要猜测**：如果 `performMeasure` / `performLayout` 的切片很短，瓶颈不在布局，应检查 `draw()` 或 GPU Execution。过度优化布局是浪费时间。
5. **异步 inflation 仅用于非即时内容**：如 `ViewPager2` 的 off-screen 页面、BottomSheet 内容、RecyclerView prefetch。不要对首屏内容使用异步 inflate，因为它会引入额外的线程切换延迟。
6. **RecyclerView 预取与缓存池**：对于复杂 item（如包含多个图片和富文本的卡片），使用 `setInitialPrefetchItemCount()` 和自定义 `RecycledViewPool` 减少 `onCreateViewHolder` 的调用频率。
7. **硬件层的释放**：为动画临时设置 `LAYER_TYPE_HARDWARE` 的 View，在动画结束后必须重置为 `LAYER_TYPE_NONE`，否则 GPU 内存会持续占用直到 View 被 detach。

## 常见坑点
1. **移除 window 背景后未添加根背景**：如果同时移除了 theme 的 `windowBackground` 和根 View 的背景，启动时会出现黑屏闪烁。
2. **在 trivial 布局中使用 ConstraintLayout**：一个只包含两个子 View 的 `FrameLayout` 不需要替换为 `ConstraintLayout`。Solver 的固定开销虽小，但在这种场景下没有收益。
3. **在异步 inflation 回调中 attach 到已销毁的宿主**：如果用户在 inflation 完成前按返回键，`Fragment` 已 detach，此时 attach view 会抛出 `IllegalStateException` 或导致泄漏。
4. **混淆 Overdraw 与离屏渲染**：Overdraw 是同一像素多次写入；离屏渲染（off-screen rendering）是先渲染到 FBO/Texture 再写入帧缓冲区。两者优化手段不同。
5. **RelativeLayout 在深层树中的二次测量**：`RelativeLayout` 在存在循环依赖时会 measure child 两次，且依赖解析的复杂度为 O(n²)。新代码应避免使用 `RelativeLayout`。
6. **Prefetch 缓存泄漏**：自定义 prefetch 缓存时，如果未在 `onViewRecycled()` 中清理异步 inflated view 的引用，会导致 ViewHolder 被回收后仍被缓存持有，造成内存泄漏。

## 知识延伸
- **Profile GPU Rendering**：开发者选项中的 "Profile GPU Rendering" 可以在屏幕上实时显示每帧的渲染耗时柱状图。蓝色表示绘制命令创建，紫色表示资源上传，红色/橙色表示 GPU 执行。它是 Systrace 的快速补充工具。
- **RenderThread 与 UI Thread 的分离**：Android 5.0+ 引入了 RenderThread，将 OpenGL 命令的提交从 UI Thread 剥离。这意味着即使 GPU 执行耗时较长，只要 UI Thread 的 Record 阶段能在 16 ms 内完成，就不会阻塞主线程。Systrace 中可以看到 `RenderThread` 独立运行。
- **Compose 的布局性能**：Jetpack Compose 使用自己的布局系统（基于 Intrinsic Measurements），不再调用传统 View 系统的 `measure()`/`layout()`。对于新项目，应评估 Compose 是否能进一步简化布局层级并提升性能。
