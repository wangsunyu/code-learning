# 第三十一天 课后练习

## 编码题

### 练习 1：Overdraw 计算与优化（45 分钟）
假设一款旗舰手机的屏幕分辨率为 1440p（2560×1440），当前某个页面的平均 Overdraw 为 4x。
要求：
1. 计算该页面每帧消耗的 GPU 内存带宽（假设每像素 4 字节，60 fps）。写出完整计算过程。
2. 在真机上开启 "Debug GPU Overdraw"，构建一个包含三层重叠全屏背景的测试页面。记录优化前（三层背景）和优化后（移除冗余背景）的 Overdraw 可视化颜色差异。
3. 说明除了移除背景外，还有哪些技术手段可以降低 Overdraw（至少 3 种）。

### 练习 2：LinearLayout 源码分析（60 分钟）
阅读 AOSP 中 `android.widget.LinearLayout.measureVertical(int, int)` 方法的源码。
要求：
1. 解释为什么 `layout_weight` 会强制对 weighted child 进行第二次 measure pass。
2. 用伪代码或文字描述 `measureVertical` 中两次 pass 的逻辑流程。
3. 对比 `ConstraintLayout` 的 `onMeasure()`，说明 `ConstraintLayout` 如何将复杂度从 O(2n) 降低到 O(1)（相对于嵌套层数）。

### 练习 3：ConstraintLayout 重构与 Systrace 验证（90 分钟）
构建一个深度为 4 层的复杂布局，使用嵌套的 `LinearLayout` 和 `RelativeLayout`，至少包含 12 个 View。
要求：
1. 将该布局重构为单层 `ConstraintLayout`，保持完全相同的视觉输出。
2. 使用 Systrace 分别记录两种布局在 RecyclerView 中快速滚动 100 帧的 `performMeasure` / `performLayout` 耗时。
3. 报告两种布局的平均帧耗时（mean）和第 95 百分位帧耗时（p95），并分析差异原因。

### 练习 4：安全的 AsyncLayoutInflater（60 分钟）
实现一个 `AsyncDetailFragment`，使用 `AsyncLayoutInflater` 异步加载一个复杂详情页布局。
要求：
1. 用户可能在布局尚未加载完成时按返回键退出。确保此时不会将 inflated view attach 到已销毁的宿主，也不会抛出异常。
2. 确保不会出现内存泄漏（如 `OnInflateFinishedListener` 持有 Fragment 的强引用）。
3. 写出完整的生命周期同步逻辑（`onDestroyView()` 的处理、回调中的存活检查）。

### 练习 5：RecyclerView Prefetch 与异步 Inflation（90 分钟）
扩展 `RecyclerView.Adapter`，实现一个支持异步预创建 ViewHolder 的适配器。
要求：
1. 预取当前可见位置前后 3 个 item 的 ViewHolder。
2. 在 `onCreateViewHolder()` 被调用时，优先从异步预创建缓存中取出已完成的 view；如果缓存未命中，则回退到主线程同步 inflate。
3. 使用 `adb shell dumpsys gfxinfo` 测量快速 fling 时两种实现（无 prefetch vs 有 prefetch）的 jank 帧数（帧耗时 > 16 ms 的数量）。
4. 提供完整的 Adapter 代码和测量结果对比。

## 设计分析题

### 练习 6：复杂页面布局方案选型（60 分钟）
场景：你的团队需要实现一个电商商品详情页，页面结构如下：
- 顶部轮播图（高度固定）
- 商品标题和价格（动态高度）
- 规格选择器（横向滚动的 RecyclerView）
- 店铺信息卡片（固定高度）
- 底部固定购买栏
要求：
1. 分别评估使用纯 `ConstraintLayout`、纯 `NestedScrollView` + 多个子布局、以及 `CoordinatorLayout` + `AppBarLayout` 三种方案的优缺点。
2. 给出你的最终选型建议，并说明在 Measure/Layout/Draw 各阶段的性能预期。
3. 如果该页面需要支持"规格切换时价格区域高度变化"的动画，你的布局方案应如何适配？

## 场景思考题

### 练习 7：渲染卡顿排查实战（45 分钟）
场景：用户反馈你的应用在快速滑动一个复杂列表时明显卡顿。你使用 Systrace 捕获了滑动过程。
要求：
1. 列出你在 Systrace 中会重点查看的 3 个 tag 或 slice 名称，以及每个要验证的假设。
2. 如果 Systrace 显示 `Choreographer#doFrame` 中 `performTraversals` 的 `performMeasure` 切片很长（> 5 ms），你会采取哪些具体优化措施？
3. 如果 Systrace 显示 `performMeasure` 很短，但 `DrawFrame` 在 `RenderThread` 中耗时很长（> 10 ms），最可能的瓶颈是什么？你会如何进一步验证？
