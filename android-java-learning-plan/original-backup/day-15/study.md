# 第十五天：SharedPreferences 源码缺陷、MMKV 设计原理与 DataStore 替代方案

### 学习目标

1. 深入理解 SharedPreferences 的内存模型、线程模型和 `commit`/`apply` 的实现差异，能够定位由 SP 导致的 ANR 与数据丢失问题。
2. 掌握 MMKV 基于 mmap 的零拷贝持久化原理，理解其追加写、文件整理、多进程同步机制，能够对比其与 SP 的性能差异。
3. 理解 Jetpack DataStore（Preferences / Proto）的设计思想，掌握其 Kotlin Coroutines/Flow 驱动的异步架构、事务一致性保证与背压处理策略。
4. 能够根据业务场景（读写频率、数据类型、进程模型、一致性要求）选择合适的数据持久化方案，并设计可落地的迁移路径。
5. 具备阅读 AOSP 与第三方存储库源码的能力，能够从源码层面解释存储引擎的行为边界与潜在风险。

---

### 核心概念

#### 1. SharedPreferences 的架构缺陷与阻塞模型

SharedPreferences 是 Android 最早的键值存储方案，但其设计存在多处硬伤：

- **全量内存加载**：首次调用 `getSharedPreferences()` 时，会在后台线程将整个 XML 文件解析为内存中的 `Map<String, Object>`。如果文件超过 1MB，不仅加载慢，还可能触发 GC。`awaitLoadedLocked()` 会在 `mLoaded == false` 时阻塞调用线程，这意味着如果主线程在加载完成前访问任何值，都会被阻塞。
- **commit 与 apply 的陷阱**：
  - `commit()` 在当前线程同步执行磁盘写入（通常是主线程），直接阻塞 UI，大数据量时极易触发 ANR。
  - `apply()` 虽然将写入放入单线程队列 `QueuedWork.sPendingWorkFinishers` 异步执行，但 `ActivityThread` 在 `handlePauseActivity`、`handleStopActivity`、`handleServiceArgs` 时会调用 `QueuedWork.waitToFinish()`。该方法通过 `handler.runWithScissors()` 阻塞主线程等待所有 pending 任务完成，因此 apply  backlog 严重时仍会导致生命周期卡顿甚至 ANR。
- **进程不安全**：SP 不支持多进程同步，`MODE_MULTI_PROCESS` 已被官方废弃，仅通过文件修改时间戳做简单同步，完全不可靠。
- **不支持类型安全**：所有值以 Object 存储，读取时需要显式指定类型，类型不匹配时抛出 `ClassCastException`。

源码位置：`SharedPreferencesImpl.java` 中的 `loadFromDisk()` 负责 XML 解析；`EditorImpl` 的 `commitToMemory()` 将修改合并到内存 Map，再通过 `writeToFile()` 触发磁盘写入。

#### 2. MMKV 的 mmap 零拷贝设计与性能优势

腾讯开源的 MMKV 通过内存映射（mmap）彻底重构了键值存储：

- **内存即文件**：mmap 将文件直接映射到进程虚拟地址空间，对内存的修改由操作系统异步刷回磁盘，无需 `write()`/`fsync` 系统调用。这消除了 SP 中 Java 层的序列化、IO 拷贝和内核态切换开销。
- **增量更新**：MMKV 采用 protobuf 编码的追加写（Append）模式。修改一个 key 时，直接在文件尾部追加新记录，而非重写整个文件。当文件剩余空间不足时，`ensureMemorySize()` 会触发 `munmap` + `ftruncate` + `mmap` 扩容。配合定期的 `trim()` 整理碎片，实现近乎 O(1) 的写入性能。
- **进程共享**：支持 `MULTI_PROCESS_MODE`，通过操作系统文件锁 `flock(fd, LOCK_EX/LOCK_SH)` 实现跨进程读写同步。
- **加密支持**：内置 AES CFB 加密，适合存储敏感信息（如 token、密钥）。

