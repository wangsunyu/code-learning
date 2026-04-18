# 第十六天 课后练习

## 1. 源码阅读：Room 生成的 _Impl

编译一个包含 `@Entity`、`@Dao`、`@Database` 的 Room 项目，打开 `build/generated/source/kapt/` 目录，阅读生成的 `*_Impl.java` 文件，回答：
- `UserDao_Impl` 是如何将 `@Query("SELECT * FROM users WHERE age > :minAge")` 转换为 `Cursor` 查询的？参数 `:minAge` 在生成代码中是如何绑定的？
- `AppDatabase_Impl.createAllTables()` 中是否包含索引创建语句？索引名遵循什么规则？
- `@Insert` 方法在生成代码中使用了 `SupportSQLiteStatement` 还是 `SQLiteDatabase.insert()`？它如何处理 `onConflict` 策略？

## 2. 编码实践：复杂 Migration

假设你的应用从 v1 升级到 v2，需要：
- 在 `users` 表中新增 `email` 列（TEXT，允许 NULL）；
- 创建联合索引 `(age, city)`；
- 将旧数据中 `age < 18` 的记录迁移到新表 `minor_users`，并从 `users` 中删除。

编写一个 `Migration(1, 2)` 实现上述逻辑，并确保事务安全。

## 3. 查询优化：EXPLAIN QUERY PLAN

给定以下 Entity 和 Query：
```kotlin
@Entity(tableName = "articles")
data class Article(
    @PrimaryKey val id: String,
    val category: String,
    val publishTime: Long,
    val title: String,
    val content: String
)

@Query("SELECT * FROM articles WHERE category = :cat AND publishTime BETWEEN :start AND :end ORDER BY publishTime DESC")
suspend fun queryByCategoryAndTime(cat: String, start: Long, end: Long): List<Article>
```
- 当前表只有 `PRIMARY KEY` 索引，使用 `EXPLAIN QUERY PLAN` 分析该查询的执行计划。
- 设计最优索引方案，重新分析并对比执行计划差异。
- 如果需求改为 `SELECT id, title FROM articles WHERE category = :cat`，如何设计覆盖索引？

## 4. 设计题：Room + Repository 的离线缓存策略

设计一个新闻列表的本地缓存层：
- 网络请求返回 `List<Article>`，需要写入 Room。
- 列表页优先展示本地数据，同时触发网络刷新。
- 要求避免重复数据（以 `id` 为主键，`INSERT` 时 `OnConflictStrategy.REPLACE`）。
- 讨论：在什么场景下应该使用 `fts4` 表而不是普通 `Entity` 表？

## 5. 源码分析：EntityInsertionAdapter 的预编译缓存

阅读 Room 生成的 `EntityInsertionAdapter` 源码，解释：
- `bind()` 方法是如何将 POJO 字段映射到 `SQLiteStatement` 的参数位置的？
- `SharedSQLiteStatement` 的作用是什么？它如何避免每次插入都重新编译 SQL？
- 如果 Entity 中有一个 `@Ignore` 字段，生成的 `bind()` 方法会有什么不同？

## 6. 场景思考题：WAL 模式与连接池

你的应用有一个数据库同时被以下三个场景访问：
- UI 线程通过 Room 的 `Flow` 监听文章列表变化；
- 后台 WorkManager 任务批量插入新文章（每次 500 条）；
- 用户在搜索页面执行全文检索（FTS）。

请分析：
- 如果没有开启 WAL 模式，这三个场景之间可能会出现什么性能问题？
- 开启 WAL 模式后，读写并发行为有何改变？写操作之间是否还会互相阻塞？
- 如果批量插入的 500 条记录没有使用事务包裹，会对连接池和其他查询造成什么影响？

## 7. 设计分析题：Room 的 N+1 查询与 JOIN 优化

假设你有 `User` 和 `Post` 两个 Entity，一个用户有多篇文章。你使用 `@Relation` 在 `UserWithPosts` 中关联两者：
```kotlin
data class UserWithPosts(
    @Embedded val user: User,
    @Relation(parentColumn = "id", entityColumn = "user_id")
    val posts: List<Post>
)
```
- 当查询 100 个用户时，Room 会执行多少条 SQL？请解释 N+1 查询的形成原因。
- 如果你改用显式的 JOIN 查询一次性获取所有数据，DAO 方法应该如何定义？Room 如何将 JOIN 结果映射为 `List<UserWithPosts>`？
- 从性能角度，什么情况下应该继续使用 `@Relation`，什么情况下应该改用 JOIN？

## 8. 编码题：带 FTS 全文搜索的文章数据库

编写一个完整的 Room 数据库示例，包含：
- `ArticleEntity`（普通 Entity，包含 id、title、content、publishTime）；
- `ArticleFtsEntity`（FTS4 虚拟表，包含 rowid、title、content）；
- `ArticleDao` 提供以下方法：
  - `insertArticles(List<ArticleEntity>)`（插入文章时同步插入 FTS 表）；
  - `searchArticles(String query)`（通过 FTS 表搜索标题或内容包含关键词的文章）；
  - `getAllArticles()`（按 publishTime 倒序返回所有文章）。
- `AppDatabase` 和对应的 `Migration(1, 2)`（从 v1 的普通表升级到 v2 增加 FTS 表）。
