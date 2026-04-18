# 第五十四天 作业批改标准

## 评分维度（满分 100）

| 维度 | 权重 | 评分标准 |
|------|------|----------|
| ViewModel 测试 | 20% | 使用 InstantTaskExecutorRule，覆盖成功/失败状态，LiveData 断言正确。 |
| Room 迁移测试 | 15% | MigrationTestHelper 使用正确，迁移前后数据验证完整。 |
| Espresso 测试 | 20% | 覆盖刷新、跳转、返回保留状态三个场景，动画禁用配置正确。 |
| CI Workflow | 20% | PR/Merge/Nightly 分离合理，缓存配置完整，artifact 上传正确。 |
| 源码理解 | 15% | 准确描述 InstantTaskExecutorRule 的替换机制和 postValue 行为。 |
| 设计分析 | 10% | Fake/Mock 选型理由充分，覆盖率提升计划具体可执行。 |

---

## 逐题讲解

### 练习 1：编码题 — ViewModel 单元测试

#### 参考答案骨架

```java
public class NewsViewModelTest {

    @Rule
    public InstantTaskExecutorRule instantTaskExecutorRule = new InstantTaskExecutorRule();

    private NewsRepository repository;
    private NewsViewModel viewModel;

    @Before
    public void setUp() {
        repository = mock(NewsRepository.class);
        viewModel = new NewsViewModel(repository);
    }

    @Test
    public void refreshSuccess_emitsLoadingThenSuccess() {
        List<NewsItem> news = Arrays.asList(new NewsItem("1", "Title"));
        when(repository.refresh()).thenReturn(Single.just(Result.success(news)));

        viewModel.refresh();

        UiState<List<NewsItem>> state = LiveDataTestUtil.getOrAwaitValue(viewModel.uiState);
        assertTrue(state instanceof UiState.Success);
    }

    @Test
    public void refreshError_emitsLoadingThenError() {
        when(repository.refresh()).thenReturn(Single.error(new IOException("network error")));

        viewModel.refresh();

        UiState<List<NewsItem>> state = LiveDataTestUtil.getOrAwaitValue(viewModel.uiState);
        assertTrue(state instanceof UiState.Error);
    }
}
```

**`getOrAwaitValue()` 实现**：

```java
public class LiveDataTestUtil {
    public static <T> T getOrAwaitValue(final LiveData<T> liveData) throws InterruptedException {
        final Object[] data = new Object[1];
        final CountDownLatch latch = new CountDownLatch(1);
        Observer<T> observer = new Observer<T>() {
            @Override
            public void onChanged(T o) {
                data[0] = o;
                latch.countDown();
                liveData.removeObserver(this);
            }
        };
        liveData.observeForever(observer);
        latch.await(2, TimeUnit.SECONDS);
        //noinspection unchecked
        return (T) data[0];
    }
}
```

#### 常见错误提醒
- 未使用 `InstantTaskExecutorRule` 导致 LiveData 观察者不触发。
- `getOrAwaitValue` 未在获取值后 `removeObserver`，导致跨测试污染。

---

### 练习 2：编码题 — Room 迁移测试

#### 参考答案骨架

```java
@Test
public void migrate1To2() throws IOException {
    SupportSQLiteDatabase db = helper.createDatabase(TEST_DB, 1);
    db.execSQL("INSERT INTO article (id, title) VALUES (1, 'News Title')");
    db.close();

    db = helper.runMigrationsAndValidate(TEST_DB, 2, true, MIGRATION_1_2);
    Cursor cursor = db.query("SELECT * FROM article WHERE id = 1");
    assertTrue(cursor.moveToFirst());
    assertEquals("News Title", cursor.getString(cursor.getColumnIndexOrThrow("title")));
    assertEquals("", cursor.getString(cursor.getColumnIndexOrThrow("source")));
    cursor.close();
}
```

**MigrationTestHelper 与 InMemoryDatabaseBuilder 的区别**：
- `MigrationTestHelper` 创建的是真实的 SQLite 数据库文件，使用 Android 框架的 `SQLiteOpenHelper`，能验证 Migration 在真实 Android SQLite 运行时上的正确性。
- `Room.inMemoryDatabaseBuilder` 创建的是内存数据库，虽然也能运行 Migration，但它跳过了一部分文件系统层面的行为，且无法验证 schema 导出文件的一致性。

#### 常见错误提醒
- 测试未关闭 Cursor 或数据库连接，导致后续测试失败。
- 混淆两种测试工具的使用场景，在需要验证文件级行为时错误使用内存数据库。

