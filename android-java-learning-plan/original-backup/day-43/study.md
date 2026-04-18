# 第四十三天：测试策略 — JUnit、Mockito、Espresso、集成测试金字塔

## 学习目标

1. 系统掌握 JUnit 5（Jupiter）在 Android 项目中的配置与使用，理解 `@ExtendWith`、参数化测试、嵌套测试等高级特性。
2. 深入 Mockito 的内联引擎（mockito-inline），能够在 JVM 单元测试中 mock `final` 类和静态方法，并理解其字节码代理原理。
3. 逐行剖析 Espresso 的 Idle-Loop 架构，掌握 `IdlingResource` 的设计初衷、注册方式与最佳实践。
4. 能够根据 Android 测试金字塔原则，为不同层级的代码选择合适的测试类型（JVM 单元测试、集成测试、UI 测试）。
5. 通过源码分析解释 LiveData 同步执行、`InstantTaskExecutorRule`、Mockito 静态 mock 在 JVM 与 ART 上的差异。

## 核心概念

### 一、JUnit 5 在 Android 中的落地

JUnit 5 由三个子项目组成：JUnit Platform（运行平台）、JUnit Jupiter（编程模型与扩展模型）、JUnit Vintage（兼容 JUnit 4）。在 Android 项目中，通常通过 `de.mannodermaus.gradle.plugins:android-junit5` 插件将 Jupiter 接入 `test` 和 `androidTest` 源集。

#### 1.1 扩展模型与自定义扩展

JUnit 4 使用 `@RunWith` 指定单个 Runner，扩展能力受限。JUnit 5 的 `@ExtendWith` 支持多个扩展同时作用，扩展之间通过 `ExtensionContext` 共享状态。例如，可以为 LiveData 编写一个自定义扩展，替代 JUnit 4 的 `InstantTaskExecutorRule`：

```java
public class LiveDataInstantExtension implements BeforeEachCallback, AfterEachCallback {
    @Override
    public void beforeEach(ExtensionContext context) {
        ArchTaskExecutor.getInstance().setDelegate(new TaskExecutor() {
            @Override public void executeOnDiskIO(Runnable runnable) { runnable.run(); }
            @Override public void postToMainThread(Runnable runnable) { runnable.run(); }
            @Override public boolean isMainThread() { return true; }
        });
    }
    @Override
    public void afterEach(ExtensionContext context) {
        ArchTaskExecutor.getInstance().setDelegate(null);
    }
}
```

#### 1.2 参数化测试与嵌套测试

`@ParameterizedTest` 配合 `@ValueSource`、`@CsvSource`、`@MethodSource` 可以大幅减少重复测试代码。嵌套测试（`@Nested`）允许将相关测试组织成类层级，共享外层类的 `@BeforeEach` 设置，同时内层类可以定义自己的扩展和生命周期。

### 二、Mockito Inline 与静态 Mock

#### 2.1 Inline 引擎的字节码代理原理

Mockito 传统上使用 CGLIB 或 ByteBuddy 的子类化（subclassing）方式创建 mock。这种方式无法 mock `final` 类，因为 Java 不允许继承 `final` 类。Mockito 3.x+ 的 `mockito-inline` 引擎采用 **Java Agent + Instrumentation API**，在运行时通过 `Instrumentation.redefineClasses()` 或 `retransformClasses()` 直接修改目标类的字节码，将方法体替换为 mock 分发逻辑。这相当于在 JVM 层面“打开”了 `final` 类的限制。

#### 2.2 静态 Mock 的使用与作用域

```java
try (MockedStatic<DateFormat> md = Mockito.mockStatic(DateFormat.class)) {
    md.when(() -> DateFormat.format("yyyy-MM-dd", anyLong()))
      .thenReturn("2024-01-01");
    assertEquals("2024-01-01", DateFormatter.formatToday());
}
```

`MockedStatic` 必须在使用后关闭，否则会污染 mock 注册表，导致后续测试出现不可预期的行为。try-with-resources 是推荐写法。需要特别注意的是：**静态 mock 只能在 JVM 测试（`test` 源集）中运行，无法在 Android 运行时（ART/Dalvik）中使用**。因为 ART 不支持 Java Agent 的字节码重定义机制。

### 三、Espresso 的 Idle-Loop 架构深度解析

Espresso 的核心不是 DSL，而是一个主线程空闲循环调度器。其工作流程如下：

1. 开发者调用 `onView(...).perform(click())` 或 `check(matches(...))`。
2. Espresso 将操作或断言包装为 `ViewAction` / `ViewAssertion`，提交到 `UiControllerImpl`。
3. `UiControllerImpl.loopMainThreadUntilIdle()` 进入循环：
   - 检查主线程消息队列（`Looper.getMainLooper().getQueue()`）是否还有未处理的消息。
   - 检查 `IdlingResourceRegistry` 中所有注册资源是否都报告 `isIdleNow() == true`。
   - 如果任何一项不满足，循环继续；如果都满足，执行下一步操作。
