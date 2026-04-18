# 第二十六天：Repository 模式、Paging 3 架构、Room Database Views

## 学习目标
1. 深入掌握 Repository 模式在 Android 分层架构中的定位，理解它如何屏蔽数据来源差异并向 UI 层暴露统一接口。
2. 精通 Paging 3 的加载机制、数据流设计以及 `RemoteMediator` 在双数据源场景下的边界处理。
3. 学会使用 Room Database Views 将复杂 SQL 查询虚拟化为只读表，简化 UI 查询逻辑。
4. 理解 Paging 3 内部的状态机转换，能够阅读关键源码并解释 `LoadResult` 的生成过程。
5. 掌握在 Repository 中结合 Kotlin Coroutines/Flow 实现线程安全、可测试的数据层。

## 核心概念

### 一、Repository 模式的正确实践
Repository 是数据层的单一入口（Single Source of Truth，SSOT），它的核心职责包括：
- **屏蔽数据来源差异**：对 UI 层而言，数据可能来自 Room 本地缓存、Retrofit 网络请求、SharedPreferences 或内存缓存，但 Repository 只暴露统一的接口（如 `Flow<List<Article>>` 或 `LiveData<List<Article>>`）。
- **处理网络刷新与本地回写**：当调用 `refresh()` 时，Repository 先从网络拉取数据，解析后写入 Room，UI 层通过观察 Room 的 Flow 自动获得最新数据。
- **错误降级**：网络请求失败时，Repository 应返回本地缓存数据，而不是将异常直接抛给 UI 层。UI 层只需要知道“当前数据是否来自缓存”这一状态。
- **配合依赖注入**：通过 Hilt 或 Koin 将 Repository 注入到 ViewModel 中，便于单元测试时替换为 Fake 实现。

Repository 的设计原则：
- 方法命名应体现数据源语义：`observeArticles()` 表示持续观察本地数据流；`refreshArticles()` 表示主动触发网络刷新；`fetchArticlesOnce()` 表示仅获取一次网络数据。
- 不要在 Repository 中持有 Android Framework 依赖（如 `Context`、`Activity`），否则会导致测试困难和内存泄漏。
- 使用 `withContext(Dispatchers.IO)` 明确线程切换，避免在 UI 线程执行数据库或网络操作。

### 二、Paging 3 架构与数据流
Paging 3 是 Android 官方推荐的分页加载库，基于 Kotlin Coroutines/Flow，核心组件包括：
- **PagingSource**：定义如何加载分页数据。它接收 `LoadParams`（包含页码和加载大小），返回 `LoadResult`（成功时返回 `LoadResult.Page`，失败时返回 `LoadResult.Error`）。
- **RemoteMediator**：用于网络-本地双数据源的分页同步。当本地数据耗尽时，`RemoteMediator` 会触发网络请求，将新数据写入数据库，然后通知 Paging 3 重新加载。
- **Pager**：通过 `PagingConfig` 和 `PagingSource` 构建 `Flow<PagingData<T>>`。
- **PagingDataAdapter**：RecyclerView 专用 Adapter，内置 DiffUtil，能够高效处理分页数据的增量更新。

加载流程：`Pager` → `PagingConfig`（配置页大小、预加载距离） → `PagingSource.load(params)` → `LoadResult.Page(data, prevKey, nextKey)` → `PagingDataAdapter` 提交数据。

### 三、Room Database Views
Room 2.1+ 支持 `@DatabaseView` 注解，允许将复杂的 SQL 查询映射为只读实体类。其底层实现是 SQLite 的 `CREATE VIEW` 语句。

使用场景：
- 当 UI 需要展示的数据涉及多表 JOIN、聚合函数（COUNT、SUM）或子查询时，直接在 DAO 中写复杂 SQL 会导致代码难以维护。通过 `@DatabaseView` 将查询虚拟化为一个“表”，DAO 中只需像查询普通表一样 `SELECT * FROM article_summary`。
- Database View 是只读的，不能执行 INSERT、UPDATE、DELETE 操作。如果需要修改数据，应修改底层实体表，Room 会在下次查询 View 时自动反映变化。

### 四、Paging 3 的状态机
`PagingSource` 的 `load()` 方法接收的 `LoadParams` 有三种类型：
- `LoadParams.Refresh`：首次加载或刷新时触发，key 通常为 null 或初始页码。
- `LoadParams.Append`：向列表末尾追加数据时触发，key 为 `nextKey`。
- `LoadParams.Prepend`：向列表开头追加数据时触发，key 为 `prevKey`。

