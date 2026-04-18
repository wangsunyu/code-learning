# 第二十三天 作业批改标准

## 评分维度（满分 100）

| 维度 | 权重 | 评分标准 |
|------|------|----------|
| 源码阅读 | 15% | 准确解释 `clear()` 为 `final` 的原因，能结合 `mBagOfTags` 说明；正确回答并发修改问题。 |
| SavedStateHandle 设计 | 20% | 正确使用 `SavedStateHandle.getLiveData()` 或 `getStateFlow()`，存储轻量状态，解释 Bundle 大小限制准确。 |
| Factory 实现 | 20% | 正确继承 `AbstractSavedStateViewModelFactory`，`create()` 方法完整，能追踪框架传递 Bundle 的调用链。 |
| 作用域分析 | 15% | 能区分 Activity 作用域与 Fragment 作用域的清除时机，解释复用/新建逻辑正确。 |
| 生命周期边界 | 15% | 调用链完整（至少 5 步），`isChangingConfigurations()` 解释正确，自定义保留对象行为分析到位。 |
| 场景思考 | 15% | `navGraphViewModels()` 作用域解释正确，能给出避免内存泄漏的具体建议。 |

## 逐题讲解

### 练习 1：源码阅读

**参考答案：**

1. `ViewModel.clear()` 被声明为 `final` 是因为 AndroidX 必须保证在子类钩子 `onCleared()` 运行之前，先关闭 `mBagOfTags` 中所有的 `Closeable` 对象。如果子类覆盖了 `clear()`，可能会跳过 `mBagOfTags` 的关闭循环，导致协程作用域、文件描述符等资源泄漏。
2. `onCleared()` 是 `protected` 的，专门留给子类重写以执行自定义清理逻辑。框架通过 `final` 的 `clear()` 确保清理顺序不可被篡改：先关闭 `mBagOfTags`，再调用 `onCleared()`。
3. `ViewModelStore.clear()` 在遍历其内部的 `HashMap` 时，不会抛出并发修改异常。原因是在调用 `clear()` 时，`ViewModelStore` 已经被其 owner（如 Activity）独占，不存在其他线程同时修改该 map。`ViewModelStore.clear()` 的调用发生在主线程的 `ON_DESTROY` 回调中。

**核心思路分析：**
`clear()` 为 `final` 是 AndroidX 设计上的一个安全护栏。`mBagOfTags` 是 ViewModel 2.3+ 引入的现代化资源管理机制，允许开发者将 `Closeable` 对象（如 `CoroutineScope`）与 ViewModel 生命周期绑定。

**常见错误提醒：**
- 认为 `clear()` 为 `final` 是为了防止子类完全不能清理，实际上是为了保证清理顺序。
- 未提及 `mBagOfTags` 的自动关闭机制。
- 误以为 `ViewModelStore.clear()` 使用了 `ConcurrentHashMap` 或同步机制来避免并发修改，实际上是因为调用时机保证了单线程访问。

### 练习 2：SavedStateHandle 设计

**参考答案骨架：**

```kotlin
class SearchViewModel(private val savedStateHandle: SavedStateHandle) : ViewModel() {
    companion object {
        private const val KEY_QUERY = "search_query"
        private const val KEY_SCROLL = "scroll_index"
    }

    val query: StateFlow<String> = savedStateHandle.getStateFlow(KEY_QUERY, "")

    fun setQuery(query: String) {
        savedStateHandle[KEY_QUERY] = query
    }

    fun setScrollIndex(index: Int) {
        savedStateHandle[KEY_SCROLL] = index
    }
}
```

**为什么不能存 500 条搜索结果：**
- `SavedStateHandle` 的底层是 `Bundle`，而 `Bundle` 在 `onSaveInstanceState()` 时会被序列化为 Parcel。
- Android 的 Binder 事务有大小限制（通常为 ~1MB，但建议远低于此）。500 条搜索结果可能包含大量字符串和对象，极易超出该限制，导致 `TransactionTooLargeException` 崩溃。
- 大量数据应在进程恢复后从 Repository 重新获取，而不是通过 `SavedStateHandle` 传递。

**核心思路分析：**
`SavedStateHandle` 是进程死亡恢复的轻量桥梁，不是通用数据容器。它的设计初衷是保存“UI 的瞬时状态”（如输入框内容、滚动位置、当前页码），而不是业务数据。

**常见错误提醒：**
- 将搜索结果列表存入 `SavedStateHandle`，忽略了 Bundle 的大小限制。
- 未使用 `getStateFlow()` / `getLiveData()`，而是手动在 ViewModel 中维护一个独立的 StateFlow，导致进程恢复后状态不一致。
- 认为 `SavedStateHandle` 能 survive 用户手动杀进程，实际上它只能 survive 系统发起的进程死亡。

### 练习 3：Factory 实现

**参考答案骨架：**

```kotlin
class UserViewModelFactory(
    private val repository: UserRepository,
    owner: SavedStateRegistryOwner,
    defaultArgs: Bundle? = null
) : AbstractSavedStateViewModelFactory(owner, defaultArgs) {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(
        key: String,
        modelClass: Class<T>,
        handle: SavedStateHandle
    ): T {
        if (modelClass.isAssignableFrom(UserProfileViewModel::class.java)) {
            return UserProfileViewModel(repository, handle) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}

// Activity 中获取
val factory = UserViewModelFactory(repository, this)
val viewModel = ViewModelProvider(this, factory).get(UserProfileViewModel::class.java)
```

