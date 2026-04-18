# 第二十五天 作业批改标准

## 评分标准

| 维度 | 权重 | 说明 |
|------|------|------|
| 导航图正确性 | 20% | XML 语法正确、起始页设置无误、`articleId` 参数类型声明为 string、动画配置完整。 |
| DeepLink 实现 | 25% | URI 在 graph 中正确声明、PendingIntent 构建无误、Activity 正确委托给 NavController、返回栈行为符合预期。 |
| 共享 ViewModel | 20% | 使用 `navGraphViewModels` 或等效方式获取作用域绑定到导航图的 ViewModel，两个 Fragment 能正确共享状态。 |
| 源码分析答案 | 20% | 准确描述 NavHostFragment/NavController 的关联机制，正确追踪 navigate 调用链，解释 `setReorderingAllowed(true)` 的作用。 |
| 迁移方案质量 | 10% | 覆盖依赖注入迁移、DeepLink 收敛、回归测试策略三方面，逻辑清晰。 |
| 条件导航设计 | 5% | 导航图描述清楚，状态判断位置合理，`popUpTo` 配置正确。 |

## 逐题讲解

### 练习 1：构建多模块导航图

#### 参考答案
```xml
<?xml version="1.0" encoding="utf-8"?>
<navigation xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:id="@+id/nav_graph"
    app:startDestination="@id/homeFragment">

    <fragment
        android:id="@+id/homeFragment"
        android:name="com.example.news.HomeFragment"
        android:label="HomeFragment">
        <action
            android:id="@+id/action_home_to_detail"
            app:destination="@id/detailFragment"
            app:enterAnim="@anim/slide_in_right"
            app:exitAnim="@anim/slide_out_left"
            app:popEnterAnim="@anim/slide_in_left"
            app:popExitAnim="@anim/slide_out_right" />
        <action
            android:id="@+id/action_home_to_settings"
            app:destination="@id/settingsFragment" />
    </fragment>

    <fragment
        android:id="@+id/detailFragment"
        android:name="com.example.news.DetailFragment"
        android:label="DetailFragment">
        <argument
            android:name="articleId"
            app:argType="string" />
        
        <deepLink
            app:uri="https://example.com/news/{articleId}" />
    </fragment>

    <fragment
        android:id="@+id/settingsFragment"
        android:name="com.example.news.SettingsFragment"
        android:label="SettingsFragment" />

</navigation>
```

#### 核心思路
- `startDestination` 必须指向 `homeFragment`，否则应用启动后会直接显示空白或错误页面。
- `articleId` 的 `app:argType="string"` 是 Safe Args 编译期类型检查的基础。如果写成 `integer` 而 DeepLink 传入非数字，会导致运行时崩溃。
- 动画需要同时配置 enter/exit/popEnter/popExit 四个方向，否则按返回键时会出现无动画的突兀跳转。

#### 常见错误
- 忘记给 `NavHostFragment` 设置 `app:defaultNavHost="true"`，导致系统返回键不响应导航返回栈。
- 在 `HomeFragment` 的 action 中错误地给 `detailFragment` 添加参数，实际上参数应在 destination 节点声明，action 只负责跳转。

---

### 练习 2：通知 DeepLink 实现

#### 参考答案
```kotlin
val pendingIntent = NavDeepLinkBuilder(context)
    .setGraph(R.navigation.nav_graph)
    .setDestination(R.id.detailFragment)
    .setArguments(bundleOf("articleId" to "123"))
    .createPendingIntent()

val notification = NotificationCompat.Builder(context, CHANNEL_ID)
    .setContentTitle("新闻推送")
    .setContentText("点击查看详情")
    .setSmallIcon(R.drawable.ic_notification)
    .setContentIntent(pendingIntent)
    .setAutoCancel(true)
    .build()
```

