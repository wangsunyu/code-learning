# 第二十三天：ViewModel 源码分析、SavedStateHandle、生命周期感知设计

## 学习目标

1. 阅读 AndroidX ViewModel 源码，深入理解 ViewModel 实例如何在配置变更中存活，以及 `ViewModelStore` 的管理机制。
2. 掌握 `SavedStateHandle` 作为 `onSaveInstanceState` 与响应式 UI 状态桥梁的使用方法，能够在 ViewModel 中安全地持久化轻量状态。
3. 理解工厂模式（`ViewModelProvider.Factory`、`AbstractSavedStateViewModelFactory`）的演进，掌握构造函数注入的最佳实践。
4. 识别生命周期边界情况：`onCleared`、进程死亡、返回栈移除、多返回栈 Navigation，并能够设计相应的容错方案。
5. 建立 ViewModel 作用域选型的方法论，能够根据业务需求选择 Activity 作用域、Fragment 作用域或 Navigation Graph 作用域。

## 核心概念

### 一、ViewModelStoreOwner 与作用域

`ViewModelStoreOwner` 是 ViewModel 作用域的抽象，其实现者包括 `ComponentActivity`、`Fragment`、`NavBackStackEntry` 等。每个 `ViewModelStoreOwner` 拥有一个 `ViewModelStore`，而 `ViewModelStore` 本质上是一个 `HashMap<String, ViewModel>`，key 是由 ViewModel 类的 canonical name 推导出的确定性字符串。

因为 `ViewModelStore` 本身在配置变更时被框架保留（通过 `getLastNonConfigurationInstance()` 或 retained fragment），所以同一个 ViewModel 实例在旋转屏幕后仍然可用。这是 ViewModel 相比 MVP Presenter 的最大优势：无需任何 hack 即可 survive 配置变更。

### 二、SavedStateHandle 的内部机制

`SavedStateHandle` 包装了一个 `Bundle`，并对外暴露为 `LiveData` 或 `StateFlow`。当进程被系统杀死并恢复时，框架会将保存的 bundle 传递给 `SavedStateViewModelFactory`，后者将 `SavedStateHandle` 注入到 ViewModel 的构造方法中。

这一过程的关键参与者：
- `SavedStateRegistry`：负责收集和恢复所有参与者的 saved state。
- `SavedStateHandleController`：在工厂中创建，将 `SavedStateHandle` 注册到 `SavedStateRegistry`。
- `SavedStateViewModelFactory`：在创建 ViewModel 时，将 `SavedStateHandle` 作为参数传入。

`SavedStateHandle` 的设计原则：
- **只存轻量数据**：字符串、整数、布尔值、小列表。绝不存 Bitmap、大对象、LiveData 实例。
- **进程死亡恢复**：`SavedStateHandle` 能 survive 系统发起的进程死亡，但不能 survive 用户手动滑动杀死（swipe kill）。

### 三、Factory 的演进与构造函数注入

- `ViewModelProvider.Factory`：最基础的工厂接口，只提供 `create(Class<T>)`。
- `AbstractSavedStateViewModelFactory`：扩展了基础工厂，增加了 `SavedStateHandle` 和 `SavedStateRegistryOwner` 的 bundle，适合需要进程死亡恢复的 ViewModel。
- `CreationExtras`（AndroidX 2.5+）：允许在不继承工厂的情况下，通过 key-value 传递自定义依赖，减少了样板代码。

构造函数注入相比字段注入的优势：
- **依赖明确**：所有依赖都在构造方法签名中可见，便于阅读和维护。
- **可测试性高**：单元测试时可以直接传入 mock 对象，无需反射设置字段。
- **不可变引用**：依赖可以用 `final` / `val` 声明，避免运行时被意外替换。

### 四、生命周期边界情况

1. **onCleared**：只在 `ViewModelStoreOwner` 真正销毁时调用（非配置变更）。适合取消协程、关闭文件描述符、注销监听器。
2. **进程死亡**：ViewModel 本身不 survive 进程死亡。必须通过 `SavedStateHandle` 或 `onSaveInstanceState` 恢复轻量状态；大量数据应从 Repository 重新获取。
3. **返回栈移除**：当 Fragment 从返回栈中移除时，其 `ViewModelStore` 被清除，`onCleared()` 被调用。若 ViewModel 被 Activity 作用域共享，则不会触发。
4. **多返回栈 Navigation**：Navigation Component 的多个返回栈可能共享同一个 `NavBackStackEntry` 作为 `ViewModelStoreOwner`。理解这一点对于避免状态泄漏至关重要。

## 源码分析

### ViewModelProvider.java（逐行解读）

```java
public <T extends ViewModel> T get(@NonNull Class<T> modelClass) {
    String canonicalName = modelClass.getCanonicalName();
    if (canonicalName == null) {
        throw new IllegalArgumentException("Local and anonymous classes can not be ViewModels");
    }
    return get(DEFAULT_KEY + ":" + canonicalName, modelClass);
}
```
- `getCanonicalName()` 返回类的完全限定名（如 `com.example.MyViewModel`）。
- 匿名内部类和局部类的 `getCanonicalName()` 返回 null，因此不能作为 ViewModel。
- key 的格式为 `androidx.lifecycle.ViewModelProvider.DefaultKey:com.example.MyViewModel`，确保同一类在同一 `ViewModelStore` 中只有一个实例。

