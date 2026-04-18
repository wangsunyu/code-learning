# 第二十九天：Android Profiler 深度使用（CPU/Memory/Network/Energy）

## 学习目标
1. 系统掌握 Android Studio Profiler 四大工具（CPU、Memory、Network、Energy）的使用方法和适用场景。
2. 理解采样分析（Sampling）与插桩分析（Instrumentation）的原理差异、性能开销和失真风险。
3. 能够阅读 CPU 火焰图、Memory 堆转储、Network 流量时序图和 Energy 唤醒锁归因图。
4. 将 Profiler  artifacts 与 AOSP 框架源码（`android.os`、`dalvik.system`、`art/runtime`）关联起来，理解底层实现机制。
5. 掌握 release 包性能分析技巧，通过 `profileable` 避免 debug 包引入的性能悬崖。

## 核心概念

### 一、CPU Profiler：采样 vs 插桩
CPU Profiler 提供两种记录模式：
- **Sampled（采样）**：以固定频率（默认 1000 Hz）中断进程并记录程序计数器（PC）。优点是开销低（通常 < 5%），适合长时间记录；缺点是可能遗漏短于采样周期的函数调用（如 < 1 ms 的 JNI 过渡）。
- **Instrumented（插桩）**：ART 重写每个方法的入口和出口，插入 `Trace.beginSection` / `Trace.endSection` 调用。优点是方法级精度，包括调用次数；缺点是开销极高（5-20 倍），会扭曲时间测量结果（Heisenberg 效应）。

选择策略：
- 初步定位主线程耗时瓶颈 → 使用 Sampled。
- 需要精确统计某方法的调用次数或分析短生命周期方法 → 使用 Instrumented，但只记录短时间片段。
- Native 代码分析 → 使用 `simpleperf`（Android Studio Profiler 底层也集成了 simpleperf）。

### 二、Memory Profiler：Java Heap vs Native Heap vs Graphics
Memory Profiler 展示三类内存：
- **Java Heap**：ART 管理的对象内存。可以通过 Heap Dump 查看对象引用链、Dominator Tree 和 Retained Size。
- **Native Heap**：C/C++ 代码通过 `malloc`/`new` 分配的内存。Android 10+ 支持 `heapprofd` 原生堆分析；Android 12+ 的 Memory Profiler 直接集成了 Native Memory 视图。
- **Graphics**：纹理、SurfaceFlinger 缓冲区、GPU 驱动分配的内存。这部分不在 Java Heap 或 Native Heap 中，需要通过 `dumpsys meminfo` 或 Memory Profiler 的 "Graphics" 曲线查看。

关键概念：
- **Allocated vs Retained**：Allocated 表示已分配但尚未 GC 的对象；Retained 表示如果该对象被回收，能释放的总内存（包括其引用树）。分析泄漏时应关注 Retained Size。
- **Shallow Size vs Deep Size**：Shallow Size 是对象本身的大小；Deep Size 是对象及其所有引用对象的总大小。

### 三、Network Profiler：拦截器机制与数据偏差
Network Profiler 通过拦截 `HttpURLConnection` 和 OkHttp 的流量来记录请求/响应。它的实现依赖于：
- 对 `HttpURLConnection` 的代理包装。
- OkHttp 的 `EventListener` 和 `Interceptor` 机制。

**局限性**：
- 无法捕获原始 Socket 流量（除非通过自定义代理）。
- 对 QUIC/HTTP3 的支持有限，因为数据可能通过 UDP 直接传输，不经过应用层拦截器。
- TLS 握手开销可能被计入请求体大小，导致 Profiler 显示的字节数与真实网络流量存在偏差。
- OkHttp 的响应体缓冲机制可能导致 Profiler 记录的“接收时间”与实际网络传输时间不一致。

验证方法：使用 `TrafficStats.getUidRxBytes(Process.myUid())` 获取系统级流量计数，与 Profiler 数据交叉比对。

### 四、Energy Profiler：唤醒锁与电池归因
Energy Profiler 将 `PowerManager` 唤醒锁、`AlarmManager` 闹钟、`LocationManager` GPS 请求、`JobScheduler` 任务聚合到一个统一的时间轴上。它的数据来源是 `batterystats`（`dumpsys batterystats --checkin`）。

关键指标：
- **Partial Wake Lock**：持有期间 CPU 保持运行，但屏幕可以关闭。一个未释放的 Partial Wake Lock 会阻止设备进入 Doze 模式，显著增加耗电。
- **Alarm**：频繁触发短周期闹钟（如每 30 秒一次）会导致设备频繁从低功耗状态唤醒。
- **GPS**：持续定位请求（如 `requestLocationUpdates` 未移除）会在 Energy Profiler 上显示为连续的高能耗条带。

## 源码分析

### ART Trace 写入机制（`art/runtime/trace.cc`）
```cpp
void Trace::LogMethodTraceEvent(Thread* thread, ArtMethod* method, uint32_t event_value) {
  // 写入 32 位时间戳增量、32 位线程 ID、32 位方法 ID
  // 每个线程拥有独立的 lock-free buffer，满时或 trace 停止时刷写到磁盘
}
```
- 当 CPU Profiler 选择 "Trace Java Methods" 时，Studio 向 ART 推送配置，ART 在每个方法入口和出口调用 `LogMethodTraceEvent`。
- 每个线程维护一个无锁缓冲区，避免多线程竞争。缓冲区满时异步刷写到 `/data/misc/trace`。
- 这解释了为什么插桩分析在密集循环中开销爆炸：循环的每次迭代都会触发两次事件写入。

