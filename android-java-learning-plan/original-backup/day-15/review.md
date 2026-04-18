# 第十五天作业批改与参考答案

## 评分维度（满分 100）

| 维度 | 权重 | 评分标准 |
|------|------|----------|
| 源码理解 | 20% | 对 SP、MMKV、DataStore 的核心源码回答准确，引用到位。 |
| 方案设计 | 20% | 迁移方案、存储选型合理，考虑兼容性、回滚和性能。 |
| 编码实践 | 20% | DataStore 和 MMKV 的示例代码规范、无阻塞主线程问题。 |
| 性能意识 | 20% | 能识别 SP 的 ANR 风险、MMKV 的 mmap 优势、DataStore 的背压问题。 |
| 深度思考 | 20% | 多进程共享、schema 兼容、高频写入优化等进阶问题有见解。 |

---

## 逐题讲解

### 练习 1：SP commit/apply 性能对比测试

**参考答案：**

```java
SharedPreferences sp = getSharedPreferences("perf_test", Context.MODE_PRIVATE);
long start = System.currentTimeMillis();
SharedPreferences.Editor editor = sp.edit();
for (int i = 0; i < 1000; i++) {
    editor.putString("key_" + i, largeString);
}
editor.commit(); // 主线程直接阻塞，耗时可达数秒
long cost = System.currentTimeMillis() - start;
```

`commit()` 在主线程同步执行 XML 序列化和文件写入，1000 个 1KB 的键值对可能产生数 MB 的数据，序列化和写入耗时通常在 1~5 秒，远超 16ms 的帧预算，直接触发 ANR。

`apply()` 的测试需在 `onStop` 前后打 log：
```java
@Override
protected void onStop() {
    long t1 = System.currentTimeMillis();
    super.onStop(); // 内部会调用 QueuedWork.waitToFinish()
    long t2 = System.currentTimeMillis();
    Log.d("SP", "onStop blocked for " + (t2 - t1) + "ms");
}
```

在 `onStop` 前快速调用 `apply()` 100 次，`QueuedWork` 队列中会积压 100 个写入任务。`QueuedWork.waitToFinish()` 通过 `runWithScissors` 阻塞主线程等待所有任务完成，卡顿时间取决于磁盘 I/O 速度，可能达到数百毫秒。

**常见错误：**
- 只在子线程测试 `commit()`，没有体现主线程 ANR 风险。
- 测试前未清空 SP 文件，导致旧数据干扰结果。
- 没有理解 `apply()` 在生命周期回调中的阻塞机制。

---

### 练习 2：MMKV 迁移方案设计

**参考答案：**

**1. 迁移时机和兼容性策略：**
- 在 `Application.onCreate()` 中检查 MMKV 是否已初始化。如果未初始化，读取 legacy SP 的全量数据并批量写入 MMKV，然后设置一个 migration flag。
- 兼容性：迁移完成后，所有新代码统一使用 MMKV；旧代码如果仍然读取 SP，会在首次启动时读取到空数据（因为迁移后已清空 SP）。因此迁移应与应用版本升级同步进行，确保旧代码在升级后不再被调用。

**2. 数据校验机制：**
- 迁移后对比 SP 和 MMKV 中的 key 数量是否一致。
- 随机抽样 10% 的 key，对比 value 是否一致。
- 如果发现不一致，记录错误日志并回滚到 SP。

**3. 回滚方案：**
- 如果 MMKV 初始化异常（如 `MMKV.initialize(context)` 抛出异常），捕获异常并继续使用 SP。
- 上报异常日志到监控系统，后续版本修复后再尝试迁移。

**常见错误：**
- 没有清空 legacy SP，导致新旧数据并存，出现一致性问题。
- 迁移逻辑没有做幂等性处理，应用崩溃后重启会重复迁移。

---

### 练习 3：DataStore 实战

**参考答案核心代码：**

