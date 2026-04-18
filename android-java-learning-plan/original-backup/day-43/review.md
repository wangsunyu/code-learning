# 第四十三日习题逐题讲解与评分标准

## 评分标准（总分 100 分）

| 评分维度 | 权重 | 说明 |
|---------|------|------|
| ViewModel 单元测试正确性 | 25% | JUnit 5 使用规范、LiveData 同步执行配置正确、状态断言完整 |
| 静态 Mock 使用规范 | 20% | try-with-resources 关闭、stub 逻辑正确、对 ART 限制解释准确 |
| Espresso 测试可靠性 | 25% | 无硬睡眠、IdlingResource 或 Fake 方案合理、竞态问题分析到位 |
| 源码分析深度 | 15% | 对 idle loop、回调机制、状态翻转的理解符合源码逻辑 |
| 测试策略与选型论证 | 15% | Fake/Mock 选型理由充分、测试金字塔比例合理、CI 分层策略清晰 |

## 习题一参考答案

### 核心思路
`NewsViewModel` 的测试重点是状态流转。由于使用了 `LiveData`，必须确保测试在主线程同步执行。JUnit 5 中可以通过 `InstantTaskExecutorRule`（JUnit 4 桥接）或自定义扩展实现。

### 详细代码

```java
@ExtendWith(MockitoExtension.class)
class NewsViewModelTest {

    @org.junit.Rule
    public InstantTaskExecutorRule instantTaskExecutorRule = new InstantTaskExecutorRule();

    @Mock
    NewsRepository repository;

    @InjectMocks
    NewsViewModel viewModel;

    private Observer<NewsUiState> observer;

    @BeforeEach
    void setUp() {
        observer = state -> { };
        viewModel.getUiState().observeForever(observer);
    }

    @AfterEach
    void tearDown() {
        viewModel.getUiState().removeObserver(observer);
    }

    @Test
    @DisplayName("refresh emits Loading then Success")
    void refresh_emitsLoadingThenSuccess() {
        List<String> articles = List.of("Android 14", "Jetpack Updates");
        when(repository.fetchHeadlines()).thenReturn(articles);

        viewModel.refresh();

        NewsUiState state = viewModel.getUiState().getValue();
        assertTrue(state instanceof NewsUiState.Success);
        assertEquals(articles, ((NewsUiState.Success) state).articles);
    }

    @Test
    @DisplayName("refresh emits Error on IOException")
    void refresh_emitsErrorOnIOException() {
        when(repository.fetchHeadlines())
            .thenThrow(new RuntimeException(new IOException("Network error")));

        viewModel.refresh();

        NewsUiState state = viewModel.getUiState().getValue();
        assertTrue(state instanceof NewsUiState.Error);
    }
}
```

### 为何需要 InstantTaskExecutorRule
`LiveData` 的 `setValue()` 和 `postValue()` 默认通过 `ArchTaskExecutor` 将任务投递到主线程或磁盘 I/O 线程。在 JVM 单元测试中没有 Android 主线程 Looper，因此如果不替换 `ArchTaskExecutor` 为同步执行器，`postValue()` 的值永远不会被处理，`getValue()` 始终返回 `null` 或旧值。`InstantTaskExecutorRule` 正是通过 `setDelegate()` 将任务改为在当前线程立即执行，从而解决这一问题。

### 常见错误提醒
- 忘记添加 `InstantTaskExecutorRule`，导致 `getValue()` 始终为 null，测试失败原因难以定位。
- 使用 `observeForever` 后未在 `tearDown` 中 `removeObserver`，导致 Observer 泄漏。
- 对 `IOException` 的 mock 设置不正确，例如直接 `thenThrow(new IOException(...))` 但 ViewModel 内部捕获的是 `RuntimeException` 包装。

## 习题二参考答案

### 核心思路
使用 `Mockito.mockStatic` 对 `DateFormat.format(...)` 进行 stub。由于 `DateFormat` 是 Android 框架类，在 JVM 上无法直接调用，因此静态 mock 是理想的替代方案。

### 详细代码

```java
class DateFormatterTest {

    @Test
    void formatToday_returnsStubbedValue() {
        try (MockedStatic<DateFormat> mocked = Mockito.mockStatic(DateFormat.class)) {
            mocked.when(() -> DateFormat.format("yyyy-MM-dd", 1717200000000L))
                  .thenReturn("2024-06-01");

            String result = DateFormatter.formatToday();

            assertEquals("2024-06-01", result);
        }
    }
}
```

