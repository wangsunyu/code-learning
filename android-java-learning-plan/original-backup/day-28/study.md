# 第二十八天：周末项目 — 用 Jetpack 全套重构新闻客户端 v2

## 学习目标
1. 综合运用前四周所学的 Jetpack 组件，完成一个可编译运行的新闻客户端 v2。
2. 掌握单 Activity 多 Fragment 架构在真实项目中的落地方式，包括 Navigation、BottomNavigationView、DeepLink 的完整链路。
3. 实践 Repository 模式 + Room + Paging 3 的离线优先数据层设计。
4. 掌握 WorkManager 在真实项目中的集成方式，实现定时同步和缓存清理。
5. 理解 Jetpack 组件之间的生命周期协作，避免常见的生命周期边界错误。

## 核心概念

### 一、项目架构总览
新闻客户端 v2 采用典型的 Jetpack 分层架构：
- **UI 层**：Fragment + ViewBinding + Navigation + BottomNavigationView。所有页面跳转由 `NavController` 管理，DeepLink 统一收敛到 MainActivity。
- **状态层**：ViewModel + StateFlow。每个页面拥有独立的 ViewModel，跨页面共享状态使用导航图作用域的 ViewModel。
- **数据层**：Repository + Room + Retrofit + Paging 3。Room 是唯一数据源（SSOT），网络数据通过 RemoteMediator 写入 Room，UI 只观察 Room。
- **后台层**：WorkManager。包含 `SyncWorker`（每 6 小时同步新闻）和 `CleanupWorker`（每周清理旧数据）。
- **图片层**：Glide。负责新闻封面图加载与缓存。

### 二、单 Activity 多 Fragment 的页面结构
项目包含以下核心页面：
- `NewsListFragment`：新闻列表，支持下拉刷新。使用 Paging 3 的 `PagingDataAdapter` 展示分页数据。
- `NewsDetailFragment`：新闻详情，接收 `articleId` 参数，从 Room 查询详情并展示完整内容。
- `FavoriteFragment`：收藏列表，使用 Room Database View `FavoriteSummary` 展示只读摘要。
- `SearchFragment`（选做）：搜索页面，使用 SearchView + Flow debounce 实现实时搜索。

Navigation 设计要点：
- `NavHostFragment` 作为 Activity 的内容容器。
- `BottomNavigationView` 与 `NavController` 通过 `setupWithNavController()` 绑定，实现 Tab 切换。
- 列表页到详情页使用 `findNavController().navigate()` 传递 `articleId`。
- 详情页声明 DeepLink：`https://example.com/news/{id}`。

### 三、状态管理与配置变更恢复
UI 层使用 `collectLatest` 收集 `StateFlow`，确保在快速切换页面时不会产生竞争条件。

ViewModel 暴露 `UiState` 密封类：
```kotlin
sealed class UiState<out T> {
    object Loading : UiState<Nothing>()
    data class Success<T>(val data: T) : UiState<T>()
    data class Error(val message: String) : UiState<Nothing>()
}
```

配置变更（如旋转屏幕）时，ViewModel 会自动保留。对于列表滚动位置等视图状态，使用 `SavedStateHandle` 保存和恢复：
- 在 `NewsListFragment` 的 `onSaveInstanceState()` 中，将当前列表的第一个可见项位置存入 `SavedStateHandle`。
- 在 `onViewCreated()` 中，从 `SavedStateHandle` 读取位置并在数据加载完成后恢复滚动。

### 四、离线优先的数据层设计
数据流图：
```
UI (PagingDataAdapter)
  ↑
Pager.flow (Paging 3)
  ↑
PagingSource (查询 Room)
  ↑
Room Database
  ↑
RemoteMediator → Retrofit (网络请求)
```

关键设计决策：
- `NewsRepository` 暴露 `getNewsStream(): Flow<PagingData<Article>>`，内部构建 `Pager`。
- `RemoteMediator` 负责在本地数据不足时从网络加载更多数据，并写入 Room。
- `FavoriteSummaryDao` 使用 `@DatabaseView` 查询收藏摘要，避免在 UI 层写复杂 SQL。
- 所有数据库和网络操作都在 `Dispatchers.IO` 中执行。

### 五、WorkManager 集成与链式任务
项目中定义了两个 Worker：
- `SyncWorker`：每 6 小时执行一次，从网络拉取最新新闻并写入 Room。约束条件：Wi-Fi + 电量不低。
- `CleanupWorker`：每周执行一次，删除 7 天前的新闻数据，释放存储空间。

使用 `WorkManager.beginWith(syncWork).then(cleanupWork).enqueue()` 构建链式任务。虽然这两个任务的周期不同（一个是 6 小时，一个是 7 天），但在实际项目中可以分别独立调度。如果需要在每次同步后检查是否需要清理，可以将它们编排为一次性任务链。

### 六、Hilt 依赖注入（选做）
推荐使用 Hilt 进行依赖注入，主要注入点包括：
- `NewsRepository` 注入 `ArticleDao` 和 `NewsApiService`。
- `NewsViewModel` 注入 `NewsRepository`。
- `SyncWorker` 使用 `HiltWorkerFactory` 注入 Repository，避免在 Worker 中手动创建依赖。

