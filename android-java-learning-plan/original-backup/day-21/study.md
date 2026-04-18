# 第二十一天：周末项目 — 基于 Retrofit + Room + Glide 的带离线缓存新闻客户端 v1

## 学习目标

1. 综合运用 Week 3 所学知识，搭建一个具备离线缓存能力的新闻客户端。
2. 实现网络层（Retrofit + OkHttp）、数据层（Room）、图片层（Glide）的完整链路。
3. 设计并实践离线优先（Offline-First）的缓存策略：有网时刷新，无网时展示本地数据。
4. 产出可独立运行的 Android 项目骨架，代码规范、模块职责清晰，能够为后续迭代（如分页、搜索、收藏）打下良好基础。

## 核心概念

### 一、离线优先架构

离线优先（Offline-First）的核心是：

1. **本地数据库为唯一数据源（SSOT, Single Source of Truth）**：UI 只观察 Room 的 `Flow` / `LiveData`，不直接观察网络请求结果。
2. **网络层作为刷新触发器**：有网络时发起请求，将结果写入 Room；UI 自动收到更新。
3. **无网降级**：网络请求失败时，UI 仍展示本地缓存，并提示用户“已离线，展示缓存内容”。

这种架构的优势在于：
- UI 逻辑简单，只需观察数据库。
- 网络异常不影响用户体验。
- 数据一致性由 Repository 层统一维护。

### 二、Repository 模式

Repository 是数据层的统一门面，屏蔽网络与本地存储的差异：

- `getNewsStream()`: 返回 `Flow<List<Article>>` 或 `LiveData<List<Article>>`，始终来自 Room。
- `refreshNews()`: 发起网络请求，成功后 `dao.insertAll(articles)`。
- `clearExpiredData()`: 清理超过 7 天的旧数据，控制磁盘增长。

Repository 的设计原则：
- 不持有 Android 框架类（如 `Context`、`Activity`）。
- 网络请求与数据库写入在后台线程（`Dispatchers.IO`）执行。
- 对外暴露统一的数据模型，不直接暴露网络响应体或数据库实体。

### 三、网络层设计

- **Retrofit**：定义 `NewsApiService`，返回 `Call<NewsResponse>` 或 Kotlin `suspend` 函数。`suspend` 函数更简洁，与协程和 Flow 配合更好。
- **OkHttp Cache**：配置 50MB 磁盘缓存，对新闻列表接口设置 `max-stale=1h` 以应对弱网。
- **错误处理**：统一封装 `Result<T>` 或自定义 `Sealed Class`，区分网络不可用、服务器错误（4xx/5xx）、解析异常、超时异常。

### 四、数据层设计

- **Room**：定义 `ArticleEntity` 表，包含主键 `id`、标题 `title`、摘要 `summary`、图片 URL `imageUrl`、内容 `content`、获取时间 `fetchedAt`。
- **OnConflictStrategy.REPLACE**：新闻列表以 `id` 或 `url` 为主键，重复数据直接替换，保证缓存与服务器一致。
- **Flow / LiveData**：Room 支持直接返回 `Flow<T>` 或 `LiveData<T>`，当数据库数据变化时自动重发。

### 五、图片层设计

- **Glide**：在 `RecyclerView.Adapter` 中使用 `Glide.with(fragment).load(url).into(imageView)`。
- **占位图与错误图**：配置 `placeholder` 与 `error` Drawable，提升用户体验。
- **尺寸控制**：通过 `override(imageWidth, imageHeight)` 避免加载原图，减少内存占用和滑动卡顿。

## 源码分析

### Repository 的 Flow 组合（逐行解读）

```kotlin
class NewsRepository(private val api: NewsApiService, private val dao: ArticleDao) {
    fun getArticles(): Flow<List<Article>> = dao.observeAll()

    suspend fun refresh(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val response = api.fetchTopNews()
            dao.insertAll(response.articles.map { it.toEntity() })
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
```
- `dao.observeAll()` 返回 `Flow<List<ArticleEntity>>`，Room 会在数据变化时自动发射新值。
- `refresh()` 使用 `withContext(Dispatchers.IO)` 确保网络请求和数据库写入在后台线程执行。
- `Result.success/failure` 是 Kotlin 标准库的内置结果封装，适合简洁的错误传递。

UI 层在 `onViewCreated` 中收集 `Flow`，在 `SwipeRefreshLayout.onRefresh` 中调用 `refresh()`：

