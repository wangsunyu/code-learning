# 第二十九天 作业批改标准

## 评分标准

| 维度 | 权重 | 说明 |
|------|------|------|
| Trace 方法论 | 20% | 正确区分采样与插桩的开销和失真，能结合源码解释密集循环中的性能放大。 |
| HPROF 源码总结 | 20% | 准确描述线程挂起、堆遍历、记录写入流程，正确指出 ROOT_JAVA_FRAME 类型字节。 |
| Network 交叉验证 | 20% | 能使用 TrafficStats 获取系统级流量，至少列出 3 个合理的差异原因。 |
| Energy / 唤醒锁审计 | 20% | 正确复现泄漏、描述 Energy Profiler 视觉特征、能使用 dumpsys 定位唤醒锁。 |
| Native 内存推理 | 15% | 准确解释 jemalloc arena 保留机制，了解内存归还 OS 的条件。 |
| 综合排查流程 | 5% | 排查流程合理、假设清晰、下一步动作具体。 |

## 逐题讲解

### 练习 1：采样与插桩的对比实验

#### 参考答案
1. **导出 .trace 文件**：在 Android Studio CPU Profiler 中点击 "Export trace" 即可保存。
2. **调用次数对比**：
   - Sampled 模式下，`noop()` 的调用次数可能只有几千次（因为 1 kHz 采样只能捕获约 3000 个采样点，而 100 万次调用发生在 3 秒内，每次调用远小于 1 ms）。
   - Instrumented 模式下，`noop()` 的调用次数精确显示为 1,000,000 次，但记录的总耗时可能被放大 5-20 倍。
3. **开销来源**：`art/runtime/trace.cc` 中的 `LogMethodTraceEvent` 会在每次方法进入和退出时写入一个事件记录（32-bit 时间戳 + 32-bit 线程 ID + 32-bit 方法 ID）。在 100 万次调用的 tight loop 中，总共触发 200 万次事件写入。虽然每个线程有无锁缓冲区，但频繁写入会导致 CPU cache 失效、缓冲区频繁刷盘，严重干扰原始执行时间。

#### 常见错误
- 认为 Instrumented 模式"更准确"而忽略其时间失真。Instrumented 对调用次数准确，但对时间测量不可靠。
- 没有解释 lock-free buffer 刷盘的机制，只笼统地说"插桩有开销"。

---

### 练习 2：Heap Dump 源码阅读

#### 参考答案
1. **300 字描述**：当调用 `VMDebug.dumpHprofData()` 时，ART 首先调用 `ThreadList::SuspendAll()` 挂起所有 Mutator 线程，确保堆内存状态冻结。然后，堆遍历器（heap walker）遍历 live object bitmaps，识别所有存活对象。对于每个存活对象，ART 写入 HPROF 记录，包括对象类型、大小、引用链。GC roots（如 Java 局部变量、JNI 全局引用、静态字段）也被记录为 `ROOT_*` 记录。最后，所有数据被写入文件，线程恢复运行。
2. **`ROOT_JAVA_FRAME` 类型字节**：`0x03`（定义在 `art/runtime/hprof/hprof.h` 中）。
3. **暂停时长因素**：与存活对象数量成正比。对象越多，遍历和写入时间越长。大型应用（如存活对象超过 100 万）的 Heap Dump 可能暂停主线程 1-3 秒。

#### 常见错误
- 误以为 Heap Dump 是异步的，不会暂停线程。实际上 `SuspendAll` 是同步阻塞的。
- 将 `ROOT_JAVA_FRAME` 的字节值记错为 `0x01`（那是 `ROOT_UNKNOWN`）或 `0x02`（`ROOT_JNI_GLOBAL`）。

---

### 练习 3：Network Profiler 与系统流量交叉验证

#### 参考答案
1. **Network Profiler 记录**：在 Profiler 的 Network 面板中查看下载请求，记录 "Response" 列的字节数。
2. **TrafficStats 代码**：
```kotlin
val before = TrafficStats.getUidRxBytes(Process.myUid())
// 执行下载
val after = TrafficStats.getUidRxBytes(Process.myUid())
val diff = after - before
```
3. **差异原因**：
   - **TLS 握手开销**：Profiler 可能将 TLS 握手数据计入请求体，但 TrafficStats 记录的是网卡层所有流量（包括握手、证书交换）。
   - **OkHttp 响应缓冲**：如果响应被 OkHttp 的响应缓存命中，Profiler 可能显示请求发生，但 TrafficStats 没有增长（因为未实际走网络）。
   - **响应压缩**：如果服务器返回 gzip 压缩的响应体，Profiler 显示的是解压后的字节数，而 TrafficStats 记录的是压缩后的网络字节数。
   - **HTTP/2 多路复用和头部压缩**：HPACK 压缩后的头部在 TrafficStats 中占用的字节远小于未压缩的头部大小，Profiler 可能显示原始头部大小。

#### 常见错误
- 只提到缓存命中，忽略了 TLS 开销和压缩差异这两个更常见的原因。
- 没有写出具体的 `TrafficStats` API 调用代码。

---

### 练习 4：Energy Profiler 唤醒锁审计

