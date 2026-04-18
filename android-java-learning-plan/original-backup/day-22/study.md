# 第二十二天：MVC/MVP/MVVM/MVI 在 Android 中的演进与选型

## 学习目标

1. 理解 Android UI 架构在过去十余年中的演进脉络，从 MVC 到 MVI 的每一次变革背后的驱动力。
2. 能够将每种架构模式映射到具体的 Android 类（Activity、Fragment、ViewModel、Compose），理解各层的职责边界。
3. 从可测试性、内存泄漏风险、背压处理、团队可扩展性四个维度评估各架构的优劣。
4. 通过阅读 AndroidX 源码，理解 ViewModel 为何被引入以替代 Presenter 的保留（retention）hack。
5. 能够在实际项目中为不同复杂度的屏幕选择合适的架构模式，避免过度工程或架构不足。

## 核心概念

### 一、MVC 在 Android 中的实践与问题

在 Android 早期工具包中，Activity 天然地同时承担了 View 和 Controller 的角色：
- **Model**：通常是 POJO、Cursor 或简单的数据类。
- **View**：XML 布局 + Activity 中的视图操作代码。
- **Controller**：Activity 中的业务逻辑、生命周期回调、事件处理。

这种模式的致命问题在于 **紧耦合**：`android.*` 类（如 `Context`、`Resources`、`View`）渗透到了控制器逻辑中，导致单元测试几乎不可能。任何业务逻辑的修改都可能需要改动 Activity，违背了单一职责原则。

### 二、MVP 的引入与局限

MVP 将控制器拆分为 **Presenter** 和 **被动的 View 接口（View Interface）**：
- **Presenter**：纯 Java/Kotlin 类，包含业务逻辑，通过 View 接口回调更新 UI。
- **View Interface**：定义 UI 更新方法（如 `showLoading()`、`showData()`）。
- **View 实现**：Activity / Fragment 实现 View 接口，负责具体的视图操作。

MVP 的进步在于将业务逻辑从 Android 框架中剥离，提升了可测试性。但它引入了新的问题：
- **内存泄漏风险**：Presenter 通常持有 View 接口的强引用。当配置变更（如旋转屏幕）发生时，旧的 Activity 被销毁，但 Presenter 若未被释放，会导致 Activity 泄漏。
- **Presenter 保留的 hack**：开发者使用 `LoaderManager` 或 retained fragment 让 Presenter 存活过配置变更，但代码冗长、生命周期边界情况多。
- ** boilerplate 过多**：每个屏幕都需要定义 View 接口、Presenter 类、契约接口（Contract），团队规模扩大后维护成本高。

### 三、MVVM 与 Jetpack 的崛起

Jetpack ViewModel（Android Architecture Components）是 MVVM 在 Android 上的官方实现：
- **ViewModel**： survives 配置变更，通过 `ViewModelStore` 实现保留。纯 Kotlin/Java 类，不包含 Android 框架依赖（理想情况下）。
- **LiveData / StateFlow**：生命周期感知的可观察数据流，View（Fragment/Activity）通过 `observe()` 或 `collect()` 订阅。
- **View**：负责绑定数据到视图，逻辑极度简化。

MVVM 相比 MVP 的核心优势：
- **无泄漏风险**：ViewModel 不持有 View 的引用，View 通过观察数据流被动更新。
- **自动生命周期管理**：LiveData / `repeatOnLifecycle` 自动处理订阅与取消。
- **配置变更 survivor**：ViewModel 天然存活过旋转屏幕，无需 retained fragment 等 hack。

### 四、MVI 与单向数据流

MVI（Model-View-Intent）强制 **单向数据流（UDF, Unidirectional Data Flow）**：
```
State -> UI -> Event -> Reducer -> New State -> UI -> ...
```

核心特点：
- **单一不可变状态（Single Immutable State）**：整个 UI 的状态被封装为一个数据类（如 `TripUiState`）。
- **纯函数 Reducer**：给定当前 State 和一个 Event，返回新的 State，无副作用。
- **消除局部更新与竞态**：因为 State 是单一的、原子的，不会出现多个 LiveData 并发更新导致的 UI 不一致。

MVI 的代价：
- **boilerplate 增加**：需要定义 State、Event、Effect、Reducer，简单屏幕可能显得过度。
- **大对象的频繁拷贝**：若 State 包含大量字段，每次小更新都需要 `copy()` 整个对象，可能带来轻微性能开销（通常可忽略）。

实际工程中，很多团队采用 **MVVM + UDF 的混合模式**：用 ViewModel + StateFlow 管理单一状态类，但不引入完整的 MVI 框架（如 Redux、Orbit）。

## 源码分析

### ViewModelStore 与配置变更保留（逐行解读）

`ViewModelStore`（androidx.lifecycle）是一个简单的 `HashMap<String, ViewModel>`。当 Activity 被重建时，框架保留 non-configuration instance holder 并重新注入同一个 store。

