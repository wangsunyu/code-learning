# 第四十三日课后习题 —— Android 测试策略

## 习题一：编码题 —— ViewModel 状态流转单元测试（25 分）

你正在维护一个新闻客户端，`NewsViewModel` 通过 `NewsRepository` 获取头条新闻，并暴露 `LiveData<NewsUiState>` 给 UI 层。`NewsUiState` 定义如下：

```java
sealed class NewsUiState {
    object Loading : NewsUiState()
    data class Success(val articles: List<String>) : NewsUiState()
    data class Error(val message: String) : NewsUiState()
}
```

要求：
1. 使用 JUnit 5 + Mockito 编写 `NewsViewModelTest`，验证调用 `viewModel.refresh()` 时，UI 状态依次变为 `Loading` 然后 `Success`（当 repository 返回数据时）。
2. 再写一个测试，验证 repository 抛出 `IOException` 时，UI 状态变为 `Error`。
3. 说明为什么必须在测试类中配置 `InstantTaskExecutorRule`（或等效的 JUnit 5 扩展），并解释如果缺少它，`LiveData.getValue()` 会返回什么以及原因。

## 习题二：编码题 —— Mockito Inline 静态 Mock（20 分）

项目中有一个工具类 `DateFormatter`，其内部调用了 Android SDK 的静态方法 `android.text.format.DateFormat.format(String format, long time)`。你需要在 JVM 单元测试中验证 `DateFormatter.formatToday()` 的行为，但不想引入 Robolectric。

要求：
1. 使用 `Mockito.mockStatic` 对 `DateFormat.format(...)` 进行 stub，使其在测试中返回固定字符串 `"2024-06-01"`。
2. 写出完整的测试代码，并确保 `MockedStatic` 在测试结束后被正确关闭。
3. 解释：为什么这段测试代码不能放在 `androidTest` 源集中运行？如果确实需要在 instrumentation 测试中 mock 静态方法，你有什么替代方案？

## 习题三：编码题 —— Espresso 登录流程 UI 测试（25 分）

你负责为登录页编写一个可靠的 Espresso 测试。登录页包含两个 `EditText`（用户名、密码）和一个登录按钮。点击按钮后，`LoginViewModel` 会发起异步网络请求，请求完成后跳转到 `MainActivity`，页面中展示 `RecyclerView`（id 为 `rvArticles`）。

要求：
1. 写出完整的 Espresso 测试类，包含输入用户名/密码、点击按钮、验证 `RecyclerView` 显示的代码。
2. 说明如何避免使用 `Thread.sleep()` 来等待网络请求完成。请给出至少两种方案（如 `CountingIdlingResource` 或 Fake Repository），并写出关键代码片段。
3. 解释：如果网络请求在 Espresso 检查 `IdlingResourceRegistry.isIdleNow()` 之后、注入触摸事件之前突然完成并触发页面跳转，测试是否会出现竞态问题？为什么？

## 习题四：源码阅读题 —— Espresso Idle Loop 与回调机制（15 分）

阅读 Espresso 源码中的 `androidx.test.espresso.base.UiControllerImpl` 和 `IdlingResourceRegistry`，回答以下问题：

1. `loopMainThreadUntilIdle()` 如何判断主线程和 `IdlingResource` 都已空闲？请描述其循环条件。
2. `IdlingResource` 为何使用回调式的 `ResourceCallback` 接口，而不是让 Espresso 定时轮询 `isIdleNow()`？这种设计在性能和可靠性上各有什么优势？
3. 如果某个自定义 `IdlingResource` 的 `isIdleNow()` 返回了 `true`，但随后立即变为 `false`（即状态翻转），Espresso 的下一个操作是否安全？请结合源码逻辑说明。

## 习题五：设计分析题 —— 测试策略与 Fake/Mock 选型（15 分）

假设你正在带领一个 10 人 Android 团队重构一款电商应用，目标是建立完善的自动化测试体系。请针对以下场景，分别说明你会选择 Fake 还是 Mock，并给出不少于 30 字的理由：

1. **场景 A**：测试 `CartViewModel` 在添加商品后是否正确计算总价。`CartRepository` 内部涉及本地数据库（Room）和远程接口（Retrofit）的混合读写。
2. **场景 B**：测试 `LocationHelper` 在 GPS 信号弱时是否正确降级到网络定位。`LocationHelper` 直接调用 Android 系统 `LocationManager`。
3. **场景 C**：测试 `CheckoutUseCase` 在库存不足时是否抛出 `OutOfStockException`。`CheckoutUseCase` 依赖 `InventoryRepository` 和 `PaymentGateway`。

此外，请用 200 字左右概述你的团队测试策略：JVM 单元测试、集成测试、UI 测试的占比目标分别是多少？ nightly build 和 PR 门禁分别运行哪些测试？

