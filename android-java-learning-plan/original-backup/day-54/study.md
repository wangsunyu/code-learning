# 第五十四天：综合实战 — 测试补充与 CI/CD 接入

## 学习目标

1. 掌握 Android 项目的完整测试金字塔，能够为 ViewModel、Repository、DAO、Migration 编写高质量的单元测试和集成测试。
2. 理解 Fake 与 Mock 的适用场景，能够在数据层使用 Fake，在 UI 层使用 Mock，提升测试的健壮性。
3. 学会编写 Espresso UI 测试，覆盖核心用户路径，并掌握动画禁用、IdlingResource、Flakiness 治理技巧。
4. 掌握 CI/CD 与测试的集成方法，能够设计分层的测试流水线（PR / Merge / Nightly）。
5. 理解测试覆盖率（JaCoCo）的配置与解读，能够设定合理的覆盖率阈值并推动团队落地。

---

## 核心概念一：测试金字塔与分层策略

### 1.1 测试金字塔

对于新闻客户端这类中型 Android 项目，测试分布建议如下：

- **单元测试（70%）**：ViewModel、UseCase、Mapper、工具类、自定义 Lint 规则。
- **集成测试（20%）**：Repository + Fake DataSource、DAO + 真实数据库、Migration 验证。
- **UI 测试（10%）**：核心用户路径（Feed 滑动、搜索、收藏、详情页跳转）。

单元测试运行在 JVM（`test` source set），速度快、成本低；集成测试和 UI 测试运行在设备/模拟器（`androidTest` source set），成本高但覆盖端到端场景。

### 1.2 测试策略选择

| 被测对象 | 推荐测试类型 | 工具 |
|----------|--------------|------|
| ViewModel | 单元测试 | JUnit 4/5 + Mockito + InstantTaskExecutorRule |
| Repository | 集成测试 | JUnit + Fake DataSource + Room In-Memory DB |
| DAO / Migration | 集成测试 | Room Testing + MigrationTestHelper |
| RecyclerView / Fragment | UI 测试 | Espresso + FragmentScenario |
| 核心用户路径 | UI 测试 | Espresso + ActivityScenario |

---

## 核心概念二：JVM 单元测试

### 2.1 ViewModel 单元测试

ViewModel 是 UI 状态的持有者，测试重点是状态转换逻辑。使用 `InstantTaskExecutorRule` 强制 LiveData 同步执行：

```java
@Rule
public InstantTaskExecutorRule instantTaskExecutorRule = new InstantTaskExecutorRule();

@Test
public void refreshSuccess_emitsLoadingThenSuccess() {
    when(repository.refresh()).thenReturn(Single.just(Result.success(newsList)));

    NewsViewModel viewModel = new NewsViewModel(repository);
    viewModel.refresh();

    assertEquals(UiState.Success.class, viewModel.uiState.getValue().getClass());
}
```

### 2.2 RxJava 测试

使用 `TestScheduler` 和 `TestObserver` 验证事件顺序、时序和完成状态：

```java
TestScheduler scheduler = new TestScheduler();
TestObserver<String> observer = source.debounce(300, TimeUnit.MILLISECONDS, scheduler)
        .test();

scheduler.advanceTimeBy(300, TimeUnit.MILLISECONDS);
observer.assertValue("query");
```

### 2.3 Fake vs Mock

- **Fake**：提供真实但简化的实现（如 In-Memory Database、FakeApiService）。适用于数据层，测试真实的数据流转。
- **Mock**：通过框架（Mockito）预设返回值和验证调用。适用于隔离依赖，但过度 Mock 会导致测试脆弱。

**推荐原则**：数据层优先用 Fake，UI 层和复杂交互可用 Mock。

---

## 核心概念三：On-Device 集成测试

### 3.1 Room Migration 测试

使用 `MigrationTestHelper` 验证迁移在真实 SQLite 运行时上的正确性：