```kotlin
viewLifecycleOwner.lifecycleScope.launch {
    viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
        viewModel.articles.collect { list ->
            adapter.submitList(list)
        }
    }
}
```

### Room 的 OnConflictStrategy.REPLACE（逐行解读）

```kotlin
@Insert(onConflict = OnConflictStrategy.REPLACE)
suspend fun insertAll(articles: List<ArticleEntity>)
```
- `OnConflictStrategy.REPLACE` 表示当主键冲突时，直接用新数据替换旧数据。
- 对于新闻列表，这保证了缓存始终与服务器最新数据一致，无需手动删除旧数据。
- 若业务需要保留历史记录（如收藏功能），则应使用 `OnConflictStrategy.IGNORE` 或自定义合并逻辑。

### Glide 的 RequestManager 生命周期绑定（逐行解读）

```kotlin
// 在 Fragment 中使用
Glide.with(this).load(article.imageUrl).into(holder.imageView)
```
- `Glide.with(this)` 中的 `this` 是 Fragment，Glide 会自动注入一个不可见的 `SupportRequestManagerFragment`。
- 该 Fragment 监听 `onDestroy()`，在页面销毁时自动取消未完成的请求，防止内存泄漏。
- 若误用 `Glide.with(requireContext().applicationContext)`，则不会自动取消请求，可能导致图片错位和内存泄漏。

## 最佳实践

1. **网络请求与数据库写入必须在后台线程（Dispatcher.IO）执行**，Room 和 Retrofit 的 `suspend` 函数默认不阻塞主线程。
2. **RecyclerView 必须实现 ViewHolder 复用**，并在 `onBindViewHolder` 中设置占位图，避免图片错位。
3. **数据库表应包含 `fetchedAt` 字段**，用于判断缓存新鲜度与定期清理。例如：只保留最近 7 天的新闻，避免数据库无限增长。
4. **OkHttp 添加 HttpLoggingInterceptor（DEBUG 模式）**，方便接口联调与缓存策略验证。生产环境应关闭或降级日志级别。
5. **UI 层只观察数据库，不直接处理网络响应**。网络请求的结果应通过写入数据库间接反映到 UI，保持数据流的单向性。

## 常见坑点

1. **在主线程直接调用 `api.fetchTopNews().execute()` 会触发 `NetworkOnMainThreadException`**，必须使用 `enqueue()` 或 `suspend` 函数。
2. **Room 的 `Flow` 在配置变更（如旋转屏幕）时会自动重放最新值**，但若使用 `LiveData` 需注意 `observe` 的生命周期绑定，避免重复订阅。
3. **Glide 的默认磁盘缓存策略对本地资源不缓存**，但网络图片默认缓存原始数据；若对同一张图片做了不同变换（如 `centerCrop` vs `fitCenter`），会生成不同缓存 key，磁盘占用会翻倍。
4. **未处理空数据状态**：网络请求返回空列表时，UI 应展示“暂无新闻”而不是空白页面。空白页面会让用户误以为应用卡死。
5. **Repository 中直接持有 Context 或 Activity 引用**：Repository 应是纯 Java/Kotlin 类，任何需要 Context 的操作（如文件存储）应通过接口注入，避免内存泄漏。

## 知识延伸

- **Paging 3 与 Room 的集成**：当新闻列表数据量增大时，可引入 Paging 3 实现分页加载。Paging 3 的 `PagingSource` 可以直接从 Room 数据库中读取，配合 `RemoteMediator` 实现网络-数据库双向分页。
- **WorkManager 与后台同步**：若需要定期在后台刷新新闻（如每天凌晨），可使用 WorkManager 发起网络请求并更新 Room 数据库。UI 无需关心同步时机，只需观察数据库即可。
- **Room 的数据库迁移（Migration）**：当 `ArticleEntity` 表结构变更（如新增 `isRead` 字段）时，必须通过 `Migration` 升级数据库版本，否则应用会崩溃。开发阶段可开启 `fallbackToDestructiveMigration()` 快速迭代，但生产环境严禁使用。
- **MVI 与新闻客户端的结合**：在更复杂的版本中，可以引入 MVI 架构，将 UI 状态封装为 `NewsUiState`（包含 `isLoading`、`articles`、`errorMessage`），通过单向数据流管理页面状态。