#### 参考答案
1. **最小复现代码**：
```kotlin
class LeakyActivity : AppCompatActivity() {
    private lateinit var wakeLock: PowerManager.WakeLock

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "MyApp:LeakyLock")
        wakeLock.acquire(60*1000L)
    }

    // 故意不在 onDestroy 中释放
}
```
2. **Energy Profiler 视觉特征**：
   - **正常情况**：一个持续约 60 秒的连续条带，然后消失。
   - **泄漏情况**：每次旋转屏幕都会创建一个新的 Activity 和新的 WakeLock。如果旧 Activity 的 `onDestroy` 没有释放，Energy Profiler 会显示一个**持续不断的长条带**（因为旧锁一直持有），而不是离散的 60 秒条带。
3. **dumpsys 命令**：
```bash
adb shell dumpsys batterystats --checkin | grep "wl" | grep "MyApp:LeakyLock"
```
输出中包含唤醒锁的标签、持有时间和次数。如果持有时间远超预期的 60 秒 × 旋转次数，即可确认泄漏。
4. **对 Doze 和电池的影响**：
   - `PARTIAL_WAKE_LOCK` 会阻止 CPU 进入低功耗状态，从而阻止设备进入 Doze 模式。
   - 持续持有 1 小时可能导致设备无法正常休眠，电池消耗增加 10-30%（取决于其他后台活动）。

#### 常见错误
- 使用 `acquire()` 的无超时重载版本，导致即使正常流程也无法自动释放。应使用 `acquire(timeout)` 作为安全网。
- 认为旋转屏幕后旧的 WakeLock 会自动释放。实际上 WakeLock 与 Activity 生命周期无关，必须手动释放。

---

### 练习 5：Native 内存调查

#### 参考答案
1. **残余内存原因**：`ByteBuffer.allocateDirect()` 分配的内存由 native heap 管理。调用 `free()` 后，内存分配器（如 `jemalloc`）可能不会立即将页面归还给操作系统，而是保留在进程的 arena 或 tcache 中，供后续分配复用。
2. **jemalloc 机制**：
   - **Arena**：jemalloc 将内存划分为多个 arena，每个 arena 管理自己的 chunk。`free()` 后的内存块会回到对应 arena 的空闲列表。
   - **tcache（线程缓存）**：每个线程有一个 tcache，用于加速小对象的分配和释放。`free()` 后的小块内存可能先进入 tcache，而不是直接返回给 arena 或 OS。
   - 因此，Native Memory Profiler 在释放后仍可能看到这些内存块属于进程的地址空间，尽管它们对应用逻辑而言已经是"空闲"的。
3. **内存归还 OS 的条件**：
   - 分配一个远大于现有 arena 中空闲块的大对象，jemalloc 可能通过 `mmap` 分配新区域，释放时通过 `munmap` 直接归还 OS。
   - 调用 `malloc_trim(0)`（在 Android Bionic 中可用）可以强制 jemalloc 将空闲的 arena 页面通过 `madvise(MADV_DONTNEED)` 归还给 OS。
   - 进程退出时，所有内存自然由操作系统回收。

#### 常见错误
- 认为 `free()` 会立即减少 `dumpsys meminfo` 中的 RSS。实际上 RSS 可能保持不变，直到 allocator 决定归还页面。
- 将 jemalloc 的 arena 机制与 Java Heap 的 GC 混淆，用 GC 的概念解释 native 内存行为。

---

### 练习 6：Profiler 综合排查实战

#### 参考答案
1. **排查流程**：
   - **Step 1 - Energy Profiler**：验证是否存在频繁唤醒（Wake Lock、Alarm、GPS）。如果 Energy 时间轴显示密集的短条带，说明设备被过度唤醒，可能是发热和卡顿的诱因。
   - **Step 2 - CPU Profiler**：如果 Energy 正常，使用 Sampled CPU Profiler 记录主线程，查找长时间运行的方法或频繁调用的函数。
   - **Step 3 - Memory Profiler**：如果 CPU 正常，检查 Java Heap 和 Graphics 内存趋势。如果 Graphics 持续上升，怀疑 GPU 纹理或 Surface 泄漏；如果 Java Heap 持续上升，怀疑对象泄漏。
   - **Step 4 - Network Profiler**：如果以上都正常，检查是否存在高频率网络请求导致 CPU 和网络模块持续工作。

2. **定位 Handler 消息类型**：
   - 在 `Handler.handleMessage(Message msg)` 内部添加 `Trace.beginSection("handleMessage-" + msg.what)`，然后重新用 CPU Profiler 记录。
   - 在火焰图中，不同 `msg.what` 会显示为不同的 trace section，从而直观看到哪个消息类型耗时最多。

3. **Graphics 内存持续上升**：
   - **最可能原因**：Bitmap 或 Texture 泄漏。例如 `LruCache` 中的 Bitmap 没有正确回收，`SurfaceView` 或 `TextureView` 在页面切换后未释放。
   - **查看代码**：检查所有 `BitmapFactory.decode*` 调用，确认是否有未调用 `bitmap.recycle()` 的情况（在 Android 10+ 虽然不需要手动 recycle，但大量缓存仍会导致 Graphics 内存增长）；检查自定义 View 的 `onDraw()` 中是否创建了过多的 `Bitmap` 或 `Shader`；检查 `Glide` 的加载目标是否在 Fragment 销毁时正确清理。

#### 常见错误
- 排查流程缺乏逻辑顺序，随机使用工具，无法形成有效假设。
- 在 Graphics 内存上升时只关注 Java Heap，忽略了 Bitmap 的 native pixel storage 可能占用大量 Graphics 内存。
