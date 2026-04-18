# 第四十天 作业批改标准

## 评分维度

| 维度 | 权重 | 说明 |
|------|------|------|
| observeOn 源码理解 | 15% | 对 drainNormal、missed 计数器、队列作用的分析是否准确 |
| 实时搜索实现 | 20% | Flowable 链是否完整，背压和 switchMap 使用是否正确 |
| subscribeOn 源码理解 | 15% | 对 ObservableSubscribeOn 和第一个 subscribeOn 生效的解释是否到位 |
| 股票行情方案对比 | 15% | 三种方案的评估是否全面，推荐是否有技术依据 |
| 防重点击与错误恢复 | 15% | throttleFirst、retry、Disposable 管理是否正确 |
| RxJava vs Flow 选型 | 15% | 迁移策略是否合理，互操作示例是否正确 |

## 参考答案

### 练习 1
1. `missed` 计数器用于跟踪自上次 drain 以来新到达的事件批次数量。`addAndGet(-missed)` 是原子操作，确保在多线程环境下（生产者线程入队、Worker 线程出队）正确更新计数器，避免竞态条件。
2. `observeOn` 维护内部队列是因为事件可能在上游线程高速生产，而下游 `Scheduler.Worker` 以固定频率调度消费。队列起到缓冲和线程解耦的作用。如果没有队列，上游每生产一个事件就要直接调用下游 `onNext`，这会阻塞上游线程，且无法利用 Scheduler 的批量调度优化。
3. `observeOn` 的延迟来自：事件先进入队列，等待 `Scheduler.Worker` 下一次调度时才能被消费。在超低延迟场景（如高频游戏渲染、实时音频）中，这种调度延迟可能成为瓶颈。`subscribeOn` 只是改变订阅线程，不引入额外队列，因此没有这种延迟。

### 练习 2
```kotlin
val disposables = CompositeDisposable()

disposables.add(
    Flowable.create({ emitter: FlowableEmitter<String> ->
        editText.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                s?.toString()?.let { emitter.onNext(it) }
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
    }, BackpressureStrategy.LATEST)
        .debounce(300, TimeUnit.MILLISECONDS)
        .distinctUntilChanged()
        .switchMap { query ->
            api.searchRepositories(query)
                .subscribeOn(Schedulers.io())
                .toFlowable()
        }
        .observeOn(AndroidSchedulers.mainThread())
        .subscribe(
            { results -> adapter.submitList(results) },
            { error -> Log.e("Search", "Error", error) }
        )
)
```
逐行解释：
- `Flowable.create`：将 EditText 的文本变化事件转换为响应式流，使用 `LATEST` 策略，当消费者跟不上时只保留最新输入。
- `debounce`：等待用户停止输入 300ms 后才发射事件，减少无效请求。
- `distinctUntilChanged`：如果连续两次输入相同，跳过第二次。
- `switchMap`：将查询字符串映射为网络请求。如果新查询到达时旧请求尚未完成，自动取消旧请求的订阅。
- `observeOn(mainThread)`：将结果切换到主线程更新 UI。

### 练习 3
1. `ObservableSubscribeOn.subscribeActual` 将上游的 `subscribe` 动作包装为 `SubscribeTask`，通过 `scheduler.scheduleDirect` 提交到目标 Scheduler 执行。
2. 当链中存在两个 `subscribeOn` 时，第二个 `subscribeOn` 包装的是已经被第一个 `subscribeOn` 调度过的 `Parent` Observable。此时第二个 `subscribeOn` 虽然也会创建 `SubscribeTask`，但它调度的是“订阅第二个 `subscribeOn` 包装器”这个动作，而不是最上游数据源的订阅。因此最上游数据源仍然在第一个 Scheduler 上执行。
3. 如果希望不同部分在不同线程执行，应在数据流中间插入 `observeOn` 切换下游线程。例如：数据源读取在 `io()`，数据处理在 `computation()`，UI 更新在 `mainThread()`。

### 练习 4
| 维度 | RxJava Flowable | Kotlin Flow conflate | Kotlin Flow buffer+collectLatest |
|------|-----------------|----------------------|----------------------------------|
| 背压处理 | onBackpressureLatest 丢弃旧值 | conflate 保留最新值 | collectLatest 取消旧渲染任务 |
| 帧率稳定性 | 高（sample 固定 16ms） | 高 | 高（但依赖协程调度） |
| 取消语义 | Disposable.dispose() | Job.cancel() | Job.cancel() + 内部 delay 检查 |
| 内存稳定性 | 高（队列大小可控） | 高 | 高 |
| 实现复杂度 | 中 | 低 | 中 |

