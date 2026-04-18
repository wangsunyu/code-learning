# 第二十四天 作业批改标准

## 评分维度（满分 100）

| 维度 | 权重 | 评分标准 |
|------|------|----------|
| LiveData 迁移 | 15% | 正确暴露不可变 StateFlow，Fragment 使用 `repeatOnLifecycle`，能解释 `launchWhenStarted` 的不足。 |
| SharedFlow 事件 | 15% | 使用 `MutableSharedFlow(replay=0)`，生命周期安全收集，能解释 StateFlow 重放问题。 |
| Flow 共享 | 15% | `stateIn` 配置正确，三种 `SharingStarted` 策略对比清晰，`scope` 选择合理。 |
| 源码阅读 | 20% | 能追踪 `LifecycleEventObserver` 的 cancel/restart 逻辑，解释 `sequence` CAS 机制，对比 upstream backpressure。 |
| 设计决策 | 15% | 建议书平衡、务实，涵盖 Java 互操作、生命周期安全、操作符、遗留保留场景。 |
| 场景思考 | 20% | 能区分 `viewLifecycleOwner` 与 `lifecycleScope` 在返回栈中的行为差异，Compose 收集策略分析正确。 |

## 逐题讲解

### 练习 1：LiveData 到 StateFlow 迁移

**参考答案骨架：**

```kotlin
class ProfileViewModel(private val repo: ProfileRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                val p = repo.fetch()
                _uiState.value = ProfileUiState(profile = p, isLoading = false)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message, isLoading = false)
            }
        }
    }
}
```

Fragment 收集：
```kotlin
viewLifecycleOwner.lifecycleScope.launch {
    viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
        viewModel.uiState.collect { render(it) }
    }
}
```

**为什么 `launchWhenStarted` 不够：**
1. **上游背压**：`launchWhenStarted` 只是在生命周期低于 STARTED 时挂起收集协程，上游生产者（如 `callbackFlow`）可能继续运行并在内部缓冲值。当生命周期恢复时，这些缓冲值会一次性涌入，可能导致 UI 卡顿或状态跳跃。
2. **协程生命周期**：`launchWhenStarted` 不会取消收集协程，因此不会触发上游的清理逻辑（如 `awaitClose` 中的回调注销）。`repeatOnLifecycle` 通过 cancel + restart 能真正断开上游订阅，释放资源。

**核心思路分析：**
Google 已在 AndroidX 2.4+ 中将 `launchWhenStarted` 标记为废弃，明确推荐 `repeatOnLifecycle` 作为替代。理解两者的根本差异（suspend vs cancel）是正确使用 Flow 的前提。

**常见错误提醒：**
- 未使用 `asStateFlow()` 暴露可变流，破坏了封装。
- 在 Fragment 中使用 `lifecycleScope` 而非 `viewLifecycleOwner.lifecycleScope`。
- 认为 `launchWhenStarted` 和 `repeatOnLifecycle` 只是语法差异，忽略了 upstream 的生命周期管理差异。

### 练习 2：SharedFlow 一次性事件

**参考答案骨架：**

```kotlin
class ProfileViewModel(private val repo: ProfileRepository) : ViewModel() {
    private val _events = MutableSharedFlow<String>(replay = 0)
    val events: SharedFlow<String> = _events.asSharedFlow()

    fun save() {
        viewModelScope.launch {
            try {
                repo.save()
                _events.emit("保存成功")
            } catch (e: Exception) {
                _events.emit("保存失败: ${e.message}")
            }
        }
    }
}
```

Fragment 收集：
```kotlin
viewLifecycleOwner.lifecycleScope.launch {
    viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
        viewModel.events.collect { msg ->
            Snackbar.make(requireView(), msg, Snackbar.LENGTH_SHORT).show()
        }
    }
}
```

**如果用 StateFlow 承载消息：**
- 配置变更后，新的收集者会立即收到 StateFlow 中保留的上一条消息，导致 Snackbar 重复显示。
- StateFlow 是“状态”而非“事件”，事件应被消费一次后消失，而 StateFlow 始终保留最新值。

