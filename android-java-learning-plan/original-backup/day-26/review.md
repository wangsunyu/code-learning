# 第二十六天 作业批改标准

## 评分标准

| 维度 | 权重 | 说明 |
|------|------|------|
| Repository 设计 | 25% | 接口语义清晰、线程切换正确、异常处理完善、不泄露 Framework 依赖。 |
| PagingSource 实现 | 25% | Key 类型正确、三种 LoadParams 处理完整、边界条件（nextKey=null）无误。 |
| Database View | 20% | `@DatabaseView` 注解正确、在 Database 中注册、DAO 查询语法正确。 |
| 源码理解 | 15% | 准确描述 `load()` 线程、`invalidate()` 触发条件、`itemsBefore/After` 作用。 |
| 架构设计 | 10% | 双数据源数据流图清晰、cursor 迁移方案合理、错误降级策略可行。 |
| 场景思考 | 5% | 返回值类型设计合理、UI 订阅方案清晰、空缓存处理得当。 |

## 逐题讲解

### 练习 1：Repository 设计

#### 参考答案
```kotlin
class NewsRepository @Inject constructor(
    private val articleDao: ArticleDao,
    private val apiService: NewsApiService
) {
    fun observeArticles(): Flow<List<Article>> = articleDao.getAllArticles()
        .flowOn(Dispatchers.IO)

    suspend fun refresh(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.fetchLatestNews()
            articleDao.insertAll(response.articles)
            Result.success(Unit)
        } catch (e: Exception) {
            // 网络失败时不抛异常，返回失败结果
            Result.failure(e)
        }
    }
}
```

#### 核心思路
- `observeArticles()` 返回 Room 的 `Flow`，任何数据库变更都会自动推送到 UI 层。
- `refresh()` 使用 `Result<Unit>` 包裹结果：成功表示网络数据已写入本地；失败表示网络异常，但 UI 层仍可通过 `observeArticles()` 观察到本地缓存。
- 所有耗时操作都在 `Dispatchers.IO` 中执行，不会阻塞主线程。

#### 常见错误
- 在 `refresh()` 中网络失败后直接 `throw e`，导致调用方（通常是 ViewModel）需要额外捕获异常，破坏了 Repository 的封装性。
- 忘记使用 `flowOn(Dispatchers.IO)`，虽然 Room 的 Flow 默认在后台线程发射，但显式指定可以提高代码可读性。

---

### 练习 2：PagingSource 实现

#### 参考答案
```kotlin
class NewsPagingSource(
    private val api: NewsApiService
) : PagingSource<Int, Article>() {

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Article> {
        val page = params.key ?: 1
        return try {
            val response = api.getNews(page = page)
            LoadResult.Page(
                data = response.data,
                prevKey = if (page == 1) null else page - 1,
                nextKey = response.nextPage
            )
        } catch (e: Exception) {
            LoadResult.Error(e)
        }
    }

    override fun getRefreshKey(state: PagingState<Int, Article>): Int? {
        return state.anchorPosition?.let { anchorPosition ->
            val anchorPage = state.closestPageToPosition(anchorPosition)
            anchorPage?.prevKey?.plus(1) ?: anchorPage?.nextKey?.minus(1)
        }
    }
}
```

#### 核心思路
- `params.key` 在 `Refresh` 时可能为 null，因此默认从第 1 页开始。
- `prevKey` 只有在第 1 页时为 null，否则为 `page - 1`。
- `nextKey` 直接使用后端返回的 `nextPage`。如果后端返回 null，Paging 3 会自动停止 `Append` 加载。
- `getRefreshKey()` 用于在数据源失效（如数据库更新）后，Pager 能知道从哪一页重新开始加载，保持用户的滚动位置。

#### 常见错误
- `nextKey` 写死为 `page + 1`，如果后端已经没有更多数据，会导致无限加载。
- 忽略 `getRefreshKey()` 的实现，导致下拉刷新后列表总是回到顶部。

---

### 练习 3：Database View 与 DAO

#### 参考答案
```kotlin
@DatabaseView(
    "SELECT id, title, author FROM article WHERE isFavorite = 1"
)
data class FavoriteSummary(
    val id: String,
    val title: String,
    val author: String
)

@Database(
    entities = [Article::class],
    views = [FavoriteSummary::class],
    version = 1
)
abstract class ArticleDatabase : RoomDatabase() {
    abstract fun articleDao(): ArticleDao
    abstract fun favoriteSummaryDao(): FavoriteSummaryDao
}

@Dao
interface FavoriteSummaryDao {
    @Query("SELECT * FROM favorite_summary")
    fun getAll(): Flow<List<FavoriteSummary>>
}
```

#### 核心思路
- `@DatabaseView` 的 SQL 会在数据库初始化时自动执行 `CREATE VIEW IF NOT EXISTS favorite_summary AS ...`。
- `FavoriteSummary` 的字段名和类型必须与 SQL 查询结果完全匹配。
- DAO 中查询 View 的方式与查询普通表完全一致，但只能执行 SELECT，不能 INSERT/UPDATE/DELETE。

