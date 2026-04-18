# 第七天：列表展示 — RecyclerView 基础与 Adapter 模式

## 学习目标
1. 掌握 RecyclerView 的核心组件：Adapter、ViewHolder、LayoutManager。
2. 理解 ViewHolder 复用机制，学会处理列表点击事件。
3. 能够使用简单的 ItemDecoration 和动画美化列表。

## 核心概念

### 1. RecyclerView 架构
`RecyclerView` 是 Android 推荐的高性能列表控件，相比旧的 `ListView`，它的核心改进是**强制使用 ViewHolder 模式**和**四级缓存机制**。

核心角色：
- **Adapter**：数据与视图的绑定器。负责创建 ViewHolder 和绑定数据。
- **ViewHolder**：缓存列表项视图的容器，避免重复 `findViewById`。
- **LayoutManager**：决定列表项的排列方式。常用：`LinearLayoutManager`（线性）、`GridLayoutManager`（网格）、`StaggeredGridLayoutManager`（瀑布流）。
- **ItemDecoration**：添加分割线、间距、偏移。
- **ItemAnimator**：控制列表数据变更时的动画效果。

### 2. ViewHolder 复用机制
RecyclerView 的缓存分为四级：
1. **mAttachedScrap / mChangedScrap**：屏幕内可见的 ViewHolder，布局变化时快速复用。
2. **mCachedViews**：刚滑出屏幕的 ViewHolder（默认缓存 2 个），可直接复用。
3. **ViewCacheExtension**：开发者自定义的缓存层（极少使用）。
4. **RecycledViewPool**：按 ViewType 分类的缓存池，无上限（受内存限制），是最终复用来源。

当列表滚动时，滑出屏幕的 ViewHolder 会被回收（`onViewRecycled()`），新进入屏幕的项从缓存池中取一个旧 ViewHolder，重新绑定数据（`onBindViewHolder()`）。这种机制使得 RecyclerView 即使展示百万条数据，也只需维护少量 View 实例。

### 3. Adapter 三剑客
重写 Adapter 必须实现三个方法：
- `onCreateViewHolder(ViewGroup parent, int viewType)`：创建新的 ViewHolder。
- `onBindViewHolder(VH holder, int position)`：将数据绑定到 ViewHolder。
- `getItemCount()`：返回数据总数。

### 4. 数据更新与 DiffUtil
- `notifyDataSetChanged()`：全量刷新，简单粗暴，性能差，会丢失 item 动画。
- `notifyItemChanged(position)`：局部刷新指定位置。
- `DiffUtil`（进阶）：计算新旧数据集的差异，生成最小更新指令集（`DiffUtil.Callback`），配合 `ListAdapter`（Android X）实现高效的增量更新和动画。

### 5. 点击事件处理
RecyclerView 没有提供类似 `ListView` 的 `setOnItemClickListener()`，推荐在 `onBindViewHolder` 中为每个 item 的 root view 单独设置 `OnClickListener`，或者通过接口回调将点击事件抛给 Activity/Fragment。

## 源码分析重点
1. `RecyclerView.Recycler.tryGetViewHolderForPosition()`：理解缓存查找的优先级顺序（Scrap → Cache → Pool → Create）。
2. `RecyclerView.LayoutManager` 的 `layoutChunk()`，理解列表是如何一块一块被填充到屏幕上的。

## 最佳实践
1. 始终使用 `RecyclerView` 替代 `ListView`，新项目不应再使用 `ListView`。
2. `onBindViewHolder()` 中不要做耗时操作（如图片解码、网络请求），这些应异步处理。
3. 不同的 item 类型使用 `getItemViewType()` 区分，缓存池按 viewType 隔离。
4. 数据量较大或频繁更新时，使用 `ListAdapter` + `DiffUtil` 替代手写 `notifyXxx`。
5. 列表分割线优先使用 `ItemDecoration`，而不是在 item 布局底部加一条 View。

## 常见坑点
1. `onCreateViewHolder()` 和 `onBindViewHolder()` 职责混淆：前者只负责"创建"，后者只负责"绑定"。
2. 在 `onBindViewHolder()` 中设置监听器时直接使用 `position`，但数据变化后 position 可能过时。应使用 `holder.getAdapterPosition()` 或 `holder.getBindingAdapterPosition()`。
3. 忘记设置 `LayoutManager`，导致 RecyclerView 运行时空白且不报错。
4. 图片加载框架（如 Glide）未绑定 RecyclerView 生命周期，快速滑动时图片请求堆积导致卡顿。
5. `notifyDataSetChanged()` 调用过于频繁，导致列表闪烁、动画丢失、性能下降。
