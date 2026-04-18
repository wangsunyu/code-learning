# 第十六天作业批改与参考答案

## 评分维度（满分 100）

| 维度 | 权重 | 评分标准 |
|------|------|----------|
| SQL 与迁移 | 20% | 迁移脚本正确、数据完整、事务包裹到位、索引设计合理。 |
| Room 源码理解 | 20% | 对生成的 _Impl 代码、参数绑定、预编译缓存、InvalidationTracker 有准确认识。 |
| 性能优化 | 20% | WAL 测试设计合理、EXPLAIN 分析深入、FTS 实现到位。 |
| 问题排查 | 20% | 编译错误排查思路清晰，修复方案可行且覆盖多种场景。 |
| 架构设计 | 20% | 监控方案设计合理、低侵入性；N+1 与 JOIN 的权衡分析到位。 |

---

## 逐题讲解

### 练习 1：复杂迁移脚本编写

**参考答案：**

```java
static final Migration MIGRATION_1_2 = new Migration(1, 2) {
    @Override
    public void migrate(@NonNull SupportSQLiteDatabase db) {
        db.beginTransaction();
        try {
            // 1. 创建 phone_numbers 表
            db.execSQL("CREATE TABLE IF NOT EXISTS phone_numbers (" +
                    "user_id INTEGER NOT NULL, " +
                    "phone TEXT, " +
                    "type TEXT DEFAULT 'mobile' NOT NULL, " +
                    "PRIMARY KEY(user_id, phone), " +
                    "FOREIGN KEY(user_id) REFERENCES user(id) ON DELETE CASCADE)");

            // 2. 迁移旧数据，NULL phone 不迁移
            db.execSQL("INSERT INTO phone_numbers (user_id, phone, type) " +
                    "SELECT id, phone, 'mobile' FROM user WHERE phone IS NOT NULL");

            // 3. 创建临时表（不含 phone 列）
            db.execSQL("CREATE TABLE user_new (" +
                    "id INTEGER PRIMARY KEY NOT NULL, " +
                    "name TEXT, " +
                    "email TEXT)");

            // 4. 迁移数据到临时表
            db.execSQL("INSERT INTO user_new (id, name, email) " +
                    "SELECT id, name, email FROM user");

            // 5. 替换旧表
            db.execSQL("DROP TABLE user");
            db.execSQL("ALTER TABLE user_new RENAME TO user");

            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }
};
```

**核心思路分析：**
- SQLite 旧版本不支持 `ALTER TABLE ... DROP COLUMN`，因此必须通过"创建临时表 -> 迁移数据 -> 删除旧表 -> 重命名"四步曲完成列删除。
- `phone` 列可能为 NULL，迁移时应使用 `WHERE phone IS NOT NULL` 过滤，避免向 `phone_numbers` 的主键列插入 NULL 导致失败。
- 使用 `db.beginTransaction()` 包裹整个迁移过程，确保任何一步失败时都能回滚，避免数据库处于半迁移状态。

**常见错误提醒：**
- 直接写 `ALTER TABLE user DROP COLUMN phone`，在 Android 默认 SQLite 版本上会报语法错误。
- 未使用事务包裹，导致某条 SQL 失败后旧表已被删除，数据无法恢复。
- 遗漏 `FOREIGN KEY` 约束或 `ON DELETE CASCADE`，导致新表的业务行为与旧版本不一致。

---

### 练习 2：Room 源码追踪

**参考答案：**

1. **`@Insert` 的预编译与缓存**：
   Room 为每个 `@Insert` 方法生成一个 `EntityInsertionAdapter` 子类。在 `UserDao_Impl` 的构造方法中，通过 `__db.compileStatement("INSERT INTO user (name,age) VALUES (?,?)")` 预编译 SQL，并将编译后的 `SupportSQLiteStatement` 缓存到 `SharedSQLiteStatement` 中。后续每次调用 `@Insert` 方法时，只需从缓存中 `acquire()` 获取语句对象，执行 `bind()` 绑定参数，然后 `executeInsert()`，最后 `release()` 归还。

