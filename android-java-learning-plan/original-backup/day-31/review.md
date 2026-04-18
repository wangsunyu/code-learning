# 第三十一天 作业批改标准

## 评分标准

| 维度 | 权重 | 说明 |
|------|------|------|
| Overdraw 计算 | 15% | 带宽计算正确、优化前后有可视化记录、技术手段不少于 3 种。 |
| LinearLayout 源码分析 | 20% | 准确解释 double-measure pass 原因、能对比 ConstraintLayout 的 O(1) 优势。 |
| Systrace 重构验证 | 20% | 提供 mean/p95 数据、数据能支撑 ConstraintLayout 更优的结论。 |
| 安全异步 inflation | 20% | 宿主销毁检查完整、无泄漏风险、异常处理到位。 |
| RecyclerView prefetch | 15% | 缓存逻辑正确、能回退同步 inflate、有 gfxinfo 数据对比。 |
| 布局选型与排查 | 10% | 三种方案评估合理、卡顿排查思路清晰。 |

## 逐题讲解

### 练习 1：Overdraw 计算与优化

#### 参考答案
1. **带宽计算**：
   - 像素总数：2560 × 1440 = 3,686,400 像素。
   - 每帧带宽：3,686,400 像素 × 4 字节/像素 × 4x Overdraw = 58,982,400 字节 ≈ 56.2 MB/帧。
   - 60 fps 下：56.2 MB/帧 × 60 = 3,372 MB/s ≈ 3.3 GB/s。

2. **Debug GPU Overdraw 观察**：
   - 优化前（三层背景）：重叠区域显示为红色（4x Overdraw）或深红色（>4x）。
   - 优化后（移除两层冗余背景）：重叠区域变为蓝色（1x）或无色（0x）。

3. **其他降低 Overdraw 的技术手段**：
   - 使用 `<merge>` 消除多余的根布局背景。
   - 在自定义 View 的 `onDraw()` 中使用 `canvas.clipRect()` 限制绘制区域。
   - 使用 `View.setWillNotDraw(true)` 对于不需要自绘制的容器 View。
   - 移除 theme 中的 `android:windowBackground`（如果根 View 已有背景）。

#### 常见错误
- 计算时忘记乘以 Overdraw 倍数，只算了原始像素带宽。
- 只提到"移除背景"一种手段，没有补充 `clipRect`、`<merge>` 等进阶技术。

---

### 练习 2：LinearLayout 源码分析

#### 参考答案
1. **`layout_weight` 导致第二次 measure 的原因**：
   - `LinearLayout` 在第一次 measure pass 中，需要计算所有非 weighted child 的总高度和总权重。
   - 剩余高度 = `LinearLayout` 总高度 - 非 weighted child 高度 - padding/margin。
   - 第二次 measure pass 中，根据每个 weighted child 的 `weight` 比例分配剩余高度，并重新 measure 这些 child。

2. **两次 pass 的伪代码**：
```
// First pass
for each child:
    if child has weight:
        measure(child, widthSpec, 0)  // 先按 0 高度测量，获取 child 的 baseline 和最小尺寸
        totalWeight += child.weight
    else:
        measure(child, widthSpec, heightSpec)
        totalHeight += child.measuredHeight

// Second pass
remainingHeight = parentHeight - totalHeight
for each child with weight:
    childHeight = remainingHeight * (child.weight / totalWeight)
    measure(child, widthSpec, childHeightSpec)
```

3. **ConstraintLayout 的 O(1) 优势**：
   - `ConstraintLayout` 将所有约束建模为线性方程组，通过 Cassowary 求解器一次性计算出所有 child 的宽、高、位置。
   - 每个 child 只被 measure 一次，不需要像 `LinearLayout` 那样为 weighted child 做第二次 measure。
   - 因此，无论 ConstraintLayout 内部有多少 child，measure 阶段的复杂度都是 O(n)（n 为 child 数量），而嵌套 `LinearLayout` 的复杂度可能是 O(2^k × n)（k 为嵌套层数）。

