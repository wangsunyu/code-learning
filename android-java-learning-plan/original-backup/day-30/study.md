# 第三十天：内存泄漏排查（LeakCanary 原理、常见泄漏场景）

## 学习目标
1. 深入理解 LeakCanary 的检测原理，包括 `ObjectWatcher`、`WeakReference` + `ReferenceQueue` 的协作机制。
2. 掌握 Shark 堆分析器的工作流程，能够阅读泄漏追踪路径（leak trace）并定位泄漏原点。
3. 系统梳理 Android 开发中 8 种最常见的内存泄漏场景，并建立防御性编码习惯。
4. 阅读 AOSP 框架源码，理解 `ActivityThread`、`InputMethodManager` 等系统组件与泄漏的关系。
5. 学会在 CI 中集成 LeakCanary Instrumentation，实现自动化泄漏检测。

## 核心概念

### 一、LeakCanary 的检测引擎
LeakCanary 通过 `Application.ActivityLifecycleCallbacks` 监听 Activity 的销毁。在 `onDestroy()` 之后，它调用 `ObjectWatcher.watch(activity)` 创建一个 `KeyedWeakReference` 指向被观察对象，并将其注册到一个 `ReferenceQueue` 中。

检测逻辑：
- 等待一个可配置的延迟（默认 5 秒）。
- 检查 `ReferenceQueue` 中是否出现了该 `WeakReference`。如果出现了，说明对象已被垃圾回收，没有泄漏。
- 如果 `WeakReference` 未出现在 `ReferenceQueue` 中，但 `watchedObjects` 映射中仍有该引用，说明存在从某个 GC Root 到该对象的强引用链。LeakCanary 触发 Heap Dump。
- Shark 分析器解析 HPROF，找到从 GC Root 到保留对象的最短强引用路径，生成泄漏追踪报告。

关键点：`WeakReference` 本身不会阻止 GC。LeakCanary 利用的是：如果对象能被回收，它一定会进入 `ReferenceQueue`；如果没有进入，说明堆中存在强引用路径。

### 二、泄漏追踪路径的语义
Shark 生成的 leak trace 是一系列节点的集合，每个节点包含：
- 类名和持有引用的字段名。
- 泄漏状态：`LEAKING`（已知持有引用）、`NOT_LEAKING`（已知可被回收）、`UNKNOWN`（状态不确定）。
- **泄漏原点（Leak Origin）**：最后一个 `NOT_LEAKING` 节点之后的第一个 `LEAKING` 节点。这是责任转移的边界点，通常是开发者应该修复代码的位置。

例如，如果 leak trace 显示：
```
MainActivity$1.this$0 -> MainActivity
```
`MainActivity$1` 是匿名内部类（如 Runnable），`this$0` 是编译器生成的指向外部类的合成字段。泄漏原点就是 `MainActivity$1`，修复方法是将其改为 static 内部类。

### 三、常见泄漏场景全景
1. **静态引用持有 Activity**：单例中的 Listener 接口由 Activity 实现，单例强引用该 Listener，间接持有 Activity。
2. **非静态内部类 / 匿名 Runnable**：Handler 的 `postDelayed` 使用匿名 Runnable，Runnable 通过 `this$0` 持有外部 Activity。
3. **未注销的系统服务监听器**：`LocationManager`、`SensorManager`、`ClipboardManager` 维护强引用列表。未调用 `removeUpdates`/`unregisterListener` 会导致 Activity 泄漏。
4. **View / Drawable 回调**：View 持有 Context 引用。如果长生命周期缓存（如图片内存缓存）存储了 View 或其 Drawable，Context 会泄漏。
5. **Fragment 视图生命周期越界**：在 `onDestroyView()` 之后仍持有 Fragment 的 View 引用（如动画回调、异步任务回调）。
6. **WebView 泄漏**：WebView 内部持有大量 native 和全局引用，且与 Activity Context 强绑定。建议在独立进程中使用 WebView，或在销毁时手动从父布局移除并调用 `destroy()`。
7. **Dialog / PopupWindow 未关闭**：如果 Activity 在 Dialog 显示期间被销毁（如配置变更），且 Dialog 未关闭，会持有 Activity 的 Window 和 Context。
8. **RxJava / Coroutine 作用域泄漏**：在 Activity 中启动的 `Observable` 或 `Job`，如果没有在 `onDestroy()` 中取消订阅/取消，其回调闭包会持有 Activity 引用。