2. **`@Query` 参数的绑定**：
   对于 `@Query("SELECT * FROM user WHERE id = :id")`，Room 生成的代码如下：
   ```java
   final String _sql = "SELECT * FROM user WHERE id = ?";
   final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
   _statement.bindLong(1, id);
   final Cursor _cursor = __db.query(_statement);
   ```
   `RoomSQLiteQuery.acquire(sql, argCount)` 从对象池中获取查询对象，避免频繁创建。参数通过 `bindLong`、`bindString` 等方法按位置绑定，既防止 SQL 注入，又保证了类型安全。

3. **`LiveData` 的变更监听注册**：
   当 `@Query` 返回 `LiveData<List<User>>` 时，Room 生成代码创建一个 `Callable<List<User>>`，并通过 `__db.getInvalidationTracker().createLiveData(...)` 注册表变更监听。`InvalidationTracker` 内部维护了一个 `Observer`，当 `user` 表发生 INSERT/UPDATE/DELETE 时，会自动触发 `Callable` 重新执行查询，并更新 `LiveData` 的值。

**核心思路分析：**
- Room 的编译时代码生成完全消除了运行期反射，这是其性能优于反射型 ORM 的根本原因。
- `SharedSQLiteStatement` 的缓存机制减少了 SQL 编译开销，对于批量插入场景尤为重要。
- `InvalidationTracker` 通过监听数据库的 UPDATE/DELETE/INSERT 日志来感知表变化，而不是轮询，因此开销极低。

**常见错误提醒：**
- 认为 `@Insert` 每次调用都会重新 `compileStatement()`，忽略了 Room 的预编译缓存。
- 混淆 `RoomSQLiteQuery` 与 `SupportSQLiteStatement` 的用途：前者用于查询（返回 Cursor），后者用于执行（INSERT/UPDATE/DELETE）。
- 认为 `LiveData` 的更新是通过 ContentObserver 实现的，实际上 Room 使用的是自定义的 `InvalidationTracker` 机制。

---

### 练习 3：索引优化实战

**参考答案：**

```sql
-- 查询 1：author_id 等值过滤 + published_at 降序排序
CREATE INDEX idx_article_author_published ON article(author_id, published_at DESC);
```
该索引遵循最左前缀原则，`author_id` 用于等值定位，`published_at DESC` 用于避免临时排序。

```sql
-- 查询 2：category 等值过滤 + is_published 等值过滤，SELECT 只需要 title
CREATE INDEX idx_article_category_published_title ON article(category, is_published, title);
```
这是一个覆盖索引。索引列包含了 `WHERE` 条件和 `SELECT` 列，SQLite 可以直接从索引树返回结果，无需回表查询原始行。

```sql
-- 查询 3：LIKE '%keyword%' 无法使用 B-Tree 索引，必须创建 FTS 虚拟表
CREATE VIRTUAL TABLE article_fts USING fts4(title);
```
前缀模糊匹配（`%keyword%`）会导致 B-tree 索引失效，因为 SQLite 无法从索引树的左侧开始定位。FTS 基于倒排索引，专门用于全文搜索。

**核心思路分析：**
- 复合索引的顺序必须根据查询条件来设计：等值过滤列放在前面，范围过滤和排序列放在后面。
- 覆盖索引可以消除"回表"操作，对于只查询少量字段的场景性能提升显著。
- `LIKE '%keyword%'` 是 B-tree 索引的盲区，任何以 `%` 开头的 LIKE 条件都会退化为全表扫描。

**常见错误提醒：**
- 复合索引顺序写反，如 `CREATE INDEX idx ON article(published_at, author_id)`，导致 `WHERE author_id = ?` 无法使用该索引。
- 试图用普通 B-tree 索引加速 `LIKE '%keyword%'` ，忽略了 FTS 的存在。
- 覆盖索引设计时遗漏了 `SELECT` 列，导致仍需回表。

---

### 练习 4：WAL 模式性能测试

