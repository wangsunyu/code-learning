# 第四十七日课后习题 —— Flutter 混合开发

## 习题 1：MethodChannel 原生端实现（编码题）

你正在维护一个原生 Android + Flutter 的混合项目，需要在 Android 原生端实现一个 MethodChannel，暴露以下能力给 Flutter 层：
- `getAppVersion()`：返回应用版本号（`BuildConfig.VERSION_NAME`）
- `openBrowser(String url)`：打开系统浏览器访问指定 URL
- `shareText(String text)`：调起系统分享面板分享文本内容

要求：
1. 写出完整的 Kotlin/Java 代码，包含 Channel 注册、方法分发、参数校验和错误处理。
2. 说明如果 `openBrowser` 接收到的 URL 不合法，应该如何向 Flutter 层返回错误信息。
3. 解释为什么 `shareText` 必须在主线程执行，以及如果需要在分享前查询数据库应该如何处理线程切换。

---

## 习题 2：FlutterEngine 缓存管理（编码题 + 设计分析题）

设计一个 `FlutterEngineCache` 管理类，用于管理混合项目中的 Flutter Engine 生命周期。要求：
1. 支持预加载 FlutterEngine（暖机），预加载时设置初始路由为 `/home`。
2. Activity 销毁时安全释放 Engine，避免内存泄漏。
3. 最多缓存 2 个 Engine，使用 LRU 策略淘汰。
4. 写出完整的实现代码，并说明在 `Application.onCreate()` 和 `Activity.onDestroy()` 中如何调用。

---

## 习题 3：混合导航方案对比（设计分析题）

你的团队正在评估原生 + Flutter 混合项目的页面导航方案。请对比以下三种方案的优劣，并给出你的推荐：
1. **单 Engine + 多 FlutterActivity**：一个 Engine 被多个 Activity 共享
2. **FlutterEngineGroup + FlutterFragment**：每个页面使用 EngineGroup 创建的 Engine，嵌入 Fragment
3. **原生首屏 + Flutter 子页面（按需初始化）**：首屏保持原生，子页面按需创建和销毁 Flutter Engine

要求：从内存占用、启动速度、路由复杂度、状态隔离、维护成本五个维度进行对比，并说明你的项目更适合哪种方案。

---

## 习题 4：FlutterEngine 源码阅读（源码阅读题）

阅读 `io.flutter.embedding.engine.FlutterEngine` 的源码，回答以下问题：
1. `FlutterEngine` 构造时会默认创建哪几个系统 Channel？它们分别负责什么功能？
2. `destroy()` 方法会执行哪些清理操作？如果忘记调用 `destroy()` 会导致什么后果？
3. `automaticallyRegisterPlugins` 参数为 `true` 时，FlutterEngine 在构造过程中会触发什么行为？

---

## 习题 5：MethodChannel 线程安全与性能优化（场景思考题）

在混合项目中，你实现了一个 MethodChannel 用于 Flutter 调用原生进行图片批量压缩。一次调用可能传入 50 张图片的 URI 列表，压缩过程耗时较长。

场景：你直接在 MethodChannel 回调中执行压缩，结果导致 Flutter 界面卡顿，甚至触发 ANR。

要求：
1. 分析问题的根本原因，说明 MethodChannel 回调默认运行在哪个线程。
2. 设计一个优化方案，要求支持批量压缩的进度回调（每完成一张图片就通知 Flutter 一次进度）。
3. 说明进度回调应该使用 MethodChannel 还是 EventChannel，并解释原因。

---

## 习题 6：Flutter 集成决策分析（场景思考题）

你所在的公司有一个成熟的原生 Android 新闻客户端（代码量约 50 万行），现在团队考虑引入 Flutter 开发新的「短视频」模块。请从以下维度给出量化分析和决策建议：
- 包体积增量（Engine + assets 的预估大小）
- 团队学习成本（现有 8 名 Android 工程师，无 Dart/Flutter 经验）
- 性能影响（短视频播放、滑动列表的帧率要求）
- 维护复杂度（原生与 Flutter 的构建流程、版本升级、Bug 排查）
- 长期收益（是否同时需要开发 iOS 端？代码复用率预估多少？）

要求：给出明确的「推荐引入」或「不推荐引入」结论，并列出如果决定引入，前三个月的具体落地计划。

---

## 习题 7：混合项目中的返回键与路由同步（编码题）

你正在使用 `FlutterFragment` 嵌入原生 Activity 中展示一个 Flutter 实现的商品详情页。用户点击 Android 返回键时，发现 Flutter 页面的 `WillPopScope` 没有生效，页面直接退出了。

要求：
1. 写出原生 Activity 中正确处理返回键转发的代码。
2. 说明如果 Flutter 页面内部有多级路由（如详情页 → 评论页 → 图片预览页），原生返回键应该如何与 Flutter Navigator 协同工作。
3. 讨论当用户从原生页面直接跳转到 Flutter 评论页时，如何确保返回时能先回到 Flutter 详情页，而不是直接回到原生页面。

---

## 习题 8：PlatformView 与 Texture 的选型（设计分析题）

你的混合项目需要在 Flutter 页面中嵌入一个原生实现的地图组件。团队正在评估使用 `PlatformView` 还是 `Texture` 方案。

要求：
1. 对比 PlatformView（`AndroidView`）和 `Texture` 在实现复杂度、渲染性能、内存占用、手势处理四个维度的差异。
2. 说明 Android 的 PlatformView 为什么会存在额外的内存拷贝，以及 VirtualDisplay 和 Hybrid Composition 的区别。
3. 如果你的地图页面需要同时展示 5 个标注（Marker）并且支持手势缩放，你会推荐哪种方案？为什么？
