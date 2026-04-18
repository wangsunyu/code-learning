# 第二十四天：LiveData vs StateFlow、Kotlin Flow 在 UI 层的最佳实践

## 学习目标

1. 从源码层面比较 LiveData 和 StateFlow：分发机制、背压处理、生命周期耦合、线程模型。
2. 掌握 `SharedFlow`（一次性事件）与 `StateFlow`（状态回放）的选型原则，能够设计安全的 Effect 通道。
3. 精通 Flow 在 UI 层的收集方式：`flowWithLifecycle`、`repeatOnLifecycle`、`distinctUntilChanged`，能够避免常见的协程反模式。
4. 建立 Kotlin Flow 在 Fragments、Activities、Compose 中的完整使用方法论，能够根据场景选择最合适的收集策略。
5. 能够在遗留 LiveData 项目与新项目中做出理性的技术选型决策。

## 核心概念

### 一、LiveData 的内部机制

LiveData 是一个生命周期感知的可观察数据持有者。其核心设计围绕 `ObserverWrapper` 和 `LifecycleOwner`：

- `observe()` 方法将传入的 `Observer` 包装为 `LifecycleBoundObserver`，并注册到 `LifecycleOwner` 的 `LifecycleRegistry` 中。
- 当生命周期状态低于 `STARTED` 时，`LifecycleBoundObserver` 变为 `inactive`，停止接收数据分发。
- 当生命周期回到 `STARTED` 及以上时，自动重放最新值（若值在 inactive 期间发生变化）。
- `setValue()` 必须在主线程调用；`postValue()` 通过主线程 Handler 分发，在快速连续调用时可能会合并（drop 中间值）。

LiveData 的 " forgiving " 特性使其成为初学者的友好选择：即使忘记在 `onDestroy` 中取消订阅，也不会泄漏。

### 二、StateFlow

`StateFlow` 是热流（hot flow），始终持有一个当前值：
- 通过 `value` 属性同步读取当前状态。
- 通过 `collect()` 订阅状态变化，新订阅者会立即收到当前值的回放。
- 更新是原子的、线程安全的，内部通过 `compareAndSet` 实现。
- 本身是 "conflated" 的：若生产速度快于消费速度，中间值可能被跳过（只保留最新值）。

StateFlow 不是生命周期感知的。在 Android UI 层中，必须通过 `repeatOnLifecycle` 或 `flowWithLifecycle` 来管理订阅生命周期。

### 三、SharedFlow 与一次性事件

`SharedFlow` 是更通用的热流，可配置 `replay` 和 `buffer`：
- `MutableSharedFlow<String>(replay = 0)`：不保留历史值，新订阅者不会收到旧事件。
- 适合传递一次性副作用（Effect）：导航指令、Toast、Snackbar。

与 `Channel` 的对比：
- `SharedFlow` 默认无背压保证，慢消费者可能丢失事件（取决于 `onBufferOverflow` 策略）。
- `Channel` 提供严格的 FIFO delivery，支持缓冲、挂起或丢弃策略，更适合不能丢失的关键事件。
- 在 MVI 架构中，`SharedFlow` 是 Effect 的主流选择，因为它与 `repeatOnLifecycle` 的集成更自然。

### 四、UI 层 Flow 收集策略

1. **`lifecycleScope.launch { flow.collect { ... } }`**：
   - 危险！应用进入后台后，收集器仍继续运行，浪费 CPU 并可能导致泄漏。

2. **`launchWhenStarted { flow.collect { ... } }`**：
   - 生命周期低于 STARTED 时挂起收集协程，但上游生产者（如 `callbackFlow`）可能继续运行并缓冲值。
   - Google 已标记为废弃（deprecated），不推荐在新代码中使用。

3. **`repeatOnLifecycle(Lifecycle.State.STARTED)`**：
   - 每次生命周期进入 STARTED 时启动一个新的协程块收集 flow。
   - 生命周期低于 STARTED 时取消该协程块（及其上游订阅）。
   - 这是 XML-based UI 中收集 StateFlow 的推荐方式。

4. **`flowWithLifecycle(lifecycle, Lifecycle.State.STARTED)`**：
   - 将冷流转换为生命周期感知的流，适合一次性收集场景（如单次网络请求）。
   - 与 `repeatOnLifecycle` 的区别：它不会取消并重启，而是在生命周期不活跃时挂起上游。

5. **`distinctUntilChanged()`**：
   - 当 StateFlow 的 State 是一个大对象时，通过 `map { ... }.distinctUntilChanged()` 提取派生属性，避免不必要的 UI 更新或重组。

## 源码分析

### LiveData.observe()（逐行解读）

```java
@MainThread
public void observe(@NonNull LifecycleOwner owner, @NonNull Observer<? super T> observer) {
    if (owner.getLifecycle().getCurrentState() == DESTROYED) {
        return;
    }
    LifecycleBoundObserver wrapper = new LifecycleBoundObserver(owner, observer);
    ...
    owner.getLifecycle().addObserver(wrapper);
}
```
- 若 `LifecycleOwner` 已处于 `DESTROYED` 状态，直接返回，避免向已销毁的组件注册观察者。
- `LifecycleBoundObserver` 实现了 `LifecycleEventObserver`，在 `ON_DESTROY` 时自动调用 `removeObserver()`。
- 这是 LiveData 防泄漏的核心机制。

