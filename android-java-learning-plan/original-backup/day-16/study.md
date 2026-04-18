# 第十六天：SQLite 高级用法、Room ORM 源码、数据库迁移策略、索引与查询优化

## 学习目标

- 深入掌握 Android 平台上 SQLite 的高级特性，包括 WAL 模式、连接池、查询计划分析。
- 阅读 Room 的编译期代码生成（room-compiler）和运行时（room-runtime）源码，理解 `@Entity`、`@Dao`、`@Database` 的工作原理。
- 能够设计健壮的数据库迁移策略，处理 schema 变更、数据迁移和回滚。
- 掌握索引设计原则和 `EXPLAIN QUERY PLAN` 的使用，能够识别并消除全表扫描。

## 核心概念

### 一、SQLite 在 Android 上的运行机制

Android 的 `SQLiteDatabase` 封装了系统自带的 SQLite 库（AndroidX 的 `sqlite` 模块也提供了更新的 SQLite 版本）。理解以下关键概念对性能优化至关重要：

- **WAL（Write-Ahead Logging）模式**：通过 `enableWriteAheadLogging()` 开启。在 WAL 模式下，写操作先记录到 `.wal` 文件中，而不是直接修改数据库文件。这允许读操作和写操作并发执行，读操作不会被写操作阻塞。对于需要同时从 UI 线程和后台线程访问数据库的应用，WAL 是必选项。
- **连接池（Connection Pool）**：从 API 11 开始，Android 的 `SQLiteDatabase` 维护了一个连接池。读操作可以分布在多个连接上并行执行，但写操作仍然串行化在单个连接上。连接池的大小默认与 CPU 核心数相关。
- **外键约束**：SQLite 默认不启用外键约束。必须通过 `setForeignKeyConstraintsEnabled(true)` 显式开启，`ON DELETE CASCADE` 等外键行为才会生效。
- **事务（Transaction）**：SQLite 的默认事务模式是 `DEFERRED`。使用 `beginTransaction()` / `setTransactionSuccessful()` / `endTransaction()` 可以批量执行多个 SQL 语句，减少磁盘 I/O 次数，显著提升写入性能。

### 二、Room 的编译期代码生成机制

Room 是一个编译期 ORM，而不是运行时反射框架。它的核心优势在于：所有与数据库交互的代码都在编译时生成，运行时几乎没有反射开销。

**代码生成流程：**

1. **注解处理（KAPT / KSP）**：`room-compiler` 在编译阶段扫描 `@Entity`、`@Dao`、`@Database` 注解。
2. **`_Impl` 类生成**：
   - 为 `@Database` 生成 `AppDatabase_Impl`，其中包含 `createAllTables()`、`dropAllTables()` 和 DAO 实例的 getter。
   - 为每个 `@Dao` 生成 `UserDao_Impl`，将抽象方法实现为具体的 SQL 执行逻辑。
   - 为每个 `@Entity` 生成 `EntityInsertionAdapter` 和 `EntityDeletionOrUpdateAdapter`，负责将 POJO 字段绑定到 `SQLiteStatement`。
3. **Schema 哈希校验**：编译时，Room 会根据当前所有 `@Entity` 的定义计算一个 identity hash，并嵌入到 `RoomOpenHelper` 中。运行时，`RoomOpenHelper` 会将这个 hash 与 `room_master_table` 中存储的 hash 进行对比。如果不匹配且没有提供对应的 `Migration`，应用会崩溃（除非启用了 `fallbackToDestructiveMigration`）。

### 三、Room 的运行时架构

**Entity Adapter 的绑定逻辑（生成代码示例）：**

```java
@Override
public void bind(SupportSQLiteStatement stmt, User value) {
    if (value.getName() == null) {
        stmt.bindNull(1);
    } else {
        stmt.bindString(1, value.getName());
    }
    stmt.bindLong(2, value.getAge());
}
```

Room 通过生成这些具体的 `bind()` 方法，避免了运行时反射。这也是 Room 的插入性能优于 GreenDAO、OrmLite 等反射型 ORM 的关键原因。