**参考答案：**
```java
public class WalBenchmark {

    public static void runBenchmark(SQLiteDatabase db) {
        // Journal 模式测试
        db.execSQL("PRAGMA journal_mode=DELETE;");
        measure(db, "Journal");

        // WAL 模式测试
        db.execSQL("PRAGMA journal_mode=WAL;");
        measure(db, "WAL");
    }

    private static void measure(SQLiteDatabase db, String mode) {
        db.execSQL("CREATE TABLE IF NOT EXISTS perf_test (id INTEGER PRIMARY KEY, data TEXT)");

        final long[] writeCost = new long[1];
        final long[] readAvgLatency = new long[1];

        Thread writeThread = new Thread(() -> {
            long start = SystemClock.elapsedRealtime();
            db.beginTransaction();
            for (int i = 0; i < 1000; i++) {
                db.execSQL("INSERT INTO perf_test (data) VALUES (?)",
                        new Object[]{"data_" + i});
            }
            db.setTransactionSuccessful();
            db.endTransaction();
            writeCost[0] = SystemClock.elapsedRealtime() - start;
        });

        Thread readThread = new Thread(() -> {
            long total = 0;
            for (int i = 0; i < 100; i++) {
                long s = SystemClock.elapsedRealtime();
                db.rawQuery("SELECT * FROM perf_test ORDER BY id DESC LIMIT 50", null);
                total += SystemClock.elapsedRealtime() - s;
                try { Thread.sleep(10); } catch (InterruptedException ignored) {}
            }
            readAvgLatency[0] = total / 100;
        });

        writeThread.start();
        readThread.start();
        try {
            writeThread.join();
            readThread.join();
        } catch (InterruptedException ignored) {}

        Log.d("WalBenchmark", mode + " - Write: " + writeCost[0] + "ms, AvgRead: " + readAvgLatency[0] + "ms");
    }
}
```

**核心思路分析：**
- WAL 模式下，读线程可以读取数据库文件的稳定快照，不会被写事务阻塞。因此读延迟在 WAL 模式下应显著低于 journal 模式。
- 写性能方面，由于 WAL 将随机写转换为顺序追加写，批量写入性能通常也会有所提升。
- 测试时应使用 `SystemClock.elapsedRealtime()` 而非 `System.currentTimeMillis()`，避免受系统时间调整影响。

**常见错误提醒：**
- 未在测试前清空表，导致第二次测试（WAL）的数据量已经很大，结果不可比。
- 读线程在 journal 模式下被写锁阻塞，导致读延迟极高甚至超时，但未解释这是 WAL 的优势所在。
- 使用 `System.currentTimeMillis()` 测量短耗时，精度不足（通常为 10-15ms 粒度）。

---

### 练习 5：FTS 全文搜索

**参考答案：**
```kotlin
@Entity(tableName = "article")
data class Article(
    @PrimaryKey val id: Int,
    val title: String,
    val content: String,
    val authorId: Int,
    val publishedAt: Long
)

@Fts4(contentEntity = Article::class)
@Entity(tableName = "article_fts")
data class ArticleFts(
    val title: String,
    val content: String
)

@Dao
interface ArticleSearchDao {
    @Query("""
        SELECT article.* FROM article
        JOIN article_fts ON article.id = article_fts.rowid
        WHERE article_fts MATCH :query
        ORDER BY rank
    """)
    fun searchArticles(query: String): List<Article>
}
```

**核心思路分析：**
- `@Fts4(contentEntity = Article::class)` 让 Room 自动维护 `article_fts` 虚拟表与 `article` 实体表的同步。当 `article` 表发生增删改时，Room 会自动更新 FTS 虚拟表。
- `MATCH` 是 FTS 的专用查询语法，支持按匹配度排序（`ORDER BY rank`）。
- 通过 `JOIN article_fts ON article.id = article_fts.rowid` 将 FTS 搜索结果映射回原始文章对象。

**常见错误提醒：**
- 忘记在 `article_fts` 中定义 `rowid` 映射，导致 JOIN 条件错误。
- 使用 `LIKE '%' || :query || '%'` 替代 `MATCH`，失去了 FTS 的性能优势。
- 未在 `@Fts4` 中指定 `contentEntity`，导致 FTS 表不会自动同步，需要手动维护。