**推荐方案**：如果项目已经使用 RxJava，推荐方案 1（RxJava Flowable + onBackpressureLatest + sample）。`sample(16ms)` 能精确控制 UI 刷新频率，`onBackpressureLatest` 确保内存稳定，且 RxJava 的 Scheduler 控制更成熟。如果是全新 Kotlin 项目，方案 2（`conflate`）代码更简洁，与协程生命周期集成更好。

### 练习 5
```kotlin
val disposables = CompositeDisposable()

val submitClicks = RxView.clicks(submitButton)
    .throttleFirst(1, TimeUnit.SECONDS)
    .flatMapSingle {
        api.submitData()
            .subscribeOn(Schedulers.io())
            .retry(2)
    }
    .observeOn(AndroidSchedulers.mainThread())
    .subscribe(
        { result -> showSuccess(result) },
        { error -> showToast("提交失败，请稍后重试") }
    )

disposables.add(submitClicks)

override fun onDestroy() {
    super.onDestroy()
    disposables.clear()
}
```
关键点：`throttleFirst` 防止重复点击；`retry(2)` 在失败时自动重试 2 次；`CompositeDisposable.clear()` 在 Activity 销毁时取消订阅。

### 练习 6
1. **建议部分迁移**。全面迁移 200+ 条 RxJava 链在 6 个月内风险过高，且团队缺乏大规模 Flow 生产经验。维持现状会错失 Kotlin 协程带来的代码简洁性和结构化并发优势。
2. **优先迁移模块**：
   - 优先迁移：新建模块、简单的网络请求链、与 ViewModel 生命周期紧密集成的 UI 状态流。
   - 保留 RxJava：复杂的事件组合流（如 `combineLatest`、`groupBy`）、高频背压敏感流、已有完善单元测试覆盖的模块。
3. **互操作示例**：
```kotlin
// RxJava Observable -> Kotlin Flow
val flow = observable.asFlow()

// Kotlin Flow -> RxJava Observable
val observable = flow.asObservable()

// RxJava Single -> Kotlin suspend 函数
val result = single.await()
```
在迁移过渡期，可以在模块边界使用互操作桥接，逐步替换内部实现。

### 练习 7
**RxJava zip 实现**：
```kotlin
val disposable = Single.zip(
    api.getProductInfo(productId),
    api.getReviews(productId),
    api.getRecommendations(productId),
    { info, reviews, recommendations ->
        ProductDetailPage(info, reviews, recommendations)
    }
)
    .subscribeOn(Schedulers.io())
    .observeOn(AndroidSchedulers.mainThread())
    .subscribe(
        { page -> render(page) },
        { error -> showErrorAndRetry() }
    )
```

**Kotlin Flow zip 实现**：
```kotlin
viewModelScope.launch {
    try {
        val page = flow {
            emit(api.getProductInfo(productId))
        }.zip(flow { emit(api.getReviews(productId)) }) { info, reviews ->
            info to reviews
        }.zip(flow { emit(api.getRecommendations(productId)) }) { pair, recs ->
            ProductDetailPage(pair.first, pair.second, recs)
        }.flowOn(Dispatchers.IO)
            .single()
        render(page)
    } catch (e: Exception) {
        showErrorAndRetry()
    }
}
```

**差异比较**：
- RxJava 的 `zip` 会自动等待所有 Single 完成，任一失败会立即终止整个 zip 并传递错误到 `onError`。
- Kotlin Flow 的 `zip` 行为类似，但错误处理需要使用 `try/catch` 块。Flow 的重试可以使用 `retry(2)` 操作符，与 RxJava 的 `retry` 类似。
- RxJava 的错误恢复更灵活（`onErrorResumeNext` 可替换为备用数据），Flow 的错误恢复目前操作符生态稍弱，但可通过 `catch` 实现基本恢复。

## 常见错误提醒

1. **使用 Observable 代替 Flowable 处理快速输入**：导致 `MissingBackpressureException` 崩溃，尤其在低性能设备上更容易复现。
2. **switchMap 与 flatMap 混淆**：搜索场景误用 `flatMap`，导致旧请求的结果覆盖新请求的结果。
3. **Disposable 未清理**：在 `ViewModel.onCleared` 或 `Activity.onDestroy` 中忘记调用 `disposables.clear()`，造成内存泄漏和过期的 UI 更新。
4. **subscribeOn 位置错误**：将 `subscribeOn(Schedulers.io())` 放在链的最末尾，误以为它会将最终订阅切换到 io 线程，实际上只有第一个 subscribeOn 生效。
5. **retry 无限重试**：使用 `retry()` 不带参数，导致网络请求在持续失败时无限重试，耗尽电池和服务器资源。