```kotlin
val Context.dataStore by preferencesDataStore(name = "theme_settings")

object ThemeKeys {
    val DARK_MODE = booleanPreferencesKey("dark_mode")
    val ACCENT_COLOR = intPreferencesKey("accent_color")
    val FONT_SCALE = floatPreferencesKey("font_scale")
}

suspend fun setTheme(context: Context, dark: Boolean, color: Int, scale: Float) {
    context.dataStore.edit { prefs ->
        prefs[ThemeKeys.DARK_MODE] = dark
        prefs[ThemeKeys.ACCENT_COLOR] = color
        prefs[ThemeKeys.FONT_SCALE] = scale
    }
}

// 在 Activity 中收集变更
lifecycleScope.launch {
    context.dataStore.data.collect { prefs ->
        val isDark = prefs[ThemeKeys.DARK_MODE] ?: false
        val color = prefs[ThemeKeys.ACCENT_COLOR] ?: Color.BLUE
        val scale = prefs[ThemeKeys.FONT_SCALE] ?: 1.0f
        applyTheme(isDark, color, scale)
    }
}
```

**核心思路分析：**
- `preferencesDataStore` 是 Kotlin 扩展函数，简化了 DataStore 的创建。
- `edit { }` 块保证原子性写入，所有修改要么全部成功，要么全部失败。
- `data` 是一个 `Flow`，可以在 UI 层通过 `collect` 响应式地监听配置变化。

**常见错误：**
- 在 `onCreate` 中使用 `runBlocking { dataStore.data.first() }` 阻塞主线程。
- 忘记在 `lifecycleScope` 或 `viewModelScope` 中收集 `Flow`，导致内存泄漏或生命周期问题。

---

### 练习 4：源码阅读 — SharedPreferencesImpl

**参考答案：**

1. `mLoaded` 是一个布尔标志，标记 XML 文件是否已完成从磁盘加载到内存 Map。`awaitLoadedLocked()` 在 `mLoaded == false` 时会调用 `wait()` 阻塞调用线程，直到 `loadFromDisk()` 完成后调用 `notifyAll()` 唤醒。这意味着如果首次调用 `getSharedPreferences()` 时文件很大，后续在主线程访问任何值都可能被阻塞。

2. `commit()` 在当前线程（通常是主线程）直接调用 `writeToFile()`；`apply()` 将 `MemoryCommitResult` 封装成一个 `Runnable`，提交到 `QueuedWork.sPendingWorkFinishers` 队列中，由 `QueuedWork` 的单线程线程池异步执行。

3. `ActivityThread.handlePauseActivity()` → `performPauseActivity()` → `QueuedWork.waitToFinish()`。`waitToFinish()` 会遍历 `sPendingWorkFinishers`，使用 `handler.runWithScissors()` 阻塞主线程，直到队列中所有 pending 的 `apply()` 任务执行完毕。

**常见错误：**
- 认为 `apply()` 完全不会阻塞主线程，忽略了 `waitToFinish()` 的阻塞逻辑。
- 混淆 `mLoaded` 与 `mMap` 的作用。

---

### 练习 5：源码阅读 — MMKV

**参考答案：**

1. `ensureMemorySize()` 在以下情况会触发 `munmap` + `mmap` 重新映射：
   - 当追加写的新数据长度超过当前 mmap 文件的剩余空间时；
   - 当调用 `trim()` 整理文件碎片时。
   重新映射时，MMKV 会先 `munmap` 旧区域，扩展文件大小（`ftruncate`），然后 `mmap` 新的更大区域。

2. MMKV 在内存中维护了一个哈希表 `m_dic`，键是字符串，值是该键最新记录在 mmap 文件中的偏移量和长度。`getString()` 时，MMKV 先从 `m_dic` 中查找到最新记录的偏移量，然后直接从 mmap 内存中读取对应长度的数据。因此即使文件中有同一个键的多条历史记录，读取时也能快速定位到最新值。

3. `MMKV.mmkvWithID()` 的 `MULTI_PROCESS_MODE` 通过文件锁实现进程同步：
   - 写入前调用 `flock(fd, LOCK_EX)`（排他锁），确保只有一个进程在写入。
   - 读取前调用 `flock(fd, LOCK_SH)`（共享锁），允许多个进程同时读取。
   - 写入完成后释放锁，其他进程可以竞争锁并继续操作。

**常见错误：**
- 认为 MMKV 的多进程同步是通过 Binder 或 AIDL 实现的，实际上是通过操作系统层面的 `flock`。
- 不理解 `m_dic` 的作用，认为 MMKV 每次读取都需要扫描整个文件。

---

### 练习 6：场景设计题

**参考答案：**