---

### 练习 6：EXPLAIN QUERY PLAN 分析

**参考答案：**

假设表结构为 `article(id, category, published_at, view_count, ...)`，查询为：
```sql
SELECT * FROM article
WHERE category = 'tech'
  AND published_at > 1700000000
ORDER BY view_count DESC
LIMIT 20;
```

**三种索引场景分析：**

1. **仅有索引 `(category)`**：
   - 执行计划：`SEARCH TABLE article USING INDEX idx_category (category=?)`
   - 后续仍需回表过滤 `published_at > ?`，并使用临时 B-tree 对 `view_count` 排序。
   - 存在 `USE TEMP B-TREE FOR ORDER BY`。

2. **索引 `(category, published_at)`**：
   - 执行计划：`SEARCH TABLE article USING INDEX idx_cat_pub (category=? AND published_at>?)`
   - `published_at` 的范围过滤和 `category` 的等值过滤都使用了索引，但 `view_count` 不在索引中，仍需回表并临时排序。

3. **索引 `(category, published_at, view_count)`**：
   - 执行计划：`SEARCH TABLE article USING INDEX idx_cat_pub_view (category=? AND published_at>?)`
   - 如果 `view_count` 的排序方向与索引一致（默认升序，而查询是 DESC），SQLite 可能仍需临时排序。若创建索引时显式指定 `view_count DESC`，则排序开销可消除。
   - 由于 `SELECT *` 需要所有列，即使索引包含三列，仍可能需要回表获取其他列（如 `title`、`content`）。

**核心思路分析：**
- 最左前缀原则决定了复合索引能被哪些查询条件利用。
- 覆盖索引要求索引包含查询所需的所有列。本查询是 `SELECT *`，很难实现完全覆盖，除非索引包含所有列（不现实）。
- `ORDER BY` 的列最好放在复合索引的最后，并与查询的排序方向一致。

**常见错误提醒：**
- 认为 `(category, published_at, view_count)` 一定能消除临时排序，忽略了排序方向不一致的问题。
- 没有解释为什么 `SELECT *` 难以实现覆盖索引。
- 混淆 `SCAN TABLE` 与 `SEARCH TABLE` 的含义。

---

### 练习 7：Room 编译错误排查

**参考答案：**

**问题原因**：`User` 实体中包含了一个自定义类型 `Profile`，但 Room 不知道如何将该类型与 SQLite 的原生类型（INTEGER、REAL、TEXT、BLOB）进行相互转换。当 `@Query("SELECT * FROM user WHERE age > :minAge")` 执行时，Cursor 中会出现 `profile` 列，但生成的 `_Impl` 代码中没有对应的映射逻辑，因此编译报错。

**修复方案一：TypeConverter（推荐）**
```kotlin
class Converters {
    @TypeConverter
    fun fromProfile(profile: Profile): String = Gson().toJson(profile)

    @TypeConverter
    fun toProfile(json: String): Profile = Gson().fromJson(json, Profile::class.java)
}

@Database(entities = [User::class], version = 1)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() { ... }
```
优点：改动最小，适合简单对象。缺点：无法对 JSON 内部字段建立索引或查询。

**修复方案二：避免读取 profile 列**
```kotlin
@Query("SELECT id, name, age FROM user WHERE age > :minAge")
suspend fun getAdults(minAge: Int): List<UserBasic>
```
通过只查询已知可映射的列，绕过 `profile` 列。需要额外定义一个只含 `id`、`name`、`age` 的投影类 `UserBasic`。

**修复方案三：将 Profile 拆分为独立表**
将 `Profile` 提取为独立的 `@Entity`，通过 `@ForeignKey` 或 `@Relation` 与 `User` 关联。这是最规范的关系型数据库设计，支持对 profile 字段单独查询和索引。

**核心思路分析：**
- Room 只支持原生 SQLite 类型和通过 `TypeConverter` 转换的类型。任何自定义对象必须提供明确的序列化/反序列化逻辑。
- `SELECT *` 会读取所有列，如果实体中存在 Room 无法映射的字段，即使该字段在业务上可选，也会导致编译失败。