**核心思路分析：**
一次性事件的处理是 MVI/MVVM 中的经典陷阱。`SharedFlow(replay=0)` 是标准解决方案，因为它不会向新订阅者重放历史事件。

**常见错误提醒：**
- 使用 `StateFlow` 传递导航事件，导致旋转屏幕后重复导航。
- 未将 SharedFlow 的收集放在 `repeatOnLifecycle` 中，导致后台时仍接收事件。
- 使用 `replay=1` 的 SharedFlow，仍然会导致配置变更后重放。

### 练习 3：Flow 共享与 Repository 设计

**参考答案骨架：**

```kotlin
class SettingsRepository(dataStore: DataStore<Preferences>) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val settings: StateFlow<Settings> = dataStore.data
        .map { prefs ->
            Settings(
                darkMode = prefs[PreferencesKeys.DARK_MODE] ?: false,
                notifications = prefs[PreferencesKeys.NOTIFICATIONS] ?: true
            )
        }
        .stateIn(
            scope = scope,
            started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5000),
            initialValue = Settings.DEFAULT
        )
}
```

**三种 `SharingStarted` 策略对比：**

| 策略 | 快速旋转屏幕行为 |
|------|----------------|
| `Eagerly` | 立即启动，永不停止。旋转屏幕期间继续运行，但即使应用进入后台也不会停止，浪费资源。 |
| `Lazily` | 首个订阅者出现时启动，之后永不停止。与 `Eagerly` 类似，只是启动时机稍晚。 |
| `WhileSubscribed(5000)` | 首个订阅者出现时启动；最后一个订阅者离开后，保持运行 5 秒再停止。快速旋转屏幕期间（订阅者短暂消失再出现），上游不会重启，避免不必要的 IO 和状态重建。 |

**scope 选择：**
- 应使用**应用级 `CoroutineScope`**（如 `SupervisorJob() + Dispatchers.IO`），而不是 `viewModelScope`。
- 原因：Repository 是数据层组件，其生命周期应独立于任何单个屏幕。若使用 `viewModelScope`，当屏幕销毁时，共享流会被取消，其他屏幕无法再订阅该设置流。

**核心思路分析：**
`WhileSubscribed(stopTimeoutMillis)` 是 Repository 层共享流的最佳实践。它在“资源节约”和“配置变更容错”之间取得了平衡。`scope` 的选择体现了数据层与表现层的生命周期分离原则。

**常见错误提醒：**
- 使用 `viewModelScope` 作为 `stateIn` 的 scope，导致 Repository 流与屏幕生命周期绑定。
- 未设置 `initialValue`，导致 `StateFlow` 在订阅者出现前处于未定义状态。
- 混淆 `Eagerly` 与 `Lazily` 的适用场景，认为 `Lazily` 会在无订阅者时自动停止。

### 练习 4：源码阅读

**参考答案要点：**

1. `repeatOnLifecycle` 的 `LifecycleEventObserver` 逻辑：
   - 当生命周期进入 `ON_START` 时，启动一个新的协程块执行 `collect`。
   - 当生命周期进入 `ON_STOP` 时，取消该协程块（`job.cancel()`）。
   - 下次进入 `ON_START` 时，再次启动新的协程块。这种 cancel + restart 机制确保上游在后台时完全停止。

2. `StateFlow` 要求初始值的原因：
   - 作为热流，任何新订阅者都必须能立即获得当前状态，否则 UI 在订阅瞬间会处于空白或未定义状态。
   - `sequence` 是一个 `volatile long`，每次 `value` 更新时原子递增。收集器通过自旋读取 `sequence` 来检测是否有新值，无需加锁，性能极高。

