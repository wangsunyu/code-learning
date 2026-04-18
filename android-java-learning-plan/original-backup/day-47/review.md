# 第四十七天习题逐题讲解与评分标准

## 评分标准（共 8 题，满分 100 分）

| 维度 | 权重 | 说明 |
|------|------|------|
| MethodChannel 实现与线程安全 | 25% | 是否正确处理 Channel 注册、参数校验、线程切换、错误回调 |
| Engine 生命周期管理 | 20% | 是否正确实现 Engine 缓存、LRU 淘汰、安全释放 |
| 混合导航方案分析 | 20% | 是否从多维度对比方案优劣，推荐理由是否充分 |
| 源码理解深度 | 20% | 是否准确引用 FlutterEngine 构造、destroy、Channel 创建的源码细节 |
| 工程化与场景决策 | 15% | 是否结合实际项目给出可落地的决策分析和解决方案 |

---

## 习题 1：MethodChannel 原生端实现

### 参考答案

```kotlin
class AppMethodChannel(private val activity: Activity) {
    private val channelName = "com.example.news/app"
    private var methodChannel: MethodChannel? = null

    fun register(engine: FlutterEngine) {
        methodChannel = MethodChannel(
            engine.dartExecutor.binaryMessenger,
            channelName
        ).apply {
            setMethodCallHandler { call, result ->
                when (call.method) {
                    "getAppVersion" -> {
                        result.success(BuildConfig.VERSION_NAME)
                    }
                    "openBrowser" -> {
                        val url = call.argument<String>("url")
                        if (url.isNullOrEmpty() || !URLUtil.isValidUrl(url)) {
                            result.error("INVALID_URL", "URL 不合法: $url", null)
                            return@setMethodCallHandler
                        }
                        try {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                            activity.startActivity(intent)
                            result.success(true)
                        } catch (e: Exception) {
                            result.error("OPEN_FAILED", e.message, null)
                        }
                    }
                    "shareText" -> {
                        val text = call.argument<String>("text")
                        if (text.isNullOrEmpty()) {
                            result.error("INVALID_TEXT", "文本不能为空", null)
                            return@setMethodCallHandler
                        }
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, text)
                        }
                        activity.startActivity(Intent.createChooser(intent, "分享到"))
                        result.success(true)
                    }
                    else -> result.notImplemented()
                }
            }
        }
    }

    fun unregister() {
        methodChannel?.setMethodCallHandler(null)
        methodChannel = null
    }
}
```

### 核心思路分析

- Channel 命名应使用域名反转风格，避免冲突。
- 参数校验必须在平台侧完成，不能假设 Flutter 层一定传入了合法参数。
- `result.error()` 的第一个参数是错误码（String），第二个是错误描述，第三个是可选的详细信息（Map 或 null）。
- `shareText` 涉及启动系统分享面板，必须在主线程执行。如果需要在分享前查询数据库，应在子线程查询，查询完成后再切回主线程执行 `startActivity` 和 `result.success()`。

### 常见错误提醒

- 忘记对 `call.argument<T>()` 的结果做空判断，导致 NPE。
- 在子线程中直接调用 `result.success()`，导致 Flutter 层断言失败并崩溃。
- 未处理 `else` 分支，对新增加的方法默认返回成功，隐藏了接口不兼容的问题。

---

## 习题 2：FlutterEngine 缓存管理

### 参考答案

```kotlin
class FlutterEngineCacheManager(private val context: Context) {
    private val cache = LruCache<String, FlutterEngine>(2)

    fun warmUp(engineId: String, initialRoute: String = "/home"): FlutterEngine {
        var engine = cache.get(engineId)
        if (engine == null) {
            engine = FlutterEngine(context)
            engine.navigationChannel.setInitialRoute(initialRoute)
            engine.dartExecutor.executeDartEntrypoint(
                DartExecutor.DartEntrypoint.createDefault()
            )
            cache.put(engineId, engine)
        }
        return engine
    }

    fun get(engineId: String): FlutterEngine? = cache.get(engineId)

    fun release(engineId: String) {
        cache.remove(engineId)?.destroy()
    }

    fun releaseAll() {
        for (i in 0 until cache.size()) {
            cache.remove(cache.keyAt(i))?.destroy()
        }
    }
}
```

### 核心思路分析