**常见错误提醒：**
- 试图在 `User` 类上添加 `@Ignore` 注解来解决，但 `@Ignore` 只能用于实体中不需要持久化的字段，对于 `@Query("SELECT *")` 仍然会因为 Cursor 中存在该列而报错（除非查询中排除该列）。
- 使用 `TypeConverter` 后忘记在 `@Database` 上添加 `@TypeConverters` 注解。
- 建议直接删除 `profile` 字段，没有考虑业务需求。

---

### 练习 8：数据库性能监控

**参考答案：**
```java
public class ProfilingSQLiteOpenHelperFactory implements SupportSQLiteOpenHelper.Factory {

    private final SupportSQLiteOpenHelper.Factory delegate;
    private final SlowQueryListener listener;

    public ProfilingSQLiteOpenHelperFactory(SupportSQLiteOpenHelper.Factory delegate,
                                             SlowQueryListener listener) {
        this.delegate = delegate;
        this.listener = listener;
    }

    @Override
    public SupportSQLiteOpenHelper create(SupportSQLiteOpenHelper.Configuration configuration) {
        SupportSQLiteOpenHelper helper = delegate.create(configuration);
        return new ProfilingSQLiteOpenHelper(helper, listener);
    }

    public interface SlowQueryListener {
        void onSlowQuery(String sql, long costMs, StackTraceElement[] stackTrace);
    }
}
```

```java
public class ProfilingSQLiteDatabase implements SupportSQLiteDatabase {
    private final SupportSQLiteDatabase delegate;
    private final ProfilingSQLiteOpenHelperFactory.SlowQueryListener listener;
    private static final long THRESHOLD_MS = 100;

    // 代理所有方法，重点包装 query() 和 execSQL()
    @Override
    public Cursor query(String sql) {
        long start = SystemClock.elapsedRealtime();
        Cursor cursor = delegate.query(sql);
        long cost = SystemClock.elapsedRealtime() - start;
        if (cost > THRESHOLD_MS) {
            listener.onSlowQuery(sql, cost, Thread.currentThread().getStackTrace());
        }
        return cursor;
    }

    @Override
    public void execSQL(String sql) {
        long start = SystemClock.elapsedRealtime();
        delegate.execSQL(sql);
        long cost = SystemClock.elapsedRealtime() - start;
        if (cost > THRESHOLD_MS) {
            listener.onSlowQuery(sql, cost, Thread.currentThread().getStackTrace());
        }
    }
}
```

**使用方式**：
```kotlin
val factory = ProfilingSQLiteOpenHelperFactory(
    FrameworkSQLiteOpenHelperFactory()
) { sql, cost, stackTrace ->
    Log.w("SlowQuery", "SQL: $sql, Cost: ${cost}ms")
    // 上报到监控平台
}

val db = Room.databaseBuilder(context, AppDatabase::class.java, "app.db")
    .openHelperFactory(factory)
    .build()
```

**核心思路分析：**
- 通过装饰器模式（Decorator Pattern）包装 `SupportSQLiteOpenHelper.Factory` 和 `SupportSQLiteDatabase`，在不修改业务 DAO 和 Repository 的前提下注入监控逻辑。
- 统计阈值设为 100ms，超过则记录 SQL 文本、耗时和调用栈。调用栈可以帮助定位是哪个 DAO 方法触发了慢查询。
- 该方案对 Room 完全透明，Room 生成的 `_Impl` 代码仍然正常调用 `__db.query()` 和 `__db.execSQL()`。

**常见错误提醒：**
- 在每个 DAO 方法中手动打日志，导致业务代码严重侵入，维护成本高。
- 只监控 `query()` 而忽略 `execSQL()`，导致 INSERT/UPDATE/DELETE 的慢操作被遗漏。
- 使用 `System.currentTimeMillis()` 测量耗时，精度不足；或未考虑 `Cursor` 是懒加载的（`query()` 本身很快，但 `moveToNext()` 可能慢），建议在实际遍历完成后统计总耗时。
