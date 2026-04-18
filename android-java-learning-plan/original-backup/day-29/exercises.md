# 第二十九天 课后练习

## 编码题

### 练习 1：采样与插桩的对比实验（60 分钟）
编写一个包含 tight loop 的测试方法：循环 100 万次调用一个空操作的 `noop()` 方法。分别使用 Android Studio CPU Profiler 的 "Sampled" 和 "Instrumented" 模式记录 3 秒。
要求：
1. 导出两种模式下的 `.trace` 文件。
2. 比较 `noop()` 方法的记录调用次数，解释为何 Instrumented 模式下调用次数准确但总耗时被严重放大。
3. 结合 `art/runtime/trace.cc` 中 `LogMethodTraceEvent` 的实现，说明 Instrumented 模式在密集循环中的开销来源。

### 练习 2：Heap Dump 源码阅读（60 分钟）
阅读 AOSP 源码中 `dalvik.system.VMDebug.dumpHprofData(String)` 和 `art/runtime/hprof/hprof.cc`。
要求：
1. 用 300 字以内描述 ART 如何挂起所有 Mutator 线程、遍历存活对象位图、并写入 HPROF 记录。
2. 指出 `ROOT_JAVA_FRAME` 记录在 `hprof.h` 中的具体类型字节值。
3. 解释为什么 Heap Dump 会导致应用主线程暂停，以及这个暂停时长与哪些因素成正比。

### 练习 3：Network Profiler 与系统流量交叉验证（60 分钟）
编写一个小型应用，使用 OkHttp 下载一个 10 MB 的文件。在下载过程中同时打开 Android Studio Network Profiler。
要求：
1. 记录 Network Profiler 显示的总接收字节数。
2. 在下载前后分别读取 `TrafficStats.getUidRxBytes(Process.myUid())`，计算系统级流量差值。
3. 如果两者存在差异，列出至少 3 个可能导致差异的原因（如 TLS 握手、OkHttp 缓冲、响应压缩等）。

## 设计分析题

### 练习 4：Energy Profiler 唤醒锁审计（60 分钟）
场景：你的应用在 `Activity.onCreate()` 中获取了一个 `PARTIAL_WAKE_LOCK`，计划在 60 秒后释放。但由于一个 bug，屏幕旋转后 `onDestroy()` 中的释放逻辑未被执行。
要求：
1. 编写复现该泄漏的最小代码示例。
2. 说明在 Energy Profiler 的时间轴上，正常情况与泄漏情况分别呈现什么视觉特征（连续条带 vs 离散条带）。
3. 写出通过 `adb shell dumpsys batterystats --checkin | grep wl` 定位该唤醒锁的完整命令和输出解读方法。
4. 讨论如果该唤醒锁持有超过 1 小时，对设备 Doze 模式进入和电池续航的影响。

### 练习 5：Native 内存调查（60 分钟）
场景：你的应用使用 `ByteBuffer.allocateDirect()` 分配并释放了一个 50 MB 的缓冲区。你使用 Android 12+ 的 Native Memory Profiler 捕获了三张快照：分配前、分配后、释放后。
要求：
1. 解释为什么第三张快照（释放后）可能仍然显示残余的 native 内存。
2. 结合 `jemalloc` 的 arena 和 tcache 机制，说明 `free()` 后内存不立即返回给操作系统的原因。
3. 在什么条件下（如分配更大的缓冲区、调用 `malloc_trim`、进程退出），这些残余内存会被真正归还给 OS？

## 场景思考题

### 练习 6：Profiler 综合排查实战（45 分钟）
场景：用户投诉你的应用在运行 30 分钟后变得卡顿，同时手机发热严重。你决定使用 Android Profiler 进行系统性排查。
要求：
1. 设计一个排查流程，说明你会依次使用 CPU、Memory、Network、Energy 中的哪些工具，以及每个工具要验证的假设。
2. 如果 CPU Profiler 显示主线程上有一个自定义 `Handler` 的 `handleMessage()` 占用了大量时间，你会如何进一步定位具体是哪个消息类型？
3. 如果 Memory Profiler 显示 Java Heap 平稳但 Graphics 内存持续上升，最可能的问题根源是什么？你会查看哪些代码？