- `LruCache` 的 `maxSize` 设为 2，当缓存第三个 Engine 时，系统会自动移除最久未使用的 Engine。
- 为避免被系统回收后无法恢复，建议在 `Application.onCreate()` 中预加载常用 Engine，在 `Activity.onDestroy()` 中仅对非高频页面释放 Engine。
- 兜底策略：如果 `get()` 返回 null，说明 Engine 被系统回收或从未预加载，此时应降级为即时创建 Engine，并提示用户可能的短暂白屏。

### 常见错误提醒

- 使用 `HashMap` 而不是 `LruCache`，导致 Engine 无限增长，最终 OOM。
- 在 `Activity.onDestroy()` 中直接销毁所有 Engine，包括首页的缓存 Engine，导致下次进入时重新初始化。
- 忘记调用 `engine.destroy()`，导致 Dart VM、渲染线程和 GPU 资源泄漏。

---

## 习题 3：混合导航方案对比

### 参考答案

| 维度 | 单 Engine + 多 FlutterActivity | FlutterEngineGroup + FlutterFragment | 原生首屏 + Flutter 子页面 |
|------|-------------------------------|--------------------------------------|--------------------------|
| **内存占用** | 最低（共享一个 Engine） | 中等（共享 VM，独立 Isolate） | 按需占用，最低 |
| **启动速度** | 快（Engine 已预热） | 较快（EngineGroup 加速创建） | 首次慢，后续可缓存 |
| **路由复杂度** | 高（Dart 层需管理所有路由） | 低（每个页面独立路由） | 中等 |
| **状态隔离** | 差（共享同一个 Dart 环境） | 好（Isolate 隔离） | 好（Engine 按需创建销毁） |
| **维护成本** | 高（需要统一处理路由同步） | 中等（Fragment 管理复杂） | 低（原生为主，Flutter 为辅） |

**推荐**：
- 如果 Flutter 页面占应用 80% 以上，推荐 **单 Engine + 多 FlutterActivity**。
- 如果原生和 Flutter 页面数量相当，推荐 **FlutterEngineGroup + FlutterFragment**。
- 如果只是在原生应用中嵌入少量 Flutter 页面（如设置页、关于页），推荐 **原生首屏 + Flutter 子页面**。

### 核心思路分析

- 单 Engine 方案的最大挑战是路由同步和状态管理。原生页面栈和 Flutter Navigator 页面栈是独立的，返回键、深层链接、状态恢复都需要额外处理。
- EngineGroup 是 Flutter 2.5 引入的折中方案，它在内存占用和状态隔离之间取得了较好的平衡，但 Fragment 的生命周期管理比 Activity 复杂。
- 按需初始化方案适合渐进式引入 Flutter，风险最低，但用户体验上可能存在 Flutter 页面启动白屏的问题。

### 常见错误提醒

- 只关注启动速度，忽略了路由复杂度和长期维护成本。
- 没有结合自己项目的页面比例和团队能力给出推荐，而是泛泛而谈。

---

## 习题 4：FlutterEngine 源码阅读

### 参考答案

1. `FlutterEngine` 构造时默认创建的系统 Channel 包括：
   - `PlatformChannel`：处理平台相关调用（如剪贴板、HapticFeedback、屏幕方向）。
   - `NavigationChannel`：处理路由跳转（如 `SystemNavigator.pop()`）。
   - `TextInputChannel`：处理软键盘输入、输入法编辑器事件。
   - `SettingsChannel`：传递系统设置（如平台亮度、文字缩放因子）。
   - `AccessibilityChannel`：处理无障碍辅助功能事件。
   - `KeyEventChannel`：处理硬件键盘事件。

2. `destroy()` 方法的清理操作：
   - **DartExecutor**：停止 Dart 代码执行，释放与 C++ Engine 的通信通道。
   - **Surface**：通知渲染器释放当前绑定的 Surface，停止帧提交。
   - **Plugin Registry**：遍历所有已注册的插件，调用它们的 `onDetachedFromEngine()` 方法，释放插件持有的资源。
   - 如果忘记调用 `destroy()`，会导致 Dart VM 无法回收、渲染线程持续运行、GPU 资源泄漏，最终可能引发 OOM 或应用崩溃。

3. `automaticallyRegisterPlugins` 为 `true` 时：
   - `FlutterEngine` 会在构造完成后自动调用 `GeneratedPluginRegistrant.registerWith(this)`，将所有在 `pubspec.yaml` 中依赖的 Flutter 插件注册到当前 Engine。
   - 如果为 `false`，则需要开发者在合适的时机手动注册插件。这在多 Engine 场景或自定义插件加载顺序时非常有用。

