# 第三十二天：启动优化（冷启动流程拆解、Systrace 分析、异步初始化框架）

## 学习目标
1. 完整拆解 Android 冷启动流程，从 Zygote fork 到首帧渲染的每个阶段。
2. 掌握使用 Systrace / Perfetto 和 `adb shell am start -W` 测量与分析启动耗时的方法。
3. 理解 Content Provider 的隐式启动陷阱，学会使用 `androidx.startup` 优化初始化流程。
4. 设计并实现一个基于 DAG（有向无环图）的异步初始化框架，支持依赖管理和主线程安全。
5. 掌握 Android 12+ 的 `SplashScreen` API，避免传统的 `SplashActivity` 反模式。

## 核心概念

### 一、冷启动的完整链路
冷启动是指应用进程尚未存在时的启动路径。其完整流程为：
1. **Zygote fork**：系统复制 Zygote 进程（已预加载常用类和资源），创建新的应用进程。fork 本身很快（copy-on-write），但后续需要加载应用自身的 dex 和资源。
2. **Bind Application**：`ActivityThread.main()` 被调用，创建主线程 Looper，然后进入 `bindApplication()`。
3. **Application 创建**：`LoadedApk.makeApplication()` 通过反射创建 `Application` 子类实例，触发静态初始化块（static initializer）和 Dagger 组件创建。
4. **Content Provider 初始化**：所有在 Manifest 中声明的 Content Provider 的 `onCreate()` 在此阶段被调用，**早于 `Application.onCreate()`**。
5. **Activity 启动**：`ActivityManagerService` 发送 `LAUNCH_ACTIVITY` 消息，`Instrumentation.newActivity()` 反射创建 Activity。
6. **窗口创建**：`PhoneWindow` 被实例化，Decor View 被 inflate，主题背景被绘制。
7. **首帧渲染**：`Choreographer` 调度 `doFrame`，如果主线程在步骤 3-6 中被阻塞，首帧会错过 Vsync 截止日期，用户感知为白屏或黑屏。

### 二、Systrace / Perfetto 与 `am start -W`
- **`adb shell am start -W -n <package>/.MainActivity`**：输出 `ThisTime`、`TotalTime`、`WaitTime`。
  - `TotalTime` 是从 AMS 发送启动意图到应用报告首帧绘制完成的时间，是最常用的冷启动指标。
- **Systrace**：通过 `python systrace.py -a <package> am app gfx view dalvik` 捕获启动过程。
  - 关注 `bindApplication`、`activityStart`、`performTraversals`、`Choreographer#doFrame` 等 slice。
  - 寻找主线程上 `bindApplication` 之后到 `doFrame` 之前的长连续切片。
- **Perfetto**：Android 10+ 推荐的追踪工具，支持更长时间记录和 SQL 查询。

### 三、Content Provider 的启动陷阱
Android 系统在安装应用时会扫描 Manifest 中的所有 `<provider>`，并在 `Application.onCreate()` 之前调用它们的 `onCreate()`。这意味着：
- 即使你的 `Application.onCreate()` 是空的，如果某个第三方 SDK（如 Facebook、Firebase）通过 Content Provider 进行了初始化，它仍然会阻塞启动。
- 每个 Provider 的 `onCreate()` 都在主线程执行，如果其中包含网络请求、数据库创建或反射操作，会直接拖慢启动。

**优化方案**：
- 使用 `androidx.startup` 库统一管理初始化任务，将原本分散在多个 Provider 中的初始化集中到 `Initializer` 中。
- 对于不需要立即初始化的 SDK，延迟到首次使用时再初始化。
- 对于必须早期初始化的 SDK，将其 `onCreate()` 中的耗时操作移到后台线程。