---

### 练习 3：编码题 — Espresso UI 测试

#### 参考答案骨架

```java
@RunWith(AndroidJUnit4.class)
public class FeedListTest {

    @Rule
    public ActivityScenarioRule<MainActivity> rule = new ActivityScenarioRule<>(MainActivity.class);

    @Test
    public void pullToRefresh_showsData() {
        onView(withId(R.id.swipe_refresh))
                .perform(swipeDown());
        onView(withId(R.id.recycler_feed))
                .check(matches(hasMinimumChildCount(1)));
    }

    @Test
    public void clickItem_navigatesToDetail() {
        onView(withId(R.id.recycler_feed))
                .perform(RecyclerViewActions.actionOnItemAtPosition(0, click()));
        onView(withId(R.id.detail_title))
                .check(matches(isDisplayed()));
    }

    @Test
    public void backFromDetail_preservesScrollPosition() {
        onView(withId(R.id.recycler_feed))
                .perform(RecyclerViewActions.scrollToPosition(5));
        onView(withId(R.id.recycler_feed))
                .perform(RecyclerViewActions.actionOnItemAtPosition(5, click()));
        pressBack();
        onView(withId(R.id.recycler_feed))
                .check(matches(isDisplayed()));
        // 进一步验证可通过 RecyclerView 的 LayoutManager 获取 firstVisiblePosition
    }
}
```

**动画禁用配置**：

```groovy
android {
    testOptions {
        animationsDisabled = true
    }
}
```

**禁用原因**：Espresso 的同步机制依赖主线程空闲判断。动画会在主线程持续触发重绘和消息，导致 Espresso 误判主线程未空闲，从而等待超时或测试失败。

#### 常见错误提醒
- Espresso 测试未关闭动画导致 flaky。
- 使用 `IdlingResource` 等待网络请求，但测试构建中未替换为同步 Fake，导致测试不稳定。

---

### 练习 4：编码题 — GitHub Actions Workflow

#### 参考答案骨架

```yaml
name: Android CI
on:
  pull_request:
    branches: [main]
  push:
    branches: [main]

jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          java-version: '17'
          distribution: 'temurin'
      - uses: actions/cache@v4
        with:
          path: |
            ~/.gradle/caches
            ~/.gradle/wrapper
          key: ${{ runner.os }}-gradle-${{ hashFiles('**/*.gradle*', '**/gradle-wrapper.properties') }}
      - name: Lint
        run: ./gradlew --no-daemon lintDebug
      - name: Unit Tests
        run: ./gradlew --no-daemon testDebugUnitTest
      - name: Assemble Debug
        run: ./gradlew --no-daemon assembleDebug
      - uses: actions/upload-artifact@v4
        with:
          name: reports
          path: |
            app/build/reports
            app/build/outputs/apk/debug/*.apk
```

**Nightly Workflow（独立文件 nightly.yml）**：

```yaml
name: Nightly Tests
on:
  schedule:
    - cron: '0 2 * * *'

jobs:
  instrumentation:
    runs-on: macos-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          java-version: '17'
          distribution: 'temurin'
      - uses: actions/cache@v4
        with:
          path: |
            ~/.gradle/caches
            ~/.gradle/wrapper
          key: ${{ runner.os }}-gradle-${{ hashFiles('**/*.gradle*', '**/gradle-wrapper.properties') }}
      - name: Run Instrumentation Tests
        uses: reactivecircus/android-emulator-runner@v2
        with:
          api-level: 29
          script: ./gradlew --no-daemon connectedDebugAndroidTest
```

**不在 PR 阶段运行 instrumentation test 的原因**：
- 模拟器启动耗时 2-5 分钟，测试执行耗时 10-20 分钟，会严重拖慢 PR 合并效率。
- PR 阶段应以快速反馈为主，instrumentation test 放在 nightly 运行更符合成本效益。

#### 常见错误提醒
- CI workflow 未缓存 Gradle wrapper，每次构建 10 分钟以上。
- 在 PR workflow 中运行 instrumentation tests，导致 CI 时间超长（> 30 分钟）。

---

### 练习 5：源码阅读题 — InstantTaskExecutorRule

#### 参考答案
1. **替换的类**：`InstantTaskExecutorRule` 替换了 `androidx.arch.core.executor.ArchTaskExecutor` 的默认实现。
   - 替换前：`postToMainThread()` 将 Runnable 投递到主线程 Looper 的消息队列，异步执行。
   - 替换后：`postToMainThread()` 直接在当前线程同步执行 Runnable。

