# 第五十三天：综合实战 — 性能调优与异常处理

## 学习目标

1. 掌握使用 Android Profiler、Systrace、LeakCanary 等工具定位性能瓶颈的方法。
2. 系统理解内存泄漏的常见场景和排查手段，能够在实际项目中修复泄漏问题。
3. 掌握 UI 渲染优化技巧，包括过度绘制治理、布局扁平化、RecyclerView 优化和 Bitmap 内存管理。
4. 学会冷启动优化的系统方法，能够量化启动耗时并制定优化方案。
5. 构建全局异常处理体系，覆盖崩溃捕获、网络错误分类、ANR 监控和用户面错误边界。

---

## 核心概念一：内存泄漏排查与修复

### 1.1 新闻客户端常见泄漏场景

在 Feed 列表、详情页、搜索页中，以下场景极易引发内存泄漏：

- **RecyclerView.Adapter 持有 Activity 匿名内部类**：Adapter 的点击监听器通过匿名内部类隐式持有 Activity，当 Adapter 被 RecyclerView 缓存时，Activity 无法被回收。
- **RxJava 订阅未在生命周期结束时取消**：ViewModel 中的 `CompositeDisposable` 若未在 `onCleared()` 中清理，或 Fragment 中的订阅未在 `onDestroyView()` 中清理，会导致 Observer 持有 View 引用。
- **Glide 请求未清理**：Fragment 被销毁后，若 Glide 请求仍持有其 `RequestManager`，图片 Bitmap 可能延迟释放。
- **WebView 持有 Activity Context**：WebView 内部有大量 native 引用，若使用 Activity Context 创建，即使从布局中移除，也可能长期持有 Activity。
- **静态缓存持有 Context**：静态的 `LruCache` 中存储了与 Activity 主题相关的 Bitmap，导致 Activity 被静态引用链泄漏。

### 1.2 LeakCanary 的工作原理

LeakCanary 通过以下步骤检测泄漏：

1. **对象引用追踪**：在对象预期被回收时（如 Activity `onDestroy()`），将其包装为 `KeyedWeakReference` 并触发 GC。
2. **hprof 分析**：若 GC 后对象仍未被回收，LeakCanary 会触发 heap dump，使用 Shark 库解析 hprof 文件。
3. **Dominator Tree 计算**：Shark 构建 Dominator Tree，找出从 GC Roots 到泄漏对象的最短强引用路径。
4. **泄漏分类**：根据内置规则（`AndroidKnownReference.kt`）过滤已知库泄漏，输出应用代码泄漏的引用链。

### 1.3 修复策略

- **将匿名内部类改为接口回调**：Activity 实现 `OnItemClickListener` 接口，Adapter 只持有接口引用。
- **在 `onDestroyView()` 中取消订阅**：Fragment 销毁视图时，清理所有与视图相关的 RxJava 订阅和 Glide 请求。
- **WebView 隔离**：在单独进程中加载 WebView，或使用 `ApplicationContext` 创建 WebView 后动态添加到布局中。
- **避免静态缓存持有 Context**：静态 `LruCache` 中只存储与 Context 无关的数据，或使用 `WeakReference` 包装。

---

## 核心概念二：UI 渲染优化

### 2.1 过度绘制（Overdraw）

过度绘制指同一像素被多次绘制。开启 "Debug GPU overdraw" 后，蓝色表示 1 次过度绘制，红色表示 4 次及以上。

**治理方法**：
- 移除不必要的背景：如 `RecyclerView` 和 `Item` 都设置了白色背景，只需保留一层。
- 使用 `clipChildren="false"` 减少重绘区域。
- 复杂列表项使用 `ConstraintLayout` 替代多层嵌套布局。

### 2.2 布局层级扁平化

`ConstraintLayout` 能够通过相对约束将多层嵌套扁平化为单层。对于新闻客户端的 Feed item，典型优化：

- 优化前：`RelativeLayout` -> `LinearLayout` -> `ImageView` + `LinearLayout` -> 两个 `TextView`（3 层）。
- 优化后：`ConstraintLayout` -> `ImageView` + `TextView` + `TextView`（1 层）。

### 2.3 RecyclerView 优化