## 源码分析

### Navigation 与 BottomNavigationView 的集成
```kotlin
val navHostFragment = supportFragmentManager
    .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
val navController = navHostFragment.navController
bottomNavigationView.setupWithNavController(navController)
```
- `setupWithNavController()` 内部会监听 `NavController` 的目的地变化，自动高亮对应的底部菜单项。
- 当用户点击底部菜单时，它会调用 `NavController.navigate()` 切换到对应的 Fragment。
- 默认行为下，底部导航切换不会压入新的返回栈条目，而是复用已有的 destination（通过 `restoreState` 和 `saveState` 实现）。

### Paging 3 与 RecyclerView 的绑定
```kotlin
val adapter = NewsPagingAdapter()
recyclerView.adapter = adapter

viewLifecycleOwner.lifecycleScope.launch {
    viewModel.newsFlow.collectLatest { pagingData ->
        adapter.submitData(pagingData)
    }
}
```
- `collectLatest` 确保在收到新的 `PagingData` 时，取消对旧数据的收集，避免竞争。
- `submitData()` 是挂起函数，它会一直运行直到该 `PagingData` 被完全处理。因此必须在协程中调用。

### WorkManager 的链式任务调度
```kotlin
val syncWork = PeriodicWorkRequestBuilder<SyncWorker>(6, TimeUnit.HOURS).build()
val cleanupWork = OneTimeWorkRequestBuilder<CleanupWorker>().build()

WorkManager.getInstance(context)
    .beginUniqueWork("news_maintenance", ExistingWorkPolicy.KEEP, syncWork)
    .then(cleanupWork)
    .enqueue()
```
- `beginUniqueWork` 确保不会重复创建相同的任务链。
- `then()` 表示前一个任务完成后才执行后一个任务。如果 `SyncWorker` 返回 `retry()`，`CleanupWorker` 会等待直到同步成功或失败。

## 最佳实践
1. **严格遵守单 Activity 架构**：除非有特殊需求，所有页面都应为 Fragment。避免在项目中混入第二个 Activity。
2. **Room 作为唯一数据源**：UI 层不直接观察网络请求，而是观察 Room 的 Flow。网络数据通过 Repository 写入 Room后自动刷新 UI。
3. **ViewModel 不持有 Fragment 引用**：ViewModel 的生命周期长于 Fragment，持有 Fragment 引用会导致内存泄漏。所有与视图相关的操作应在 Fragment 中完成。
4. **Navigation Action 与 DeepLink 配置正确**：确保每个需要外部入口的页面都声明了 DeepLink，并在 MainActivity 中调用 `handleDeepLink()`。
5. **WorkManager 任务幂等**：`SyncWorker` 在写入 Room 前应检查文章是否已存在，避免重复插入导致主键冲突。
6. **使用 `collectLatest` 收集分页数据**：普通的 `collect` 在快速切换页面时可能导致多个 `PagingData` 同时竞争提交给 Adapter。
7. **BottomNavigation 与返回行为一致**：默认配置下，底部导航切换不压栈，按返回键应退出应用而不是在 Tab 间回退。如果产品需求要求 Tab 间可返回，需要自定义 `OnNavigationItemSelectedListener`。

## 常见坑点
1. **在 Fragment 中直接操作数据库**：绕过 Repository 直接调用 DAO 会破坏架构分层，导致测试困难和代码重复。
2. **ViewModel 持有 Fragment 引用**：例如在 ViewModel 中传入 `Fragment` 或 `Context`（非 Application Context），配置变更后会泄漏。
3. **Navigation 回退栈管理混乱**：BottomNavigationView 默认不会在返回栈中压入 Tab 切换记录。如果手动调用 `navigate()` 切换 Tab，会导致按返回键时在 Tab 间反复横跳。
4. **StateFlow 使用 `collect` 而非 `collectLatest`**：在新闻列表快速切换分类时，旧的网络请求可能仍在执行，`collect` 会导致多个请求的结果依次提交，产生闪烁或数据错乱。
5. **WorkManager 任务未配置约束**：`SyncWorker` 如果没有设置网络约束，会在移动数据下执行，消耗用户流量并可能被投诉。
6. **DeepLink 参数类型不匹配**：详情页的 `articleId` 如果声明为 `integer`，但外部链接传入非数字字符串，会导致运行时崩溃。

## 知识延伸
- **动态功能模块（DFM）与 Navigation**：如果未来需要按需加载新闻视频模块，可以使用 `navigation-dynamic-features-fragment` 实现从 base 模块到 DFM 的导航，无需编译期引入模块依赖。
- **Jetpack Compose 迁移路径**：当前项目使用 Fragment + ViewBinding，但数据层（Repository、Room、WorkManager）与 UI 层完全解耦。未来迁移到 Compose 时，只需替换 Fragment 和 Adapter，数据层无需改动。
- **性能监控集成**：可以在 `SyncWorker` 和 `NewsListFragment` 中添加 Firebase Performance Monitoring 的自定义 trace，监控同步耗时和列表首帧渲染时间。
