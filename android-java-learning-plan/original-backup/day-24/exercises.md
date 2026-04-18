# 第二十四天 课后练习

## 1. LiveData 到 StateFlow 迁移

给定一个 `ProfileViewModel` 暴露 `LiveData<Profile>`，请将其重构为暴露 `StateFlow<ProfileUiState>`。要求：

- ViewModel 内部使用 `MutableStateFlow`，对外暴露不可变的 `StateFlow`。
- Fragment 中使用 `repeatOnLifecycle(Lifecycle.State.STARTED)` 收集该 StateFlow。
- 解释：为什么 `launchWhenStarted` 不足以替代 `repeatOnLifecycle`？请从上游背压和协程生命周期两个角度分析。

## 2. SharedFlow 一次性事件

在同一个 `ProfileViewModel` 中，添加一个 `SharedFlow<String>` 用于显示 Snackbar 消息（如"保存成功"）。要求：

- 消息只显示一次，配置变更后不会重复显示。
- 在 Fragment 中收集该 SharedFlow，确保生命周期安全。
- 解释：如果使用 `StateFlow<String>` 来承载这个消息，配置变更后会发生什么？

## 3. Flow 共享与 Repository 设计

一个 `SettingsRepository` 从 DataStore 读取设置，多个 ViewModel 需要订阅同一个设置流。请实现：

- 将 DataStore 的 `Flow<Preferences>` 转换为 `StateFlow<Settings>`。
- 使用 `stateIn(scope, SharingStarted.WhileSubscribed(5000), initialValue)` 共享该流。
- 对比 `WhileSubscribed(5000)`、`Eagerly`、`Lazily` 三种启动策略在"快速旋转屏幕"场景下的行为差异。
- 讨论：`scope` 应该使用 `viewModelScope` 还是应用级 `CoroutineScope`？为什么？

## 4. 源码阅读：repeatOnLifecycle 与 StateFlowImpl

阅读 `RepeatOnLifecycle.kt` 和 `StateFlowImpl.kt` 源码，回答：

- `repeatOnLifecycle` 是如何通过 `LifecycleEventObserver` 实现 cancel + restart 的？请追踪 `ON_START` 和 `ON_STOP` 时的具体逻辑。
- `StateFlow` 为什么要求初始值？`sequence` 号是如何帮助收集器在不加锁的情况下检测新值的？
- `launchWhenStarted` 只是挂起（suspend）收集协程，而 `repeatOnLifecycle` 是取消（cancel）并重启。请解释这两种行为对上游 cold flow（如 `callbackFlow`）的影响差异。

## 5. 设计决策：LiveData 还是 StateFlow？

你的团队正在争论新项目是否应全面迁移到 StateFlow。请写一份不超过 300 字的建议书，涵盖：

- 与遗留 Java 模块的互操作性。
- 生命周期安全性与样板代码量。
- 操作符丰富度（LiveData Transformations vs Flow operators）。
- 什么情况下可以保留 LiveData？

## 6. 场景思考题：Fragment 返回栈中的 Flow 收集

你有一个 Fragment 使用 `viewLifecycleOwner.repeatOnLifecycle` 收集 ViewModel 的 StateFlow。用户导航到详情页后再返回，Fragment 的视图被重建。请回答：

- 使用 `viewLifecycleOwner.lifecycleScope` 与 `lifecycleScope` 收集，行为上有什么区别？
- 如果使用 `lifecycleScope` 收集，返回后会出现什么问题？
- 在 Compose 中，使用 `collectAsState()` 与 `collectAsStateWithLifecycle()` 有什么区别？为什么后者更安全？
