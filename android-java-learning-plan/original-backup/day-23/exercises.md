# 第二十三天 课后练习

## 1. 源码阅读：ViewModel.clear() 为什么是 final

打开 `ViewModel.java` 和 `ViewModelStore.java` 源码，回答：

- 为什么 `ViewModel.clear()` 被声明为 `final`，而 `onCleared()` 是 `protected`？
- 如果子类覆盖了 `clear()`，可能会跳过哪些关键清理步骤？请结合 `mBagOfTags` 的关闭循环说明。
- `ViewModelStore.clear()` 在遍历 ViewModel 时，是否会因为并发修改而抛出异常？为什么？

## 2. 设计题：SavedStateHandle 的搜索状态恢复

你需要在 ViewModel 中保存用户的搜索查询和滚动位置，使其在进程死亡后能够恢复。请编写一个 Java 或 Kotlin 的 ViewModel：

- 通过构造方法接收 `SavedStateHandle`。
- 将查询字符串暴露为 `LiveData<String>` 或 `StateFlow<String>`。
- 提供方法更新查询和滚动位置。
- 解释：为什么不能将 500 条搜索结果列表存入 `SavedStateHandle`？请说明 Bundle 的大小限制和 binder transaction 的风险。

## 3. 编码实践：自定义 AbstractSavedStateViewModelFactory

实现一个自定义的 `AbstractSavedStateViewModelFactory`（Java 或 Kotlin），创建一个需要 `UserRepository` 和 `SavedStateHandle` 的 ViewModel。要求：

- 工厂接收 `SavedStateRegistryOwner` 和 `UserRepository`。
- `create()` 方法正确传递 `SavedStateHandle` 给 ViewModel。
- 在 Activity 中展示如何获取该 ViewModel。
- 解释：框架是如何将 owner 的 Bundle 传递给你的工厂的？请追踪 `SavedStateViewModelFactory` 的调用链。

## 4. 作用域分析：ViewPager2 中的 Fragment 共享 ViewModel

一个 ViewPager2 中有两个 Fragment：

- Fragment A 需要与宿主 Activity 共享同一个 ViewModel。
- Fragment B 需要拥有自己独立的 ViewModel 实例。

请用 Kotlin 或 Java 写出获取每个 ViewModel 的精确代码，并解释：

- Fragment A 的 ViewModel 何时会被清除？
- Fragment B 的 ViewModel 何时会被清除？
- 如果 Fragment B 被销毁后重新创建，它的独立 ViewModel 是全新的还是复用的？为什么？

## 5. 生命周期边界：用户按返回键时的完整调用链

当用户按下返回键且 Activity 正在 finish 时，追踪从 `Activity.onDestroy()` 到 `ViewModel.onCleared()` 的完整调用序列。要求：

- 列出至少 5 个关键步骤，包含类名和方法名。
- 说明 `isChangingConfigurations()` 在此场景下的返回值及其作用。
- 如果 Activity 中使用了 `onRetainNonConfigurationInstance()` 自定义保留对象，这些对象在按返回键时会被保留吗？为什么？

## 6. 场景思考题：多返回栈 Navigation 中的 ViewModel 泄漏

你正在使用 Navigation Component 构建一个多标签应用，每个标签对应一个独立的 Navigation Graph。用户在标签之间切换时，你希望某些数据在返回后仍然保留。请回答：

- 使用 `navGraphViewModels()` 获取的 ViewModel，其作用域是什么？
- 如果用户在标签 A 中深入三级页面，然后切换到标签 B，标签 A 的 `navGraphViewModels()` 会存活吗？
- 如何避免因过度使用 `navGraphViewModels()` 或 Activity 作用域 ViewModel 导致的内存泄漏？请给出至少两条具体建议。
