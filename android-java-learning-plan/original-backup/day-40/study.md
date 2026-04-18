# 第四十天：RxJava 核心 — 操作符、线程切换、背压、与 Kotlin Coroutines/Flow 对比

## 学习目标

- 深入掌握 RxJava 2/3 的核心类型（Observable、Flowable、Single、Maybe、Completable）及其适用边界。
- 精通常用操作符的分类与使用场景，能够根据业务需求组合出高效、可读的数据流。
- 彻底理解 `subscribeOn` 与 `observeOn` 的线程切换机制，能够阅读并分析 `ObservableSubscribeOn` 和 `ObserveOnObserver` 的源码。
- 掌握背压（Backpressure）的产生原因和应对策略，能够在高频率数据流中正确选择 `Flowable` 和背压策略。
- 能够系统对比 RxJava 与 Kotlin Coroutines/Flow 的优缺点，为项目做出合理的技术选型。

## 核心概念

### 1. RxJava 核心类型与冷热Observable

RxJava 2/3 提供了五种核心响应式类型：
- **Observable**：发射 0 到 N 个事件，不支持背压。适用于事件源本身频率可控或数据量有限的场景（如按钮点击、HTTP 响应）。
- **Flowable**：发射 0 到 N 个事件，支持背压（符合 Reactive Streams 规范）。适用于高频、大数据量或不可控速率的场景（如传感器数据、股票行情、数据库分页）。
- **Single**：只发射一个值或一个错误。适用于一次性查询（如 `GET` 请求返回单个对象）。
- **Maybe**：发射 0 或 1 个值，或一个错误。适用于可能为空的查询（如缓存查找）。
- **Completable**：不发射值，只表示操作完成或失败。适用于只关注副作用的场景（如写入数据库、上传文件）。

**冷 Observable（Cold Observable）**：每个订阅者都会触发独立的数据源执行。例如 `Observable.fromCallable { api.fetch() }`，每次 `subscribe` 都会发起一次新的网络请求。

**热 Observable（Hot Observable）**：数据源独立于订阅者存在，多个订阅者共享同一数据流。例如 `PublishSubject`、`BehaviorSubject`、`ConnectableObservable`。

### 2. 操作符分类与典型用法

操作符是 RxJava 的灵魂，按功能可分为以下几类：

- **创建操作符**：`create`、`just`、`fromCallable`、`fromIterable`、`interval`、`range`、`defer`。
- **变换操作符**：`map`、`flatMap`、`switchMap`、`concatMap`、`buffer`、`groupBy`、`scan`。
- **过滤操作符**：`filter`、`distinctUntilChanged`、`debounce`、`throttleFirst`、`throttleLast`、`skip`、`take`。
- **组合操作符**：`zip`、`merge`、`combineLatest`、`startWith`、`concat`、`amb`。
- **错误处理操作符**：`onErrorReturn`、`onErrorResumeNext`、`retry`、`retryWhen`。
- **工具操作符**：`doOnNext`、`doOnSubscribe`、`doOnDispose`、`delay`、`timeout`。

典型场景组合：
- **搜索框实时联想**：`PublishSubject` → `debounce(300ms)` → `distinctUntilChanged` → `switchMap { api.search(it) }` → `observeOn(mainThread)`。
- **下拉刷新 + 上拉加载**：`merge(refreshStream, loadMoreStream)` → `switchMap { fetchPage(it) }` → `scan { acc, page -> acc + page }`。
- **防止重复点击**：`throttleFirst(1, TimeUnit.SECONDS)`。

### 3. `subscribeOn` 与 `observeOn` 的线程切换机制

`subscribeOn` 决定**数据源（上游）**在哪个线程上执行。关键点：
- 只有第一个 `subscribeOn` 生效，后续 `subscribeOn` 会被忽略。
- 底层实现：`ObservableSubscribeOn` 将上游的 `subscribeActual` 包装为一个 `SubscribeTask`，提交到目标 `Scheduler` 的 `Worker` 中执行。

`observeOn` 决定**下游（观察者回调）**在哪个线程上接收事件。关键点：
- 每次调用 `observeOn` 都会生效，它会将后续所有操作符和最终观察者的执行线程切换到新的 Scheduler。
- 底层实现：`ObserveOnObserver` 维护一个内部队列（`SpscLinkedArrayQueue` 或 `SpscArrayQueue`），通过 `Scheduler.Worker` 周期性地将队列中的事件 drain 到下游。

