# 第三十二天 作业批改标准

## 评分标准

| 维度 | 权重 | 说明 |
|------|------|------|
| Systrace 分析 | 20% | 正确识别主线程瓶颈、提出合理的 offloading 策略。 |
| 启动 DAG 实现 | 20% | DAG 拓扑正确、并行执行有效、总时间优于顺序执行。 |
| Content Provider 解释 | 20% | 准确描述 installProvider 顺序和启动影响、成功迁移到 androidx.startup。 |
| SplashScreen API 迁移 | 20% | 无额外 Activity、保持条件绑定到真实初始化完成、有 timing 对比。 |
| Choreographer 源码解释 | 15% | 正确描述 scheduleVsyncLocked 与 vsync 跳帧机制。 |
| 感知启动时间分析 | 5% | 能区分技术时间与感知时间、排查思路清晰。 |

## 逐题讲解

### 练习 1：冷启动 Systrace 分析

#### 参考答案
1. **测量命令**：
```bash
adb shell am force-stop com.example.app
adb shell am start -W -n com.example.app/.MainActivity
```
2. **Systrace 关键切片**：在主线程上，`bindApplication` 之后通常会出现一个长切片，标签可能是 `Application.onCreate`、`MyApp.onCreate`、`DaggerComponent.build()` 或 `RoomDatabase.init()`。
3. **移出主线程的方案**：
   - 如果长切片是 `DaggerComponent.build()`，将 Dagger 的组件创建改为懒加载（Lazy/Provider），只在需要时注入。
   - 如果长切片是 `RoomDatabase.init()`，在 `Application.onCreate()` 中启动一个后台协程执行 `Room.databaseBuilder(...).build()`，首屏不需要数据库数据时无需等待。
   - 如果长切片是 `SharedPreferences` 首次读取，改为 `DataStore` 或在后台线程预加载。

#### 常见错误
- 测量的是温启动而不是冷启动（未 `force-stop`）。
- 只找到 `bindApplication` 切片，但没有进一步细分 `Application.onCreate` 内部的子调用。

---

### 练习 2：启动 DAG 设计与实现

#### 参考答案
**DAG 拓扑图**：
```
CrashReporter ──┐
                ├──→ Database ──┐
PushSdk ────────┘               ├──→ MainRouter
```

**StartupOptimizer 实现**：
```kotlin
class StartupOptimizer {
    private val tasks = mutableListOf<Task>()

    data class Task(
        val name: String,
        val dependencies: List<String> = emptyList(),
        val runOnMainThread: Boolean = false,
        val action: () -> Unit
    )

    fun register(task: Task) {
        tasks.add(task)
    }

    fun start(onComplete: () -> Unit) {
        val completed = ConcurrentHashMap<String, Boolean>()
        val executor = Executors.newFixedThreadPool(4)
        val mainHandler = Handler(Looper.getMainLooper())

        fun tryRun(task: Task) {
            if (task.dependencies.all { completed[it] == true }) {
                val runnable = {
                    task.action()
                    completed[task.name] = true
                    val allDone = tasks.all { completed[it.name] == true }
                    if (allDone) {
                        onComplete()
                    } else {
                        tasks.filter { it.name != task.name }
                            .forEach { tryRun(it) }
                    }
                }
                if (task.runOnMainThread) {
                    mainHandler.post(runnable)
                } else {
                    executor.execute(runnable)
                }
            }
        }

        tasks.forEach { tryRun(it) }
    }
}
```

**时间对比**：
- 顺序主线程执行：200 + 400 + 300 + 100 = 1000 ms。
- DAG 并行执行：`max(200, 400) + 300 + 100 = 800 ms`（实际上 `CrashReporter` 和 `PushSdk` 并行，耗时 400 ms；然后 `Database` 300 ms；最后 `MainRouter` 100 ms）。总关键路径 = 400 + 300 + 100 = 800 ms。加速比 = 1000 / 800 = 1.25x。

#### 常见错误
- DAG 实现中没有处理主线程任务的调度，导致 `MainRouter` 在后台线程执行并崩溃。
- 没有使用线程安全的 `ConcurrentHashMap` 记录任务完成状态，导致竞态条件。

---

### 练习 3：Content Provider 启动陷阱复现

#### 参考答案
**自定义 Provider**：
```kotlin
class SlowInitProvider : ContentProvider() {
    override fun onCreate(): Boolean {
        Thread.sleep(500)
        return true
    }
    // ... 其他方法返回默认值
}
```