### 四、框架层面的已知泄漏
AOSP 历史上存在一些系统级泄漏，LeakCanary 通过内置的 `AndroidReferenceMatchers` 排除列表来抑制这些误报：
- `InputMethodManager.mLastSrvView`：旧版本 AOSP 中，`InputMethodManager` 持有最后一个焦点 View 的强引用，可能超出 Activity 生命周期。
- `TextLine.mCached`：`TextLine` 的静态缓存池可能持有 Spannable 的引用。
- `MediaScannerConnection.mContext`：未正确释放的 Context 引用。

重要教训：**不是所有 retained 对象都是你的错**。在修复泄漏前，应先判断 leak trace 的泄漏原点是否在你的代码中。

### 五、CI 中的自动化泄漏检测
`leakcanary-android-instrumentation` 提供了 Espresso 集成：
- 在测试结束后，自动检测被测 Activity 是否存在泄漏。
- 如果检测到泄漏，测试会失败，并在日志中输出泄漏类名和 leak trace。
- 可以通过 `LeakAssertions.assertNoLeaks()` 在特定检查点手动触发断言。

配置要点：
- 在 `build.gradle` 中添加 `androidTestImplementation "com.squareup.leakcanary:leakcanary-android-instrumentation:$version"`。
- 自定义 `InstrumentationTestRunner`，在 `onCreate()` 中配置 `LeakCanary.Config`。

## 源码分析

### LeakCanary ObjectWatcher
```kotlin
fun watch(watchedObject: Any, description: String) {
    val key = UUID.randomUUID().toString()
    val reference = KeyedWeakReference(watchedObject, key, referenceQueue, description)
    watchedObjects[key] = reference
    // 延迟检查后，如果 reference 仍在 watchedObjects 中且未入队，则判定为 retained
}
```
- `KeyedWeakReference` 继承自 `WeakReference`，额外携带一个 UUID key 和描述信息。
- `watchedObjects` 是一个 `ConcurrentHashMap`，用于跟踪当前正在观察的对象。
- 延迟检查通常由 `Handler` 在后台线程执行，避免阻塞主线程。

### Shark HeapAnalyzer 的反向遍历
```kotlin
class HeapAnalyzer {
    fun analyze(heapDumpFile: File, leakingObjectFinder: LeakingObjectFinder): HeapAnalysis {
        val graph = HprofHeapGraph.open(heapDumpFile)
        val leakingObjectIds = leakingObjectFinder.findLeakingObjectIds(graph)
        val shortestPaths = leakingObjectIds.map { objectId ->
            findShortestPathFromGcRoots(graph, objectId)
        }
        // 构建 leak trace 并计算 retained size
        return HeapAnalysis(shortestPaths, ...)
    }
}
```
- `HprofHeapGraph` 解析 HPROF 文件，构建对象引用图。
- `findLeakingObjectIds()` 根据 `KeyedWeakReference` 的 key 找到保留对象的 ID。
- `findShortestPathFromGcRoots()` 使用 BFS 从 GC Root 反向遍历到保留对象，找到最短路径。
- 路径上的每个节点通过启发式规则标记为 `LEAKING` 或 `NOT_LEAKING`。

### ActivityThread.mActivities 与泄漏的关系
```java
final ArrayMap<IBinder, ActivityClientRecord> mActivities = new ArrayMap<>();
```
- `ActivityThread` 是 Android 框架中管理 Activity 生命周期的核心类。
- 每个 Activity 在创建时都会以 `IBinder token` 为 key 注册到 `mActivities` 中。
- 正常情况下，`Activity.finish()` 会触发 `handleDestroyActivity()`，将记录从 `mActivities` 中移除。
- 但如果外部系统服务（如 `LocationManager`）持有了 Activity 内部定义的 Listener，该 Activity 仍然可以从 `LocationManager` → Listener → Activity 的路径被 GC Root 到达，从而泄漏。

