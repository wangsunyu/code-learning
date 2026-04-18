# 第二十八天 作业批改标准

## 评分维度

| 维度 | 权重 | 说明 |
|------|------|------|
| Jetpack 使用规范 | 25% | Navigation、ViewModel、Room、WorkManager 使用符合官方推荐模式。 |
| Navigation 架构 | 20% | 单 Activity 多 Fragment、BottomNavigationView 绑定正确、DeepLink 配置完整。 |
| 状态管理正确性 | 20% | StateFlow/LiveData 生命周期绑定正确、SavedStateHandle 恢复滚动位置有效。 |
| WorkManager 集成 | 15% | Worker 幂等、约束合理、链式任务或独立调度逻辑清晰、有执行日志。 |
| Room Database View | 10% | View 定义正确、DAO 查询无误、收藏列表能自动响应数据变更。 |
| 代码质量 | 10% | 命名规范、职责分离清晰、无明显内存泄漏风险。 |

## 优秀方案特征
- 严格遵守单 Activity 多 Fragment 架构，没有混入额外的 Activity。
- StateFlow/LiveData 的生命周期绑定正确，Fragment 在 `onViewCreated()` 中启动收集，在 `onDestroyView()` 前自动取消。
- Repository 职责清晰，不泄露 Android Framework 依赖（如 Context、Fragment）。
- WorkManager 任务幂等，网络同步前检查主键是否存在，避免重复插入。
- Navigation Action 与 DeepLink 配置正确，外部链接能直达详情页且返回栈合理。
- 使用 Hilt 进行依赖注入，Worker 通过 `HiltWorkerFactory` 创建，无需手动传参。
- Paging 3 实现中，`RemoteMediator` 正确处理 `endOfPaginationReached`，列表不会无限加载。
- 搜索功能使用 `debounce` 避免频繁查询，且通过 `flatMapLatest` 取消旧请求。

## 逐任务批改要点

### 任务 1：Navigation 组件
- **正确做法**：`MainActivity` 中通过 `findNavController(R.id.nav_host_fragment)` 获取 `NavController`，`BottomNavigationView` 使用 `setupWithNavController(navController)` 绑定。
- **常见错误**：手动调用 `navigate()` 响应底部菜单点击，导致返回栈混乱；`NavHostFragment` 未设置 `app:defaultNavHost="true"`，系统返回键不生效。

### 任务 2：SavedStateHandle 恢复状态
- **正确做法**：在 `NewsListViewModel` 中通过 `SavedStateHandle` 保存 `firstVisibleItemPosition`，在数据加载完成后（如 `Success` 状态）恢复 RecyclerView 的滚动位置。
- **常见错误**：在 `onSaveInstanceState()` 中保存位置，但在 `onViewCreated()` 中过早恢复（此时数据尚未加载，列表为空，恢复无效）。

### 任务 3：WorkManager 定时同步
- **正确做法**：`SyncWorker` 使用 `PeriodicWorkRequestBuilder`，约束为 `UNMETERED` + `requiresBatteryNotLow`；`CleanupWorker` 使用 `OneTimeWorkRequestBuilder`，通过 `initialDelay` 或独立 `PeriodicWorkRequest` 调度。
- **常见错误**：将 `SyncWorker` 和 `CleanupWorker` 强行用 `then()` 链式连接，但两者周期不同，导致逻辑矛盾。正确的做法是分别独立调度，或仅在特定触发条件下使用一次性任务链。

### 任务 4：Room Database View
- **正确做法**：`@DatabaseView` 注解 SQL 正确，`FavoriteSummary` 字段与查询结果匹配，在 `@Database(views = ...)` 中注册，DAO 返回 `Flow` 供 UI 自动刷新。
- **常见错误**：忘记在 `@Database` 中注册 View，导致 Room 不创建该视图；在 View 对应的 DAO 中尝试 `INSERT`，编译报错。

### 任务 5：Hilt 依赖注入（选做）
- **正确做法**：`NewsRepository` 构造函数注入 DAO 和 API Service；`NewsViewModel` 使用 `@HiltViewModel`；`SyncWorker` 使用 `@HiltWorker` 和 `HiltWorkerFactory`。
- **常见错误**：`Application` 中未配置 `Configuration.Provider`，导致 WorkManager 使用默认工厂，无法创建 `HiltWorker`。

### 任务 6：搜索功能（选做）
- **正确做法**：`SearchView` 的查询文本变化通过 `flow { ... }` 发射，经过 `debounce(300)` 和 `flatMapLatest { query -> repository.search(query) }` 实现防抖和请求取消。
- **常见错误**：没有使用 `flatMapLatest`，导致用户快速输入时旧查询结果覆盖新查询结果，产生数据错乱。

### 任务 7：Paging 3（选做）
- **正确做法**：`Pager` 配置 `PagingConfig(pageSize = 20, prefetchDistance = 5)`；`RemoteMediator` 在 `REFRESH` 时清空旧数据，`APPEND` 时根据 `nextKey` 加载更多；`PagingDataAdapter` 使用 `withLoadStateHeaderAndFooter` 展示加载状态。
- **常见错误**：`RemoteMediator` 未在 `REFRESH` 时清空数据库，导致下拉刷新后旧数据与新数据混合；`nextKey` 未正确设置为 null，导致无限加载。

## 常见问题与纠正

### 问题 1：在 Fragment 中直接操作数据库
**错误示例**：
```kotlin
// 在 Fragment 中直接调用 DAO
articleDao.getAll().observe(viewLifecycleOwner) { ... }
```
**纠正**：所有数据库访问应通过 `NewsRepository` 进行。Fragment 只与 ViewModel 交互，ViewModel 只与 Repository 交互。

### 问题 2：ViewModel 持有 Fragment 引用
**错误示例**：
```kotlin
class NewsViewModel(private val fragment: Fragment) : ViewModel()
```
**纠正**：ViewModel 不应持有任何生命周期短于自身的对象。如果需要 Context，使用 `AndroidViewModel` 获取 Application Context，或通过 Hilt 注入 Application Context。

### 问题 3：BottomNavigation 与返回行为不一致
**错误示例**：手动在 `onNavigationItemSelected` 中调用 `navController.navigate(R.id.xxx)`。
**纠正**：使用 `bottomNav.setupWithNavController(navController)`，让 Navigation 组件自动处理 Tab 切换和状态保存。如果需要自定义行为，应使用 `NavigationUI.onNavDestinationSelected()`。

### 问题 4：StateFlow 使用 collect 而非 collectLatest
**错误示例**：
```kotlin
viewModel.uiState.collect { state -> ... }
```
**纠正**：对于可能快速连续发射的状态流（如分类切换、搜索），应使用 `collectLatest`，确保旧状态的副作用（如网络请求、UI 更新）被取消：
```kotlin
viewModel.uiState.collectLatest { state -> ... }
```