### 为何不能放在 androidTest 中
`mockStatic` 依赖 Mockito Inline 引擎，该引擎通过 Java Agent 的 `Instrumentation.redefineClasses()` 在运行时修改字节码。Android 运行时（ART/Dalvik）不支持标准的 Java Instrumentation API，因此 `mockStatic` 在 `androidTest` 中会抛出异常，提示无法加载 inline mock maker。

### instrumentation 中的替代方案
1. **封装抽象层**：将 `DateFormat.format()` 调用封装到一个可注入的 `DateProvider` 接口中，在测试时注入 mock 实现。
2. **使用 Robolectric**：Robolectric 提供了 `ShadowDateFormat`，可以在 JVM 测试中影子化 Android 类，但同样不适用于 `androidTest`。
3. **重构被测代码**：避免在业务逻辑中直接调用 Android 静态方法，将其下沉到平台适配层。

### 常见错误提醒
- `MockedStatic` 未关闭，导致后续测试出现不可预期的 stub 残留。
- 在 `androidTest` 中尝试使用 `mockStatic`，导致测试直接崩溃。
- stub 的 lambda 签名与实际方法不匹配，导致 mock 不生效。

## 习题三参考答案

### 核心思路
Espresso 测试登录流程时，必须消除网络异步带来的不确定性。推荐使用 `CountingIdlingResource` 包裹异步调用，或在测试构建中注入一个立即返回的 Fake Repository。

### 详细代码

```java
@RunWith(AndroidJUnit4.class)
public class LoginFlowEspressoTest {

    private static final String IDLING_RES_NAME = "login_network_call";
    private CountingIdlingResource idlingResource;

    @Before
    public void setUp() {
        ActivityScenario<LoginActivity> scenario = ActivityScenario.launch(LoginActivity.class);
        scenario.onActivity(activity -> {
            idlingResource = activity.getLoginIdlingResource();
        });
        IdlingRegistry.getInstance().register(idlingResource);
    }

    @After
    public void tearDown() {
        if (idlingResource != null) {
            IdlingRegistry.getInstance().unregister(idlingResource);
        }
    }

    @Test
    public void login_withValidCredentials_showsArticleList() {
        onView(withId(R.id.etUsername))
            .perform(typeText("alice"), closeSoftKeyboard());
        onView(withId(R.id.etPassword))
            .perform(typeText("secret123"), closeSoftKeyboard());
        onView(withId(R.id.btnLogin)).perform(click());

        onView(withId(R.id.rvArticles))
            .check(matches(isDisplayed()));
    }
}
```

### 避免 Thread.sleep 的两种方案

**方案一：CountingIdlingResource**
在 `LoginViewModel` 或 Repository 中暴露一个 `CountingIdlingResource`：

```java
public CountingIdlingResource getLoginIdlingResource() {
    return idlingResource;
}

public void login(String username, String password) {
    idlingResource.increment();
    repository.login(username, password, result -> {
        // 处理结果
        idlingResource.decrement();
    });
}
```

**方案二：Fake Repository**
在测试构建中通过 Hilt 或手动注入一个 Fake `LoginRepository`，其 `login()` 方法立即回调结果，无需等待网络：

```java
public class FakeLoginRepository implements LoginRepository {
    @Override
    public void login(String u, String p, Callback callback) {
        callback.onSuccess(new User("alice"));
    }
}
```

### 竞态问题分析
如果网络请求在 Espresso 检查 `isIdleNow()` 之后、注入触摸事件之前完成并触发页面跳转，理论上存在极小的竞态窗口。但 Espresso 的设计通过以下机制最小化了风险：
- `IdlingResource` 提供了 `ResourceCallback.onTransitionToIdle()` 回调，当资源从 busy 变为 idle 时会主动通知 Espresso。
- Espresso 的 `loopMainThreadUntilIdle()` 是一个紧循环，在注入事件前会多次检查空闲状态。
- 因此，只要 `IdlingResource` 正确实现了回调机制，实际生产中几乎不会遇到这种竞态。

### 常见错误提醒
- 在 Espresso 测试中使用 `Thread.sleep(2000)` 等待网络请求，导致测试脆弱且 CI 缓慢。
- `CountingIdlingResource` 的 `increment()` 和 `decrement()` 不匹配，导致 Espresso 永远等待。
- 未在 `tearDown` 中 unregister `IdlingResource`，导致资源泄漏。