源码核心：`MMKV.cpp` 中的 `ensureMemorySize()` 负责 mmap 内存管理，`setDataForKey()` 执行追加写，`trim()` 进行文件整理和去重。

#### 3. Jetpack DataStore 的现代化异步架构

DataStore 是 Google 官方推荐的 SP 替代品，分为两类：

- **Preferences DataStore**：基于 Kotlin Coroutines/Flow 的异步键值存储，天然类型安全（通过 `Preferences.Key<T>`），支持事务性读写（`edit { }` 块）。
- **Proto DataStore**：基于 protobuf 的强类型对象存储，通过编译时生成的 schema 确保数据结构一致性，适合存储复杂配置对象。

DataStore 的设计优势：
- **异步优先**：所有读写操作通过 `Flow` 暴露，不会阻塞主线程。`SingleProcessDataStore` 内部使用一个 `actor`（基于 Channel 的协程）保证单写者语义。
- **事务一致性**：`edit { }` 块内的所有修改原子性提交。写入时先写到临时文件，再通过 `rename()` 原子替换旧文件，不存在 apply 的丢数据风险。
- **迁移支持**：内置 `SharedPreferencesMigration`，可自动将旧 SP 数据迁移到 DataStore。
- **背压处理**：`data: Flow<T>` 支持 Kotlin Flow 的背压操作符（如 `debounce`、`distinctUntilChanged`），适合响应式 UI。

#### 4. 三种方案的全面对比与选型策略

| 维度 | SharedPreferences | MMKV | DataStore |
|------|-------------------|------|-----------|
| 写入性能 | 慢（全量重写 XML） | 极快（mmap 追加写） | 中等（基于 Proto/Preferences 文件） |
| 读取性能 | 快（内存 Map） | 极快（mmap 直接读） | 快（内存缓存 + Flow） |
| 类型安全 | 否 | 否 | 是 |
| 进程安全 | 否 | 是 | 否 |
| 异步 API | 半异步（apply 有坑） | 同步（但 mmap 不阻塞） | 全异步（Flow/Suspend） |
| 加密 | 否 | 是 | 否 |
| 多语言 | Java/Kotlin | Java/Kotlin | Kotlin 优先 |
| 适用场景 | 简单配置（已不推荐） | 高频读写、性能敏感、多进程 | 现代 Kotlin 项目、类型安全优先 |

**选型建议**：
- 新项目禁止直接使用 SP。
- 如果项目以 Kotlin 为主，且数据变更频率不高（如用户设置、主题配置），优先使用 DataStore。
- 如果需要微秒级写入延迟、高频计数、多进程共享，或项目以 Java 为主，优先使用 MMKV。
- 对于结构化数据（列表、关系型数据），无论 SP/MMKV/DataStore 都不适合，应使用 SQLite/Room。

#### 5. 存储迁移策略设计

从 SharedPreferences 迁移到现代存储方案时，需要关注以下原则：
- **幂等性**：迁移逻辑必须幂等，应用崩溃或杀死后重启不应重复写入或丢失数据。
- **原子性**：DataStore 的 `SharedPreferencesMigration` 在单个 `edit` 块内完成全量迁移，天然具备原子性。MMKV 迁移则需要在应用层自行维护 `migration_done` flag。
- **回滚机制**：如果目标存储引擎初始化失败（如 MMKV 的 so 加载异常），应优雅回退到旧存储方案，并上报监控。
- **清理旧数据**：迁移完成后，建议删除旧的 SP XML 文件，避免磁盘空间浪费和数据泄露风险。
- **分阶段迁移**：对于超大型 SP（key 数量 > 500），不要一次性全量迁移，可以按模块分批进行，降低首次启动的 I/O 峰值。

---

### 源码分析

#### 1. SharedPreferencesImpl 与 QueuedWork 的 ANR 根因

在 AOSP `frameworks/base/core/java/android/app/SharedPreferencesImpl.java` 中：

