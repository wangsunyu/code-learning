# 第二十五天 课后练习

## 编码题

### 练习 1：构建多模块导航图（60 分钟）
你正在开发一款新闻客户端，采用单 Activity 多 Fragment 架构。请为以下三个页面创建 `nav_graph.xml`：
- `HomeFragment`（起始页），包含一个跳转到 `DetailFragment` 的按钮和一个跳转到 `SettingsFragment` 的菜单项。
- `DetailFragment`（详情页），接收一个名为 `articleId` 的字符串参数，用于从网络拉取详情。
- `SettingsFragment`（设置页）。
要求：
1. 定义从 `HomeFragment` 到 `DetailFragment` 和 `SettingsFragment` 的 action。
2. 为 `DetailFragment` 的进入和退出添加 slide-in/slide-out 动画。
3. 在 `DetailFragment` 上声明一个 URI DeepLink：`https://example.com/news/{articleId}`。

### 练习 2：通知 DeepLink 实现（60 分钟）
场景：当用户收到一条新闻推送时，点击通知应直接打开 `DetailFragment` 并展示 `articleId=123` 的内容。如果用户此时按返回键，应回到 `HomeFragment` 而不是直接退出应用。
要求：
1. 编写构建 `PendingIntent` 的 Kotlin/Java 代码。
2. 在 `AndroidManifest.xml` 中配置 Activity 的 intent-filter。
3. 在 `MainActivity.onCreate()` 中正确将 Intent 委托给 `NavController`。

### 练习 3：导航图作用域的共享 ViewModel（45 分钟）
场景：`HomeFragment` 和 `SettingsFragment` 都需要访问一个 `FilterViewModel`，用于记录用户当前选择的新闻分类筛选条件。当用户在 `SettingsFragment` 修改分类后，返回 `HomeFragment` 时列表应自动刷新。
要求：
1. 创建 `FilterViewModel` 类，内部持有一个 `MutableStateFlow<String>` 表示当前分类。
2. 在 `HomeFragment` 和 `SettingsFragment` 中分别获取该 ViewModel，并展示如何订阅和修改分类值。
3. 确保 ViewModel 的生命周期范围是导航图级别，而不是 Activity 级别。

## 源码阅读题

### 练习 4：Navigation 源码追踪（45 分钟）
请打开 AndroidX 源码中的 `androidx.navigation.fragment.NavHostFragment` 和 `androidx.navigation.NavController`，回答以下问题：
1. `NavHostFragment` 是如何将 `NavController` 与 `FragmentManager` 关联起来的？具体发生在哪个生命周期方法中？
2. 从调用 `NavController.navigate(actionId)` 到最终执行 `FragmentNavigator.navigate()`，请按顺序列出关键的方法调用链。
3. `FragmentNavigator` 在执行 Fragment 事务时，为什么会调用 `FragmentTransaction.setReorderingAllowed(true)`？如果设置为 false 会有什么副作用？

## 设计分析题

### 练习 5：多 Activity 应用迁移方案（60 分钟）
你所在的公司维护一款有 15 年历史的 Android 应用，包含 15 个 Activity，Activity 之间通过 `startActivityForResult` 传递数据，DeepLink 分散在多个 Activity 的 `AndroidManifest.xml` 中。现在公司决定全面迁移到单 Activity + Navigation 架构。
要求撰写一份 400 字以内的迁移方案，必须涵盖：
1. 如何处理原本 Activity 级别的依赖注入（如 Dagger 的 `@ActivityScope`）向 Fragment/Navigation 级别的过渡。
2. DeepLink 的迁移策略：如何将所有 URI 统一收敛到一个 Activity，同时保证外部链接不受影响。
3. 测试策略：如何确保迁移后返回栈行为与旧版本一致，避免回归。

## 场景思考题

### 练习 6：条件导航设计（30 分钟）
场景：你的应用有一个“发布文章”页面 `PublishFragment`，但该功能要求用户必须先完成实名认证。如果未认证用户点击发布按钮，应跳转到 `AuthFragment`；认证完成后自动回到 `PublishFragment`。
要求：
1. 画出导航图（可用文字描述节点和 action）。
2. 说明应在哪个位置（ViewModel、Fragment 还是 Navigation Graph 的 action 中）判断认证状态，并解释原因。
3. 如果用户在 `AuthFragment` 按返回键，应回到哪里？如何通过 `popUpTo` 配置实现？
