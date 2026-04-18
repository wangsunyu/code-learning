# 第二十一天 作业批改标准

## 评分维度（满分 100）

| 维度 | 权重 | 评分标准 |
|------|------|----------|
| Repository 实现 | 20% | 严格遵守 Offline-First，UI 始终观察 Room，网络仅作为刷新触发器；缓存去重逻辑正确。 |
| Adapter 实现 | 20% | 使用 ListAdapter + DiffUtil，Glide 配置合理，滑动暂停策略正确。 |
| 数据库设计 | 20% | 表结构设计合理，能正确讨论规范化与反规范化的适用边界，SQL 查询正确。 |
| 源码阅读 | 20% | 准确描述 InvalidationTracker 的作用与批量插入的触发机制。 |
| 场景思考 | 20% | 弱网缓存策略具体可行，能区分 OkHttp Cache 与 Repository 层缓存管理的适用边界。 |

## 逐题讲解

### 练习 1：实现离线优先的新闻 Repository

**参考答案骨架：**

```kotlin
class NewsRepository(private val api: NewsApiService, private val dao: ArticleDao) {
    fun getArticles(): Flow<List<ArticleEntity>> = dao.observeAll()

    suspend fun refresh(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val response = api.fetchTopNews()
            val newArticles = response.articles.map { it.toEntity(System.currentTimeMillis()) }

            // 缓存去重：若内容未变化，保留旧的 fetchedAt
            val existing = dao.getAll().associateBy { it.id }
            val toInsert = newArticles.map { new -
                val old = existing[new.id]
                if (old != null && old.title == new.title && old.summary == new.summary) {
                    old // 内容未变，保留旧时间
                } else {
                    new
                }
            }
            dao.insertAll(toInsert)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
```

**核心思路分析：**
离线优先的核心是“数据库即唯一数据源”。Repository 的 `getArticles()` 永远返回数据库的 Flow，网络请求只负责刷新数据库。缓存去重可以避免无意义的 UI 刷新，提升用户体验。

**常见错误提醒：**
- 在 Repository 中直接返回网络请求的 `Flow` 或 `LiveData`，破坏了 Offline-First 原则。
- 未使用 `withContext(Dispatchers.IO)`，导致网络请求或数据库写入在主线程执行。
- 缓存去重逻辑缺失，导致每次刷新都触发 UI 重绘。

### 练习 2：新闻列表的 RecyclerView Adapter

**参考答案骨架：**

```kotlin
class NewsAdapter : ListAdapter<ArticleEntity, NewsAdapter.ViewHolder>(DiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_news, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val article = getItem(position)
        holder.title.text = article.title
        holder.summary.text = article.summary
        Glide.with(holder.imageView)
            .load(article.imageUrl)
            .placeholder(R.drawable.placeholder)
            .error(R.drawable.error)
            .override(200, 150)
            .centerCrop()
            .into(holder.imageView)
    }

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val title: TextView = itemView.findViewById(R.id.title)
        val summary: TextView = itemView.findViewById(R.id.summary)
        val imageView: ImageView = itemView.findViewById(R.id.image)
    }

    class DiffCallback : DiffUtil.ItemCallback<ArticleEntity>() {
        override fun areItemsTheSame(old: ArticleEntity, new: ArticleEntity) = old.id == new.id
        override fun areContentsTheSame(old: ArticleEntity, new: ArticleEntity) = old == new
    }
}
```

滑动暂停策略：
```kotlin
recyclerView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
    override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
        when (newState) {
            RecyclerView.SCROLL_STATE_DRAGGING, RecyclerView.SCROLL_STATE_SETTLING ->
                Glide.with(fragment).pauseRequests()
            RecyclerView.SCROLL_STATE_IDLE ->
                Glide.with(fragment).resumeRequests()
        }
    }
})
```

**核心思路分析：**
`ListAdapter` + `DiffUtil` 是现代 RecyclerView 的标准写法，可以自动计算最小更新集。Glide 的 `pauseRequests()` / `resumeRequests()` 是快速滑动场景下的经典优化手段。

**常见错误提醒：**
- 未使用 `ListAdapter`，手动调用 `notifyDataSetChanged()`，导致列表更新没有动画且性能差。
- Glide 未配置 `override()`，加载原图导致内存占用过高。
- 滑动暂停策略实现错误，如在 `onScrolled` 中频繁调用 `pauseRequests()`。