### Memory Profiler 堆转储解析（`hprof-conv`）
```cpp
// hprof.cc 中堆遍历逻辑
void Hprof::DumpHeap() {
  SuspendAllThreads();
  WalkLiveObjects();
  WriteHprofRecords();
  ResumeAllThreads();
}
```
- `Debug.dumpHprofData()` 调用 ART 的堆转储逻辑。
- 第一步 `SuspendAllThreads()` 挂起所有 Mutator 线程，确保堆状态一致。
- `WalkLiveObjects()` 遍历存活对象位图（live object bitmaps），输出 `HPROF_TAG_HEAP_DUMP` 或 `HPROF_TAG_HEAP_DUMP_SEGMENT` 记录。
- `hprof-conv` 工具将 Android 特有的对象 ID 重写为标准 Java HPROF 格式，使 Studio 的 dominator tree 分析器能够解析。
- `ROOT_JAVA_FRAME` 的记录类型为 `0x03`，表示局部变量表中的对象引用。

### NetworkStatsService（`services/core/java/com/android/server/net/NetworkStatsService.java`）
Network Profiler 不直接使用 `NetworkStatsService`，但 `dumpsys netstats` 是系统级的网络流量 ground truth。当 Profiler 显示某个请求消耗了 10 MB，但 `netstats` 没有对应增长时，可能的原因包括：
- 响应被 OkHttp 缓存命中，未实际走网络。
- TLS 会话复用，握手数据未重新传输。
- Profiler 的拦截器记录了缓冲区的填充大小，而非真实的网卡发包大小。

## 最佳实践
1. **使用 `profileable` 分析 release 包**：Android 10+ 允许在 release 构建中启用 `android:profileable="true"`，从而使用 CPU/Memory Profiler，同时保留编译优化（内联、边界检查消除）。避免在 debug 包上做性能结论。
2. **自定义 Trace 区间**：在启动阶段、RecyclerView bind、图片解码等关键代码块中包裹 `Trace.beginSection("Foo")` / `Trace.endSection()`，使它们在 Systrace / CPU Profiler 中显示为带标签的色块，便于快速定位。
3. **成对捕获 Memory 快照**：在怀疑泄漏的操作前后分别捕获 Heap Dump，使用 Studio 的 "Compare HPROF files" 功能对比 dominator tree，而不是肉眼扫描单个 dump。
4. **用 `traffic_stats` 校验 Network 数据**：在关键网络操作前后记录 `TrafficStats.getUidRxBytes()` 和 `getUidTxBytes()`，与 Profiler 显示的字节数对比，识别拦截器缓冲或缓存命中导致的偏差。
5. **Energy 优化：批量与延迟**：如果 Energy Profiler 显示频繁短条带（如每 30 秒一个 Alarm），说明设备被过度唤醒。应将操作合并为 `WorkManager` 周期性任务，并添加 `requiresBatteryNotLow` 约束。
6. **Native 内存深度分析**：对于 Bitmap 泄漏或 JNI 全局引用泄漏，Java Heap Dump 可能显示正常。应使用 Android 12+ 的 Native Memory Profiler，或结合 `simpleperf mem` 进行分析。
7. **Systrace 与 Profiler 联合使用**：Profiler 适合长时间的趋势观察；Systrace/Perfetto 适合分析单帧或单次启动的精细时序。两者结合可以获得更全面的性能视图。

## 常见坑点
1. **盲目信任采样频率**：默认 1 kHz 采样会遗漏亚毫秒级的 JNI 调用或短生命周期方法。分析 native 代码时应使用 `simpleperf record -g -f 4000` 提高采样率。
2. **忽略 Profiler 自身的开销**：Memory Profiler 在捕获 Heap Dump 前会强制触发 Full GC，这会暂停所有线程。不要在测量帧率或动画流畅度时同时捕获 Heap Dump。
3. **混淆 Allocated 与 Retained**：Java Heap 曲线中的 "Allocated" 包含尚未 GC 的垃圾对象。分析泄漏前应先点击 "Force GC"，确保看到的是真正的存活对象。
4. **遗漏 Native 泄漏**：Java Heap 显示 Bitmap 对象只有几十字节，但其 native pixel storage 可能占用数十 MB。如果怀疑图片泄漏，必须使用 Native Memory 分析或检查 `Bitmap.getAllocationByteCount()`。
5. **Network Profiler 的协议盲区**：如果应用使用自定义协议（如基于 UDP 的 QUIC）或原始 Socket，Network Profiler 不会显示任何流量。应使用 `tcpdump` 或 Charles Proxy 作为补充验证手段。
6. **Energy Profiler 的时间粒度限制**：Energy Profiler 聚合了较长时间段内的能耗事件，可能无法精确到单次 Alarm 或 Wake Lock 的启停时刻。需要结合 `dumpsys batterystats` 的原始日志进行精细分析。

## 知识延伸
- **Perfetto 替代 Systrace**：Android 10+ 推荐使用 `perfetto` 作为 Systrace 的继任者。Perfetto 支持更长的追踪时间、更丰富的数据源（ftrace、atrace、logcat、heapprofd），并且可以通过 SQL 查询追踪数据。
- **Baseline Profiles 与启动分析**：Android 13+ 支持 Baseline Profiles，可以在安装时向 ART 提供类加载和 AOT 编译提示。结合 CPU Profiler 的启动 trace，可以量化 Baseline Profile 对冷启动时间的提升。
- **Memory Profiler 与 LeakCanary 的协同**：LeakCanary 擅长在开发和测试阶段自动发现泄漏；Memory Profiler 的 Heap Dump 更适合分析已知的复杂泄漏场景（如跨进程引用、JNI 全局引用）。两者应结合使用。
