# 第二十五天：Navigation 组件架构、DeepLink 实现、单 Activity 多 Fragment 设计

## 学习目标
1. 深入理解 Google 推荐单 Activity 架构的根本原因，以及 Navigation 组件如何从技术层面强制这一范式。
2. 阅读 Navigation 源码，掌握 `NavHostFragment` 对返回栈与 Fragment 事务的管理机制。
3. 精通 DeepLink 的三种形态：显式 URI DeepLink、隐式 Action DeepLink、通知 PendingIntent DeepLink，并能完成参数提取与回栈构建。
4. 掌握多模块导航图拆分、条件导航（conditional navigation）、返回栈手动操作（popUpTo、saveState、restoreState）。
5. 理解 `NavBackStackEntry` 的生命周期隔离特性，以及如何在导航范围内共享 `ViewModel`。

## 核心概念

### 一、单 Activity 架构的设计哲学
在传统 Android 开发中，每个页面往往对应一个 Activity，导致进程启动成本高、状态管理分散、DeepLink 实现复杂。现代 Android 将 Activity 视为进程的入口容器，而 Fragment（或 Compose Screen）才是真正的页面单元。单 Activity 架构带来的收益包括：
- 降低冷启动成本：Zygote fork 后只需初始化一个 Activity，减少 Binder 通信与窗口创建开销。
- 统一导航状态：所有页面跳转由单一的 `NavController` 管理，返回栈语义清晰。
- 简化 DeepLink：无论外部从哪个入口进入，都通过同一个 Activity 的 Intent Filter 拦截，再由 `NavController` 分发到具体目的地。
- 支持共享元素过渡：同一 Activity 内的 Fragment 切换更容易实现 Material Motion 动画。

### 二、NavHostFragment 与 NavController 的协作机制
`NavHostFragment` 是一个特殊的 Fragment，它在 `onCreate()` 中通过 `NavHostController` 创建并绑定 `NavController`，在 `onCreateView()` 中动态生成一个 `FragmentContainerView` 作为子 Fragment 的挂载点。关键源码逻辑如下：
- `NavHostFragment.onAttach()` 会调用 `NavController.setHost()`，将自身注册为导航宿主。
- `NavHostFragment.onCreate()` 解析 `navGraph` 属性，构建 `NavGraph` 对象并设置为 `NavController` 的起始图。
- `FragmentContainerView` 相比传统的 `FrameLayout` 具有更优的 Fragment 事务调度能力：它能感知 Fragment 的动画与过渡，并在正确时机执行 `executePendingTransactions()`。

`NavController` 维护一个 `NavBackStackEntry` 的后进先出栈。每个 `NavBackStackEntry` 都拥有独立的 `Lifecycle`、`ViewModelStore` 和 `SavedStateRegistry`。这意味着：
- 当用户从 A 页面跳转到 B 页面时，A 的 `Lifecycle` 会进入 `STARTED` 状态（如果未配置 `popUpTo` 移除），其 `ViewModel` 仍然存活。
- 当用户通过 `popBackStack()` 返回 A 页面时，A 的 `Lifecycle` 恢复为 `RESUMED`，且 `ViewModel` 中的数据不会丢失。

### 三、DeepLink 的完整链路
Navigation 组件支持两种核心 DeepLink 类型：
1. **URI-based DeepLink**：在 `nav_graph.xml` 中为某个 `<fragment>` 声明 `<deepLink app:uri="myapp://detail/{articleId}" />`。当外部 Intent 的 Data URI 匹配该模式时，`NavController.handleDeepLink(intent)` 会提取 `{articleId}` 并自动构造参数 Bundle，然后导航到对应页面。
2. **PendingIntent-based DeepLink**：通过 `NavDeepLinkBuilder` 构建 PendingIntent，常用于通知、小组件或快捷方式。`NavDeepLinkBuilder` 会根据导航图自动重建正确的返回栈：如果目标页面不是起始页，它会在返回栈中压入起始页，再压入目标页，确保用户按返回键时不会直接退出应用。

DeepLink 参数类型安全：Navigation 的 Safe Args 插件会在编译期生成 `DetailFragmentArgs` 类，将 URI 中的字符串自动转换为 `int`、`long`、`boolean` 等类型。如果运行时类型不匹配（例如 URI 中传入非数字字符串而参数声明为 `integer`），会抛出 `IllegalArgumentException`。

