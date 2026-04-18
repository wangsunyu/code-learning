# 第二十一天 课后练习

## 1. 编码题：实现离线优先的新闻 Repository

基于 Retrofit + Room + Kotlin 协程，实现一个 `NewsRepository`：

- 提供 `fun getArticles(): Flow<List<ArticleEntity>>`，始终返回 Room 的数据流。
- 提供 `suspend fun refresh(): Result<Unit>`，发起网络请求并将结果写入 Room。
- 网络失败时，`Result` 应返回失败状态，但 UI 仍能从 Room 获取缓存数据。
- 额外要求：在 `refresh()` 中实现“缓存去重”逻辑——若某条新闻的 `id` 已存在且内容未变化，不更新其 `fetchedAt` 时间，避免无意义的 UI 刷新。

## 2. 编码题：新闻列表的 RecyclerView Adapter

编写一个 `NewsAdapter` 用于展示新闻列表：

- 每个 item 包含标题、摘要、封面图。
- 使用 Glide 加载封面图，配置占位图和错误图。
- 使用 `ListAdapter` + `DiffUtil` 实现高效的列表更新。
- 额外要求：处理“快速滑动”场景——当用户快速滑动列表时，暂停 Glide 请求；滑动停止后恢复请求。

## 3. 设计题：数据库表结构设计

设计 `ArticleEntity` 的 Room 表结构，要求：

- 包含主键 `id`、标题 `title`、摘要 `summary`、图片 URL `imageUrl`、内容 `content`、获取时间 `fetchedAt`。
- 讨论：是否需要将 `imageUrl` 单独抽离为另一张表？什么情况下需要规范化（Normalization），什么情况下应该反规范化（Denormalization）以简化查询？
- 额外要求：编写一个 Room `Query`，查询最近 7 天内获取的新闻，并按 `fetchedAt` 降序排列。

## 4. 源码阅读题：Room 的 Flow 自动重发机制

阅读 Room 生成的 DAO 实现代码（或通过 Android Studio 的 "Navigate to Generated Code" 查看），回答：

- 当 `ArticleDao.insertAll()` 被调用后，Room 是如何通知 `observeAll()` 的 Flow 重新发射数据的？
- `InvalidationTracker` 在其中扮演了什么角色？
- 如果一次性插入 1000 条数据，`InvalidationTracker` 会触发 1000 次重发还是 1 次？为什么？

## 5. 场景思考题：弱网环境下的缓存策略

假设用户处于地铁等弱网环境，新闻列表接口响应极慢（10 秒以上）。请设计缓存策略：

- 是否应该在 Retrofit/OkHttp 层配置 `max-stale`？如果配置， stale 时间应设为多久？
- 当用户下拉刷新时，UI 应如何反馈？是立即展示缓存并静默刷新，还是展示 Loading 并等待网络？
- 如果网络请求最终超时失败，应如何提示用户？
- 讨论：在什么情况下，你应该在 Repository 层手动维护“缓存过期时间”，而不是完全依赖 OkHttp 的 Cache 机制？