- **固定 ViewType 高度**：若所有 item 高度一致，设置 `recyclerView.setHasFixedSize(true)`，避免每次数据集变化时重新计算高度。
- **RecycledViewPool 共享**：若页面中有多个横向子列表（如详情页的相关推荐），可共享同一个 `RecycledViewPool`。
- **避免 `wrap_content`**：RecyclerView item 的根布局使用 `match_parent` 或固定高度，否则 `onBindViewHolder` 会触发 `measure()`。

### 2.4 Bitmap 内存管理

- **按需加载**：Glide 的 `override(width, height)` 确保加载的图片尺寸不超过显示尺寸。
- **格式选择**：不透明图片使用 `RGB_565`（每像素 2 字节），透明图片使用 `ARGB_8888`（每像素 4 字节）。
- **内存复用**：在自定义 View 中绘制大量 Bitmap 时，使用 `BitmapFactory.Options.inBitmap` 复用内存。

---

## 核心概念三：启动优化

### 3.1 冷启动流程拆解

冷启动指应用进程从未存在到首帧渲染的完整流程：

1. **Fork Zygote 进程**：系统创建应用进程。
2. **加载 Application**：执行 `Application.attachBaseContext()` 和 `onCreate()`。
3. **创建主 Activity**：`ActivityThread` 调度 `Activity.onCreate()`、`onStart()`、`onResume()`。
4. **首帧渲染**：`Choreographer` 收到 VSYNC 信号后，执行 `measure/layout/draw`。

### 3.2 启动耗时优化手段

- **延迟初始化**：将非关键 SDK（如埋点、推送、分享）的初始化移到后台线程或首次使用时。
- **懒加载 DI 单例**：避免在 `Application.onCreate()` 中一次性创建所有 Repository 和 Service。
- **Splash Theme**：在 `AndroidManifest.xml` 中为启动 Activity 设置 `windowBackground` drawable，消除白屏时间。
- **预加载主页面数据**：在 Splash 页展示期间，提前发起 Feed 列表的网络请求，实现"首屏即有内容"。

### 3.3 启动耗时测量

使用 `adb shell am start -W com.example.newsclient/.MainActivity` 测量 `TotalTime`（从 start 到首帧）。

---

## 核心概念四：全局异常处理体系

### 4.1 未捕获异常处理

在 `Application.onCreate()` 中注册自定义 `UncaughtExceptionHandler`：

```java
Thread.setDefaultUncaughtExceptionHandler(new GlobalExceptionHandler(this));
```

处理流程：
1. 将异常堆栈和最近 10 条日志写入本地文件。
2. 刷新并上报崩溃信息到 Firebase Crashlytics / Bugly。
3. 启动一个透明的 `ErrorBoundaryActivity`，提示用户"应用遇到问题"，并提供"发送报告"和"重启应用"选项。
4. 最后调用系统默认 Handler，确保系统能生成 tombstone 或崩溃对话框。

### 4.2 网络错误分类与用户提示

将网络层异常映射为用户友好的提示：

| 原始异常 | 映射错误 | 用户提示 |
|----------|----------|----------|
| `UnknownHostException` / `ConnectException` | 网络未连接 | "网络连接失败，请检查网络设置" |
| `SocketTimeoutException` | 请求超时 | "网络不稳定，请稍后重试" |
| `HttpException` (4xx) | 客户端错误 | "请求参数有误，请重试" |
| `HttpException` (5xx) | 服务器错误 | "服务器繁忙，请稍后重试" |
| `JsonSyntaxException` | 数据解析错误 | "数据异常，请更新到最新版本" |

### 4.3 ANR 监控

**ANR 产生原因**：主线程在 5 秒内未响应输入事件，或在 10 秒内未完成 BroadcastReceiver 的 `onReceive()`。

**监控方案**：
- **ANRWatchDog**：独立线程定期向主线程发送消息，若超过阈值（如 2 秒）未收到响应，则记录所有线程的堆栈。
- **Choreographer FrameCallback**：监控帧率，若连续多帧掉帧严重，提示主线程可能存在长任务。
- **Looper.setMessageLogging()**：记录主线程每个消息的开始和结束时间，可检测同步阻塞，但无法检测 native 阻塞。

---

## 源码分析/实战分析

### LeakCanary HeapAnalyzer 源码分析