Scheduler 类型：
- `Schedulers.io()`：无界线程池，适合网络、文件 I/O。注意线程数可能无限增长，不适合 CPU 密集型计算。
- `Schedulers.computation()`：CPU 核心数绑定的线程池，适合数学计算、数据处理。
- `AndroidSchedulers.mainThread()`：主线程（`Handler(Looper.getMainLooper())`），用于 UI 更新。
- `Schedulers.single()`：全局单线程执行器，适合需要顺序执行的全局任务。
- `Schedulers.trampoline()`：当前线程，但任务排队执行。常用于测试。

### 4. 背压（Backpressure）机制

背压发生在生产者发射速率超过消费者处理速率时。RxJava 2/3 中，`Flowable` 通过 Reactive Streams 的 `request(n)` 协议实现背压控制。

背压策略（`BackpressureStrategy`）：
- `BUFFER`：缓冲所有事件。默认使用 128 大小的缓冲区，可配置。风险：无限缓冲可能导致 `OutOfMemoryError`。
- `DROP`：当消费者跟不上时，丢弃最新发射的事件。
- `LATEST`：只保留最新的事件，丢弃之前的。适用于只需要最新状态的场景（如股票价格）。
- `ERROR`：当缓冲区溢出时，抛出 `MissingBackpressureException`。
- `MISSING`：不处理背压，完全依赖下游操作符或消费者自行处理。

操作符级背压控制：
- `onBackpressureBuffer()`、`onBackpressureDrop()`、`onBackpressureLatest()`。
- `sample(interval)`：按固定间隔采样，丢弃中间事件。

### 5. RxJava vs Kotlin Coroutines/Flow

| 维度 | RxJava 2/3 | Kotlin Coroutines/Flow |
|------|------------|------------------------|
| 学习曲线 | 陡峭（大量操作符和概念） | 中等（需要理解挂起函数和结构化并发） |
| 线程切换 | 显式 Scheduler | `Dispatchers` + `withContext` |
| 背压处理 | 内置多种策略（BUFFER/DROP/LATEST/ERROR） | `buffer`、`conflate`、`collectLatest` |
| 取消机制 | `Disposable.dispose()` | `Job.cancel()` + 协作式取消检查 |
| 组合异步任务 | `zip`、`merge`、`combineLatest` | `async/await`、`select`、`Flow.merge`、`Flow.combine` |
| 测试支持 | `TestObserver`、`TestScheduler`、`RxJavaPlugins` | `runTest`、`Turbine`、虚拟时间 |
| 与 Android 生命周期集成 | `RxLifecycle`、`AutoDispose` | `LifecycleScope`、`repeatOnLifecycle` |
| 互操作性 | `kotlinx-coroutines-rx2/3` | `Flow.asObservable()`、`Observable.asFlow()` |

选型建议：
- **已有大量 RxJava 代码库**：继续使用 RxJava，逐步在新建模块中引入 Coroutines/Flow。
- **全新项目且团队熟悉 Kotlin**：优先使用 Coroutines/Flow，代码更简洁，与 Kotlin 语言特性（如 `suspend` 函数、`Sequence`）融合更好。
- **高频事件流、复杂组合逻辑**：RxJava 的操作符生态更丰富，短期内在复杂流处理上仍有优势。

## 源码分析

### `ObservableSubscribeOn` 的线程切换

```java
@Override
public void subscribeActual(final Observer<? super T> observer) {
    final SubscribeOnParent<T> parent = new SubscribeOnParent<>(observer, source);
    observer.onSubscribe(parent);
    parent.setDisposable(scheduler.scheduleDirect(new SubscribeTask(parent)));
}
```
- 逐行解读：
  - 第 1 行：`subscribeActual` 是 `Observable` 的订阅入口。
  - 第 2 行：创建 `SubscribeOnParent`，它包装了下游的 `Observer` 和上游的 `ObservableSource`。
  - 第 3 行：向下游发送 `onSubscribe` 回调，传入 `Disposable`。
  - 第 4 行：将 `SubscribeTask`（一个 `Runnable`）提交到目标 `Scheduler` 中执行。`SubscribeTask` 内部会调用 `source.subscribe(parent)`，从而确保上游的数据源在目标线程上订阅和执行。
  - 这就是为什么只有第一个 `subscribeOn` 生效：因为上游的 `subscribe` 只发生一次，后续 `subscribeOn` 虽然也会包装，但无法重新调度已经订阅完成的上游。

### `ObserveOnObserver.drainNormal()` 的队列消费