### ComponentActivity 的 ViewModelStore 保留（逐行解读）

```java
@NonNull
@Override
public ViewModelStore getViewModelStore() {
    if (getApplication() == null) {
        throw new IllegalStateException(...);
    }
    if (mViewModelStore == null) {
        NonConfigurationInstances nc =
            (NonConfigurationInstances) getLastNonConfigurationInstance();
        if (nc != null) {
            mViewModelStore = nc.viewModelStore;
        }
        if (mViewModelStore == null) {
            mViewModelStore = new ViewModelStore();
        }
    }
    return mViewModelStore;
}
```
- `getLastNonConfigurationInstance()` 是 Android 框架提供的保留机制，用于在配置变更时传递对象。
- 若 `nc` 不为 null，说明这是配置变更后的重建，直接复用之前的 `ViewModelStore`。
- 若 `nc` 为 null，说明是首次创建，新建 `ViewModelStore`。

### SavedStateHandleController（逐行解读）

在 `SavedStateViewModelFactory` 内部：
```java
SavedStateHandleController controller = SavedStateHandleController.create(
    savedStateRegistry, key, defaultArgs
);
```
- `controller` 将 `SavedStateHandle` 注册到 `SavedStateRegistry`。
- 当 `onSaveInstanceState()` 被调用时，`SavedStateRegistry` 会遍历所有注册者，将它们的 state 合并到最终的 Bundle 中。
- 进程恢复后，`SavedStateRegistry` 从恢复的 Bundle 中提取对应 key 的数据，重新构建 `SavedStateHandle`。

## 最佳实践

1. **始终使用工厂或 `CreationExtras` 注入依赖**：不要直接在 Activity 中用 `new MyViewModel()` 实例化，这会破坏配置变更保留和可测试性。
2. **`SavedStateHandle` 只存轻量数据**：字符串、整数、小列表。大对象应从 Repository 重新获取。
3. **在 `onCleared()` 中清理资源**：取消协程、关闭数据库连接、注销广播接收器。不要依赖垃圾回收来释放资源。
4. **根据需求选择正确的作用域**：
   - 单个 Fragment 的状态 → Fragment 作用域。
   - 多个 Fragment 共享的状态 → Activity 作用域或 `navGraphViewModels`。
   - 全局状态 → Application 作用域（自定义 `ViewModelProvider` 以 Application 为 owner）。
5. **避免在 ViewModel 中持有 View 或 Context**：若需要 Context，使用 `AndroidViewModel`（持有 ApplicationContext）或通过接口注入。

## 常见坑点

1. **匿名内部类作为 ViewModel**：`ViewModelProvider` 会抛出 `IllegalArgumentException`，因为匿名类的 `getCanonicalName()` 返回 null。
2. **ViewModel 作用域过大导致内存泄漏**：一个 Activity 作用域的 ViewModel 若持有大缓存，会在所有 Fragment 存活期间占用内存。应尽早缩小作用域。
3. **`SavedStateHandle` 中存 LiveData**：存入 LiveData 实例本身不会 survive 进程死亡，只有显式 `set()` 的值才会被保存。
4. **工厂不匹配**：ViewModel 构造方法需要 `SavedStateHandle`，但使用的是普通 `ViewModelProvider.Factory`，会在运行时抛出实例化异常。
5. **混淆配置变更与进程死亡**：ViewModel 能 survive 旋转屏幕，但不能 survive 系统杀进程。任何必须在进程死后恢复的数据，必须通过 `SavedStateHandle` 或持久化存储保存。

## 知识延伸

- **Hilt 与 ViewModel 的集成**：Hilt 的 `@HiltViewModel` 和 `@Inject` 构造函数自动处理了工厂创建和依赖注入，无需手动编写 `AbstractSavedStateViewModelFactory`。Hilt 还会自动提供 `SavedStateHandle`。
- **Compose 中的 `viewModel()` 函数**：`androidx.lifecycle.viewmodel.compose.viewModel()` 简化了 Compose 中 ViewModel 的获取。它自动处理作用域和工厂，是 Compose 项目的标准做法。
- **Navigation 的 `navGraphViewModels`**：当多个 Fragment 属于同一个 Navigation Graph 时，可以使用 `by navGraphViewModels(R.id.my_graph)` 共享 ViewModel。这在多步骤表单、向导流程中非常有用。
- **ViewModel 的 `setTagIfAbsent` 与 `Closeable` 支持**：AndroidX 2.3+ 的 ViewModel 支持在 `mBagOfTags` 中存放 `Closeable` 对象，`onCleared()` 会自动关闭它们。这是替代手动 `onCleared()` 清理的现代化方式。
