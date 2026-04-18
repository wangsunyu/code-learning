# 第八天：Android 数据存储基础

## 学习目标
1. 掌握 Android 中三种基础数据持久化方式：SharedPreferences、SQLite、文件存储。
2. 理解每种方式的适用场景和性能边界。
3. 能够根据业务需求选择合适的数据存储方案。

## 核心概念

### 1. SharedPreferences
Android 原生的键值对存储方案，底层是 XML 文件：
- **适用场景**：少量的用户配置项（如开关状态、登录 token、主题设置）。
- **API**：`getSharedPreferences(name, MODE_PRIVATE)` → `edit()` → `putXxx()` → `commit()`/`apply()`。
- **commit vs apply**：
  - `commit()`：同步写入磁盘，返回 boolean 表示是否成功，**阻塞主线程**。
  - `apply()`：异步写入内存队列，后台线程刷盘，不阻塞 UI，但 `onStop` 时会等待 pending 任务完成。
- **注意事项**：不适合存储大数据（超过 1MB 的 XML 解析会 ANR），不适合多进程共享（`MODE_MULTI_PROCESS` 已废弃且不可靠）。

### 2. SQLite 数据库
Android 内置的轻量级关系型数据库：
- **创建**：继承 `SQLiteOpenHelper`，重写 `onCreate()`（建表）和 `onUpgrade()`（升级）。
- **操作**：通过 `SQLiteDatabase` 执行 `execSQL()`（DDL）和 `rawQuery()`/`query()`（DQL），或使用 `insert()`/`update()`/`delete()` 方法。
- **Cursor**：查询结果的游标，必须通过 `moveToFirst()`/`moveToNext()` 遍历，**用完后必须 `close()`**。

### 3. 文件存储
Android 文件系统分为内部存储和外部存储：
- **内部存储（Internal Storage）**：`/data/data/<package>/files/`，应用私有，卸载时删除，无需权限。
- **外部存储私有目录（External Storage - App-specific）**：`/Android/data/<package>/files/`，卸载时删除，Android 10+ 无需存储权限。
- **外部存储共享目录（Shared Storage）**：`DCIM/`、`Download/` 等，所有应用可读（受权限限制），卸载不删除。Android 10+ 需使用 `MediaStore` API 或 Scoped Storage 适配。

### 4. 存储方案选择
| 数据类型 | 推荐方案 |
|----------|----------|
| 简单的键值配置 | SharedPreferences / DataStore |
| 结构化数据（列表、对象） | SQLite / Room |
| 大文件（图片、音频、日志） | 文件存储（Internal / External） |
| 跨应用共享数据 | ContentProvider / FileProvider |

## 源码分析重点
1. `SharedPreferencesImpl.java`：`awaitLoadedLocked()` 的阻塞逻辑，`QueuedWork` 的异步队列处理。
2. `SQLiteDatabase.java`：`beginTransaction()`、`setTransactionSuccessful()`、`endTransaction()` 的事务实现。

## 最佳实践
1. 敏感数据（如 token）存入 SharedPreferences 时应加密（如使用 AndroidX Security 库的 `EncryptedSharedPreferences`）。
2. SQLite 批量操作时务必使用事务，可将插入性能提升 10 倍以上。
3. 大文件（如缓存图片）优先放在外部私有目录，避免占用内部存储空间。
4. Cursor、数据库连接、文件流用完后要及时关闭，防止资源泄漏。
5. Android 10+ 尽量避免申请 `READ_EXTERNAL_STORAGE` 权限，使用 `MediaStore` 或 SAF 访问共享文件。

## 常见坑点
1. `SharedPreferences` 的 `apply()` 在应用被杀时可能丢失最后几条数据。
2. 在主线程执行大量 SQLite 操作导致 ANR。
3. 忘记关闭 `Cursor` 或 `SQLiteDatabase`，导致 `SQLiteDatabaseLockedException` 或内存泄漏。
4. Android 10+ 直接通过文件路径访问外部共享目录被拒绝（`SecurityException`）。
5. `SQLiteOpenHelper` 的 `onUpgrade()` 中忘记处理旧版本到新版本的迁移，导致用户数据表结构不匹配崩溃。