3. `launchWhenStarted` vs `repeatOnLifecycle` 对 cold flow 的影响：
   - `launchWhenStarted` 挂起收集协程，但 cold flow 的生产端（如 `callbackFlow` 中的回调注册）可能仍在运行，继续生产数据并在内部缓冲。
   - `repeatOnLifecycle` 取消收集协程，cold flow 的 `awaitClose { ... }` 会被触发，生产端可以执行清理逻辑（注销回调），真正停止资源消耗。

**核心思路分析：**
`sequence` 的无锁设计是 `StateFlow` 高性能的关键。`repeatOnLifecycle` 的 cancel + restart 是其相比 `launchWhenStarted` 的根本优势，尤其对于需要注册/注销回调的 cold flow。

**常见错误提醒：**
- 认为 `repeatOnLifecycle` 只是“更好的 `launchWhenStarted`”，未能从源码层面解释 cancel vs suspend 的差异。
- 将 `sequence` 说成是锁或互斥量，实际上它是无锁的 volatile CAS 机制。

### 练习 5：设计决策

**参考答案（建议书）：**

> 建议新项目全面采用 StateFlow。理由：
> 1. **操作符丰富度**：Flow 的 `map`、`filter`、`combine`、`flatMapLatest` 等操作符远超 LiveData 的 Transformations，能更优雅地处理复杂数据流。
> 2. **生命周期安全**：配合 `repeatOnLifecycle`，StateFlow 能达到与 LiveData 同等的生命周期安全性，且 dispatcher 无关，单元测试更简便。
> 3. **Java 互操作**：遗留 Java 模块中，若协程集成成本过高，可保留 LiveData 作为桥接。新 Kotlin 模块优先使用 StateFlow。
> 4. **保留场景**：已稳定运行的遗留屏幕、简单双向数据绑定场景，无需为迁移而迁移，避免引入无谓风险。

**核心思路分析：**
技术选型应务实，不应盲目追新。StateFlow 在 Kotlin 项目中优势明显，但遗留 Java 模块的迁移成本可能超过收益。

**常见错误提醒：**
- 建议全面废弃 LiveData，忽略了遗留模块的迁移成本和风险。
- 未提及 `repeatOnLifecycle` 在生命周期安全上的作用。
- 建议书中立场过于偏激，缺乏平衡性。

### 练习 6：场景思考题

**参考答案要点：**

1. `viewLifecycleOwner.lifecycleScope` 与 `lifecycleScope` 的区别：
   - `viewLifecycleOwner.lifecycleScope` 在 `onDestroyView` 时结束。
   - `lifecycleScope` 在 `onDestroy` 时结束。

2. 如果使用 `lifecycleScope` 收集：
   - 当 Fragment 被压入返回栈（`onDestroyView` 但 `onDestroy` 未调用）时，收集协程仍在运行。
   - 返回后 `onCreateView` 会创建新的视图，但旧的收集器可能与新视图竞争，导致重复订阅、状态不一致或内存泄漏。

3. Compose 中的 `collectAsState()` 与 `collectAsStateWithLifecycle()`：
   - `collectAsState()` 会持续收集 flow，即使 Composable 不再显示（如导航到其他页面），浪费资源。
   - `collectAsStateWithLifecycle()` 会根据生命周期状态（如 `STARTED`）自动暂停和恢复收集，避免后台运行，是生产环境的推荐做法。

**核心思路分析：**
Fragment 的 `viewLifecycleOwner` 是返回栈导航中的关键概念。混淆 `lifecycleScope` 和 `viewLifecycleOwner.lifecycleScope` 是 Flow 收集中最常见的错误之一。

**常见错误提醒：**
- 在 Fragment 中使用 `lifecycleScope` 收集 StateFlow，导致返回栈导航中的泄漏和重复订阅。
- 在 Compose 中只使用 `collectAsState()`，忽略了 `collectAsStateWithLifecycle()` 的生命周期安全优势。
- 认为 `viewLifecycleOwner` 只在 XML-based UI 中有用，实际上在 Compose 与 Fragment 混用场景下同样重要。