**框架传递 Bundle 的调用链：**
1. `ComponentActivity` 初始化时创建 `SavedStateRegistryController`。
2. `SavedStateRegistryController.performRestore()` 从 `onCreate(savedInstanceState)` 的 bundle 中恢复 `SavedStateRegistry` 的状态。
3. 当通过 `ViewModelProvider` 请求 ViewModel 时，`SavedStateViewModelFactory` 被调用。
4. `SavedStateViewModelFactory` 从 `SavedStateRegistry` 中提取与该 ViewModel key 对应的 bundle 片段。
5. 该 bundle 片段被包装为 `SavedStateHandle`，通过 `create(key, modelClass, handle)` 传递给自定义工厂。

**核心思路分析：**
`AbstractSavedStateViewModelFactory` 的核心价值在于将进程恢复状态与 ViewModel 的创建解耦。开发者只需在 `create()` 方法中接收 `SavedStateHandle`，无需关心 Bundle 的提取和恢复细节。

**常见错误提醒：**
- 工厂未继承 `AbstractSavedStateViewModelFactory`，导致无法接收 `SavedStateHandle`。
- 在 Activity 中直接用 `new UserProfileViewModel(...)` 创建实例，破坏了配置变更保留和工厂注入。
- 未说明 `SavedStateRegistry` 在调用链中的作用。

### 练习 4：作用域分析

**参考答案：**

Fragment A（共享 Activity 作用域）：
```kotlin
val sharedViewModel: SharedViewModel by activityViewModels()
// 或 Java: new ViewModelProvider(requireActivity()).get(SharedViewModel.class)
```

Fragment B（独立 Fragment 作用域）：
```kotlin
val independentViewModel: IndependentViewModel by viewModels()
// 或 Java: new ViewModelProvider(this).get(IndependentViewModel.class)
```

- **Fragment A 的 ViewModel**：存活到宿主 Activity 真正销毁（用户按返回键或系统回收）。
- **Fragment B 的 ViewModel**：存活到该 Fragment 实例被销毁（如从 ViewPager 中移除、返回栈弹出）。
- **Fragment B 重新创建后**：其独立 ViewModel 是全新的。因为旧的 Fragment 实例已被销毁，其 `ViewModelStore` 也被清除，新 Fragment 会创建新的 `ViewModelStore` 和新的 ViewModel 实例。

**核心思路分析：**
`viewModels()` 和 `activityViewModels()` 是 Kotlin 的属性委托语法糖，底层分别对应 `ViewModelProvider(this)` 和 `ViewModelProvider(requireActivity())`。理解这一点对于正确选择作用域至关重要。

**常见错误提醒：**
- 认为 Fragment B 重新创建后会复用之前的独立 ViewModel，忽略了 Fragment 作用域的清除机制。
- 混淆 `requireActivity()` 与 `this` 的作用域，导致不必要的内存保留或状态共享失败。

### 练习 5：生命周期边界

**参考答案（5 步调用序列）：**

1. 用户按返回键 → `Activity.finish()` 被调用。
2. `Activity.onDestroy()` 触发。
3. `LifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)` 通知所有观察者。
4. `ComponentActivity` 内部的 `LifecycleEventObserver.onStateChanged()` 收到事件，检查 `!isChangingConfigurations()` 为 true，调用 `getViewModelStore().clear()`。
5. `ViewModelStore.clear()` 遍历其 map，对每个 ViewModel 调用 `clear()`，最终触发 `onCleared()`。

`isChangingConfigurations()` 在此场景下返回 **false**，因为 Activity 是正常结束而非配置变更。这确保了 ViewModelStore 会被清除，资源得到释放。

**自定义保留对象：**
- 通过 `onRetainNonConfigurationInstance()` 自定义保留的对象，只在配置变更时由框架传递给新 Activity 实例。
- 按返回键时，`isChangingConfigurations()` 为 false，框架不会调用 `onRetainNonConfigurationInstance()`，因此这些对象不会被保留。

**核心思路分析：**
`onRetainNonConfigurationInstance()` 是 ViewModel 存活机制的低层实现。理解它的调用时机，有助于区分配置变更保留与正常销毁。

**常见错误提醒：**
- 调用序列中遗漏 `LifecycleRegistry` 或 `LifecycleEventObserver`。
- 认为自定义保留对象在按返回键时也会被保留，混淆了配置变更与正常销毁的边界。

### 练习 6：场景思考题

**参考答案要点：**

1. `navGraphViewModels()` 获取的 ViewModel，其作用域是 `NavBackStackEntry`（即该 Navigation Graph 的返回栈入口）。只要该 Graph 在返回栈中，ViewModel 就会存活。
2. 如果用户在标签 A 中深入多级页面，然后切换到标签 B（假设使用底部导航栏的 `setupWithNavController`），标签 A 的 Graph 通常仍保留在返回栈中（取决于是否启用 `restoreState` 和 `saveState`）。因此，标签 A 的 `navGraphViewModels()` 通常会存活。
3. 避免内存泄漏的建议：
   - **按需选择作用域**：仅在真正需要跨页面共享状态时使用 `navGraphViewModels()` 或 Activity 作用域。单个页面的状态应使用 Fragment 作用域。
   - **在 `onCleared()` 中清理大对象**：若共享 ViewModel 中持有大缓存（如图片缓存、大量列表数据），应在 `onCleared()` 中及时释放。
   - **避免在 ViewModel 中持有 View 或 Context**：这是所有作用域下的通用原则。

**核心思路分析：**
`navGraphViewModels()` 是 Navigation Component 提供的强大工具，但它扩展了 ViewModel 的生命周期。过度使用会导致状态在内存中长时间驻留，增加泄漏风险。

**常见错误提醒：**
- 认为 `navGraphViewModels()` 的作用域是 Activity，实际上是 `NavBackStackEntry`。
- 在所有页面都使用 `navGraphViewModels()`，导致大量无意义的状态共享和内存占用。
- 未在 `onCleared()` 中清理资源，认为垃圾回收会自动处理。
