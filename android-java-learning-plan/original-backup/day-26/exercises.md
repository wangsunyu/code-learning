# 第二十六天 课后练习

## 编码题

### 练习 1：Repository 设计（60 分钟）
为一款新闻客户端设计并实现一个 `NewsRepository`，要求满足以下业务需求：
- `observeArticles(): Flow<List<Article>>` 始终返回 Room 中的本地数据，UI 层通过收集该 Flow 自动刷新。
- `refresh(): Result<Unit>` 从网络拉取最新新闻列表并写入 Room。网络失败时返回本地缓存，不抛出异常，而是通过 `Result` 的 `failure` 分支告知 UI 层当前为缓存数据。
- 内部使用依赖注入获取 `ArticleDao` 和 `NewsApiService`。
要求：写出完整的 Kotlin 实现，包含线程切换和异常处理逻辑。

### 练习 2：PagingSource 实现（45 分钟）
后端新闻列表 API 的返回结构如下：
```json
{
  "data": [...],
  "nextPage": 3
}
```
请基于 Retrofit 实现一个 `NewsPagingSource`，要求：
1. `Key` 类型为 `Int`，表示页码。
2. 正确处理 `LoadParams.Refresh`、`Append`、`Prepend`。
3. 网络异常时返回 `LoadResult.Error`。
4. 当 `nextPage` 为 null 时，正确设置 `nextKey` 为 null，防止无限加载。

### 练习 3：Database View 与 DAO（45 分钟）
你的新闻表 `article` 包含字段：`id`、`title`、`author`、`content`、`isFavorite`、`publishedAt`。现在需要为"收藏摘要"页面创建一个只读视图，只展示被收藏的文章的 `id`、`title`、`author`。
要求：
1. 使用 `@DatabaseView` 定义 `FavoriteSummary` 实体类。
2. 在 `ArticleDatabase` 中注册该 View。
3. 编写 `FavoriteSummaryDao`，提供 `getAll(): Flow<List<FavoriteSummary>>` 方法。

## 源码阅读题

### 练习 4：PagingSource 源码分析（45 分钟）
阅读 `androidx.paging.PagingSource` 源码，回答以下问题：
1. `load()` 方法在哪个线程执行？Paging 库如何保证线程安全？
2. `invalidate()` 的作用是什么？在什么情况下会自动触发？
3. `LoadResult.Page` 中的 `itemsBefore` 和 `itemsAfter` 字段有什么作用？什么场景下需要设置它们？

## 设计分析题

### 练习 5：双数据源分页架构设计（60 分钟）
场景：你的新闻客户端需要支持离线阅读。首页新闻列表采用 Paging 3 + Room + RemoteMediator 架构。
要求：
1. 画出数据流图，标明 `Pager`、`PagingSource`、`RemoteMediator`、`Room`、`Retrofit`、`UI` 之间的关系。
2. 说明当用户下拉刷新时，`RemoteMediator` 和 `PagingSource` 分别会收到什么 `loadType`，以及各自应该执行什么操作。
3. 讨论如果后端分页从"数字页码"改为"cursor 分页"（返回 `nextCursor: String`），Paging 3 的 `Key` 类型和 `RemoteMediator` 逻辑需要如何调整。

## 场景思考题

### 练习 6：Repository 错误降级策略（30 分钟）
场景：用户在地铁中打开新闻客户端，网络信号极弱。`NewsRepository.refresh()` 发起网络请求后超时失败。此时 UI 层需要展示本地缓存的新闻，同时在列表顶部显示一个"网络异常，展示缓存数据"的提示条。
要求：
1. 设计 `NewsRepository.refresh()` 的返回值类型，使其能同时携带"数据是否来自缓存"和"是否有网络错误"两个状态。
2. 说明 UI 层应如何订阅数据流（是使用一个 Flow 还是两个 Flow），并解释你的设计理由。
3. 如果网络请求失败后本地也没有缓存数据，Repository 应如何处理？