**DAO 查询的生成逻辑：**

对于 `@Query("SELECT * FROM users WHERE age > :minAge")`，Room 生成的代码大致如下：

```java
@Override
public List<User> getUsersOlderThan(int minAge) {
    final String _sql = "SELECT * FROM users WHERE age > ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    _statement.bindLong(1, minAge);
    final Cursor _cursor = __db.query(_statement);
    // ... 遍历 Cursor 并映射为 User 对象
}
```

`RoomSQLiteQuery` 是 Room 对 `SupportSQLiteQuery` 的实现，它缓存了 SQL 字符串和参数绑定逻辑，可以被重复利用。

### 四、数据库迁移策略

Room 的迁移通过 `Migration` 抽象类实现：

```java
static final Migration MIGRATION_1_2 = new Migration(1, 2) {
    @Override
    public void migrate(@NonNull SupportSQLiteDatabase db) {
        db.execSQL("ALTER TABLE users ADD COLUMN email TEXT");
    }
};
```

**迁移的最佳实践：**

- **始终用原始 SQL 编写迁移**：不要使用 Room 的 DAO 或 Entity 方法，因为运行时的 Entity 定义可能已经与新 schema 不匹配。
- **用事务包裹迁移**：虽然 `RoomOpenHelper` 会在调用 `migrate()` 之前自动开启事务，但如果迁移逻辑涉及多个步骤，应在迁移内部也确保事务完整性（如创建临时表、迁移数据、删除旧表、重命名新表）。
- **导出 schema 文件**：在 `build.gradle` 中设置 `exportSchema = true`，Room 会在编译时生成 JSON 格式的 schema 文件。这些文件是自动化迁移测试（`MigrationTestHelper`）的必需输入。
- **破坏性迁移作为最后手段**：`fallbackToDestructiveMigration()` 会在缺少迁移时删除并重建数据库。这会导致用户数据丢失，只应在开发阶段或极端情况下使用。

### 五、索引设计与查询优化

SQLite 使用 B-tree 索引来加速查询。没有索引的列上的 `WHERE`、`ORDER BY`、`JOIN` 条件会触发全表扫描（`SCAN TABLE`）。

**索引设计原则：**

- **为 WHERE 条件中的列建立索引**：尤其是高选择性的列（如用户 ID、邮箱）。
- **为 JOIN 条件中的外键列建立索引**：否则 JOIN 操作会退化为嵌套循环全表扫描。
- **为 ORDER BY 列建立索引**：可以避免 `USE TEMP B-TREE FOR ORDER BY` 的临时排序开销。
- **复合索引遵循最左前缀原则**：索引 `(category, publishTime)` 可以加速 `WHERE category = ?` 和 `WHERE category = ? AND publishTime > ?`，但不能加速单独的 `WHERE publishTime > ?`。
- **覆盖索引（Covering Index）**：如果索引包含了查询所需的所有列，SQLite 可以直接从索引中返回结果，无需回表查询原始数据。

**使用 EXPLAIN QUERY PLAN 分析执行计划：**

```sql
EXPLAIN QUERY PLAN SELECT * FROM articles WHERE category = ? AND publishTime BETWEEN ? AND ? ORDER BY publishTime DESC;
```

输出示例：
```
SEARCH TABLE articles USING INDEX index_articles_category_publishTime (category=? AND publishTime>? AND publishTime<?)
```

如果输出是 `SCAN TABLE articles`，说明查询正在执行全表扫描，需要建立合适的索引。

## 源码分析

### 一、Room 生成的 _Impl 类结构

打开 `build/generated/source/kapt/` 目录下的 `AppDatabase_Impl.java`，可以看到：

1. **`createAllTables()`**：包含所有 `CREATE TABLE` 和 `CREATE INDEX` 语句。索引的命名规则通常是 `index_表名_列名` 或 `index_表名_列1_列2`。
2. **`dropAllTables()`**：包含所有 `DROP TABLE IF EXISTS` 语句。
3. **`validateMigration()`**：在测试模式下，Room 会打开旧版本的数据库，运行迁移，然后比较迁移后的 schema 与当前 `createAllTables()` 生成的 schema 是否一致。