返回的 `LoadResult.Page` 包含三个关键字段：
- `data`：本次加载的数据列表。
- `prevKey`：上一页的页码，如果为 null 表示没有上一页。
- `nextKey`：下一页的页码，如果为 null 表示到达末尾。

如果 `nextKey` 设置错误（例如网络已经没有更多数据但返回了非 null 的 key），会导致 Paging 3 无限触发加载，造成性能问题和用户体验下降。

### 五、RemoteMediator 的边界处理
`RemoteMediator` 的 `load()` 方法返回 `MediatorResult`：
- `MediatorResult.Success(endOfPaginationReached = true)`：网络数据已耗尽，Paging 3 不会再触发 `RemoteMediator`。
- `MediatorResult.Success(endOfPaginationReached = false)`：网络还有更多数据，Paging 3 会在用户滚动到阈值时再次触发。
- `MediatorResult.Error(throwable)`：网络请求失败，Paging 3 会将错误状态暴露给 UI 层（通过 `CombinedLoadStates`）。

在 `RemoteMediator` 中，通常需要：
1. 查询数据库中最后一条数据的页码或远程 key。
2. 根据 key 发起网络请求。
3. 清空旧数据（如果是刷新）或将新数据追加到数据库。
4. 返回正确的 `MediatorResult`。

## 源码分析

### PagingSource.load() 状态机
```kotlin
abstract class PagingSource<Key : Any, Value : Any> {
    abstract suspend fun load(params: LoadParams<Key>): LoadResult<Key, Value>
}
```
- `PagingSource` 是一个抽象类，开发者需要实现 `load()` 方法。
- `LoadParams` 是一个密封类，有三个子类：`Refresh`、`Append`、`Prepend`。`Key` 的类型由开发者定义，常见的是 `Int`（页码）或 `String`（nextPageUrl）。
- `LoadResult` 也是一个密封类，有两个子类：`Page` 和 `Error`。`Page` 的 `itemsBefore` 和 `itemsAfter` 字段用于支持占位符（placeholders），当数据总数已知时可以提供更佳的滚动体验。

### RemoteMediator.load() 关键逻辑
```kotlin
override suspend fun load(
    loadType: LoadType,
    state: PagingState<Int, Article>
): MediatorResult {
    val page = when (loadType) {
        LoadType.REFRESH -> {
            val remoteKeys = getRemoteKeyClosestToCurrentPosition(state)
            remoteKeys?.nextKey?.minus(1) ?: 1
        }
        LoadType.PREPEND -> {
            val remoteKeys = getRemoteKeyForFirstItem(state)
            val prevKey = remoteKeys?.prevKey
                ?: return MediatorResult.Success(endOfPaginationReached = remoteKeys != null)
            prevKey
        }
        LoadType.APPEND -> {
            val remoteKeys = getRemoteKeyForLastItem(state)
            val nextKey = remoteKeys?.nextKey
                ?: return MediatorResult.Success(endOfPaginationReached = remoteKeys != null)
            nextKey
        }
    }

    try {
        val apiResponse = service.getArticles(page = page, pageSize = state.config.pageSize)
        val articles = apiResponse.articles
        val endOfPaginationReached = articles.isEmpty()

        db.withTransaction {
            if (loadType == LoadType.REFRESH) {
                db.remoteKeysDao().clearRemoteKeys()
                db.articleDao().clearArticles()
            }
            val prevKey = if (page == 1) null else page - 1
            val nextKey = if (endOfPaginationReached) null else page + 1
            val keys = articles.map {
                RemoteKeys(articleId = it.id, prevKey = prevKey, nextKey = nextKey)
            }
            db.remoteKeysDao().insertAll(keys)
            db.articleDao().insertAll(articles)
        }

        return MediatorResult.Success(endOfPaginationReached = endOfPaginationReached)
    } catch (exception: IOException) {
        return MediatorResult.Error(exception)
    } catch (exception: HttpException) {
        return MediatorResult.Error(exception)
    }
}
```
- 第 1-3 行：方法签名接收 `loadType`（REFRESH、APPEND、PREPEND）和 `state`（当前分页状态）。
- 第 4-17 行：根据 `loadType` 计算当前需要请求的页码。对于 `REFRESH`，通常从第一页开始；对于 `APPEND`，从数据库中最后一条数据关联的 `nextKey` 获取。
- 第 20-22 行：发起网络请求，并判断是否已经到达最后一页（返回数据为空）。
- 第 24-33 行：在数据库事务中更新数据。如果是刷新，先清空旧数据和 remote keys；然后插入新文章和对应的页码信息。
- 第 35-38 行：返回 `MediatorResult`。如果网络异常，返回 `Error`，Paging 3 会将错误状态合并到 `CombinedLoadStates` 中。

