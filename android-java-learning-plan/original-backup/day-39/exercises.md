# 第三十九天 课后练习

## 练习 1：源码阅读题 — AMS 的 startActivity 流程
阅读 AOSP `frameworks/base/core/java/android/app/ActivityManager.java`（API 26+），回答以下问题：
1. `IActivityManagerSingleton` 是什么类型的对象？它内部的 `mInstance` 字段指向什么？
2. 从 `Instrumentation.execStartActivity` 到 `ActivityManager.getService().startActivity(...)`，中间经历了哪些类和方法？请画出流程图（文字描述即可）。
3. 插件化框架为什么要在 AMS 校验之前替换 Intent？如果直接在 `Instrumentation.newActivity` 中替换类名，而不替换 Intent，会出现什么问题？

## 练习 2：编码题 — AMS Hook 与 Intent 恢复
实现一个完整的 AMS Hook 演示 Demo，要求：
1. 编写 `AmsHooker` 类，反射获取 `IActivityManager` 实例并用动态代理替换；
2. 在代理的 `invoke` 中拦截 `startActivity`，如果目标包名不是宿主，则将 Intent 替换为 `StubActivity` 的 Intent，并将原始 Intent 存入 extra；
3. 编写 `StubActivity`（需在 Manifest 中声明），在 `onCreate` 中从 extra 取出原始 Intent 并打印日志；
4. 创建一个虚拟的 `TargetActivity`（无需在 Manifest 中声明），通过 Hook 后的逻辑尝试启动它，验证 Intent 是否被成功替换和传递。
请提供完整的 Java/Kotlin 代码。

## 练习 3：源码阅读题 — 资源 ID 结构与 AAPT2
阅读 `aapt2` 文档或 AOSP 资源编译相关源码，回答：
1. 资源 ID 的十六进制结构 `0xPPTTNNNN` 中，`PP`、`TT`、`NNNN` 分别代表什么？默认情况下，Android 应用的 Package ID 是多少？
2. 如果使用 `aapt2 link --package-id 0x7e` 编译插件 APK，`resources.arsc` 和 `R.java` 会发生什么变化？
3. 为什么将插件的 Package ID 改为 `0x7e` 可以避免与宿主（`0x7f`）发生资源冲突？请举一个具体的资源 ID 冲突例子。

## 练习 4：设计分析题 — RePlugin vs VirtualAPK
请从以下维度对比 RePlugin 和 VirtualAPK：

| 维度 | RePlugin | VirtualAPK |
|------|----------|------------|
| Hook 的系统服务数量 | | |
| Stub Activity 管理方式 | | |
| 资源隔离策略 | | |
| 插件开发侵入性 | | |
| Android P+ 兼容性 | | |
| 适用场景 | | |

基于以上对比，为以下两种业务场景推荐架构方案，并说明理由：
1. 一个超级 App（类似微信），需要承载数百个轻量级小程序/插件，要求宿主稳定、插件崩溃不影响主进程；
2. 一个中型工具类 App，希望将不常用的高级功能拆分为插件，减少基础 APK 体积，且希望插件开发尽量接近标准 Android 开发。

## 练习 5：场景思考题 — 插件化中的生命周期与主题
你的插件化框架使用“合并 Resources”方案（类似 VirtualAPK），宿主和插件的资源 ID 通过 AAPT2 重写隔离。但测试中发现，插件 Activity 启动后，部分控件的样式与预期不符（例如按钮颜色变成了宿主的样式）。请分析可能的原因，并给出排查和修复方案。

## 练习 6：编码题 — 插件 so 库加载
你的插件 APK 中包含了一个 Native 库 `libplugin.so`。插件化框架已经通过 `DexClassLoader` 加载了插件的 DEX，但调用 `System.loadLibrary("plugin")` 时抛出 `UnsatisfiedLinkError`。请分析原因，并编写一段代码，通过反射将插件 APK 中的 `lib/arm64-v8a/libplugin.so` 的目录添加到应用的 `nativeLibraryPathElements` 中，使得 `System.loadLibrary` 能够找到它。

## 练习 7：场景思考题 — 隐藏 API 限制与插件化未来
Android 9.0+ 引入了隐藏 API 限制（Greylist、Blacklist），大量插件化框架依赖的反射点（如 `ActivityManager.IActivityManagerSingleton`、`ActivityThread.mH`）受到限制。请回答：
1. Android 系统是如何检测和阻止隐藏 API 访问的？（提示：`hidden_api_policy`、`VMRuntime`）
2. 目前社区有哪些绕过隐藏 API 限制的技术？它们的可靠性和长期维护性如何？
3. 如果你是一个大型 App 的架构负责人，面对越来越严格的系统限制，你会如何规划插件化技术的长期演进路线？
