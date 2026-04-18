# 第二十二天 作业批改标准

## 评分维度（满分 100）

| 维度 | 权重 | 评分标准 |
|------|------|----------|
| 架构对比 | 15% | 准确描述三种 MVP 泄漏场景，并能引用 `LifecycleBoundObserver` 或 `ViewModelStore` 解释 MVVM 的防护机制。 |
| 源码阅读 | 20% | 调用序列包含准确的类名和方法名（`onDestroy`、`onStateChanged`、`clear`、`onCleared`），并正确解释 `isChangingConfigurations()` 的作用。 |
| 设计决策 | 20% | 架构选型理由充分（提及单一可信源或不可变状态），`TripUiState` 设计合理，Event 或状态组织清晰。 |
| 重构挑战 | 15% | 增量迁移路径可行，每步职责明确，PR 粒度合理，对 `onSaveInstanceState` 的迁移目标回答正确。 |
| MVI Effect | 15% | 正确解释 `StateFlow` 不适合一次性事件的原因，能区分 `SharedFlow` 与 `Channel` 的背压行为，Compose 收集策略正确。 |
| LoaderManager 分析 | 15% | 能引用 `LoaderManagerImpl` 的生命周期复杂性，对比 ViewModel 的简化点。 |

## 逐题讲解

### 练习 1：架构对比

**参考答案：**

三种 MVP 内存泄漏场景及 MVVM 防护机制：

1. **Presenter 持有 Activity 的 View 接口引用**：当用户旋转屏幕时，旧 Activity 被销毁，但 Presenter 若被 retained fragment 持有，旧 Activity 无法被 GC。MVVM 中 ViewModel 不持有 View，`LifecycleBoundObserver` 在 `ON_DESTROY` 时自动移除订阅，旧 Activity 可被正常回收。
2. **异步回调中访问 View 接口**：Presenter 发起网络请求，在回调中调用 `view.showData()`。若此时 Activity 已销毁，`view` 指向的是已销毁的 Activity。MVVM 中 LiveData/StateFlow 只在生命周期活跃时（`STARTED` 以上）分发数据，回调不会触发已销毁 View 的更新。
3. **Handler / Runnable 延迟任务持有 Presenter**：Presenter 中使用 `Handler.postDelayed()`，任务延迟执行时 Activity 已销毁。MVVM 中 `viewModelScope` 和 `lifecycleScope` 在生命周期结束时自动取消协程，延迟任务不会执行。

**核心思路分析：**
MVP 的泄漏根因是 Presenter 与 View 的双向或单向强引用。MVVM 通过数据流解耦和生命周期感知组件，从根本上消除了这一风险。

**常见错误提醒：**
- 只描述泄漏现象，未引用具体源码类解释防护机制。
- 认为 MVVM 完全不会泄漏，忽略了 ViewModel 中若持有大对象或 Context 仍可能泄漏的情况。

### 练习 2：源码阅读

**参考答案（5 步调用序列）：**

1. `ComponentActivity.onDestroy()` 触发。
2. `LifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)` 通知所有观察者。
3. `ComponentActivity` 内部注册的 `LifecycleEventObserver.onStateChanged()` 收到事件。
4. Observer 中检查 `!isChangingConfigurations()`，若为 true，调用 `getViewModelStore().clear()`。
5. `ViewModelStore.clear()` 遍历其 `HashMap`，对每个 ViewModel 调用 `viewModel.onCleared()`。

`isChangingConfigurations()` 的作用：当用户旋转屏幕时，该值为 true，ViewModelStore 不会被清除，从而保证 ViewModel 在配置变更后仍然可用；当用户按返回键或系统杀进程时，该值为 false，ViewModelStore 被清除，释放资源。

**核心思路分析：**
这 5 步是理解 ViewModel 生命周期的关键。`isChangingConfigurations()` 是 Android 框架区分“配置变更”与“真正销毁”的唯一标志。

**常见错误提醒：**
- 调用序列中遗漏 `LifecycleRegistry` 或 `LifecycleEventObserver`。
- 认为 `isChangingConfigurations()` 在 Fragment 中也直接可用，实际上 Fragment 通过 `Activity.isChangingConfigurations()` 间接判断。

### 练习 3：设计决策

**参考答案：**

选择 **MVI（或 MVVM + UDF）**。理由：行程页面包含 12 个相互依赖的 UI 状态，使用多个独立的 LiveData/StateFlow 容易导致局部更新和竞态条件。单一不可变的 `TripUiState` 能确保每次 UI 更新都是一致的完整快照，显著降低状态同步 bug。

```kotlin
data class TripUiState(
    val isLoading: Boolean = false,
    val driver: Driver? = null,
    val route: Route? = null,
    val surgePrice: BigDecimal? = null,
    val paymentMethod: PaymentMethod? = null,
    val promoCode: String? = null,
    val orderStatus: OrderStatus = OrderStatus.IDLE,
    val etaMinutes: Int? = null,
    val unreadChatCount: Int = 0,
    val safetyModeEnabled: Boolean = false,
    val coRiders: List<Rider> = emptyList(),
    val vehicleModel: String? = null,
    val showRatingDialog: Boolean = false,
    val errorMessage: String? = null
)

sealed class TripEvent {
    data class DriverLocationUpdated(val location: LatLng) : TripEvent()
    data class PriceSurgeUpdated(val price: BigDecimal) : TripEvent()
    object RatingDismissed : TripEvent()
}
```