**Manifest 声明**：
```xml
<provider
    android:name=".SlowInitProvider"
    android:authorities="com.example.app.slowinit"
    android:exported="false" />
```

**Systrace 观察**：在 `bindApplication` 切片中，会出现一个 `installProvider` 子切片，持续约 500 ms。该切片位于 `Application.onCreate()` 之前。

**AOSP 源码解释**：在 `ActivityThread.handleBindApplication()` 中，`installContentProviders(app, data.providers)` 在 `app.onCreate()` 之前被调用。`installProvider` 内部会调用 `provider.onCreate()`，因此任何 Provider 的初始化都会阻塞整个应用启动，甚至早于 `Application.onCreate()`。

**androidx.startup 优化**：
```kotlin
class SlowInitInitializer : Initializer<Unit> {
    override fun create(context: Context) {
        // 将原本在 Provider 中的初始化移到这里
        Thread.sleep(500)
    }
    override fun dependencies(): List<Class<out Initializer<*>>> = emptyList()
}
```

在 `AndroidManifest.xml` 中移除 `SlowInitProvider`，替换为 Startup 的 `InitializationProvider`：
```xml
<provider
    android:name="androidx.startup.InitializationProvider"
    android:authorities="${applicationId}.androidx-startup"
    android:exported="false"
    tools:node="merge">
    <meta-data
        android:name="com.example.app.SlowInitInitializer"
        android:value="androidx.startup" />
</provider>
```

**对比结果**：优化前 `TotalTime` 可能为 800 ms；优化后 `TotalTime` 可能降至 300 ms（取决于其他初始化任务）。

#### 常见错误
- 认为 `Application.onCreate()` 是应用启动的最早执行点，忽略了 Content Provider 的先执行。
- 使用 `androidx.startup` 后仍然在 `Initializer.create()` 中执行主线程阻塞操作，没有将其移到后台线程。

---

### 练习 4：SplashScreen API 迁移

#### 参考答案
**主题配置**：
```xml
<style name="Theme.MyApp.Starting" parent="Theme.SplashScreen">
    <item name="windowSplashScreenBackground">@color/splash_background</item>
    <item name="windowSplashScreenAnimatedIcon">@drawable/splash_icon</item>
    <item name="postSplashScreenTheme">@style/Theme.MyApp</item>
</style>
```

**MainActivity**：
```kotlin
override fun onCreate(savedInstanceState: Bundle?) {
    val splashScreen = SplashScreen.installSplashScreen(this)
    super.onCreate(savedInstanceState)

    val isReady = AtomicBoolean(false)
    splashScreen.setKeepOnScreenCondition { !isReady.get() }

    startupOptimizer.start {
        isReady.set(true)
    }
}
```

**时间对比**：
- 传统 `SplashActivity`：`TotalTime` 可能为 900 ms（包含 SplashActivity 启动 + MainActivity 启动）。
- 系统 `SplashScreen`：`TotalTime` 可能为 750 ms（少了一次 Activity 切换）。

**原因**：自定义 `SplashActivity` 需要完成一次完整的 Activity 生命周期（`onCreate` → `onResume` → `onPause` → `onStop`），然后才能启动 `MainActivity`。系统 `SplashScreen` 直接在 `MainActivity` 的窗口上绘制，无需额外 Activity。

#### 常见错误
- 创建了一个新的 `SplashActivity` 但又在其中调用 `SplashScreen.installSplashScreen()`，这违背了 API 的设计初衷。
- 保持启动画面直到网络请求完成，导致用户感知启动时间很长。

---

### 练习 5：Choreographer 源码分析

#### 参考答案
1. **`scheduleVsyncLocked()` 流程**：
   - `Choreographer` 内部持有一个 `DisplayEventReceiver` 实例。
   - `scheduleVsyncLocked()` 调用 `DisplayEventReceiver.nativeScheduleVsync()`，向 SurfaceFlinger 注册一个 Vsync 回调。
   - 当显示控制器发出下一个 Vsync 信号时，SurfaceFlinger 通过 Binder IPC 通知 `DisplayEventReceiver`。
   - `DisplayEventReceiver` 的 `onVsync()` 方法被调用，进而通过 `Handler` 将 `doFrame()` 投递到主线程 Looper。

