# 第四十二日课后习题 —— 组件化新闻客户端改造

## 习题一：编码题 —— 壳工程底部导航与 ARouter 集成（25 分）

你负责搭建 `app` 壳工程，要求使用 `BottomNavigationView` 实现三个底部 Tab：新闻、搜索、用户。点击 Tab 后，壳工程不直接引用任何业务模块的类，而是通过 ARouter 获取对应 Fragment 并展示在 `FrameLayout` 容器中。

具体要求：
1. 写出 `MainActivity` 中 `BottomNavigationView` 的选中监听代码，展示如何通过 ARouter 获取 `news-module` 的 Fragment 实例。
2. 说明 ARouter 获取 Fragment 与跳转 Activity 在内部实现上的差异（引用源码逻辑）。
3. 如果 `news-module` 未集成到当前构建中（例如被动态移除），ARouter 会返回什么？壳工程应如何优雅处理该异常？

## 习题二：编码题 —— 新闻模块 Standalone 调试配置（20 分）

`news-module` 需要在开发期独立运行，不依赖壳工程。请完成以下配置：
1. 写出 `news-module/build.gradle` 中的 `sourceSets` 配置，使 debug 变体使用 `src/debug/AndroidManifest.xml`。
2. 写出 `src/debug/AndroidManifest.xml` 的完整内容，包含 `application` 节点、`DebugApplication` 以及一个 `LAUNCHER` Activity。
3. 解释：如果 `src/debug/AndroidManifest.xml` 中声明的 `package` 与 `src/main/AndroidManifest.xml` 不一致，集成到壳工程时会发生什么？

## 习题三：设计分析题 —— 登录拦截器与跳转闭环（25 分）

新闻详情页（`/news/detail`）需要登录后才能查看。你已在 `user-module` 中实现了 `IUserService`，并在 `app` 壳工程中注册了全局登录拦截器。现在遇到一个问题：用户从新闻列表点击详情，被拦截器跳转到登录页；登录成功后，如何让用户自动回到之前想要查看的新闻详情页？

请设计一个完整的跳转闭环方案，要求：
1. 拦截器在跳转登录页时，将原目标路径和参数一并传递给登录页。
2. 登录页在登录成功后，读取这些参数并自动执行原导航。
3. 写出拦截器和登录页中涉及的关键代码片段，并说明参数传递过程中应注意的序列化问题。

## 习题四：源码阅读题 —— Manifest 合并与 SourceSets（15 分）

阅读 Android Gradle Plugin 源码中 `MergeManifests` 任务（或相关类），回答：
1. AGP 在合并 Manifest 时，`debug` sourceSet 中的 Manifest 与 `main` sourceSet 中的 Manifest 优先级如何？
2. 如果 `news-module` 的 release Manifest 中声明了一个 Activity，而 `app` 壳工程的 Manifest 中也声明了同名 Activity，合并结果是什么？如何避免冲突？
3. `tools:node="remove"` 和 `tools:replace` 分别在什么场景下使用？

## 习题五：场景思考题 —— 模块资源冲突与解决方案（15 分）

在组件化项目中，`news-module` 和 `user-module` 都定义了一个名为 `ic_avatar.png` 的图标资源。当两个模块集成到壳工程后，运行时某个模块加载到了另一个模块的 `ic_avatar.png`，导致 UI 显示异常。

请分析：
1. 为什么会发生资源冲突？Android 的资源合并机制在此起了什么作用？
2. 给出至少两种工程化的解决方案，并比较它们的优缺点。
3. 如果项目已运行半年、资源命名混乱，如何批量检测和修复潜在冲突？

## 习题六：编码题 —— 搜索模块的服务暴露（附加 10 分）

`search-module` 需要向其他模块暴露“获取热搜词列表”的能力。要求：
1. 在 `search-api` 中定义 `ISearchService extends IProvider`，暴露 `List<String> getHotKeywords()`。
2. 在 `search-module` 中实现该服务，并通过 ARouter 注册。
3. 在 `news-module` 的新闻列表页顶部展示热搜词，通过 `ISearchService` 获取数据。写出调用代码并说明依赖配置。