| 数据 | 推荐方案 | 理由 |
|------|----------|------|
| JWT Token（需加密，高频读取） | **MMKV** | 支持 AES CFB 加密；mmap 读取延迟极低（微秒级）；高频读取无压力。 |
| 全局开关配置（约 50 个 Boolean/Int） | **DataStore Preferences** | 类型安全、现代 API、Flow 响应式读取；变更频率低，适合 DataStore。 |
| 购物车数据（结构化，可能上百条） | **Room / SQLite** | 结构化数据、需要查询和索引；键值存储不适合存储复杂关系数据。 |
| 图片编辑器的撤销历史（临时数据，快速读写） | **MMKV** | 追加写性能极佳，适合高频临时状态记录；崩溃后数据丢失也可接受。 |

**常见错误：**
- 将购物车数据放到 SharedPreferences 或 MMKV 中，忽略了关系型查询需求。
- 将 JWT Token 放到 DataStore 中，虽然可行，但 DataStore 没有内置加密，安全性不如 MMKV。

---

### 练习 7：DataStore 迁移陷阱排查

**参考答案：**

**问题根源：** 在 `Application.onCreate()` 中使用 `runBlocking { dataStore.data.first() }` 或 `runBlocking { dataStore.edit { } }` 阻塞了主线程。虽然 DataStore 的磁盘 I/O 是异步的，但 `first()` 和 `edit()` 都是挂起函数，`runBlocking` 会在当前线程（主线程）上启动一个协程并阻塞等待其完成。如果此时 DataStore 文件较大或磁盘繁忙，主线程会被阻塞数百毫秒，导致首次启动卡顿。

**修复代码：**
```kotlin
class MyApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // 错误：runBlocking 阻塞主线程
        // val theme = runBlocking { dataStore.data.first() }

        // 正确：异步初始化，不阻塞主线程
        GlobalScope.launch(Dispatchers.IO) {
            dataStore.data.collect { prefs ->
                val theme = prefs[ThemeKeys.DARK_MODE] ?: false
                // 在后台处理主题初始化
            }
        }
    }
}
```

更推荐的做法是：将 DataStore 的读取延迟到真正需要的地方（如 `Activity.onCreate()` 中使用 `lifecycleScope.launch`），而不是在 `Application.onCreate()` 中同步等待。

**常见错误：**
- 认为 DataStore 是"完全异步"的，就可以随意使用 `runBlocking`。
- 修复时仍然使用 `GlobalScope`，没有绑定到合适的生命周期作用域。

---

### 练习 8：进程安全方案对比

**参考答案：**

| 方案 | 性能 | 可靠性 | 开发成本 | 适用场景 |
|------|------|--------|----------|----------|
| ContentProvider + SQLite | 低（IPC + SQL 解析开销） | 高（事务 + 持久化） | 中 | 需要强一致性和审计日志的场景 |
| MMKV MULTI_PROCESS_MODE | 极高（mmap + 文件锁） | 中高（文件锁在极端并发下可能竞争） | 低 | 高频读写、低延迟要求的计数器 |
| Binder Service | 中（Binder 传输开销） | 高（服务进程可独立保活） | 高 | 需要复杂业务逻辑控制的共享状态 |

**详细分析：**
- **ContentProvider + SQLite**：每次递增都需要一次 Binder IPC 和 SQL 执行，延迟在 5~20ms 级别。优势是可靠性最高，支持事务和回滚。
- **MMKV MULTI_PROCESS_MODE**：写入延迟在微秒级别，文件锁的竞争在一般场景下可以忽略。但如果两个进程以极高频率（如每秒上千次）并发写入，文件锁会成为瓶颈。
- **Binder Service**：将计数器逻辑放在一个独立的 Service 进程中，客户端通过 AIDL 调用 `increment()`。性能介于前两者之间，但开发成本高，且需要处理 Service 进程被杀后的恢复逻辑。

**推荐：** 对于双进程共享计数器，首选 **MMKV MULTI_PROCESS_MODE**。如果计数器需要与复杂业务逻辑绑定（如需要校验权限、记录审计日志），则选择 **Binder Service**。

**常见错误：**
- 只考虑性能而忽略可靠性，或只考虑可靠性而忽略性能，没有根据具体场景做权衡。
- 认为 `ContentProvider` 的性能和 MMKV 相当，忽略了 IPC 和 SQL 解析的固定开销。