### 核心思路分析

- 系统 Channel 是 Dart 与平台通信的基础设施，它们在 Engine 构造时即被初始化，因此 Dart 代码一旦运行即可使用它们。
- `destroy()` 的调用时机非常关键：对于缓存的 Engine，不应在 Activity 销毁时调用；对于临时创建的 Engine，必须在 `onDestroy()` 中调用。

### 常见错误提醒

- 混淆 `FlutterEngine.destroy()` 和 `FlutterEngineCache.getInstance().remove()`，后者只是从缓存中移除引用，不会释放 Engine 资源。
- 误以为 `automaticallyRegisterPlugins` 只影响 Dart 插件，实际上它也会影响平台侧插件的生命周期回调。

---

## 习题 5：MethodChannel 线程安全与性能优化

### 参考答案

1. **根本原因**：MethodChannel 的回调默认运行在 Android 主线程（Platform Thread）。在回调中直接执行图片压缩这种耗时操作，会阻塞主线程，导致 Flutter 界面卡顿甚至 ANR。

2. **优化方案**：
   - 在 MethodChannel 回调中将图片列表提交到后台线程池（如 `CoroutineDispatcher.IO` 或 `Executors.newFixedThreadPool`）。
   - 每压缩完成一张图片，通过 `EventChannel` 或 `MethodChannel.invokeMethod` 向 Flutter 发送进度事件。
   - 全部完成后，在主线程调用 `result.success()` 返回压缩结果列表。

3. **EventChannel vs MethodChannel**：
   - 推荐使用 **EventChannel**。因为进度回调是持续的数据流，EventChannel 基于 Stream 模型，天然适合这种场景。
   - MethodChannel 是请求-响应模型，虽然可以通过 `invokeMethod` 主动向 Dart 发消息，但代码结构上不如 EventChannel 清晰，且需要额外管理回调 ID。

### 核心思路分析

- 耗时操作 + 进度通知是典型的异步任务场景，应使用后台线程 + EventChannel 的组合。
- 如果使用 `MethodChannel.invokeMethod` 从平台向 Dart 发消息，需要确保 Dart 侧已经注册了对应的方法处理器，否则消息会丢失。

### 常见错误提醒

- 在子线程中直接调用 `result.success()`，导致 Flutter 崩溃。
- 使用 `EventChannel` 但没有正确管理 Stream 的订阅和取消，导致内存泄漏或重复发送事件。

---

## 习题 6：Flutter 集成决策分析

### 参考答案

**结论：不推荐在短视频模块中引入 Flutter。**

**量化分析**：
- **包体积增量**：Flutter Engine + Skia/Impeller + assets 至少增加 4-8MB，对新闻客户端（通常要求 < 30MB）影响显著。
- **团队学习成本**：8 名 Android 工程师无 Dart 经验，预计需要 1-2 个月学习时间，前三个月产出效率可能下降 30-50%。
- **性能影响**：短视频播放对帧率、内存、GPU 要求极高。Flutter 的 PlatformView/Texture 嵌入原生播放器会增加渲染开销，且短视频列表的滑动性能难以达到原生水平。
- **维护复杂度**：原生与 Flutter 的构建流程、Gradle 版本、插件版本都需要同步维护，Bug 排查需要跨 Dart/Java/Native 三层。
- **长期收益**：如果公司没有 iOS 端计划，Flutter 的跨平台优势无法发挥。即使有 iOS 端，短视频模块涉及大量原生能力（编解码、美颜、特效），复用率可能不足 40%。

**如果 CTO 坚持引入，前三个月落地计划**：
1. **第 1 个月**：2 名工程师学习 Dart/Flutter，搭建混合开发框架（MethodChannel、Engine 缓存、路由同步）。
2. **第 2 个月**：选择一个低风险页面（如「设置页」或「关于页」）进行试点，验证构建流程和性能指标。
3. **第 3 个月**：评估试点结果，决定是否扩展到更多页面。同时建立 Flutter 代码规范、CI 流程和文档。

### 核心思路分析

- 决策不能只看技术优劣，必须结合团队现状、业务需求、长期规划综合评估。
- 短视频是对性能和原生能力依赖极高的场景，Flutter 在此场景下的优势不明显，风险却很大。