4. 操作注入到主线程（如 `MotionEvent` 触摸事件）或执行断言。

这种设计的精妙之处在于：它消除了测试代码中随处可见的 `Thread.sleep()`，同时保证了异步操作完成后再进行 UI 断言。代价是开发者必须将所有异步边界（网络请求、动画、自定义线程池）显式注册为 `IdlingResource`。

### 四、Android 测试金字塔

测试金字塔将测试分为三层，越底层应该越多：

- **单元测试（JVM，70-80%）**：测试 ViewModel、UseCase、Repository（配合 Fake 数据源）、纯领域模型。这些测试运行最快（毫秒级），不依赖 Android 框架，应在每次提交时执行。
- **集成测试（JVM 或 Emulator，15-20%）**：测试 Room 与 SQLite 的集成（可用内存数据库）、Dagger/Hilt 组件组装、Retrofit 与 `MockWebServer` 的交互。运行时间中等（秒级），可在 PR 合并前执行。
- **UI 测试（Emulator，5-10%）**：测试关键用户路径（登录、下单、支付）。运行最慢（分钟级），受设备碎片化和模拟器稳定性影响。应在 nightly build 或发布前执行，配合 Firebase Test Lab 覆盖主流机型。

### 五、Fake 与 Mock 的选型策略

- **Fake**：一个轻量级但功能完整的工作实现。例如，内存中的 `NewsRepository`  fake 可以模拟增删改查，但不涉及真实数据库或网络。Fake 的优势是测试更贴近真实行为，重构时更稳定。
- **Mock**：一个行为可控的替身，用于验证调用次数、参数、顺序。Mock 适合测试与系统边界交互的类（如 `LocationManager`、`NotificationManager`），但过度使用 mock 会导致测试与实现细节紧耦合。

最佳实践：Repository 层优先使用 Fake；系统边界类（如 `Context`、`SensorManager`）使用 Mock；ViewModel 层通过 Fake Repository 测试状态流转，而非 mock Repository 的每一个方法调用。

## 源码分析

### Espresso `UiControllerImpl` 核心循环

```java
public void loopMainThreadUntilIdle() {
    while (true) {
        if (isIdleNow()) {
            break;
        }
        // 阻塞等待消息或 IdlingResource 变为 idle
        waitUntilNextFrame();
    }
}

private boolean isIdleNow() {
    return looper.isIdleNow() && idlingResourceRegistry.isIdleNow();
}
```

逐行解读：
- `loopMainThreadUntilIdle()` 是一个忙等待/阻塞混合循环。它会不断检查主线程是否空闲。
- `isIdleNow()` 同时检查两个条件：主线程消息队列为空，且所有 `IdlingResource` 都报告空闲。
- 如果某个 `IdlingResource` 在 Espresso 检查之后、操作注入之前变为 busy，理论上存在竞态窗口。但 Espresso 通过 `ResourceCallback` 的事件驱动机制最小化了这一窗口：当资源从 busy 变为 idle 时，会主动唤醒等待线程。

### LiveData `InstantTaskExecutorRule` 源码

```java
public class InstantTaskExecutorRule extends TestWatcher {
    @Override
    protected void starting(Description description) {
        ArchTaskExecutor.getInstance().setDelegate(new TaskExecutor() {
            @Override public void executeOnDiskIO(Runnable runnable) { runnable.run(); }
            @Override public void postToMainThread(Runnable runnable) { runnable.run(); }
            @Override public boolean isMainThread() { return true; }
        });
    }
    @Override
    protected void finished(Description description) {
        ArchTaskExecutor.getInstance().setDelegate(null);
    }
}
```

逐行解读：
- `starting()` 在测试开始前将 `ArchTaskExecutor` 的默认实现（使用后台线程池）替换为一个同步执行器。
- 这意味着 LiveData 的 `setValue()` 和 `postValue()` 都会在当前线程立即执行，无需等待主线程 Looper。
- 如果没有这个规则，JVM 单元测试中 LiveData 的值会被投递到不存在的后台线程池，导致断言时 `LiveData.getValue()` 始终为 null。

### Mockito Inline `InlineByteBuddyMockMaker`

在 `org.mockito.internal.creation.bytebuddy.InlineByteBuddyMockMaker` 中，Mockito 通过 `Instrumentation` API 附加一个 Java Agent。当调用 `mockStatic()` 时，Mockito 会：
1. 生成一个 mock 调度类。
2. 通过 Instrumentation 修改目标静态类的字节码，将静态方法调用重定向到调度类。
3. 在 `MockedStatic.close()` 时，恢复原始字节码。

这解释了为什么静态 mock 只能在支持 Instrumentation 的标准 JVM 上运行，而无法在 ART 上运行。

## 最佳实践