#### 常见错误
- 忘记在 `@Database(views = ...)` 中注册 `FavoriteSummary`，导致 Room 不会创建该 View。
- 在 `FavoriteSummaryDao` 中尝试写 `@Insert`，编译时会报错，因为 View 是只读的。

---

### 练习 4：PagingSource 源码分析

#### 参考答案
1. **`load()` 的线程**：`load()` 在 Paging 库内部管理的后台协程中执行。`Pager` 默认使用 `Dispatchers.IO`（或自定义的 `CoroutineDispatcher`）来调用 `load()`，开发者不需要手动切换线程。Paging 库通过协程的挂起机制保证线程安全。

2. **`invalidate()` 的作用**：标记当前 `PagingSource` 已失效，通知 `Pager` 需要重新创建 `PagingSource` 并从头加载数据。自动触发场景包括：Room 数据库中的关联表发生变更（如果 `PagingSource` 是基于 Room 的 `PositionalDataSource` 或 `LimitOffsetDataSource`）；开发者手动调用 `adapter.refresh()`。

3. **`itemsBefore` 和 `itemsAfter`**：这两个字段用于支持占位符（placeholders）。当 `PagingConfig.enablePlaceholders = true` 且数据总数已知时，设置 `itemsBefore` 和 `itemsAfter` 可以让 RecyclerView 在未加载的列表位置显示占位项（如灰色骨架屏），从而保持滚动条大小的稳定性。如果不需要占位符功能，可以始终设为 `COUNT_UNDEFINED`（即 `PagingSource.COUNT_UNDEFINED`）。

#### 常见错误
- 误以为 `load()` 在主线程执行，于是在内部又包了一层 `withContext(Dispatchers.IO)`，虽然不会出错，但增加了不必要的上下文切换。
- 将 `invalidate()` 和 `adapter.refresh()` 混为一谈。`invalidate()` 是数据源层面的失效，`refresh()` 是 UI 层面的主动刷新请求。

---

### 练习 5：双数据源分页架构设计

#### 参考答案
1. **数据流图**：
   - `UI` ← `PagingDataAdapter` ← `Pager.flow` ← `PagingSource`（查询 Room）
   - `Pager` ← `RemoteMediator`（网络-本地同步）
   - `RemoteMediator` → `Retrofit`（请求网络）
   - `RemoteMediator` → `Room`（写入数据库）
   - `PagingSource` 只从 Room 读取数据，不直接访问网络。

2. **下拉刷新时的 loadType**：
   - `RemoteMediator` 收到 `LoadType.REFRESH`：清空本地旧数据，从网络请求第一页，写入 Room。
   - `PagingSource` 收到 `LoadParams.Refresh`：从 Room 查询第一页数据并返回。
   - 两者是协同工作：`RemoteMediator` 先写数据库，`PagingSource` 再读数据库。

3. **cursor 分页迁移**：
   - 将 `PagingSource` 和 `RemoteMediator` 的 `Key` 类型从 `Int` 改为 `String`。
   - `nextKey` 不再计算 `page + 1`，而是直接使用后端返回的 `nextCursor`。
   - `RemoteMediator` 的数据库表中需要存储 `articleId` 到 `prevCursor`/`nextCursor` 的映射，以便在 `APPEND` 和 `PREPEND` 时找到正确的 cursor。

#### 常见错误
- 数据流图画反了，让 `PagingSource` 直接访问网络。这是 Paging 2 的模式，不是 Paging 3 推荐的离线优先模式。
- 认为 cursor 分页不需要 `RemoteMediator`，直接用 `PagingSource` 请求网络。这样会失去 Room 缓存和离线阅读的能力。

---

### 练习 6：Repository 错误降级策略

#### 参考答案
1. **返回值类型设计**：
```kotlin
data class RefreshResult(
    val isSuccess: Boolean,
    val isFromCache: Boolean,
    val exception: Throwable? = null
)
```
`NewsRepository.refresh()` 返回 `RefreshResult`：
- 网络成功 → `isSuccess=true, isFromCache=false`
- 网络失败但有本地缓存 → `isSuccess=false, isFromCache=true, exception=...`
- 网络失败且无本地缓存 → `isSuccess=false, isFromCache=false, exception=...`

2. **UI 订阅方案**：使用 **两个 Flow**。一个 `Flow<List<Article>>` 始终观察本地数据（Repository 的职责）；另一个 `Flow<RefreshResult>` 或 `SharedFlow<UiEvent>` 用于传递刷新状态（如显示提示条）。这样数据层和事件层分离，UI 逻辑更清晰。

3. **本地无缓存的处理**：Repository 可以返回一个特定的业务异常（如 `EmptyCacheException`），或者通过 `RefreshResult` 的 `isFromCache=false` 告知 UI 层展示空状态页面（如“网络异常，点击重试”）。

#### 常见错误
- 试图用一个 `Flow` 同时携带数据和刷新状态，导致类型复杂、难以维护。例如 `Flow<Pair<List<Article>, NetworkState>>` 会让每次数据更新都携带一个网络状态，语义不清晰。
- 网络失败后本地无缓存时直接返回空列表，UI 层无法区分“真的没有数据”和“网络失败导致没数据”，从而无法展示正确的空状态提示。