### 常见错误提醒

- 只列出 Flutter 的优点，没有指出风险和成本。
- 给出的落地计划过于笼统，没有明确的时间节点和责任人。

---

## 习题 7：混合项目中的返回键与路由同步

### 参考答案

1. **原生 Activity 返回键处理**：

```kotlin
override fun onBackPressed() {
    val flutterFragment = supportFragmentManager
        .findFragmentByTag("flutter_detail") as? FlutterFragment
    if (flutterFragment != null && flutterFragment.onBackPressed()) {
        return
    }
    super.onBackPressed()
}
```

2. **多级路由协同**：Flutter 内部使用 `Navigator` 管理页面栈。当用户点击返回键时，`FlutterFragment.onBackPressed()` 会将事件传递给 Dart 层的 `SystemNavigator.pop()`。如果 Flutter 页面栈有多层，`Navigator` 会先弹出最上层页面（如图片预览页 → 评论页 → 详情页），只有栈空时才会通知原生关闭 Activity。

3. **从原生直接跳转到 Flutter 评论页**：
   - 如果希望返回时先回到 Flutter 详情页，应在跳转时通过 `setInitialRoute` 或 MethodChannel 通知 Flutter 预先创建详情页，再将评论页压入 Navigator 栈。
   - 更简单的方式是：原生不直接跳转评论页，而是统一跳转到 Flutter 详情页，由详情页内部通过 `Navigator.push` 打开评论页。这样 Navigator 的页面栈自然包含详情页和评论页，返回行为符合预期。

### 核心思路分析

- 原生页面栈和 Flutter Navigator 页面栈是独立的，必须建立明确的转发规则。
- 对于深层链接场景，应尽量让 Flutter 自己管理内部路由，原生只负责打开 Flutter 的入口页面。

### 常见错误提醒

- 在 `onBackPressed()` 中直接调用 `super.onBackPressed()`，没有先尝试让 Flutter 消费事件。
- 混淆 `FlutterFragment.onBackPressed()` 的返回值含义：返回 `true` 表示 Flutter 消费了事件，原生不应再处理。

---

## 习题 8：PlatformView 与 Texture 的选型

### 参考答案

1. **对比分析**：

| 维度 | PlatformView（AndroidView） | Texture |
|------|---------------------------|---------|
| **实现复杂度** | 低（直接嵌入原生 View） | 高（需要手动管理 SurfaceTexture 和渲染） |
| **渲染性能** | 中等（存在额外内存拷贝） | 高（直接 GPU 纹理共享） |
| **内存占用** | 较高（VirtualDisplay 开销） | 较低 |
| **手势处理** | 较好（原生 View 直接消费手势） | 较差（需要手动将 Flutter 手势映射到原生） |

2. **PlatformView 的额外内存拷贝**：Android 的 PlatformView 通过 `VirtualDisplay` 将原生 View 渲染到一个离屏 Surface 上，然后将该 Surface 的内容作为纹理传递给 Flutter。这个过程中存在一次或多次 GPU 纹理拷贝。Hybrid Composition 是 Flutter 在 Android 上引入的优化方案，它尝试将原生 View 直接合成到 Flutter 的渲染树中，减少拷贝开销，但兼容性和稳定性仍在完善中。

3. **推荐方案**：
   - 如果地图页面只需要展示 5 个 Marker 并支持手势缩放，推荐 **PlatformView**。
   - 理由：5 个 Marker 的性能开销在 PlatformView 的可接受范围内，而手势缩放的原生体验（如惯性滑动、双指缩放）可以直接由地图 SDK 处理，无需在 Flutter 层做复杂的手势映射。
   - 如果未来需要同时展示 50+ 个 Marker 或进行复杂的路径动画，再考虑迁移到 Texture 方案。

### 核心思路分析

- PlatformView 和 Texture 的选择是性能与开发效率的权衡。PlatformView 适合手势复杂、Marker 数量不多的场景；Texture 适合高性能渲染、大量自定义绘制的场景。
- Hybrid Composition 是未来的方向，但在生产环境中使用前需要充分测试目标设备的兼容性。

### 常见错误提醒

- 盲目追求性能选择 Texture，忽略了手势映射的巨大开发成本。
- 没有区分 VirtualDisplay 和 Hybrid Composition，对 PlatformView 的性能瓶颈理解不准确。