```java
void drainNormal() {
    int missed = 1;
    final SimpleQueue<T> q = queue;
    final Observer<? super T> a = downstream;
    for (;;) {
        boolean d = done;
        T v = q.poll();
        boolean empty = v == null;
        if (checkTerminated(d, empty, a)) return;
        if (empty) {
            missed = addAndGet(-missed);
            if (missed == 0) break;
        } else {
            a.onNext(v);
        }
    }
}
```
- 逐行解读：
  - 第 1 行：`drainNormal` 是 `observeOn` 的核心消费循环，运行在 `Scheduler.Worker` 的线程上。
  - 第 2–4 行：获取内部队列 `queue` 和下游观察者 `downstream`。
  - 第 5 行：无限循环，持续从队列中消费事件。
  - 第 6–8 行：检查序列是否结束（`done`）以及队列是否为空。如果序列结束且队列为空，退出循环。
  - 第 9–11 行：如果队列为空但序列未结束，减少 `missed` 计数器。如果计数器归零，说明没有新事件需要处理，退出循环等待下一次调度。
  - 第 12 行：如果队列中有事件，调用下游的 `onNext(v)`，将事件传递出去。
  - `observeOn` 通过引入队列和 `Worker` 调度，实现了线程切换，但也引入了额外的内存开销和潜在延迟。

## 最佳实践

1. **高频或无限流使用 `Flowable`**：如传感器、滚动事件、实时行情，避免因 `MissingBackpressureException` 崩溃。
2. **`subscribeOn` 靠近数据源，`observeOn` 靠近消费者**：清晰的线程边界有助于减少不必要的线程切换和认知负担。
3. **避免无界 `flatMap`**：使用 `flatMap(maxConcurrency = 5)` 限制并发 inner Observable 数量，防止内存和线程爆炸。
4. **及时释放 `Disposable`**：在 `onDestroy`、`onCleared` 或 `onStop` 中调用 `disposables.clear()`，防止内存泄漏和过期的 UI 更新。
5. **搜索场景使用 `switchMap` 而非 `flatMap`**：`switchMap` 会在新查询到达时取消上一个未完成的请求，避免旧结果覆盖新结果。
6. **UI 状态流使用 `distinctUntilChanged`**：减少因相同状态重复发射导致的冗余 UI 渲染。
7. **错误处理要具体**：避免裸 `onError` 终止整个流。使用 `onErrorReturn`、`onErrorResumeNext` 或 `retryWhen` 进行精细化错误恢复。
8. **测试时使用 `TestScheduler` 和 `TestObserver`**：控制虚拟时间，验证操作符组合的正确性。

## 常见坑点

1. **多个 `subscribeOn` 的迷惑行为**：只有第一个生效，后续被忽略。很多开发者误以为可以在链中多次切换上游线程。
2. **`Observable` 用于背压敏感源**：如快速打字、股票行情，使用 `Observable` 会导致 `MissingBackpressureException`。
3. **`interval` 未释放 `Disposable`**：`interval` 是无限流，如果不清理 `Disposable`，会持续发射事件并持有引用，导致内存泄漏。
4. **`flatMap` 的结果乱序**：`flatMap` 按 inner Observable 的完成顺序合并结果。如果需要保持源顺序，应使用 `concatMap`。
5. **异常终止整个流**：RxJava 中未捕获的异常会终止序列。如果在 `onNext` 中抛出异常且没有操作符处理，流会中断，后续事件不再接收。
6. **`observeOn` 引入的延迟**：由于内部队列和调度机制，`observeOn` 会增加少量延迟。对于超低延迟场景（如游戏渲染），应谨慎使用。
7. **`zip` 的内存泄漏风险**：如果其中一个 Observable 发射远快于另一个，`zip` 会无限缓冲慢的一端，可能导致 OOM。

## 知识延伸

- **RxJava 的自定义操作符**：学习如何继承 `ObservableOperator` 或 `FlowableOperator`，实现业务专属的复用操作符。
- **Reactor 与 Project Reactor**：Spring 生态中的响应式框架，与 RxJava 设计哲学相似，但更符合 Reactive Streams 规范。了解两者的差异有助于服务端和客户端统一响应式编程模型。
- **Kotlin Flow 的 SharedFlow 与 StateFlow**：作为 RxJava `Subject` 和 `BehaviorSubject` 的替代，`SharedFlow` 和 `StateFlow` 提供了更轻量、与协程生命周期紧密集成的热流方案。
- **响应式编程与函数式编程**：深入学习函数式编程中的 Monad、Functor 概念，理解 RxJava 操作符背后的数学抽象，提升对复杂流组合的设计能力。