```java
@Rule
public MigrationTestHelper helper = new MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase.class.getCanonicalName(),
        new FrameworkSQLiteOpenHelperFactory()
);

@Test
public void migrate1To2() throws IOException {
    SupportSQLiteDatabase db = helper.createDatabase(TEST_DB, 1);
    db.execSQL("INSERT INTO feed_item (itemId, title) VALUES ('1', 'News')");
    db.close();

    db = helper.runMigrationsAndValidate(TEST_DB, 2, true, MIGRATION_1_2);
    Cursor cursor = db.query("SELECT * FROM feed_item WHERE itemId = '1'");
    assertTrue(cursor.moveToFirst());
    assertEquals("News", cursor.getString(cursor.getColumnIndexOrThrow("title")));
    cursor.close();
}
```

### 3.2 Espresso UI 测试

Espresso 的核心优势是同步机制：在每次 `onView(...).perform(...)` 或 `check(...)` 前，Espresso 会等待主线程空闲。

**典型测试用例**：

```java
@Test
public void feedScroll_clickItem_navigatesToDetail() {
    onView(withId(R.id.recycler_feed))
            .perform(RecyclerViewActions.actionOnItemAtPosition(0, click()));
    onView(withId(R.id.detail_title))
            .check(matches(isDisplayed()));
}
```

### 3.3 治理 Flaky 测试

UI 测试的不稳定性（Flakiness）主要来源：

- **动画**：未关闭的动画会导致 Espresso 等待超时。在 `build.gradle` 中配置 `testOptions.animationsDisabled = true`。
- **异步加载**：网络请求、数据库查询、Glide 图片加载等异步操作。优先在测试构建中使用同步 Fake，避免 `IdlingResource`。
- **时间依赖**：测试依赖当前时间或随机数。使用 `TestScheduler` 或固定种子。
- **设备状态**：软键盘弹出、系统弹窗、通知遮挡。使用 `closeSoftKeyboard()` 和 `GrantPermissionRule` 提前处理。

---

## 核心概念四：CI/CD 中的测试集成

### 4.1 PR Workflow 测试策略

PR 阶段追求快速反馈，只运行 Lint 和 JVM 单元测试：

```yaml
- name: Lint
  run: ./gradlew --no-daemon lintDebug
- name: Unit Tests
  run: ./gradlew --no-daemon testDebugUnitTest
```

### 4.2 Merge Workflow 测试策略

合并到 main 后，增加覆盖率上报和 Debug APK 构建：

```yaml
- name: Coverage Report
  run: ./gradlew --no-daemon jacocoDebugReport
- name: Upload Coverage
  uses: codecov/codecov-action@v3
```

### 4.3 Nightly Workflow 测试策略

夜间运行全量 instrumentation 测试，使用 Android 模拟器 Action：

```yaml
- name: Run Instrumentation Tests
  uses: reactivecircus/android-emulator-runner@v2
  with:
    api-level: 29
    script: ./gradlew --no-daemon connectedDebugAndroidTest
```

**注意**：模拟器启动和测试执行通常需要 15-30 分钟，不适合放在 PR 阶段。

---

## 源码分析/实战分析

### InstantTaskExecutorRule 源码分析

`InstantTaskExecutorRule` 是 `androidx.arch.core` 提供的测试规则。它在测试开始前将 `ArchTaskExecutor` 的默认实现替换为一个同步的 `TaskExecutor`：

- `postToMainThread(runnable)` 改为直接在当前线程执行 `runnable`。
- `isMainThread()` 始终返回 `true`。

这使得 `LiveData.setValue()` 和 `observeForever()` 在单元测试中无需 Looper 即可同步触发。

### MigrationTestHelper 源码分析

`MigrationTestHelper` 不依赖 Room 的内存实现，而是使用 Android 框架的 `SQLiteOpenHelper` 创建一个真实的 SQLite 数据库文件。它执行以下步骤：