阅读 `leakcanary.HeapAnalyzer`，它使用 Shark 库解析 hprof：

1. `HprofReader` 读取 hprof 文件，构建对象图（Object Graph）。
2. `HeapAnalyzer` 运行 dominator 算法，构建 Dominator Tree。
3. 对于被怀疑泄漏的对象，Shark 从该对象向上遍历强引用链，找到最近的 GC Root。
4. 输出最短引用路径，帮助开发者定位泄漏源头。

理解 Dominator Tree 的关键概念：若节点 A 是到达节点 B 的必经路径，则 A 支配 B。在泄漏分析中，Dominator Tree 能快速排除大量无关对象，聚焦真正的泄漏路径。

### Choreographer 帧调度源码分析

`Choreographer` 通过 `FrameDisplayEventReceiver` 注册 VSYNC 信号回调。当应用主线程在 16ms（60fps）内未完成一帧的绘制时，下一次 VSYNC 信号到达时无法及时处理，导致"丢帧"。Systrace 中表现为 "Frame missed" 的红色条形。

### WindowBackground 冷启动源码分析

在 `ActivityThread.handleLaunchActivity()` 中，`WindowManager` 会在 `Activity.onCreate()` 完成前创建窗口。此时用户看到的是 Activity Theme 中定义的 `windowBackground` drawable。设置一个与 Splash 页视觉一致的 `windowBackground`，可以在不增加代码耗时的情况下，显著改善用户感知的启动速度。

---

## 最佳实践

1. **先 Profile 再优化**：不要凭猜测优化，先用 Profiler 找到 Top 3 的内存/CPU 消费者。
2. **在 Debug 中修复泄漏，在 Release 中验证**：使用 LeakCanary 捕获日常开发中的泄漏，发布前用 Monkey 测试（如 `adb shell monkey -p com.example.newsclient 10000`）验证无 OOM。
3. **Dev 构建开启 StrictMode**：检测主线程磁盘/网络访问，提前发现潜在 ANR 风险。
4. **按严重程度分类崩溃**：Fatal（未捕获异常、Native Crash）、Error（网络失败）、Warning（ANR 监控触发）。
5. **优雅降级**：Feed API 失败时，展示本地缓存并附加离线提示，而不是全屏错误页。
6. **定期清理无用资源**：使用 Lint `UnusedResources` 扫描并删除未引用的图片、布局、字符串。
7. **启动优化数据驱动**：记录每次迭代的冷启动耗时，绘制趋势图，防止优化退化。

---

## 常见坑点

1. **先优化微性能再处理大泄漏**：1ms 的布局优化毫无意义，如果 Activity 每次旋转泄漏 50MB。
2. **空 catch 块吞掉异常**：即使不影响用户体验，也应在 catch 中记录日志或上报，便于后续排查。
3. **RecyclerView item 使用 `wrap_content`**：强制每次 bind 都执行 measure，严重破坏回收效率。
4. **静态缓存持有 Activity Context**：静态 `LruCache` 中的 Bitmap 若与 Activity 主题绑定，会泄漏整个 Activity。
5. **忽略 Release 中的 ANR**：用户很少主动报告 ANR，必须通过 Play Console Vitals 或自定义 ANRWatchDog 收集。
6. **WebView 直接放在 Activity 布局中**：WebView 的 native 引用链复杂，极易导致 Activity 泄漏。
7. **启动页过度设计**：Splash Activity 中执行大量初始化逻辑，反而拖慢真正的首屏渲染。

---

## 知识延伸

- **Baseline Profiles**：Android 13+ 支持 Baseline Profiles，通过在 APK 中嵌入 AOT 编译规则，显著提升应用启动和运行时性能。
- **Macrobenchmark 库**：Jetpack 提供的 `Macrobenchmark` 可以自动化测量启动时间、滚动流畅度，并生成 Baseline Profiles。
- **R8/ProGuard 对启动的影响**：过度激进的混淆规则可能导致反射类初始化失败，拖慢启动；需要仔细维护 keep 规则。
- **Native 内存泄漏**：对于使用 NDK 的项目，可使用 Android Studio 的 Native Memory Profiler 或 `malloc_debug` 排查 C/C++ 层的泄漏。