### 四、异步初始化框架（Startup DAG）
大型应用的启动初始化任务往往存在依赖关系，例如：
- `CrashReporter` 无依赖，可立即执行。
- `Database` 依赖 `CrashReporter`（以便在数据库初始化失败时上报）。
- `PushSdk` 无依赖，可与 `CrashReporter` 并行执行。
- `MainRouter` 依赖 `Database` 和 `PushSdk`，且必须在主线程执行（因为它涉及 UI 路由配置）。

基于 DAG 的异步初始化框架的设计要点：
- **任务抽象**：每个任务是一个节点，包含 `run()` 方法、依赖列表、执行线程（主线程/后台线程）。
- **拓扑排序**：在启动时根据依赖关系计算拓扑序，确保依赖任务先执行。
- **并行执行**：没有依赖关系的任务提交到线程池并行执行；有依赖的任务在依赖完成后触发。
- **主线程安全**：需要主线程执行的任务，通过 `Handler(Looper.getMainLooper())` 在依赖完成后调度。
- **可观测性**：每个任务记录开始时间、结束时间、执行线程，便于后续分析和回归监控。

### 五、SplashScreen API（Android 12+）
Android 12 引入了系统级 `SplashScreen`，它通过主题属性在应用窗口创建时直接绘制启动画面，无需 inflate 任何布局。

主题属性：
- `windowSplashScreenBackground`：启动画面背景色。
- `windowSplashScreenAnimatedIcon`：启动图标（支持矢量图和动画）。
- `windowSplashScreenIconBackgroundColor`：图标背景色。
- `postSplashScreenTheme`：启动画面结束后切换到的应用主题。

代码控制：
- `SplashScreen.installSplashScreen(activity)`：在 `onCreate()` 中安装启动画面。
- `SplashScreen.setKeepOnScreenCondition { !isReady }`：控制启动画面保持显示的时机。

**为什么不要自定义 SplashActivity**：
- 自定义 `SplashActivity` 会引入一次额外的 Activity 启动和窗口切换，增加 100-200 ms 的启动耗时。
- 系统 `SplashScreen` 在 `Activity` 创建之前就开始显示，是真正的零延迟启动画面。

## 源码分析

### ActivityThread.handleBindApplication
```java
private void handleBindApplication(AppBindData data) {
    // ...
    Application app = data.info.makeApplication(data.restrictedBackupMode, null);
    mInitialApplication = app;
    // 初始化 Content Providers
    installContentProviders(app, data.providers);
    // ...
    app.onCreate();
}
```
- `makeApplication()` 触发 `ClassLoader` 加载 `Application` 子类，执行其静态初始化块。
- `installContentProviders()` 遍历 Manifest 中的 Provider 列表，逐个调用 `provider.onCreate()`。
- `app.onCreate()` 在所有 Provider 初始化完成后才执行。
- 任何在 `makeApplication()`、`installContentProviders()` 或 `app.onCreate()` 中的耗时操作都会直接阻塞首帧。

### Choreographer 的 Vsync 调度
```java
void doFrame(long frameTimeNanos, int frame) {
    // ...
    doCallbacks(Choreographer.CALLBACK_INPUT, frameTimeNanos);
    doCallbacks(Choreographer.CALLBACK_ANIMATION, frameTimeNanos);
    doCallbacks(Choreographer.CALLBACK_TRAVERSAL, frameTimeNanos);
    doCallbacks(Choreographer.CALLBACK_COMMIT, frameTimeNanos);
}
```
- `Choreographer` 在 Vsync 信号到达时调用 `doFrame()`。
- 如果 `bindApplication` + `Activity.onCreate()` + `setContentView()` 的总耗时超过了下一个 Vsync 周期，首帧会被推迟到再下一个 Vsync，用户看到的就是白屏时间延长。
- 每错过一个 Vsync（16.67 ms），白屏时间就增加 16.67 ms。