1. 使用指定版本的 schema 创建数据库文件。
2. 插入测试数据。
3. 关闭数据库。
4. 使用 Room 的 `RoomDatabase` 打开该文件，触发 `onUpgrade()` 和注册的 Migration。
5. 验证升级后的 schema 与 Room 的当前 Entity 定义一致。

这确保了 Migration 在真实 Android SQLite 运行时上的正确性，而不仅仅是 JVM 上的验证。

### Espresso IdlingResource 源码分析

Espresso 内部维护一个 `IdlingResourceRegistry`。在每次执行 ViewAction 或 ViewAssertion 前，Espresso 会轮询所有注册的 `IdlingResource`，直到它们全部处于 idle 状态。如果某个 `IdlingResource` 忘记 unregister，后续测试可能会因超时而失败（`AppNotIdleException`）。

---

## 最佳实践

1. **Fake 优先于 Mock**：Repository 和 DAO 的测试使用 Fake，验证真实的数据流转，而不是验证 mock 的调用顺序。
2. **一个测试只验证一个概念**：测试名如 `shouldEmitErrorWhenNetworkFails` 就不应该同时断言 loading 状态。
3. **JVM 测试先于设备测试**：CI 中先运行单元测试，失败时快速终止，节省模拟器资源。
4. **缓存 Gradle 依赖**：使用 `actions/cache` 缓存 wrapper 和依赖，避免每次 CI 都重新下载。
5. **测试构建使用同步 Fake**：为网络层和数据库层提供 `FakeApiService` 和 `InMemoryDatabase`，减少 Espresso 对 `IdlingResource` 的依赖。
6. **定期清理 Flaky 测试**：建立 flaky 测试追踪机制，对连续失败超过 3 次的测试进行重构或禁用。
7. **覆盖率阈值渐进式提升**：新代码覆盖率 >= 60%，核心模块（network、db）覆盖率 >= 70%，避免一刀切导致团队抵触。

---

## 常见坑点

1. **Mockito inline 在 androidTest 中不可用**：Mockito 的 `mockStatic` / `mockFinal` 功能依赖 inline mock maker，在 Android 运行时中不支持。`androidTest` 中应使用接口或 open class。
2. **LiveData 观察者未移除**：跨测试时泄漏的 Observer 会导致状态污染，应在 `@After` 中 `removeObserver`。
3. **Espresso 动画未关闭**：默认情况下系统动画会干扰 Espresso 的同步机制，必须在 `build.gradle` 中禁用。
4. **在 PR workflow 中运行 instrumentation test**：严重拖慢 CI 速度，导致开发者对 CI 失去信心。
5. **忽略 lint 警告**：Lint 能发现 `InvalidWakeLock`、`UnusedResources` 等真实缺陷，不应被测试覆盖所取代。
6. **JaCoCo 未排除 generated 代码**：DataBinding、Room、Hilt 生成的代码会严重拉低覆盖率，必须配置排除规则。
7. **测试数据硬编码在测试代码中**：大量重复的数据构造导致测试臃肿，应使用 Test Data Builder 或 Object Mother 模式。

---

## 知识延伸

- **JUnit 5 在 Android 中的支持**：虽然 Android 官方对 JUnit 5 的支持仍在完善中，但已有 `android-junit5` 插件可以在 JVM 测试中使用 JUnit 5 的扩展和参数化测试。
- **Screenshot Testing**：使用 Paparazzi 或 Shot 库进行截图测试，可以低成本地防止 UI 回归，特别适合自定义 View 和 Compose。
- **Property-Based Testing**：使用 jqwik 或 QuickTheories 进行基于属性的测试，自动生成边界值和随机输入，发现常规测试遗漏的缺陷。
- **Test Orchestrator**：Android Test Orchestrator 可以在每个测试用例结束后清理应用状态，减少测试间的状态污染，但会增加测试运行时间。