## 习题四参考答案

### loopMainThreadUntilIdle 的循环条件
在 `UiControllerImpl` 中，空闲判断逻辑为：

```java
private boolean isIdleNow() {
    return looper.isIdleNow() && idlingResourceRegistry.isIdleNow();
}
```

- `looper.isIdleNow()` 检查主线程消息队列是否没有待处理的消息。
- `idlingResourceRegistry.isIdleNow()` 遍历所有注册的 `IdlingResource`，确保每个资源的 `isIdleNow()` 都返回 `true`。
- 只有当两者同时为 `true` 时，循环才会退出并执行下一步操作。

### 为何使用 ResourceCallback 而非轮询
`ResourceCallback` 采用事件驱动模型：当 `IdlingResource` 从 busy 变为 idle 时，通过回调主动唤醒 Espresso 的等待线程。相比定时轮询：
- **性能优势**：避免了高频轮询带来的 CPU 浪费，尤其在异步操作耗时较长时（如网络请求数秒）。
- **可靠性优势**：回调机制能更及时地通知 Espresso 状态变化，减少因轮询间隔导致的延迟和潜在竞态。

### 状态翻转的安全性
如果某个 `IdlingResource` 在 `isIdleNow()` 返回 `true` 后、Espresso 注入事件前立即翻转为 `false`：
- 在纯轮询模型中，这确实会导致竞态，Espresso 可能在资源未真正空闲时注入事件。
- 但在 Espresso 的实际实现中，`loopMainThreadUntilIdle()` 在退出循环前会多次检查空闲状态，且 `ResourceCallback` 的唤醒机制会让 Espresso 重新进入检查。
- 因此，只要 `IdlingResource` 的实现正确（状态翻转时及时通知回调），这种风险被控制在极低水平。

### 常见错误提醒
- 自定义 `IdlingResource` 时忘记在 `registerIdleTransitionCallback(ResourceCallback callback)` 中保存回调引用，导致 Espresso 无法被唤醒。
- `isIdleNow()` 的实现依赖了不稳定的条件（如直接读取一个可能被并发修改的布尔值），而没有同步保护。

## 习题五参考答案

### 场景 A：CartViewModel 总价计算
**选择：Fake**
- `CartRepository` 是业务核心，其行为应贴近真实逻辑。Fake 可以在内存中模拟购物车的增删改查，让 ViewModel 测试覆盖真实的数据流转。Mock 会导致测试与 Repository 的内部方法名紧耦合，一旦重构方法签名，测试就会大面积失效。

### 场景 B：LocationHelper GPS 弱信号降级
**选择：Mock**
- `LocationManager` 是 Android 系统服务，Fake 一个真实的 GPS 行为成本极高。Mock 可以精确控制 `LocationManager` 返回的 `Location` 对象（如精度差、来源为 network），验证 `LocationHelper` 的降级逻辑。

### 场景 C：CheckoutUseCase 库存不足异常
**选择：Fake + Mock 混合**
- `InventoryRepository` 使用 Fake（内存库存），方便构造“库存不足”场景。
- `PaymentGateway` 使用 Mock，因为支付是外部边界，我们只需验证在库存不足时 `CheckoutUseCase` 不会调用支付接口，且正确抛出 `OutOfStockException`。

### 团队测试策略概述
- **JVM 单元测试（70%）**：覆盖 ViewModel、UseCase、纯领域模型和工具类。每次提交前在本地和 CI 中运行，确保快速反馈。
- **集成测试（20%）**：覆盖 Room + SQLite（内存数据库）、Retrofit + MockWebServer、Dagger/Hilt 组件组装。在 PR 合并前的 CI 中运行。
- **UI 测试（10%）**：覆盖关键用户路径（登录、加购、下单、支付）。在 nightly build 中运行，配合 Firebase Test Lab 覆盖 5-8 款主流机型。
- **PR 门禁**：运行全部 JVM 单元测试 + Lint + 部分集成测试（不涉及 emulator）。
- **Nightly Build**：运行全部集成测试 + UI 测试 + 性能基准测试。

### 常见错误提醒
- 对 `CartRepository` 使用 Mock，导致测试过度依赖内部实现细节。
- 对 `LocationManager` 使用 Fake，投入了不必要的开发成本。
- 测试策略中 UI 测试占比过高（如超过 30%），导致 CI 反馈慢、维护成本高。