### 二、RoomOpenHelper 的 Hash 校验机制

```java
@Override
public void onOpen(SupportSQLiteDatabase db) {
    super.onOpen(db);
    if (!mIdentityHash.equals(readIdentityHash(db))) {
        throw new IllegalStateException(
            "Room cannot verify the data integrity. Looks like you've changed schema but forgot to update the version number."
        );
    }
}
```

`mIdentityHash` 是编译时根据 Entity schema 计算出的哈希值。`readIdentityHash(db)` 从 `room_master_table` 中读取运行时存储的哈希值。如果两者不一致，说明数据库文件中的 schema 与当前代码期望的 schema 不匹配。这通常发生在：
- 修改了 Entity 定义但没有升级数据库版本号；
- 手动通过 `execSQL` 修改了数据库 schema 但没有更新 Entity；
- 从旧版本应用升级，但缺少对应的 Migration。

### 三、SupportSQLiteStatement 的参数绑定

Room 生成的插入代码使用 `SupportSQLiteStatement` 而不是 `SQLiteStatement`，这是为了兼容不同版本的 SQLite 实现（系统 SQLite 和 AndroidX SQLite）。

```java
final SupportSQLiteStatement _stmt = __preparedStmtOfInsertUser.acquire();
int _argIndex = 1;
if (value.getName() == null) {
    _stmt.bindNull(_argIndex++);
} else {
    _stmt.bindString(_argIndex++, value.getName());
}
_stmt.bindLong(_argIndex, value.getAge());
__db.beginTransaction();
try {
    _stmt.executeInsert();
    __db.setTransactionSuccessful();
} finally {
    __db.endTransaction();
    __preparedStmtOfInsertUser.release(_stmt);
}
```

`__preparedStmtOfInsertUser` 是一个 `SharedSQLiteStatement`，它缓存了编译后的 SQL 语句，避免了每次插入都重新解析 SQL，进一步提升了性能。

### 四、SQLite 的 EXPLAIN QUERY PLAN 输出解读

```sql
EXPLAIN QUERY PLAN SELECT id, title FROM articles WHERE category = ? ORDER BY publishTime DESC;
```

可能的输出：
```
SCAN TABLE articles
USE TEMP B-TREE FOR ORDER BY
```

这表示：
1. SQLite 正在对 `articles` 表执行全表扫描（`SCAN TABLE`），因为没有合适的索引可用于 `WHERE category = ?`。
2. SQLite 需要创建一个临时的 B-tree 来执行 `ORDER BY publishTime DESC` 排序。

优化方案：
```sql
CREATE INDEX index_articles_category_publishTime ON articles(category, publishTime DESC);
```

优化后的输出：
```
SEARCH TABLE articles USING INDEX index_articles_category_publishTime (category=?)
```

临时排序也消失了，因为索引本身已经按 `publishTime DESC` 排序。

## 最佳实践

1. **生产环境数据库必须开启 WAL 模式**：特别是对于使用协程、RxJava 或后台线程访问数据库的应用，WAL 可以显著提升并发读取性能。
2. **始终导出 schema JSON 文件并纳入版本控制**：`exportSchema = true` 生成的 JSON 文件是 `MigrationTestHelper` 进行自动化迁移测试的必需输入。
3. **迁移逻辑只写原始 SQL**：不要在 `Migration.migrate()` 中调用 Room 的 Entity 或 DAO 方法，因为运行时的 Entity 可能与新 schema 不兼容。
4. **为外键列和频繁查询的列建立索引**：尤其是 `WHERE`、`ORDER BY`、`JOIN` 条件中出现的列。但要注意，索引会增加写入开销，不要为所有列都建索引。
5. **使用 @Transaction 注解包裹关联写入**：当一次操作需要插入主表和关联表的多条记录时，使用 `@Transaction` 确保原子性，避免部分成功导致的数据不一致。
6. **避免在主线程执行复杂查询**：即使使用了 Room 的协程支持（`suspend` DAO 方法），如果查询本身涉及大量数据（如全表扫描、大表 JOIN），仍可能阻塞后台调度器线程，影响其他任务。
7. **使用 @Fts4 替代 LIKE '%term%' 进行全文搜索**：B-tree 索引无法加速前缀模糊匹配（`LIKE '%term%'`）。对于文本搜索需求，应使用 Room 的 `@Fts4` 注解创建 FTS（Full-Text Search）虚拟表。
8. **定期使用 EXPLAIN QUERY PLAN 审查慢查询**：在开发阶段就识别出潜在的全表扫描和临时排序，而不是等到生产环境出现性能问题后再排查。