### 四、多模块导航与条件导航
在大型应用中，建议每个功能模块维护自己的导航图，然后在 app 模块通过 `<include app:graph="@navigation/feature_graph" />` 聚合。这样做的好处是：
- 模块间解耦：feature 模块不需要直接引用 app 模块的页面 ID。
- 支持跨模块导航：通过全局 action 或 `deepLink` URI 实现模块间跳转，避免编译期循环依赖。

条件导航用于处理需要前置条件的页面跳转，例如“未登录用户点击个人中心时先跳转到登录页”。实现方式：
- 在 `NavGraph` 的起始 destination 设置一个 `LoginRequiredFragment` 作为入口代理，根据登录状态决定是 `navigate()` 到真实页面还是登录页。
- 或者在 ViewModel 中维护状态，在 Fragment 的 `onViewCreated()` 中通过 `LifecycleObserver` 监听状态变化并触发导航。

### 五、返回栈操作与状态保存
`NavOptions` 提供了强大的返回栈控制能力：
- `popUpTo`：导航到新页面时，将指定页面之上的所有页面弹出。
- `popUpToInclusive = true`：连同指定页面本身一起弹出。
- `saveState = true` / `restoreState = true`：在弹出页面时保存其状态，下次再导航到该页面时恢复。这对于底部导航切换不同 Tab 时保持各自状态非常有用。

## 源码分析

### NavHostFragment.onCreateView 逐行解读
```java
@Nullable
@Override
public View onCreateView(@NonNull LayoutInflater inflater,
                         @Nullable ViewGroup container,
                         @Nullable Bundle savedInstanceState) {
    FragmentContainerView containerView = new FragmentContainerView(inflater.getContext());
    containerView.setId(getContainerId());
    return containerView;
}
```
- 第 1-3 行：方法签名表明它在 Fragment 的视图创建阶段被调用。
- 第 4 行：创建一个 `FragmentContainerView` 实例。这个类是 AndroidX Fragment 1.2.0 引入的，专门用于优化 Fragment 的动画执行和事务调度。
- 第 5 行：`getContainerId()` 返回的是 `NavHostFragment` 自身的 ID（如果在 XML 中通过 `android:id` 指定），或者是内部生成的默认 ID。`FragmentContainerView` 必须有一个稳定的 ID，否则 `FragmentManager` 无法在配置变更后恢复子 Fragment 的状态。
- 第 6 行：返回该容器视图，作为 `NavHostFragment` 的根视图。后续 `NavController` 发起的所有 Fragment 事务都会将目标 Fragment 添加到这个容器中。

### NavController.navigate() 委托机制
```java
public void navigate(@IdRes int resId, @Nullable Bundle args,
                     @Nullable NavOptions navOptions,
                     @Nullable Navigator.Extras navigatorExtras) {
    NavDestination node = mGraph.findNode(resId);
    if (node == null) {
        throw new IllegalArgumentException("...");
    }
    Navigator<NavDestination> navigator =
        mNavigatorProvider.getNavigator(node.getNavigatorName());
    navigator.navigate(node, finalArgs, navOptions, navigatorExtras);
}
```
- 第 1-3 行：方法接收目标 ID、参数、导航选项和额外配置。
- 第 4 行：在当前 `NavGraph` 中查找目标节点。这里的 `resId` 可以是 action ID 或 destination ID。
- 第 7-8 行：`mNavigatorProvider` 是一个注册表，维护了多种 `Navigator` 实现，例如 `FragmentNavigator`（处理 Fragment 跳转）、`ActivityNavigator`（处理 Activity 跳转）、`DialogFragmentNavigator`（处理 Dialog 跳转）。
- 第 9 行：将实际的导航操作委托给对应的 `Navigator`。这种设计使得 `NavController` 与具体的页面类型解耦，未来如果要支持 Compose 的 `ComposeNavigator`，只需注册新的 Navigator 即可，无需修改 `NavController` 核心逻辑。

### DeepLink Intent 处理流程
```java
public boolean handleDeepLink(@Nullable Intent intent) {
    if (intent == null) return false;
    final Uri data = intent.getData();
    if (data != null) {
        NavDestination node = mGraph.matchDeepLink(data);
        if (node != null) {
            Bundle args = node.addInDefaultArgs(intent.getExtras());
            navigate(node.getId(), args, null, null);
            return true;
        }
    }
    return false;
}
```
- 第 2 行：防御性判空。
- 第 3-4 行：提取 Intent 中的 Data URI。
- 第 5 行：`mGraph.matchDeepLink(data)` 会遍历导航图中所有声明了 `<deepLink>` 的节点，使用 `NavDeepLink` 的匹配规则（支持路径参数、可选参数、正则匹配）进行比对。
- 第 6-7 行：如果匹配成功，将 URI 中的路径参数和 Intent extras 合并为一个 Bundle。
- 第 8 行：调用 `navigate()` 执行跳转。如果配置了 `launchSingleTop`，`NavController` 会先检查返回栈顶部是否已经是该 destination，如果是则复用并更新参数，而不是创建新的实例。