### 练习 3：数据库表结构设计

**参考答案：**

```kotlin
@Entity(tableName = "article")
data class ArticleEntity(
    @PrimaryKey val id: String,
    val title: String,
    val summary: String,
    val imageUrl: String,
    val content: String,
    val fetchedAt: Long
)
```

SQL 查询：
```sql
@Query("SELECT * FROM article WHERE fetchedAt >= :sevenDaysAgo ORDER BY fetchedAt DESC")
fun observeRecent(sevenDaysAgo: Long): Flow<List<ArticleEntity>>
```

规范化 vs 反规范化：
- 对于新闻列表这种“读多写少、结构简单”的场景，反规范化（将所有字段放在一张表）更合适，可以简化查询、减少 JOIN 开销。
- 如果需要支持“一张新闻配多张图片”或“图片有独立元数据（如宽高、版权）”，则应将 `imageUrl` 抽离为独立的 `ArticleImageEntity` 表，通过外键关联。

**核心思路分析：**
数据库设计的核心是权衡查询复杂度与数据一致性。新闻列表的查询模式是“按时间倒序查全部字段”，单表反规范化是最优解。只有在字段关系复杂或需要频繁单独更新某部分数据时，才考虑规范化。

**常见错误提醒：**
- 过度规范化，将简单字段拆分到多张表，导致查询需要多次 JOIN。
- 未考虑 `fetchedAt` 字段的作用，导致无法清理过期数据。
- SQL 查询中未使用索引字段过滤，导致全表扫描。

### 练习 4：源码阅读题

**参考答案：**

1. 当 `ArticleDao.insertAll()` 被调用后，Room 会通过 `InvalidationTracker` 监控受影响的表。`InvalidationTracker` 内部维护了一个 `Observer` 列表，每个观察某张表的 Flow 对应一个 Observer。当表数据变化时，`InvalidationTracker` 会标记该表为“无效”，并在事务提交后通知所有相关 Observer 重新查询。
2. `InvalidationTracker` 的角色是“表级变更通知器”。它不监听具体行，而是监听整张表的 INSERT/UPDATE/DELETE 操作。
3. 一次性插入 1000 条数据只会触发 1 次重发。因为 Room 的插入操作通常包裹在一个事务中，`InvalidationTracker` 在事务提交后才统一通知，而不是每插入一行就通知一次。

**核心思路分析：**
`InvalidationTracker` 是 Room 响应式能力的核心。理解它的“表级”和“事务级”通知机制，有助于排查 Flow 不触发或频繁触发的问题。

**常见错误提醒：**
- 认为 `InvalidationTracker` 会触发 1000 次重发，忽略了 Room 事务的批量提交机制。
- 误以为 `InvalidationTracker` 监听具体行的变化，实际上它只监听表级变化。

### 练习 5：场景思考题

**参考答案要点：**

1. 弱网环境下可以配置 `max-stale=1h` 或 `max-stale=1d`，允许在离线或弱网时返回过期缓存，避免空白页面。
2. UI 反馈策略：建议采用“立即展示缓存 + 静默刷新”的策略。用户下拉刷新时，先展示本地缓存，同时发起网络请求；网络返回后自动更新。若网络失败，显示“已离线，展示缓存内容”的提示。
3. 网络请求超时失败后，应通过 Snackbar 或 Toast 提示用户“网络连接失败，已展示缓存内容”，而不是崩溃或显示空白页面。
4. Repository 层手动维护缓存过期时间的场景：
   - 当缓存策略需要与业务逻辑强耦合时（如“用户手动刷新后 5 分钟内不再自动刷新”）。
   - 当 OkHttp Cache 无法满足复杂条件时（如需要结合用户登录状态、地理位置等动态决定缓存有效期）。
   - 当需要跨多个接口共享缓存失效逻辑时。

**核心思路分析：**
弱网环境下的缓存策略是移动应用的核心体验优化点。OkHttp Cache 适合通用的 HTTP 级缓存，而 Repository 层缓存管理适合业务级缓存策略。两者可以叠加使用。

**常见错误提醒：**
- 弱网时展示 Loading 并阻塞 UI，导致用户体验极差。
- 完全依赖 OkHttp Cache，忽略了业务层对缓存新鲜度的特殊要求。
- 网络失败后未展示缓存数据，导致页面空白。
