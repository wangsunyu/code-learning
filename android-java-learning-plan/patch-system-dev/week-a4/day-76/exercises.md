# Day 76 课后练习：跨线程通信 — Handler vs 回调接口

## 练习 1：必做 — 无内存泄漏的 Handler 封装（50 分）

### 需求

实现一个 `LeakSafeHandler` 类，满足以下要求：

1. 继承 `Handler`，绑定到主线程 Looper。
2. 使用 `WeakReference` 持有外部 Activity（或任意目标对象）。
3. 在 `handleMessage` 中，如果目标对象已被 GC 回收或 Activity 已销毁（`isFinishing()`），则忽略该消息。
4. 提供 `sendProgress(int progress)` 和 `sendComplete(String result)` 等类型安全的发送方法。
5. 目标 Activity 需实现一个 `ProgressTarget` 接口，包含 `onProgress(int)` 和 `onComplete(String)` 方法。

### 提示

- `WeakReference` 的 `get()` 方法可能返回 `null`，必须判空。
- `handleMessage` 中不要直接操作 UI，而是调用目标接口的方法。
- 考虑 `isFinishing()` 和 `isDestroyed()`（API 17+）的双重判断。

### 验收标准

- [ ] `LeakSafeHandler` 是 `static` 内部类或独立类。
- [ ] 使用 `WeakReference<ProgressTarget>` 持有目标。
- [ ] 目标被回收后，消息被静默丢弃，不崩溃。
- [ ] Activity 旋转（配置变更）后，旧 Handler 的消息不再影响旧 Activity。

---

## 练习 2：必做 — 回调接口 + 主线程切换封装（50 分）

### 需求

实现一个 `BackgroundExecutor` 类，封装"子线程执行 + 主线程回调"的常见模式。

1. 提供 `execute(BackgroundTask<T> task, Callback<T> callback)` 方法：
   - `BackgroundTask` 是一个接口，包含 `T run()` 方法（在子线程执行）。
   - `Callback` 是一个接口，包含 `onSuccess(T result)` 和 `onFailure(Exception e)` 方法（在主线程执行）。
2. 内部使用 `ExecutorService`（FixedThreadPool，核心线程数 2）执行后台任务。
3. 任务完成后，自动通过 `Handler(Looper.getMainLooper())` 将结果回调到主线程。
4. 提供 `cancelAll()` 方法：取消所有未执行的任务，并关闭线程池。
5. 防范内存泄漏：`Callback` 使用 `WeakReference` 包装，如果调用方已被回收，则不执行回调。

### 提示

- `ExecutorService` 提交任务返回 `Future<T>`，可用于取消。
- 保存所有 `Future` 的列表，在 `cancelAll()` 中遍历取消。
- 回调前判空：
  ```java
  Callback<T> cb = weakCallback.get();
  if (cb == null) return;
  ```

### 验收标准

- [ ] 后台任务确实在子线程执行（打印线程名验证）。
- [ ] 回调确实在主线程执行（打印线程名验证）。
- [ ] 任务抛出异常时，`onFailure` 在主线程被调用。
- [ ] `cancelAll()` 后，未开始执行的任务不再运行，已开始的任务不受影响。
- [ ] Activity 销毁后，即使任务完成，也不会对已销毁的 Activity 执行回调。