### Content Provider 的初始化顺序（`ActivityThread.installProvider`）
```java
private IActivityManager.ContentProviderHolder installProvider(...) {
    // ...
    localProvider.attachInfo(c, info);
    localProvider.onCreate();
    // ...
}
```
- `attachInfo()` 设置 Provider 的上下文和权限信息。
- `onCreate()` 在 `mInitialApplication` 被赋值之前就可能被调用（取决于具体 AOSP 版本）。
- 因此，Content Provider 的初始化代码不能假设 `Application` 对象已经完全可用。

## 最佳实践
1. **延迟加载非关键 SDK**：Analytics、Crash Reporter、Push SDK 如果不是首帧必需的，应延迟到首帧渲染后再初始化。
2. **将 I/O 和反射移出主线程**：数据库创建、SharedPreferences 首次读取、Class.forName() 预加载都应在后台线程执行。
3. **使用 `androidx.startup` 替代分散的 Content Provider**：将第三方 SDK 的初始化集中到 Startup Initializer 中，便于统一管理和延迟调度。
4. **使用系统 SplashScreen API**：移除自定义的 `SplashActivity`，通过主题属性和 `setKeepOnScreenCondition` 控制启动画面。
5. **用 `am start -W` 和 Systrace 量化启动时间**：不要仅凭日志时间戳判断优化效果。应在优化前后分别测量 `TotalTime` 和 Systrace 主线程切片时长。
6. **预加载关键类到后台线程**：如果某些类的加载特别耗时（如包含大量静态字段的类），可以在后台线程提前调用 `Class.forName()`，利用 ClassLoader 的缓存机制加速主线程使用。
7. **避免在 `Application.onCreate()` 中初始化大量对象**：尤其是涉及反射、注解解析、XML 解析的对象（如 Dagger Component、Room Database 的复杂 Migration）。

## 常见坑点
1. **Content Provider 自动初始化阻塞启动**：很多第三方 SDK（如 Facebook SDK、某些推送 SDK）通过 `<provider>` 在 Manifest 中静默初始化。开发者往往意识不到这些 Provider 的存在，直到用 Systrace 才发现它们是启动瓶颈。
2. **在 `Application.onCreate()` 中使用 `SharedPreferences`**：`SharedPreferences` 的第一次读取会触发磁盘 I/O（解析 XML 文件），如果在主线程执行，会直接阻塞启动。
3. **过度设计启动 DAG**：将初始化拆分为过多细粒度任务（如 50+ 个任务），线程池的调度开销和任务间的同步成本可能抵消并行收益。任务粒度应适中（通常 5-15 个）。
4. **用 SplashScreen 掩盖启动慢**：保持启动画面直到网络请求完成，虽然用户看不到白屏，但会感知到"应用启动很慢"。启动画面只应用于等待必要的本地初始化，不应用于等待网络。
5. **混淆冷启动与温启动**：`am start -W` 在应用已存活时测量的是温启动时间。每次测试前必须使用 `adb shell am force-stop <package>` 确保是冷启动。
6. **忽略 DEX 布局对启动的影响**：如果启动路径涉及的类分散在多个 DEX 文件中，ClassLoader 需要加载更多 DEX，增加 I/O 时间。使用 Baseline Profiles 和 DEX 布局优化可以减少启动时的类加载开销。

## 知识延伸
- **Baseline Profiles**：Android 13+ 支持 Baseline Profiles，可以在应用安装时向 ART 提供类加载和 AOT 编译提示。结合启动 trace 分析，可以显著减少冷启动时的 JIT 编译和解释执行时间。
- **App Startup 库的高级用法**：除了 `Initializer`，`androidx.startup` 还支持 `InitializationProvider` 的自定义配置，以及通过 `AppInitializer.getInstance(context).initializeComponent()` 在运行时按需初始化特定组件。
- **进程优先级与启动速度**：Android 系统根据应用的启动时间调整其进程优先级（oom_adj）。启动越快，进程优先级越高，被系统杀死的概率越低。因此启动优化不仅影响用户体验，还影响应用的存活率。