#### 常见错误
- 只说"LinearLayout 要测两次"，但没有解释第一次测什么、第二次测什么。
- 将 ConstraintLayout 的复杂度说成 O(1) 绝对值，实际上它仍然是 O(n)，只是消除了嵌套带来的多轮测量。

---

### 练习 3：ConstraintLayout 重构与 Systrace 验证

#### 参考答案
**预期 Systrace 结果**（具体数值因设备和布局复杂度而异）：
- 嵌套 `LinearLayout` + `RelativeLayout`：mean ≈ 12-15 ms，p95 ≈ 18-25 ms。
- 单层 `ConstraintLayout`：mean ≈ 8-10 ms，p95 ≈ 12-15 ms。

**差异原因**：
- 嵌套布局导致多次 measure pass，尤其是 `RelativeLayout` 的依赖解析和 `LinearLayout` 的 weight 分配。
- `ConstraintLayout` 将多层嵌套扁平化为单层，减少了递归调用的开销，且避免了重复的 measure。

#### 常见错误
- 没有实际运行 Systrace，只凭理论猜测数据。
- Systrace 记录时间过短（如只滑动 10 帧），导致数据波动大、不具有统计意义。

---

### 练习 4：安全的 AsyncLayoutInflater

#### 参考答案
```kotlin
class AsyncDetailFragment : Fragment() {

    private var asyncLayoutInflater: AsyncLayoutInflater? = null
    private var pendingView: View? = null
    private val isDestroyed = AtomicBoolean(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        asyncLayoutInflater = AsyncLayoutInflater(requireContext())
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val placeholder = FrameLayout(requireContext()).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        asyncLayoutInflater?.inflate(
            R.layout.fragment_detail_complex,
            placeholder
        ) { view, _, parent ->
            if (!isDestroyed.get() && parent != null) {
                parent.addView(view)
                pendingView = view
                onViewReady(view)
            }
        }

        return placeholder
    }

    private fun onViewReady(view: View) {
        // 初始化视图
    }

    override fun onDestroyView() {
        isDestroyed.set(true)
        super.onDestroyView()
        pendingView = null
        asyncLayoutInflater = null
    }
}
```

#### 核心思路
- 使用 `AtomicBoolean isDestroyed` 标记 Fragment 是否已销毁。
- 在 `OnInflateFinishedListener` 回调中检查 `!isDestroyed.get()`，避免 attach 到已销毁的宿主。
- `pendingView` 和 `asyncLayoutInflater` 在 `onDestroyView()` 中置空，防止泄漏。
- 使用 `FrameLayout` 作为占位容器，异步 inflate 完成后再将真实 view attach 进去。

#### 常见错误
- 使用普通 `Boolean` 而不是 `AtomicBoolean`，在多线程环境下存在可见性问题。
- 在回调中直接调用 `setContentView` 或 `requireView()`，如果 Fragment 已销毁会抛出异常。

---

### 练习 5：RecyclerView Prefetch 与异步 Inflation

#### 参考答案
```kotlin
class PrefetchAdapter(
    private val layoutResId: Int
) : RecyclerView.Adapter<PrefetchAdapter.VH>() {

    private val asyncInflater = AsyncLayoutInflater(/* context */)
    private val pendingViews = Collections.synchronizedList(mutableListOf<View>())

    init {
        // 预取 3 个位置
        repeat(3) {
            asyncInflater.inflate(layoutResId, null) { view, _, _ ->
                pendingViews.add(view)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = if (pendingViews.isNotEmpty()) {
            pendingViews.removeAt(0)
        } else {
            LayoutInflater.from(parent.context).inflate(layoutResId, parent, false)
        }
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(position)
    }

    override fun getItemCount(): Int = 100

    class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {
        fun bind(position: Int) {
            // bind logic
        }
    }
}
```

**gfxinfo 测量**：
```bash
adb shell dumpsys gfxinfo com.example.app framestats
```
- 无 prefetch：jank 帧数 ≈ 15-25 / 100 帧。
- 有 prefetch：jank 帧数 ≈ 5-10 / 100 帧。

**原因**：异步预创建减少了主线程在 `onCreateViewHolder()` 中的同步 inflate 时间，从而降低了快速滑动时的掉帧率。