## 常见坑点

1. **忘记开启外键约束**：很多开发者在 Entity 中声明了 `@ForeignKey` 和 `onDelete = CASCADE`，但因为没有调用 `setForeignKeyConstraintsEnabled(true)`，删除父表记录时子表记录不会被级联删除。
2. **修改 Entity 后没有升级版本号或提供 Migration**：这是 Room 运行时崩溃的最常见原因。`RoomOpenHelper` 的 hash 校验会在应用启动时检测到 schema 不匹配并抛出 `IllegalStateException`。
3. **Migration 中遗漏事务边界**：虽然 Room 会自动包裹 `migrate()` 调用，但如果迁移逻辑内部涉及多个独立的 `execSQL` 调用，且中间步骤失败，没有手动事务回滚可能导致数据库处于不一致状态。
4. **N+1 查询问题**：使用 `@Relation` 加载一对多关系时，Room 会执行 N+1 条查询（1 条查父表，N 条查子表）。对于大数据量场景，应改用显式的 JOIN 查询在 DAO 中一次性获取所有数据。
5. **复合索引的最左前缀误用**：建立了索引 `(publishTime, category)`，但查询条件是 `WHERE category = ?`，这无法使用该索引，仍会触发全表扫描。
6. **大事务阻塞 UI**：虽然 Room 的 `suspend` 方法会在后台线程执行，但如果事务持有写锁时间过长（如批量插入数万条记录），其他写入操作会被阻塞，可能导致 UI 层的读取也间接延迟。
7. **FTS 表与普通 Entity 混用时的同步问题**：FTS 虚拟表不会自动随普通表更新。需要手动在插入/更新/删除普通表记录后，同步维护 FTS 表的内容。
8. **SQLite 的 ALTER TABLE 限制**：SQLite 不支持 `DROP COLUMN` 和某些类型的列修改。在 Migration 中需要先创建新表、迁移数据、删除旧表、重命名新表，这一过程容易出错。

## 知识延伸

- **SQLite 的 Partial Index**：SQLite 3.8.0+ 支持部分索引（`CREATE INDEX ... WHERE ...`）。对于数据分布倾斜的场景（如绝大多数记录 `is_deleted = 0`，只有少数为 1），可以只为 `is_deleted = 0` 的记录建立索引，显著减少索引大小。
- **Room 的 Paging 集成**：Room 与 Paging 3 库有深度集成。`@Query` 可以直接返回 `PagingSource`，配合 `Pager` 实现数据库驱动的分页加载，避免一次性加载大量数据。
- **数据库加密（SQLCipher）**：对于存储敏感数据的数据库，可以使用 SQLCipher 对 SQLite 数据库文件进行 AES-256 加密。Android 上有 `android-database-sqlcipher` 和 Room 的适配方案。
- **SQLite 的 ANALYZE 命令**：`ANALYZE` 命令会收集表的统计信息（如行数、索引分布），帮助 SQLite 查询优化器选择更优的执行计划。对于大数据量表，定期执行 `ANALYZE` 可以提升查询性能。
- **Room 与 Kotlin 的 KSP 迁移**：Google 推荐使用 KSP（Kotlin Symbol Processing）替代 KAPT 来处理 Room 的注解。KSP 的编译速度比 KAPT 快 2 倍以上，且对 Kotlin 新特性（如 value class）的支持更好。
