# 第三十二天 课后练习

## 编码题

### 练习 1：冷启动 Systrace 分析（60 分钟）
使用 `adb shell am start -W -n <package>/.MainActivity` 测量你的应用（或一个示例应用）的冷启动时间。
要求：
1. 在启动过程中捕获 Systrace（`python systrace.py -a <package> am app gfx view dalvik`）。
2. 在 Systrace 中找出主线程上 `bindApplication` 之后、`Choreographer#doFrame` 之前最长的连续切片。
3. 说明该切片对应的代码是什么（如 `Application.onCreate`、`Activity.onCreate`、`setContentView`），并给出将其移出主线程的具体方案。

### 练习 2：启动 DAG 设计与实现（90 分钟）
你的应用有四个初始化任务：
- `CrashReporter`（无依赖，耗时 200 ms）
- `PushSdk`（无依赖，耗时 400 ms）
- `Database`（依赖 `CrashReporter`，耗时 300 ms）
- `MainRouter`（依赖 `Database` 和 `PushSdk`，耗时 100 ms，必须在主线程执行）
要求：
1. 画出该 DAG 的拓扑结构图。
2. 使用 Java 或 Kotlin 实现一个极简的 `StartupOptimizer` 类，支持任务注册、依赖解析、并行执行和主线程回调。
3. 测量使用 DAG 并行执行 vs 顺序主线程执行的总启动时间，计算加速比。

### 练习 3：Content Provider 启动陷阱复现（60 分钟）
创建一个自定义 `ContentProvider`，在 `onCreate()` 中执行 `Thread.sleep(500)`。
要求：
1. 在 `AndroidManifest.xml` 中声明该 Provider。
2. 使用 Systrace 或日志观察并证明：该 `sleep(500)` 发生在 `Application.onCreate()` 之前，并直接延长了启动白屏时间。
3. 阅读 AOSP `ActivityThread.installProvider` 源码，解释为什么 Provider 的 `onCreate()` 会在 Application 绑定之前被调用。
4. 使用 `androidx.startup` 将该初始化任务从 Provider 中移除，改为延迟到 `Application.onCreate()` 或更晚执行，并对比优化前后的 `am start -W` 结果。

### 练习 4：SplashScreen API 迁移（60 分钟）
将你的应用从传统的自定义 `SplashActivity` 迁移到 Android 12+ 的系统 `SplashScreen` API。
要求：
1. 在主题中配置 `windowSplashScreenBackground`、`windowSplashScreenAnimatedIcon` 和 `postSplashScreenTheme`。
2. 在 `MainActivity.onCreate()` 中调用 `SplashScreen.installSplashScreen(this)` 和 `setKeepOnScreenCondition`。
3. 保持启动画面显示直到 `MainRouter` 初始化任务完成。
4. 测量迁移前后的 `am start -W TotalTime`，解释为什么移除 `SplashActivity` 能缩短启动时间。

## 源码阅读题

### 练习 5：Choreographer 源码分析（45 分钟）
阅读 AOSP 中 `android.view.Choreographer` 的源码，回答：
1. `scheduleVsyncLocked()` 是如何与显示子系统（`SurfaceFlinger`）交互的？请描述从注册回调到收到 Vsync 信号的完整流程。
2. 为什么一个长时间运行的 `Application.onCreate` 会导致第一个 `doFrame` 跳过一个或多个 Vsync 脉冲？
3. `Choreographer` 中的 `CALLBACK_TRAVERSAL` 和 `CALLBACK_COMMIT` 分别对应渲染流水线的哪个阶段？

## 设计分析题

### 练习 6：大型应用启动架构设计（60 分钟）
场景：你正在维护一个包含 30+ 个 SDK 的大型电商应用，启动时需要初始化以下模块：
- 崩溃监控、APM、推送、支付、分享、地图、即时通讯、推荐引擎、广告 SDK。
- 其中支付和地图 SDK 必须在用户进入首页前完成初始化。
- 推荐引擎和广告 SDK 可以延迟到首页首屏渲染后再初始化。
要求：
1. 将这 9 个 SDK 划分为"启动必需"、"首屏后初始化"、"按需延迟初始化"三类，并说明分类依据。
2. 设计一个初始化框架，支持按优先级分组、按依赖关系排序、以及运行时动态调整初始化策略（如 AB 实验控制某些 SDK 是否初始化）。
3. 如果某个 SDK 的初始化代码写在 Content Provider 中且无法修改源码，你会如何绕过或缓解其对启动的影响？

## 场景思考题

### 练习 7：启动优化效果验证（30 分钟）
场景：你对应用进行了一系列启动优化（延迟加载、异步初始化、SplashScreen 迁移），但测试同事反馈"用户感知到的启动时间没有明显改善"。
要求：
1. 区分"技术启动时间"（`am start -W TotalTime`）和"感知启动时间"（用户从点击图标到看到可操作界面的时间）。列出至少 3 个可能导致两者不一致的因素。
2. 说明除了 `am start -W` 之外，还有哪些方法可以测量或评估感知启动时间（如高速摄像、用户测试、埋点上报）。
3. 如果你的优化已经缩短了 `TotalTime`，但感知时间仍然很长，你会优先排查哪些环节？