#### 常见错误
- 预取缓存没有线程安全保护（如使用普通 `ArrayList`），在并发场景下可能抛出 `ConcurrentModificationException`。
- 预取数量过多（如 20 个），导致内存占用激增。应根据 item 复杂度和设备内存合理设置（通常 2-5 个）。

---

### 练习 6：复杂页面布局方案选型

#### 参考答案
1. **三种方案评估**：
   - **纯 ConstraintLayout**：
     - 优点：最扁平，Measure/Layout 性能最好，动画支持好。
     - 缺点：对于高度动态变化的内容（如轮播图下方紧跟 NestedScrollView），ConstraintLayout 的约束会变得复杂且难以维护。
   - **NestedScrollView + 多个子布局**：
     - 优点：实现简单，各区域独立。
     - 缺点：所有子 View 一次性 inflate，内存开销大；Measure 阶段需要遍历整个子树，性能差；不适合包含 RecyclerView 的场景（会导致 RecyclerView 失去复用优势）。
   - **CoordinatorLayout + AppBarLayout**：
     - 优点：天然支持折叠头部、联动滚动、固定底部栏，是 Material Design 的标准方案。
     - 缺点：引入了额外的 Behavior 开销和嵌套滚动协调复杂度，但通常仍在可接受范围内。

2. **最终选型建议**：**CoordinatorLayout + AppBarLayout + CollapsingToolbarLayout**。轮播图放在 `AppBarLayout` 中，下方内容放在 `NestedScrollView` 或 `RecyclerView` 中，底部购买栏使用 `app:layout_anchor` 固定。

3. **规格切换动画适配**：
   - 使用 `TransitionManager.beginDelayedTransition()` 在规格切换时自动测量和布局价格区域的新高度。
   - 或者使用 `ObjectAnimator.ofInt()` 手动动画化 `LayoutParams.height`，配合 `requestLayout()`。

#### 常见错误
- 选择纯 NestedScrollView 方案，忽略了其中包含 RecyclerView 时会导致所有 item 同时 inflate 的性能灾难。
- 没有提到 `CoordinatorLayout` 的 Behavior 开销，评估不够全面。

---

### 练习 7：渲染卡顿排查实战

#### 参考答案
1. **Systrace 重点查看的 tag/slice**：
   - **`Choreographer#doFrame` / `performTraversals`**：验证假设：是否是 Measure/Layout 阶段耗时过长。
   - **`RV Scroll` / `onCreateViewHolder` / `onBindViewHolder`**：验证假设：是否是 RecyclerView 的 item 创建或绑定导致主线程阻塞。
   - **`DrawFrame` (RenderThread)**：验证假设：是否是 GPU 执行或离屏渲染导致瓶颈。

2. **`performMeasure` > 5 ms 的优化措施**：
   - 将嵌套 `LinearLayout`/`RelativeLayout` 重构为 `ConstraintLayout`。
   - 检查是否存在 `wrap_content` 嵌套 `wrap_content` 的深层链，这会导致多次 measure pass。
   - 使用 `ViewStub` 延迟加载不可见的复杂子树。
   - 如果列表 item 的 measure 耗时过长，考虑简化 item 布局或使用异步 inflation。

3. **`performMeasure` 很短，但 `DrawFrame` 很长**：
   - **最可能瓶颈**：Overdraw 严重、GPU 填充率不足、或存在大量离屏渲染（如复杂的 clipPath、阴影、模糊效果）。
   - **进一步验证**：
     - 开启 "Debug GPU Overdraw" 观察颜色分布。
     - 使用 "Profile GPU Rendering" 查看红色/橙色条带是否占主导。
     - 检查自定义 View 的 `onDraw()` 中是否有 `saveLayer()`、`drawBitmap` 大图、或 `Path` 复杂运算。

#### 常见错误
- 看到卡顿就盲目优化布局，没有先用 Systrace 确认瓶颈阶段。
- 将 RenderThread 耗时过长归因于 CPU 主线程问题，忽略了 GPU 层面的 Overdraw 和离屏渲染。
