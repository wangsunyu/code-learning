# 第二十二天 课后练习

## 1. 架构对比：MVP 的内存泄漏场景

列出三种在 MVP 中可能发生的具体内存泄漏场景，并说明为什么在 MVVM 中这些泄漏不可能发生。对每一种场景，引用 Android 源码中的具体类（如 `LifecycleBoundObserver`、`ViewModelStore`）解释其防护机制。

## 2. 源码阅读：从 Activity.onDestroy() 到 ViewModel.onCleared()

打开 `androidx.lifecycle.ViewModelStore` 和 `ComponentActivity` 源码，追踪从 `Activity.onDestroy()` 到 `ViewModel.onCleared()` 的精确调用路径。写出包含类名和方法名的 5 步调用序列，并解释 `isChangingConfigurations()` 在其中的作用。

## 3. 设计决策：打车应用的行程页面

假设你带领一个 15 人的团队开发打车应用。行程页面（Trip Screen）包含 12 个相互依赖的 UI 状态：司机位置、路线、动态价格、支付方式、优惠券、订单状态、预计到达时间、聊天未读数、安全模式、拼车乘客信息、车辆型号、评分弹窗。

- 你会选择 MVVM 还是 MVI？请用不超过 300 字说明理由。
- 用 Java 或 Kotlin 草拟该页面的 `TripUiState` 类结构。
- 如果选择 MVI，请定义至少 3 个核心 Event；如果选择 MVVM，请说明你会如何组织这些状态以避免局部更新 bug。

## 4. 重构挑战：从 800 行 Activity 迁移到 MVVM

你接手了一个遗留 Activity，包含 800 行混合的视图操作和业务逻辑。业务方要求不能停版（no feature freeze）。请给出增量迁移方案：

- 第一步创建哪些类？
- 如何逐步将逻辑从 Activity 移出？
- 每个 PR 应保证什么？
- 如果 Activity 中使用了 `onSaveInstanceState` 保存表单数据，迁移后这些数据应由谁负责？

## 5. 场景思考题：MVI 的 Effect 与 SharedFlow

在 MVI 架构中，某些副作用（如导航、Toast、Snackbar）不适合放入 State，因为它们是“一次性事件”。请回答：

- 为什么 `StateFlow` 不适合承载一次性事件？
- 你会使用 `SharedFlow` 还是 `Channel` 来传递 Effect？两者在背压（backpressure）和重放（replay）行为上有什么区别？
- 在 Compose 中，如何安全地收集 Effect 以避免在重组时重复触发？

## 6. 设计分析：LoaderManager 为何被废弃

解释为什么 Google 用 ViewModel + LiveData 替代了 `LoaderManager`。请引用 `LoaderManagerImpl`（platform 或 AndroidX）源码，指出其生命周期回调的复杂性，以及 ViewModel 消除了哪些痛点。