## 最佳实践
1. **坚持单 Activity**：除非有完全隔离的 SDK 流程或需要独立任务栈的特殊页面，否则一个应用只应有一个 Activity。
2. **按模块拆分导航图**：每个 feature 模块维护独立的 `nav_graph.xml`，通过 `<include>` 在 app 模块聚合，降低模块耦合。
3. **只传递轻量参数**：导航参数应仅限于 `String`、`int`、`boolean` 或实现了 `Parcelable` 的小对象。禁止传递大型 Bitmap、回调接口或 ViewModel。
4. **防止返回栈无限增长**：在登录、注册、引导页等流程中，使用 `popUpTo` 和 `popUpToInclusive` 在流程结束时清理中间页面，避免用户连续按返回键时在这些页面间反复横跳。
5. **测试 DeepLink**：使用 `adb shell am start -W -a android.intent.action.VIEW -d "https://example.com/detail/123"` 验证 DeepLink 行为，确保参数提取正确、返回栈构建合理。
6. **使用 `navGraphViewModels` 共享状态**：对于需要在同一导航图内多个 Fragment 间共享的数据（如筛选条件、搜索关键字），使用 `by navGraphViewModels(R.id.nav_graph)` 获取作用域绑定到导航图的 ViewModel。
7. **避免直接操作 FragmentManager**：使用 Navigation 组件后，所有 Fragment 事务都应通过 `NavController` 发起。直接调用 `FragmentManager.beginTransaction()` 会导致状态不一致，甚至引发 `IllegalStateException`。

## 常见坑点
1. **Fragment 事务冲突**：在已经使用 Navigation 组件的页面中，如果直接调用 `FragmentManager` 添加或替换 Fragment，会导致返回栈状态与 `NavController` 维护的栈不一致，极易在配置变更或进程恢复时抛出状态丢失异常。
2. **DeepLink 参数类型不匹配**：如果导航图中声明的参数类型为 `integer`，但 DeepLink URI 传入的是空字符串或非数字字符串，应用在运行时会直接崩溃。务必在服务端或 DeepLink 生成端保证参数格式正确。
3. **NavHost 过度嵌套**：在一个 Activity 中放置多个 `NavHostFragment` 会使 DeepLink 解析和返回键处理变得极其复杂。应优先使用嵌套导航图（nested graph）而不是嵌套 NavHost。
4. **忽略进程死亡对 DeepLink 的影响**：如果应用在 DeepLink Intent 到达后、页面跳转完成前被系统杀死，除非在导航图中启用了 `saveState`，否则返回栈可能无法正确重建。建议对关键流程启用状态保存。
5. **在 `onCreate()` 中调用 `findNavController()`**：Fragment 的视图在 `onCreate()` 时尚未创建，`findNavController()` 可能找不到 NavHost。应在 `onViewCreated()` 或更晚的生命周期回调中使用。
6. **滥用 `launchSingleTop`**：`launchSingleTop` 适用于需要复用顶部实例的场景（如详情页刷新内容），但如果页面内部有副作用（如重新加载动画、日志上报），复用可能导致这些副作用无法触发。

## 知识延伸
- **Predictive Back Gesture**：Android 13+ 引入了预测性返回手势，Navigation 组件通过与 `OnBackPressedDispatcher` 集成，可以在用户手指滑动返回时预览上一个页面的内容。开发者需要确保 `NavHostFragment` 的 `app:defaultNavHost="true"` 已正确设置。
- **Compose Navigation**：Jetpack Compose 使用 `androidx.navigation:navigation-compose`，其核心设计思想与 Fragment Navigation 完全一致（`NavHost`、`NavController`、`NavGraph`），但 destination 变成了 Composable 函数。对于新项目，建议直接评估 Compose Navigation 的可行性。
- **动态功能模块（DFM）导航**：使用 `navigation-dynamic-features-fragment` 库，可以实现从 base 模块导航到动态功能模块的页面，而无需在编译期引入模块依赖。Google Play 会在导航时自动下载并安装对应的 DFM。