AndroidManifest.xml：
```xml
<activity
    android:name=".MainActivity"
    android:exported="true">
    <intent-filter>
        <action android:name="android.intent.action.MAIN" />
        <category android:name="android.intent.category.LAUNCHER" />
    </intent-filter>
    <intent-filter>
        <action android:name="android.intent.action.VIEW" />
        <category android:name="android.intent.category.DEFAULT" />
        <category android:name="android.intent.category.BROWSABLE" />
        <data android:scheme="https" android:host="example.com" android:pathPrefix="/news" />
    </intent-filter>
</activity>
```

MainActivity.onCreate：
```kotlin
override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContentView(R.layout.activity_main)
    val navController = findNavController(R.id.nav_host_fragment)
    navController.handleDeepLink(intent)
}
```

#### 核心思路
- `NavDeepLinkBuilder` 的优势在于它会自动根据导航图构建完整的返回栈。对于 `detailFragment`，如果它不是起始页，返回栈中会自动压入 `homeFragment`，因此用户按返回键时会先回到首页。
- `android:exported="true"` 是必须的，否则外部应用（如浏览器、推送服务）无法通过 Intent 启动你的 Activity。
- `handleDeepLink(intent)` 应在 `setContentView` 之后调用，确保 `NavHostFragment` 已经完成视图创建和 `NavController` 初始化。

#### 常见错误
- 使用普通的 `PendingIntent.getActivity()` 而不是 `NavDeepLinkBuilder`，导致打开应用后按返回键直接退出（缺少返回栈）。
- 忘记在 `onCreate` 中调用 `handleDeepLink`，导致通知点击后只打开了首页，没有跳转到详情页。

---

### 练习 3：导航图作用域的共享 ViewModel

#### 参考答案
```kotlin
class FilterViewModel : ViewModel() {
    private val _category = MutableStateFlow("全部")
    val category: StateFlow<String> = _category.asStateFlow()

    fun setCategory(value: String) {
        _category.value = value
    }
}
```

在 HomeFragment 中：
```kotlin
class HomeFragment : Fragment() {
    private val filterModel: FilterViewModel by navGraphViewModels(R.id.nav_graph)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewLifecycleOwner.lifecycleScope.launch {
            filterModel.category.collect { category ->
                // 根据分类刷新列表
            }
        }
    }
}
```

在 SettingsFragment 中：
```kotlin
class SettingsFragment : Fragment() {
    private val filterModel: FilterViewModel by navGraphViewModels(R.id.nav_graph)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        categoryRadioGroup.setOnCheckedChangeListener { _, checkedId ->
            val category = when (checkedId) {
                R.id.tech -> "科技"
                R.id.sports -> "体育"
                else -> "全部"
            }
            filterModel.setCategory(category)
        }
    }
}
```

#### 核心思路
- `by navGraphViewModels(R.id.nav_graph)` 会创建一个与 `NavBackStackEntry` 绑定的 `ViewModelStoreOwner`。只要该导航图还在返回栈中，ViewModel 就不会被销毁。
- 这比 `by activityViewModels()` 更精确：Activity 级别的 ViewModel 会在所有 Fragment 间共享，而导航图级别的 ViewModel 只在特定图内共享，生命周期更短，内存占用更合理。

#### 常见错误
- 使用 `by viewModels()` 获取 Fragment 级别的 ViewModel，导致两个 Fragment 各自持有独立的实例，无法共享状态。
- 在 `onCreate()` 中就开始收集 StateFlow，此时视图尚未创建，可能导致 UI 更新异常。

---

### 练习 4：Navigation 源码追踪

#### 参考答案
1. **NavHostFragment 与 NavController 的关联**：在 `NavHostFragment.onAttach(Context)` 中，会调用 `mNavController.setHost(...)`，将自身作为 `NavHost` 注册到 `NavController` 中。同时，它通过 `Navigation.setViewNavController(containerView, mNavController)` 将 `NavController` 与视图容器绑定，这样子 Fragment 才能通过 `findNavController()` 找到它。

