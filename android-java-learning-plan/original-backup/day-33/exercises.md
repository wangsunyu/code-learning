# 第三十三天 课后练习

## 练习 1：编码题 — WebP 批量转换与体积报告
你负责维护一个电商 App，目前 `res/drawable-xxxhdpi/` 目录下有 120 张商品详情页使用的 PNG 图片，总大小约 18MB。请使用 Android Studio 的批量转换工具或编写一个 Kotlin 脚本，将这 120 张 PNG 全部转为 WebP（有损质量 80%），并输出一份对比报告，包含：每张图片的原大小、转换后大小、节省百分比、总节省体积。请说明哪些图片不适合转换，以及原因。

## 练习 2：设计分析题 — R8 规则设计
你的项目使用了 Retrofit + Gson + Room，并且有一个通过反射加载的插件化入口类 `com.example.plugin.PluginEntry`。最近开启 R8 后，线上出现以下两类崩溃：
1. `com.google.gson.JsonSyntaxException`：某些 JSON 字段解析为 null；
2. `java.lang.ClassNotFoundException`：反射加载 `PluginEntry` 失败。
请为该项目设计一份完整的 `proguard-rules.pro`，解决上述问题，并解释每条规则的作用。同时说明 `minifyEnabled` 与 `shrinkResources` 的依赖关系。

## 练习 3：源码阅读题 — `aapt2` 资源编译流程
阅读 AOSP 中 `aapt2` 的链接阶段源码（或官方文档），回答以下问题：
1. `resources.arsc` 中的资源 ID 是如何生成的？其十六进制结构 `0xPPTTNNNN` 中，PP、TT、NNNN 分别代表什么？
2. 当 `shrinkResources true` 生效时，Gradle 插件是如何知道某个资源可以被安全删除的？请描述 `usage.txt` 与 `Shrinker.java` 的协作流程。
3. 为什么 `shrinkResources` 不能单独开启，必须与 `minifyEnabled` 配合使用？

## 练习 4：场景思考题 — 动态功能模块设计
你正在开发一个视频剪辑 App，基础功能（拍摄、简单裁剪）必须随安装包下发，但以下高级功能体积很大：
- AI 智能抠图模型（TensorFlow Lite，约 45MB）；
- 4K 导出引擎（C++ 库，约 25MB）；
- 高级滤镜包（约 15MB 素材）。
请设计一个动态功能模块拆分方案：说明拆分为几个模块、每个模块的分发策略（安装时 / 按需 / 按条件）、用户在首次进入对应功能时的下载与安装流程（使用 Play Core API 或类似国内方案），以及如果用户在网络不佳时点击功能，你的 UI 交互和降级策略是什么。

## 练习 5：源码阅读题 — R8 Tree Shaking
阅读 R8 源码 `com.android.tools.r8.shaking.Enqueuer.java` 中的 `traceMethodDefinition` 和 `markMethodAsLiveAndTrace` 方法，回答：
1. R8 是如何判断一个方法是否“存活”的？入口点（root）有哪些来源？
2. 如果一个类仅通过反射被使用（例如 `Class.forName("com.example.HiddenFeature")`），但没有任何 `-keep` 规则，R8 会如何处理它？运行时会发生什么？
3. 为什么某些使用了 `@Keep` 注解的类仍然可能被 R8 删除？（提示：检查注解保留策略和 R8 的注解处理流程）

## 练习 6：编码题 — 原生库 ABI 过滤脚本
编写一个 Gradle Task（Groovy 或 Kotlin DSL），在打包 Release APK 前自动检查 `lib/` 目录，如果检测到非目标 ABI（例如只允许 `arm64-v8a` 和 `armeabi-v7a`），则抛出构建错误并打印违规的 so 文件路径和 ABI 名称。请提供 Task 的完整代码和注册方式。

## 练习 7：场景思考题 — Assets 压缩策略
你的 App 内置了一个离线地图包，原始数据为 200MB 的 JSON 文件数组。直接放入 `assets/` 会导致 APK 体积爆炸。请设计一套 Assets 压缩与分发的工程方案，要求：
1. 打包时对 JSON 进行 gzip 压缩；
2. 首次启动时按需解压到应用私有目录；
3. 支持后续版本增量更新（仅下载变更的地图切片）。
请画出数据流图（文字描述即可），并说明关键代码实现点。