2. **不需要 Looper 的原因**：
   - `LiveData.observeForever()` 和 `setValue()` 依赖 `ArchTaskExecutor` 判断当前是否为主线程。
   - `InstantTaskExecutorRule` 将 `isMainThread()` 改为始终返回 `true`，并将 `postToMainThread()` 改为同步执行，因此无需 Looper。
   - `postValue()` 在 `InstantTaskExecutorRule` 下也会立即同步执行，而不是排队等待主线程调度。

3. **RxJava 的额外配置**：
   - 需要注册 `RxAndroidPlugins.setMainThreadSchedulerHandler(...)`，将 `AndroidSchedulers.mainThread()` 替换为 `Schedulers.trampoline()` 或当前线程同步执行器。
   - 否则 RxJava 的 `observeOn(AndroidSchedulers.mainThread())` 会依赖 Android 主线程 Looper，在 JVM 测试中无法工作。

#### 常见错误提醒
- 认为 `InstantTaskExecutorRule` 能自动处理 RxJava 的主线程调度，忽略了 `RxAndroidPlugins` 的配置。
- 混淆 `setValue` 和 `postValue` 在 `InstantTaskExecutorRule` 下的行为差异。

---

### 练习 6：设计分析题 — Fake 与 Mock 的选型

#### 参考答案
1. **测试 FeedRepository 的缓存策略 — 选 Fake**：
   - 缓存策略涉及本地数据库和网络数据的合并，需要验证真实的数据流转。Fake In-Memory Database 和 FakeApiService 能更好地模拟这一流程，Mock 只能验证调用顺序，无法验证数据正确性。

2. **测试 FeedViewModel 的 onCleared() — 选 Mock**：
   - 重点是验证 `CompositeDisposable.clear()` 是否被调用，或验证订阅是否被取消。使用 Mockito 验证方法调用即可，无需真实的数据源。

3. **测试 SearchViewModel 的 debounce — 选 Fake/Mock 结合**：
   - 使用 `TestScheduler`（Fake 时间源）控制时间推进，验证 debounce 的时序行为。Mock `ApiService` 验证搜索方法是否被调用。

4. **测试 AppNavigator 传递 itemId — 选 Mock**：
   - 只需验证 `navigateToDetail(context, "123")` 是否被调用，Mockito 的 `verify` 即可满足需求。

#### 常见错误提醒
- 在所有场景中都使用 Mock，导致 Repository 测试变成"验证调用顺序"而非"验证数据正确性"。
- 在 UI 层过度使用 Fake，导致测试代码复杂且难以维护。

---

### 练习 7：项目实战题 — 测试覆盖率提升计划

#### 参考答案骨架

**模块优先级排序**：
1. **P0 - core 模块（network、db、common）**：基础模块稳定后，上层 feature 测试才能可靠。
2. **P1 - feature 模块中的 Repository 和 ViewModel**：业务逻辑核心，测试 ROI 最高。
3. **P2 - UI 层和 Activity/Fragment**：成本高、收益相对较低，放在最后补充。

**量化目标**：
- 第 1 个月：core 模块覆盖率从 25% 提升到 50%。
- 第 2 个月：feature 模块 Repository + ViewModel 覆盖率从 10% 提升到 60%。
- 第 3 个月：整体行覆盖率从 25% 提升到 60%，核心模块达到 70%。

**常见问题及解决方案**：
- **问题 1：历史代码耦合严重，难以单独测试**。解决：逐步重构，提取可测试的纯函数和接口。
- **问题 2：生成的代码拉低覆盖率**。解决：JaCoCo 配置排除 generated 目录。
- **问题 3：团队抵触覆盖率门禁**。解决：先作为参考指标，不阻断合并，1 个月后再启用软门禁（允许覆盖率下降 < 1%）。

**CI 覆盖率门禁配置**：
- 新代码覆盖率 >= 60%（通过 JaCoCo diff coverage 或 SonarQube 实现）。
- 整体覆盖率下降不得超过 1%（防止为了赶进度而删除测试）。
- 每周生成覆盖率趋势报告，在周会上同步。

#### 常见错误提醒
- 一次性设定过高的覆盖率目标（如 80%），导致团队疲于应付，反而降低开发效率。
- 未区分新代码和旧代码的覆盖率要求，导致历史债务拖累整体指标。