2. **调用链**：
   - `NavController.navigate(@IdRes int resId, ...)`
   - `NavController.navigate(NavDestination node, ...)`
   - `Navigator.navigate(destination, args, navOptions, navigatorExtras)`
   - `FragmentNavigator.navigate(...)`
   - `FragmentNavigator.navigate(...)` 内部构建 `FragmentTransaction`，调用 `replace()` 或 `add()`，最终 `commit()`。

3. **`setReorderingAllowed(true)` 的作用**：允许 `FragmentManager` 重新排序事务中的操作，以优化状态恢复和动画执行。如果设置为 false，事务必须严格按照提交顺序执行，可能导致共享元素过渡动画失效，或在配置变更后恢复状态时出现视觉异常。

#### 常见错误
- 误以为 `NavHostFragment.onCreateView()` 是关联 NavController 的地方，实际上关联发生在更早的 `onAttach()`。
- 对 `setReorderingAllowed` 的理解停留在“允许重排”，没有解释到动画和状态恢复层面的影响。

---

### 练习 5：多 Activity 应用迁移方案

#### 参考答案要点
1. **依赖注入迁移**：将原有的 `@ActivityScope` 逐步替换为 `@FragmentScope` 或导航图级别的 `@ViewModelScoped`。对于需要在多个 Fragment 间共享的依赖，提升到 `@ActivityScope`（单 Activity 下等价于应用级共享）。使用 Hilt 的 `@HiltViewModel` 和 `navGraphViewModels` 可以平滑过渡。

2. **DeepLink 迁移**：保留现有的所有 Activity 的 `intent-filter` 和 URI 不变，但将它们的 `targetActivity` 统一改为新的主 Activity。在主 Activity 的 `onCreate()` 中，根据原始 URI 调用 `NavController.handleDeepLink()`。可以维护一个临时的 URI 路由表，将旧 URI 映射到新的导航图 destination，实现外部链接零感知迁移。

3. **测试策略**：
   - 使用 Espresso 编写端到端测试，覆盖所有关键页面的 DeepLink 入口和返回栈行为。
   - 在迁移前录制旧版本的返回栈路径（如 A -> B -> C，按返回应到 B），迁移后使用相同测试用例验证。
   - 使用 `adb shell am start -d` 批量测试所有 DeepLink，确保无 404 或崩溃。

#### 常见错误
- 方案过于笼统，没有提到具体的依赖注入作用域替换方案。
- 忽略外部 DeepLink 的兼容性，导致迁移后旧链接失效。

---

### 练习 6：条件导航设计

#### 参考答案
1. **导航图描述**：
   - 起始页：`HomeFragment`
   - `HomeFragment` -> `action_home_to_publish` -> `PublishFragment`
   - `PublishFragment` 不直接作为入口，而是由一个 `PublishEntryFragment`（或直接在 `HomeFragment` 的 ViewModel 中判断）作为代理。
   - 更简洁的做法：`HomeFragment` 点击发布按钮时，ViewModel 检查认证状态，若未认证则 `navigate(R.id.authFragment)`；认证完成后通过 `popBackStack()` 回到原页面，再自动导航到 `PublishFragment`。

2. **状态判断位置**：应在 **ViewModel** 中判断。因为认证状态是业务逻辑，不应与 Fragment 的视图生命周期耦合。ViewModel 可以暴露一个 `publishAction: LiveData/Flow<Boolean>`，Fragment 只负责观察并执行导航。

3. **返回行为**：用户在 `AuthFragment` 按返回键，应回到点击发布按钮之前的页面（通常是 `HomeFragment`）。`AuthFragment` 不需要特殊的 `popUpTo` 配置，因为它是正常压入返回栈的。认证成功后，可以通过 `findNavController().popBackStack()` 关闭 `AuthFragment`，然后导航到 `PublishFragment`。

#### 常见错误
- 在 `AuthFragment` 的 action 中配置 `popUpTo="homeFragment"`，导致认证失败后按返回键也直接回到首页，用户无法停留在认证页重新尝试。
- 将认证状态判断写在 XML 导航图中，但 Navigation 图本身不支持运行时条件分支，这种方案不可行。
