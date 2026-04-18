# 第五十四天 课后练习

## 练习 1：编码题 — ViewModel 单元测试

为 `NewsViewModel` 编写完整的单元测试，要求：
1. 使用 `InstantTaskExecutorRule` 使 LiveData 同步执行。
2. Mock `NewsRepository`，验证 `refresh()` 被正确调用。
3. 测试加载成功和加载失败两种状态，断言 `uiState` 从 `Loading` 变为 `Success` 或 `Error`。
4. 使用 `getOrAwaitValue()` 辅助方法获取 LiveData 的最新值，写出该辅助方法的实现。

---

## 练习 2：编码题 — Room 迁移测试

假设 `article` 表新增 `source` 字段（String），编写完整的 MigrationTest：
1. 从版本 1 迁移到版本 2。
2. 在版本 1 的数据库中插入一条测试数据。
3. 验证迁移后已有数据的 `title` 保留，且新字段 `source` 默认值为空字符串。
4. 说明 `MigrationTestHelper` 与直接在 `androidTest` 中使用 `Room.inMemoryDatabaseBuilder` 测试迁移的区别。

---

## 练习 3：编码题 — Espresso UI 测试

为新闻列表页编写 Espresso 测试，覆盖以下场景：
1. 下拉刷新触发后列表有数据（使用 `IdlingResource` 或同步 Fake 等待加载完成）。
2. 点击列表项跳转到详情页，验证详情页标题可见。
3. 从详情页返回后，列表状态保留（滚动位置不变）。
4. 在 `build.gradle` 中配置禁用动画，并说明为什么必须禁用。

---

## 练习 4：编码题 — GitHub Actions Workflow

为项目编写 `.github/workflows/ci.yml`，要求：
1. 在 PR 和 push 到 main 时触发。
2. 运行 lint、unit tests、assemble debug。
3. 缓存 Gradle 依赖（wrapper + caches + build-cache）。
4. 上传测试报告、Lint 报告和 APK 作为 artifact。
5. 将 instrumentation tests 拆分为独立的 nightly workflow，说明为什么不在 PR 阶段运行。

---

## 练习 5：源码阅读题 — InstantTaskExecutorRule

阅读 `androidx.arch.core.executor.testing.InstantTaskExecutorRule` 源码，回答：
1. 它通过替换哪个类实现了同步执行？替换前后的行为差异是什么？
2. 为什么单元测试中不需要 Looper 就能测试 LiveData？`postValue()` 在 `InstantTaskExecutorRule` 下是如何执行的？
3. 如果测试代码中同时使用了 `RxJava` 的 `AndroidSchedulers.mainThread()`，还需要哪些额外配置才能在 JVM 测试中正常工作？

---

## 练习 6：设计分析题 — Fake 与 Mock 的选型

在以下场景中，说明你会选择 Fake 还是 Mock，并给出理由：
1. 测试 `FeedRepository` 的缓存策略（先读本地、再读网络、最后合并）。
2. 测试 `FeedViewModel` 在 `onCleared()` 时是否正确取消了 RxJava 订阅。
3. 测试 `SearchViewModel` 的 debounce 逻辑（输入后 300ms 才触发搜索）。
4. 测试 `AppNavigator` 被调用时是否传递了正确的 `itemId`。

---

## 练习 7：项目实战题 — 测试覆盖率提升计划

假设你接手了一个遗留项目，当前行覆盖率仅为 25%，团队目标是在 3 个月内提升到 60%。请制定一份可落地的测试覆盖率提升计划，包含：
1. 模块优先级排序（哪些模块先补测试，哪些后补）。
2. 每周/每月的量化目标。
3. 阻碍覆盖率提升的常见问题清单及解决方案。
4. 如何在 CI 中配置覆盖率门禁，既不过于严格导致阻塞开发，又能有效推动提升。