```java
// 加载完成后设置标志并唤醒等待线程
private void loadFromDisk() {
    synchronized (mLock) {
        mLoaded = true;
        mLock.notifyAll();
    }
}

// 主线程可能被阻塞等待加载完成
private void awaitLoadedLocked() {
    while (!mLoaded) {
        mLock.wait();
    }
}
```

`awaitLoadedLocked()` 在 `mLoaded == false` 时会调用 `wait()` 阻塞调用线程。如果 SP 文件很大，主线程访问任何值都会被阻塞。

```java
// frameworks/base/core/java/android/app/QueuedWork.java
public static void waitToFinish() {
    // 遍历 sPendingWorkFinishers，阻塞当前线程直到所有 apply 任务完成
    Runnable toFinish;
    while ((toFinish = sPendingWorkFinishers.poll()) != null) {
        toFinish.run();
    }
}
```

`ActivityThread.handlePauseActivity()` -> `performPauseActivity()` -> `QueuedWork.waitToFinish()`。这是 apply 导致 ANR 的完整调用链。

#### 2. MMKV C++ 层的 mmap 管理与追加写

```cpp
// MMKV.cpp 简化逻辑
bool MMKV::ensureMemorySize(size_t futureSize) {
    if (futureSize > m_size) {
        // 1. munmap 旧区域
        munmap(m_ptr, m_size);
        // 2. 扩展文件大小
        ftruncate(m_fd, newSize);
        // 3. mmap 新区域
        m_ptr = mmap(nullptr, newSize, PROT_READ | PROT_WRITE, MAP_SHARED, m_fd, 0);
        m_size = newSize;
    }
}

void MMKV::setDataForKey(MMBuffer value, const string &key) {
    // 1. 将 key-value 编码为 protobuf 格式
    // 2. 追加写入 mmap 区域尾部
    // 3. 更新内存哈希表 m_dic，记录最新记录的偏移量
}
```

**逐行解读**：
- `ensureMemorySize()` 在追加写数据超过当前 mmap 文件容量时触发扩容。扩容过程需要 `munmap` 旧映射、`ftruncate` 扩展文件、`mmap` 重新映射，这个过程中如果有其他线程访问数据，需要通过锁保护。
- `setDataForKey()` 不覆盖旧记录，而是在文件尾部追加新记录。内存中的 `m_dic` 哈希表始终指向最新记录的偏移量，因此读取时无需扫描整个文件。
- 由于 mmap 的修改由操作系统页缓存管理，无需显式 `fsync`，写入延迟通常在微秒级别。

#### 3. SingleProcessDataStore 的单写者与原子替换

```kotlin
// SingleProcessDataStore.kt 简化逻辑
override val data: Flow<T> = readActor.offer(READ_MSG)
    .map { it.read() }
    .distinctUntilChanged()

override suspend fun updateData(transform: suspend (t: T) -> T): T {
    return writeActor.offer(transform)
}

private suspend fun writeData(newData: T) {
    val scratchFile = File(file.absolutePath + ".tmp")
    scratchFile.outputStream().use { serializer.writeTo(newData, it) }
    scratchFile.renameTo(file) // 原子替换
}
```

**逐行解读**：
- `readActor` 和 `writeActor`（基于协程 Channel 的 actor 模式）保证所有读写请求按顺序处理，不会出现多线程并发写入导致的数据损坏。
- `distinctUntilChanged()` 确保只有当数据真正发生变化时，下游订阅者才会收到通知，避免无效的 UI 刷新。
- 写入时先写到 `.tmp` 临时文件，再通过 `renameTo()` 原子替换旧文件。即使写入过程中应用崩溃，旧文件仍然完整可用，不会留下半写状态。

---

### 最佳实践

