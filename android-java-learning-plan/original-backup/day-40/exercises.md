# 第四十天 课后练习

## 练习 1：源码阅读题 — `observeOn` 的内部队列调度
请阅读 RxJava 3 源码 `io/reactivex/rxjava3/internal/operators/observable/ObservableObserveOn.java`，重点分析 `ObserveOnObserver.drainNormal()` 方法。回答以下问题：
1. `drainNormal()` 中的 `missed` 计数器起什么作用？为什么使用 `addAndGet(-missed)` 而不是直接 `missed--`？
2. `observeOn` 为什么要维护一个内部队列（`SimpleQueue`）？如果不使用队列，直接在当前线程调用 `downstream.onNext(v)`，会出现什么问题？
3. 相比 `subscribeOn`，`observeOn` 为什么会引入额外的延迟？在什么场景下这种延迟会成为性能瓶颈？

## 练习 2：编码题 — 带背压的实时搜索
你正在开发一个 GitHub 仓库搜索页面，搜索框使用 `EditText`。用户输入速度可能快于网络响应速度。请使用 RxJava `Flowable` 实现以下需求：
1. 监听 `EditText` 的文本变化，使用 `debounce(300, TimeUnit.MILLISECONDS)` 减少无效请求；
2. 使用 `distinctUntilChanged()` 避免重复查询；
3. 使用 `switchMap` 发起网络请求，当新查询到达时自动取消上一个未完成的请求；
4. 使用 `BackpressureStrategy.LATEST`（或 `onBackpressureLatest`）处理用户输入过快导致的背压；
5. 最终结果在主线程更新 `RecyclerView`。
请写出完整的 RxJava 操作符链，并逐行解释每个操作符的作用。

## 练习 3：源码阅读题 — 为什么第一个 `subscribeOn` 生效
请阅读 `io/reactivex/rxjava3/internal/operators/observable/ObservableSubscribeOn.java`，分析 `subscribeActual` 方法。回答：
1. `ObservableSubscribeOn` 是如何将上游的订阅动作调度到目标 Scheduler 的？
2. 为什么在链中调用两次 `subscribeOn(Schedulers.io()).subscribeOn(Schedulers.computation())` 时，只有第一个 `io()` 生效？请结合源码解释。
3. 如果希望数据源的一部分操作在 `io()` 线程执行，另一部分在 `computation()` 线程执行，应该如何设计数据流？

## 练习 4：概念分析题 — 股票行情渲染方案对比
你正在设计一个实时股票行情 App，数据源每秒推送 1000+ 次价格更新，UI 图表需要以 60fps 渲染。请对比以下三种方案：

1. **RxJava `Flowable`** + `onBackpressureLatest()` + `sample(16, TimeUnit.MILLISECONDS)` + `observeOn(AndroidSchedulers.mainThread())`
2. **Kotlin `Flow`** + `conflate()` + `flowOn(Dispatchers.Default)` + 在 `Dispatchers.Main` 上 `collect`
3. **Kotlin `Flow`** + `buffer(Channel.CONFLATED)` + `collectLatest { delay(16); render(it) }`

请从以下维度评估：背压处理、帧率稳定性（jitter）、取消语义、内存稳定性、实现复杂度。最终推荐一种方案并说明理由。

## 练习 5：编码题 — 防止重复点击与错误恢复
你有一个提交按钮，用户快速连续点击时可能触发多次网络请求。请使用 RxJava 实现：
1. 使用 `throttleFirst(1, TimeUnit.SECONDS)` 防止 1 秒内的重复点击；
2. 点击后发起网络请求（`Single`）；
3. 网络请求失败时，自动重试 2 次；
4. 如果 2 次重试后仍然失败，显示 Toast 提示“提交失败，请稍后重试”；
5. 确保在 `Activity` 销毁时取消订阅，避免内存泄漏。
请提供完整的 RxJava 链和生命周期管理代码。

## 练习 6：场景思考题 — RxJava 与 Kotlin Flow 的选型
你的团队正在评估是否将现有项目的 RxJava 2 全面迁移到 Kotlin Coroutines/Flow。项目现状如下：
- 已有 200+ 个 RxJava 链，涵盖网络请求、数据库查询、UI 事件流、定时任务；
- 团队对 Kotlin 和协程有一定了解，但缺乏大规模 Flow 生产经验；
- 项目计划在未来 6 个月内进行一次大规模重构。
请回答：
1. 你会建议全面迁移、部分迁移还是维持现状？请给出理由。
2. 如果决定部分迁移，你会优先迁移哪些模块？保留哪些模块在 RxJava？
3. 在迁移过程中，如何处理 RxJava 与 Flow 的互操作？请给出具体代码示例（如 `Observable.asFlow()` 或 `flow.asObservable()`）。

## 练习 7：设计分析题 — 复杂数据流的组合
你正在开发一个电商商品详情页，需要同时发起以下 3 个网络请求：
- 请求 A：获取商品基本信息（必须）；
- 请求 B：获取商品评价列表（必须）；
- 请求 C：获取推荐商品列表（必须）。
页面只有在 3 个请求都完成后才能渲染。此外，如果任一请求失败，页面应显示错误状态并允许用户点击重试。请分别用 RxJava 的 `zip` 和 Kotlin Flow 的 `zip` 实现该需求，并比较两者在错误处理和重试机制上的差异。