### StateFlow.value（逐行解读）

```kotlin
override val value: T
    get() = _state.value

override suspend fun collect(collector: FlowCollector<T>): Nothing {
    // registers collector, replays current value immediately
}
```
- `value` 是同步读取的，不依赖协程。
- `collect()` 内部维护一个订阅者列表，新订阅者加入时会立即收到当前值的回放。
- 通过 `sequence` 号（volatile long）实现无锁的状态检测：订阅者通过自旋读取 `sequence` 来发现新值，无需加锁。

### repeatOnLifecycle（逐行解读）

```kotlin
lifecycleScope.launch {
    repeatOnLifecycle(Lifecycle.State.STARTED) {
        viewModel.uiState.collect { ... }
    }
}
```
- `repeatOnLifecycle` 安装了一个 `LifecycleEventObserver`。
- 当生命周期进入 `STARTED` 时，启动一个新的协程执行块。
- 当生命周期低于 `STARTED` 时，取消该协程块（及其子 Job）。
- 与 `launchWhenStarted` 的关键区别：`repeatOnLifecycle` 是 **cancel + restart**，而 `launchWhenStarted` 是 **suspend**。cancel 能真正断开上游订阅，避免后台继续生产数据。

## 最佳实践

1. **用 `StateFlow` 表示 UI 状态，用 `SharedFlow` 或 `Channel` 表示一次性事件**。不要让 `StateFlow` 承载导航事件，否则配置变更后会重复触发。
2. **在 Fragments/Activities 中用 `repeatOnLifecycle(Lifecycle.State.STARTED)` 收集 StateFlow**，避免应用在后台时继续收集。
3. **对大型 State 对象使用 `distinctUntilChanged()` 提取派生属性**，减少不必要的视图更新或 Compose 重组。
4. **在 Fragment 中始终使用 `viewLifecycleOwner.lifecycleScope` 而非 `lifecycleScope`**。`viewLifecycleOwner` 的 scope 在 `onDestroyView` 时结束，能避免返回栈导航中的重复收集和泄漏。
5. **Repository 层的共享流使用 `SharingStarted.WhileSubscribed(stopTimeoutMillis = 5000)`**，在配置变更期间保持上游活跃，避免不必要的重启成本。

## 常见坑点

1. **直接使用 `lifecycleScope.launch { flow.collect { ... } }` 没有生命周期边界**：应用进入后台后，收集器仍继续运行，浪费资源并可能泄漏。
2. **用 `StateFlow` 传递一次性事件**：配置变更后新订阅者会再次收到旧事件，导致重复导航、重复 Toast。
3. **忘记 `asStateFlow()` / `asSharedFlow()`**：将 `MutableStateFlow` 或 `MutableSharedFlow` 直接暴露给 UI 层，破坏了封装性。
4. **在 Fragment 的 `onCreateView` 中使用 `lifecycleScope` 而非 `viewLifecycleOwner.lifecycleScope`**：当 Fragment 在返回栈中被重建视图时，旧的收集器可能仍在运行，导致重复订阅或状态不一致。
5. **将 `viewModelScope` 传入 Repository 的 `stateIn`**：Repository 应该是应用级或更长生命周期的，若用 `viewModelScope` 共享流，当屏幕销毁时 Repository 的流也会被取消，破坏其他屏幕的数据共享。

## 知识延伸

- **Compose 中的 `collectAsState()` 与 `collectAsStateWithLifecycle()`**：
  - `collectAsState()` 会持续收集 flow，即使 Composable 不再显示（如被导航到其他页面）。
  - `collectAsStateWithLifecycle()`（需添加 `androidx.lifecycle:lifecycle-runtime-compose` 依赖）会根据生命周期自动暂停和恢复收集，是生产环境的推荐做法。

- **Flow 的 `callbackFlow` 与生命周期**：
  - `callbackFlow` 通常需要注册和注销回调（如传感器、位置服务）。
  - 配合 `repeatOnLifecycle` 使用时，应在 `awaitClose { ... }` 中执行注销逻辑，确保协程取消时资源被释放。

- **LiveData 的 Transformations 与 Flow 操作符的映射**：
  - `Transformations.map()` → `Flow.map()`
  - `Transformations.switchMap()` → `Flow.flatMapLatest()`
  - `MediatorLiveData` → `combine()` 或 `merge()`
  - Flow 的操作符远比 LiveData 丰富，且支持背压、错误处理、并发控制等高级场景。

- **遗留项目中的 LiveData 迁移策略**：
  - 新屏幕优先使用 StateFlow。
  - 已有 LiveData 的屏幕，若正在大规模重构，可一并迁移；若运行稳定，无需为迁移而迁移。
  - 跨模块边界（如 Java 模块与 Kotlin 模块之间）可用 `liveData { emitSource(flow.asLiveData()) }` 做桥接。