## 最佳实践
1. **非静态内部类改为 static + WeakReference**：所有 Handler、Runnable、Callback 都应定义为 static 内部类，并通过 `WeakReference` 访问外部 Activity。
2. **使用 LifecycleObserver 自动注销**：Jetpack `Lifecycle` 可以在 `ON_DESTROY` 或 `ON_STOP` 时自动移除观察者，消除手动 `unregister` 的遗漏风险。
3. **在 `onDestroyView()` 中清理 Fragment 视图引用**：Fragment 的 View 生命周期短于 Fragment 本身。任何在 `onCreateView()` 中创建的视图引用，都应在 `onDestroyView()` 中置空。
4. **避免将 Context 放入静态缓存**：如果需要全局缓存，使用 `Application` Context 作为 key 或 value，而不是 Activity Context。缓存的 key 应避免使用 Activity 或 Fragment 对象。
5. **在 CI 中运行 LeakCanary Instrumentation**：在 Espresso 测试中启用泄漏检测，确保每次代码变更都不会引入新的泄漏。Release 包应关闭 Heap Dump（`LeakCanary.Config.dumpHeap = false`）。
6. **WebView 使用独立进程或严格清理**：在 `onDestroy()` 中将 WebView 从父布局 `removeView()`，然后调用 `webView.destroy()`，最后将 WebView 引用置空。
7. **RxJava / Coroutine 的生命周期绑定**：使用 `LifecycleScope` 或 `viewLifecycleOwner.lifecycleScope` 启动协程，确保在生命周期结束时自动取消。RxJava 使用 `AutoDispose` 或 `LifecycleTransformer`。
8. **定期审查 LeakCanary 的排除列表**：随着 Android 版本升级，一些系统级泄漏可能已被修复。应定期审查 `AndroidReferenceMatchers`，移除不再需要的排除项，避免掩盖真正的泄漏。

## 常见坑点
1. **误以为 `onDestroy()` 保证 GC**：GC 不是确定性的。LeakCanary 检测的是"能否被回收"，而不是"何时被回收"。即使 `onDestroy()` 调用了，如果存在强引用，对象仍然不会被回收。
2. **在业务逻辑中过度使用 WeakReference**：如果框架层（如 `LocationManager`）使用 WeakReference 持有 Listener，Listener 可能在回调触发前被 GC，导致静默失败。WeakReference 只应用于生命周期边界（如 Activity → 后台任务）。
3. **误读 leak trace 的起点**：leak trace 的第一个节点是 GC Root，不是泄漏原点。泄漏原点是第一个 `LEAKING` 节点，通常在你的应用代码中。
4. **忽略 `Fragment.onDestroyView()`**：Fragment 在 `onDestroyView()` 后仍然存活（可能被回退栈保留），但 View 应该被释放。如果在动画回调或异步任务中持有 View 引用，会导致 View 层次结构和 Context 泄漏。
5. **Service 泄漏被忽视**：Services 的生命周期比 Activity 更长。如果 Service 中持有 Activity 引用，或 Service 本身泄漏（如未停止的前台服务），会导致整个进程长时间存活并累积内存。
6. **LeakCanary 的误报排除过度**：如果项目中的 `AndroidReferenceMatchers` 配置过于激进，可能会将真正的应用泄漏误判为系统泄漏而忽略。应结合 AOSP 版本和实际代码进行判断。

## 知识延伸
- **Shark 的 CLI 工具**：Shark 提供了命令行分析工具，可以在服务器或 CI 环境中批量分析 HPROF 文件，无需 Android Studio。这对于大规模自动化测试非常有用。
- **Heap Dump 的触发时机与性能**：LeakCanary 默认在检测到 5 个 retained 对象后触发 Heap Dump。对于大型应用，Heap Dump 可能耗时数秒并冻结应用。可以通过 `LeakCanary.Config.retainedVisibleThreshold` 调整阈值，或在低内存设备上禁用自动 dump。
- **Native 内存泄漏与 Java Heap Dump 的盲区**：LeakCanary 只能检测 Java Heap 中的强引用链。对于 JNI 全局引用、C++ 层面的循环引用、GPU 纹理泄漏，需要使用 Native Memory Profiler 或 `simpleperf mem` 进行补充分析。