```java
// ComponentActivity.java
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
- `getLastNonConfigurationInstance()` 是 Android 框架提供的钩子，用于在配置变更时保留对象。
- 若 `nc` 不为 null，说明 Activity 是被重建的，直接复用之前的 `ViewModelStore`。
- 若 `nc` 为 null（首次创建），则新建 `ViewModelStore`。

```java
getLifecycle().addObserver(new LifecycleEventObserver() {
    @Override
    public void onStateChanged(@NonNull LifecycleOwner source, @NonNull Lifecycle.Event event) {
        if (event == Lifecycle.Event.ON_DESTROY) {
            if (!isChangingConfigurations()) {
                getViewModelStore().clear();
            }
        }
    }
});
```
- `isChangingConfigurations()` 是关键守卫条件。当用户旋转屏幕时，该值为 true，ViewModelStore 不会被清除；当用户按返回键或系统回收进程时，该值为 false，ViewModelStore 被清除，触发 `ViewModel.onCleared()`。

### 为什么 MVP 容易泄漏

MVP 中，Presenter 通常通过构造方法或 setter 持有 View 接口的引用：
```java
public class LoginPresenter {
    private LoginView view;
    public void attachView(LoginView view) { this.view = view; }
}
```
当 Activity 因配置变更被销毁时，若 Presenter 未被释放（如被 retained fragment 持有），旧的 Activity 实例无法被 GC 回收，导致内存泄漏。

MVVM 解决了这个问题，因为 ViewModel 从不直接持有 View。View 通过 `observe()` 订阅 LiveData，LiveData 内部使用 `LifecycleBoundObserver`，在 `ON_DESTROY` 时自动移除订阅。

## 最佳实践

1. **大多数屏幕优先使用 MVVM**：MVVM 在简洁性、可测试性、生命周期安全之间取得了最佳平衡，是 Android 官方推荐的主流架构。
2. **复杂状态机屏幕使用 MVI 或 MVVM+UDF**：如 checkout 流程、onboarding 引导页、实时对战页面，这些场景状态多且相互依赖，单一状态类能显著降低 bug 率。
3. **ViewModel 中禁止引入 Android 框架类**：不要持有 `Context`、`Resources`、`View`。若需要 Context，使用 `AndroidViewModel`（持有 ApplicationContext）或通过接口注入。
4. **每个屏幕暴露一个 `UiState` 类**：当 UI 状态字段超过 3 个且相互依赖时，用单一状态类替代多个松散的 LiveData/StateFlow，避免局部更新导致的 UI 不一致。
5. **使用 `viewModelScope` 或 `lifecycleScope` 绑定协程生命周期**：自动在 ViewModel 清除或生命周期销毁时取消协程，避免后台任务泄漏。

## 常见坑点

1. **过度工程 MVI**：不是每个屏幕都需要 Reducer、Effect、Middleware。一个只有开关和文本的简单设置页，用两个 `MutableStateFlow` 字段更清晰。
2. **ViewModel 膨胀**：将导航逻辑、Analytics、数据库访问全部塞进一个 ViewModel，违反了单一职责原则。应提取为 UseCase、Repository、Navigator 等独立类。
3. **忽略进程死亡**：ViewModel 的保留不 survive 进程死亡。任何必须在系统杀死后恢复的状态（如表单输入、滚动位置），必须通过 `SavedStateHandle` 或 `onSaveInstanceState` 持久化。
4. **双向数据绑定的隐式循环**：Two-way data binding 可能导致事件循环（如 EditText 的文本变化触发 ViewModel 更新，ViewModel 更新又触发 EditText 变化）。大型项目中优先使用 one-way binding + 显式事件处理。
5. **混淆 ViewModel 的存活范围**：用 `new ViewModelProvider(requireActivity())` 获取的 ViewModel 存活到 Activity 结束，若 Fragment 不需要共享状态，应使用 `new ViewModelProvider(this)` 限制范围。

## 知识延伸

- **Compose 与 MVI 的天然契合**：Jetpack Compose 的声明式 UI 模型与不可变 State 是绝配。`remember` 和 `collectAsState()` 让 MVI 的 State -> UI 映射变得极其简洁。Google 官方示例（如 Now in Android）大量采用 MVVM + UDF + Compose 的组合。
- **Orbit、Mavericks、Uniflow 等 MVI 框架**：这些框架在 MVVM 基础上封装了 MVI 的样板代码（如 Effect 通道、Reducer 线程切换）。对于大型团队，引入这些框架可以统一代码风格；但对于小团队，可能增加学习成本。
- **Clean Architecture 与 MVVM 的结合**：将 MVVM 的 ViewModel 作为 Presentation Layer，下方再划分 Domain Layer（UseCase、Entity）和 Data Layer（Repository、DataSource）。这种分层在大型项目中能有效隔离变化。
- **MVP 到 MVVM 的迁移策略**：不必一次性重写整个项目。推荐按屏幕逐步迁移：先提取 Repository，再引入 ViewModel，最后替换 Presenter。每个 PR 保持可编译、可测试、可发布。