1. **优先使用 JUnit 5 的新项目**：新项目应直接采用 JUnit 5，老项目可逐步迁移。通过 `android-junit5` 插件可以同时在 `test` 和 `androidTest` 中使用 Jupiter。
2. **静态 mock 必须使用 try-with-resources**：`try (MockedStatic<Foo> ms = mockStatic(Foo.class)) { ... }` 可以确保测试结束后自动清理，避免跨测试污染。
3. **为异步边界注册 IdlingResource**：网络请求、数据库事务、自定义动画、Lottie 播放等任何非主线程操作，都应在 Espresso 测试中注册对应的 `IdlingResource`。
4. **Repository 层优先使用 Fake**：Fake 让测试更稳定、更易读，且能覆盖更多真实代码路径。只有当 Repository 的行为需要精确验证时才使用 Mock。
5. **区分 JVM 测试与 Instrumentation 测试的边界**：ViewModel、UseCase、纯 Java/Kotlin 工具类放在 `test` 中；涉及真实 Android 组件（如 `Activity`、`Fragment`、`Service`）的测试放在 `androidTest` 中。
6. **避免在 Espresso 中使用 `Thread.sleep`**：`Thread.sleep()` 掩盖了真正的异步问题，且让 CI 变得缓慢而脆弱。如果测试中出现了 sleep，说明缺少 `IdlingResource` 或测试架构设计不当。
7. **使用 `CountingIdlingResource` 包裹异步操作**：在 Repository 或 ViewModel 中暴露一个 `CountingIdlingResource`，在异步操作开始前 `increment()`，结束后 `decrement()`，Espresso 会自动等待。
8. **定期分析测试金字塔比例**：如果 UI 测试占比超过 20%，说明业务逻辑过度耦合在 UI 层，应考虑将逻辑下沉到 ViewModel 或 UseCase 中，增加 JVM 测试覆盖。

## 常见坑点

1. **忘记 `InstantTaskExecutorRule`**：这是 LiveData 单元测试中最常见的错误。没有该规则时，`LiveData.getValue()` 在 JVM 测试中始终为 null，因为值被 post 到了不存在的线程池。
2. **静态 mock 泄漏**：`MockedStatic` 未关闭会导致后续测试中出现 bizarre 的 mock 行为，例如某个类的静态方法返回值突然变成了上一个测试的设置值。
3. **在 `androidTest` 中使用 `mockStatic`**：由于 ART 不支持 Java Agent，`mockStatic` 在 instrumentation 测试中会直接失败。静态 mock 只能用于 `test` 源集。
4. **Espresso 测试中的硬睡眠**：`Thread.sleep(2000)` 不仅慢，而且无法保证 2000ms 后异步操作一定完成（在 CI 负载高时可能更慢）。应使用 `IdlingResource` 替代。
5. **过度 mock 深层内部方法**：如果一个测试需要 mock 5 层内部调用，说明被测类的职责过重或缺少合适的抽象层。应考虑引入 Fake 或重构代码。
6. **忽略 `ActivityScenario` 的生命周期**：在 Espresso 测试中，如果手动 `finish()` Activity 后又尝试访问其 View，会导致 `IllegalStateException`。应使用 `ActivityScenario` 的 API 控制生命周期。
7. **在 JVM 测试中直接 new `Handler()`**：`Handler` 默认绑定主线程 Looper，在 JVM 测试中没有主线程 Looper，会抛出 `RuntimeException`。应使用 `Looper.prepare()` 或 Robolectric 提供的影子实现。

## 知识延伸

1. **Robolectric 的适用边界**：Robolectric 允许在 JVM 上运行部分 Android 框架代码（如 `Activity`、`SharedPreferences`、`SQLiteDatabase`），适合中等复杂度的集成测试。但它对系统服务（如 `CameraManager`、`BiometricManager`）的模拟并不完整，且版本兼容性有时会成为问题。
2. **快照测试（Snapshot Testing）**：对于复杂的自定义 View 或 Compose UI，可以使用 Facebook 的 screenshot-tests-for-android 或 Paparazzi 进行快照测试。快照测试能捕获 UI 渲染的像素级回归，但维护成本较高，适合设计系统组件库。
3. **Mutation Testing（变异测试）**：使用 PIT（Mutation Testing Tool）评估测试套件的有效性。PIT 会故意修改源代码（如将 `>` 改为 `>=`），然后运行测试，看是否有测试能捕获到这一变化。变异得分高的测试套件通常质量更高。
4. **Compose 测试的架构差异**：Jetpack Compose 使用 `ComposeTestRule` 和语义树（Semantics Tree）进行测试，不再依赖 View 层级。Compose 的测试运行在 JVM（通过 Robolectric）或 emulator 上，其 idle 检测机制与 Espresso 不同，依赖 Recomposer 的状态。
5. **TDD 与 Android 架构的结合**：在采用 MVVM/MVI 架构的团队中，TDD 通常从 ViewModel 和 UseCase 的单元测试开始，然后编写 Repository 集成测试，最后补充关键路径的 UI 测试。这种由内而外的测试顺序与测试金字塔完美契合。