### Room DatabaseView 生成逻辑
```java
// RoomDatabase 初始化时执行
List<DatabaseView> views = mDatabaseConfiguration.views;
for (DatabaseView view : views) {
    db.execSQL("CREATE VIEW IF NOT EXISTS " + view.viewName + " AS " + view.query);
}
```
- Room 在 `RoomDatabase.Callback.onCreate()` 和 `onOpen()` 中会自动执行 `CREATE VIEW IF NOT EXISTS`。
- 开发者只需在实体类上标注 `@DatabaseView("SELECT ...")`，并在 `@Database` 注解的 `views` 数组中注册该类即可。
- 由于 View 是虚拟表，不占用额外的存储空间（除非底层查询涉及临时表），但查询时仍然执行原始 SQL，因此复杂 View 的查询性能取决于 SQLite 的查询优化器。

## 最佳实践
1. **Repository 方法命名区分语义**：`observeArticles()` 返回本地 Flow；`refreshArticles()` 触发网络刷新；`fetchArticlesOnce()` 仅获取一次网络数据。命名清晰可以减少团队协作中的误用。
2. **Paging 3 使用 nextPageUrl 而非数字页码**：当后端 API 返回下一页链接时，将 `Key` 类型设为 `String`，直接存储 URL。这样即使后端分页逻辑变化（如改为 cursor 分页），客户端也无需修改。
3. **Database View 仅用于只读查询**：不要在 View 上尝试 INSERT/UPDATE，这会导致 SQLite 编译错误。如果需要修改数据，应操作底层实体表。
4. **在 Repository 中明确线程切换**：使用 `withContext(Dispatchers.IO)` 包裹数据库和网络操作，确保不会阻塞主线程。对于 Flow，可以在 `flowOn(Dispatchers.IO)` 中统一指定。
5. **RemoteMediator 中正确处理 `endOfPaginationReached`**：网络返回空列表时，必须将 `endOfPaginationReached` 设为 true，否则 Paging 3 会持续触发 APPEND 加载，造成无限循环请求。
6. **PagingData 不可复用**：每次刷新或重新订阅时，都需要从 `Pager` 重新获取 `Flow<PagingData<T>>`。旧的 `PagingData` 在提交新的之后应被丢弃。
7. **使用 `CombinedLoadStates` 驱动 UI 状态**：通过监听 `loadStateFlow`，可以在 UI 层展示加载中、加载失败、空数据等状态，而不需要额外的 ViewModel 状态管理。

## 常见坑点
1. **PagingData 不可复用**：尝试将旧的 `PagingData` 重新提交给 Adapter 会导致崩溃或数据不更新。每次刷新必须重新订阅 `Pager.flow`。
2. **RemoteMediator 未正确处理 `endOfPaginationReached`**：如果网络已经没有更多数据，但 `nextKey` 未设为 null 或 `endOfPaginationReached` 为 false，会导致列表滚动到底部时无限触发网络请求。
3. **Room Database View 字段类型与 SQL 不匹配**：例如 SQL 中 `COUNT(*)` 返回 `Long`，但 View 实体类中将字段声明为 `Int`，会导致 Room 编译错误。
4. **在 PagingSource 中直接操作数据库主线程**：虽然 `load()` 在 Paging 库管理的后台协程中执行，但如果内部没有使用 `withContext(Dispatchers.IO)`，在某些自定义调度器下仍可能阻塞主线程。
5. **Repository 直接暴露 `PagingDataAdapter`**：Repository 应该只返回数据流（`Flow<PagingData<T>>`），Adapter 的创建和绑定属于 UI 层职责。
6. **忽略 `RemoteMediator` 的 PREPEND 逻辑**：很多开发者只实现了 APPEND，忽略了 PREPEND。如果用户需要支持向上滚动加载历史数据，PREPEND 的实现同样重要。

## 知识延伸
- **Paging 3 与 Compose 集成**：`androidx.paging:paging-compose` 提供了 `collectAsLazyPagingItems()` 扩展函数，可以直接在 LazyColumn/LazyRow 中使用 `PagingData`，无需 `PagingDataAdapter`。
- **Room 的 FTS（全文搜索）与 Database View 结合**：可以创建基于 FTS4 虚拟表的 Database View，为新闻客户端提供高性能的搜索摘要视图。
- **离线优先（Offline-First）架构**：Repository + Room + RemoteMediator 是实现离线优先的核心模式。所有 UI 操作先写入本地数据库，再通过 WorkManager 或后台协程同步到服务器，确保用户在网络不稳定时仍能正常使用应用。