1. **新项目禁止使用 SharedPreferences**：优先评估 MMKV（性能敏感）或 DataStore（Kotlin/类型安全）。
2. **旧项目迁移使用 DataStore 的 `SharedPreferencesMigration`**：逐步替换，不要一次性全量迁移。迁移完成后删除旧 SP 文件。
3. **MMKV 初始化时机**：在 `Application.onCreate()` 中尽早初始化，设置合适的 `rootDir` 和 log level。对于多进程场景，务必使用 `MULTI_PROCESS_MODE`。
4. **DataStore 命名规范**：每个功能域使用独立的 DataStore 文件，避免单文件过大。不要在 `Application.onCreate()` 中使用 `runBlocking` 同步等待 DataStore 读取。
5. **避免存储超大对象**：键值存储不适合保存 JSON 数组或 Bitmap，超过 100KB 的数据应使用 SQLite/Room。
6. **敏感数据加密**：使用 MMKV 的 `cryptKey` 或 Android Keystore 对 token、密钥进行加密存储。DataStore 没有内置加密，敏感数据不建议直接存放。
7. **MMKV 定期 trim**：对于高频重写同一 key 的场景（如计数器），应监控文件大小并在合适的时机（如应用切到后台）调用 `trim()` 整理碎片。
8. **DataStore 必须配置 `corruptionHandler`**：如果底层文件因磁盘损坏或非法写入被破坏，`DataStore` 在初始化时会抛出异常。应配置 `ReplaceFileCorruptionHandler` 回退到默认值，避免应用无法启动。

---

### 常见坑点

1. **SP 的 apply 丢数据**：应用在 `onStop` 后被系统强杀，apply 队列未刷盘，配置回滚到旧值。对于必须持久化的关键数据，应使用 `commit()` 并在后台线程执行。
2. **MMKV 多进程模式未开启**：跨进程读写同一文件时，若未设置 `MULTI_PROCESS_MODE`，会导致数据损坏或读取到旧值。
3. **DataStore 在主线程调用 `runBlocking`**：虽然 DataStore 是异步设计，但有人为了兼容旧代码用 `runBlocking { dataStore.data.first() }`，这会阻塞主线程，导致首次启动卡顿。
4. **SP 文件过大导致首次启动卡顿**：某些项目将用户行为日志缓存到 SP，文件膨胀到数 MB，首次 `getSharedPreferences()` 直接 ANR。
5. **MMKV 的 `trim()` 时机不当**：在 UI 线程主动调用 `mmkv.trim()` 整理大文件，可能引发短暂卡顿。应在后台线程或应用空闲时执行。
6. **DataStore Proto 的 schema 变更未做向后兼容**：升级 proto schema 后，旧版本读取新文件会抛出 `InvalidProtocolBufferException`。新增字段时应使用 `optional` 或设置默认值。
7. **混淆 MMKV 与 DataStore 的适用边界**：将大量结构化数据（如购物车列表）存入 MMKV 或 DataStore，导致查询困难、内存占用高。键值存储只适合简单的配置项。
8. **未处理 MMKV 初始化失败**：MMKV 依赖 native so 库，在某些定制 ROM 或 x86 模拟器上可能初始化失败。必须捕获异常并回退到 SP 或其他存储方案。

---

### 知识延伸

- **LevelDB / RocksDB**：在需要高性能键值存储且可接受 native 依赖时，MMKV 的替代方案。RocksDB 在字节跳动等公司的客户端配置中心广泛使用，支持快照、事务、列族等高级特性。
- **SQLite WAL 模式**：对于需要频繁读写的结构化数据，开启 WAL（Write-Ahead Logging）的 SQLite 在并发性能上优于默认的 journal 模式。WAL 模式下读操作不会阻塞写操作，适合 UI 线程与后台线程同时访问数据库的场景。
- **Android 14 的 `SharedPreferences` 废弃信号**：虽然 Google 尚未正式废弃 SP，但 Jetpack 文档已明确推荐使用 DataStore。未来 AGP 或 Android SDK 可能会对 SP 发出更强烈的废弃警告。
- **DataStore 的多进程扩展**：目前 `SingleProcessDataStore` 仅支持单进程。如果需要在多进程环境中使用 DataStore，可以考虑结合 `MultiProcessDataStore`（实验性 API）或自行基于文件锁实现进程同步。