2. **Vsync 跳帧原因**：
   - Vsync 信号以固定频率发出（如 60 Hz 每 16.67 ms 一次）。
   - 如果 `Application.onCreate()` 在主线程执行了 50 ms，那么期间会错过 2-3 个 Vsync 脉冲。
   - 当主线程终于空闲时，下一个 `doFrame()` 只能调度到再下一个 Vsync，导致首帧延迟。

3. **`CALLBACK_TRAVERSAL` 与 `CALLBACK_COMMIT`**：
   - `CALLBACK_TRAVERSAL`：对应 `ViewRootImpl.performTraversals()`，执行 Measure、Layout、Draw。
   - `CALLBACK_COMMIT`：在帧提交到 SurfaceFlinger 后执行，用于通知应用该帧已上屏，可用于帧率统计或动画同步。

#### 常见错误
- 认为 `scheduleVsyncLocked()` 直接向硬件显示器发请求。实际上它通过 SurfaceFlinger 作为中间层。
- 将 `CALLBACK_COMMIT` 说成是"GPU 渲染阶段"，实际上它发生在渲染完成后。

---

### 练习 6：大型应用启动架构设计

#### 参考答案
1. **SDK 分类**：
   - **启动必需**：崩溃监控（必须在最早捕获异常）、支付（用户可能立即使用）、地图（首页有地图组件）。
   - **首屏后初始化**：APM（不需要在首帧前）、推送（允许延迟几秒注册）、即时通讯（连接建立可接受短暂延迟）。
   - **按需延迟初始化**：推荐引擎（用户滚动到推荐区域时才需要）、广告 SDK（广告位出现时才加载）、分享 SDK（用户点击分享按钮时初始化）。

2. **初始化框架设计**：
   - 使用 Startup DAG 框架，为每个 SDK 定义优先级（`CRITICAL`、`HIGH`、`LOW`）和依赖关系。
   - 支持分组初始化：`CRITICAL` 组在主线程顺序/并行执行；`HIGH` 组在首帧后后台执行；`LOW` 组按需懒加载。
   - 通过远程配置（Firebase Remote Config 或自研配置中心）控制某些 SDK 是否注册到 DAG 中，实现 AB 实验动态开关。

3. **无法修改源码的 Provider 绕过方案**：
   - 如果第三方 SDK 的 Provider 初始化代码无法修改，可以在 `AndroidManifest.xml` 中使用 `tools:node="remove"` 移除该 Provider，然后在应用启动后的适当时机手动调用该 SDK 的初始化方法。
   - 注意：移除 Provider 可能导致 SDK 的某些自动功能失效，需要仔细阅读 SDK 文档确认兼容性。

#### 常见错误
- 将推送 SDK 放在"按需延迟"中。虽然推送连接可以延迟，但推送注册通常需要在应用启动后尽快完成，否则可能错过高优先级消息。
- 随意使用 `tools:node="remove"` 移除第三方 Provider，导致 SDK 功能异常。

---

### 练习 7：启动优化效果验证

#### 参考答案
1. **技术与感知时间不一致的因素**：
   - **SplashScreen 保持时间过长**：即使 `TotalTime` 缩短了，如果启动画面保持到网络请求完成，用户感知时间仍然很长。
   - **首帧后的阻塞操作**：`TotalTime` 只统计到首帧，但如果首帧后主线程立即执行大量初始化（如 RecyclerView 的复杂数据绑定），用户会看到可操作界面但无法交互。
   - **动画和过渡效果**：Activity 切换动画、Fragment 进入动画会增加视觉上的"等待感"，即使底层渲染已经完成。

2. **感知启动时间测量方法**：
   - **高速摄像**：用 240 fps 手机拍摄从点击图标到首屏内容完全可见的过程，逐帧计算时间。
   - **埋点上报**：在 `Application.onCreate()` 和首页 `onWindowFocusChanged(true)` 中分别打点，上报到数据分析平台。
   - **用户测试**：招募真实用户进行 A/B 测试，收集主观评分和任务完成时间。

3. **优先排查环节**：
   - 检查 SplashScreen 的 `setKeepOnScreenCondition` 是否过度保守。
   - 检查首屏 Activity 的 `onCreate()` 中是否有同步的数据绑定或大量 View 创建。
   - 使用 Systrace 观察首帧之后的 1-2 秒内主线程是否有长切片。

#### 常见错误
- 只关注 `am start -W` 的数值，完全忽略用户主观感受。
- 建议通过降低动画质量来缩短感知时间，这在大多数产品中是不可接受的 UX 降级。