**核心思路分析：**
`TripUiState` 的设计应尽量扁平化，避免嵌套过深。`showRatingDialog` 等一次性 UI 状态可用 `Boolean` 控制，但更推荐用独立的 Effect 通道处理导航和 Toast。

**常见错误提醒：**
- 选择纯 MVVM 但未说明如何避免 12 个 LiveData 的局部更新问题。
- `TripUiState` 设计过于嵌套，导致 `copy()` 使用不便。
- 未定义 Event，或 Event 与 State 边界模糊。

### 练习 4：重构挑战

**参考答案要点：**

1. **第一步创建的类**：`TripRepository`（数据访问门面）、`TripViewModel`（状态管理）、`TripUiState`（UI 状态类）。
2. **逐步迁移逻辑**：
   - PR 1：提取所有数据访问代码到 `TripRepository`，Activity 仍直接调用 Repository。
   - PR 2：引入 `TripViewModel`，将非 UI 逻辑（如数据转换、错误处理）移入 ViewModel，Activity 通过 `observe()` 订阅。
   - PR 3：将视图操作代码进一步简化，Activity 只负责绑定数据到视图。
3. **每个 PR 的保证**：必须编译通过、通过现有回归测试、不引入新功能、保持用户可见行为不变。
4. **`onSaveInstanceState` 的迁移目标**：表单数据等轻量状态应迁移到 `SavedStateHandle`，由 ViewModel 管理；大量数据（如列表）不应放入 `SavedStateHandle`，而应在 ViewModel 中通过 Repository 重新获取。

**核心思路分析：**
增量迁移的关键是“小步快跑、持续可发布”。每次只移动一类职责，确保系统始终处于可用状态。

**常见错误提醒：**
- 建议一次性重写整个 Activity，违反“不能停版”的要求。
- 将大量列表数据放入 `SavedStateHandle`，超出 Bundle 大小限制（~1MB）。
- PR 粒度过大，导致代码审查困难和回滚风险。

### 练习 5：场景思考题

**参考答案要点：**

1. `StateFlow` 不适合一次性事件的原因：
   - `StateFlow` 会重放最新值给新订阅者。配置变更后，新收集者会再次收到旧的 Effect（如导航指令），导致重复导航或重复 Toast。
   - `StateFlow` 是“状态”而非“事件”，事件应被消费一次后消失。

2. `SharedFlow` vs `Channel`：
   - `SharedFlow(replay=0)`：无重放，新订阅者不会收到历史事件。默认无背压，若消费者慢于生产者，会丢弃旧事件（conflation）。
   - `Channel`：保证按顺序 delivery，支持背压（如 `Channel.BUFFERED` 或 `Channel.CONFLATED`）。`Channel` 更适合必须不丢失的副作用，但集成到 UI 层时需要额外管理生命周期。
   - 推荐：大多数 MVI 框架使用 `SharedFlow` 传递 Effect，因为它与 `repeatOnLifecycle` 配合更自然。

3. Compose 中安全收集 Effect：
   - 使用 `LaunchedEffect` 或 `DisposableEffect` 收集 Effect，确保只在组合进入时启动收集，在退出时取消。
   - 示例：
     ```kotlin
     LaunchedEffect(Unit) {
         viewModel.effects.collect { effect ->
             when (effect) { ... }
         }
     }
     ```
   - 避免在 `@Composable` 函数中直接调用 `viewModelScope.launch` 收集，这会在每次重组时重复启动。

**核心思路分析：**
一次性事件的处理是 MVI 中最容易出错的地方。`StateFlow` 的重放特性使其天然不适合事件，`SharedFlow` 或 `Channel` 是标准解决方案。Compose 中的收集必须考虑重组安全。

**常见错误提醒：**
- 使用 `StateFlow` 承载导航事件，导致配置变更后重复导航。
- 在 Compose 中不使用 `LaunchedEffect`，导致每次重组都启动新的收集协程。
- 混淆 `SharedFlow` 与 `Channel` 的背压策略，导致事件丢失或内存泄漏。

### 练习 6：设计分析

**参考答案要点：**

`LoaderManager` 被废弃的原因：
- 生命周期回调复杂：需要在 `onCreate` 中初始化 `initLoader()`，在 `onStart` 中处理重启，在 `onStop` 中停止加载。`LoaderManagerImpl` 的源码中充斥着对 Activity/Fragment 生命周期状态的显式判断。
- 底层使用 retained fragment 实现保留，与嵌套 fragment 和配置变更存在大量边界 case，代码难以维护。
- ViewModel + LiveData 的替代方案：
  - 将数据加载逻辑移入 ViewModel，自动 survive 配置变更。
  - LiveData 自动处理生命周期订阅和取消，无需手动在 `onStart`/`onStop` 中管理。
  - 代码量大幅减少，可测试性显著提升。

**核心思路分析：**
`LoaderManager` 是 Android 框架在 MVP 时代为解决配置变更保留问题而引入的过渡方案。ViewModel 的出现从根本上解决了这一问题，使得 `LoaderManager` 成为历史包袱。

**常见错误提醒：**
- 未引用 `LoaderManagerImpl` 源码，仅泛泛而谈。
- 认为 `LoaderManager` 被废弃是因为性能问题，实际上主要原因是 API 复杂性和维护成本。
