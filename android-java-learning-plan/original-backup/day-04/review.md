# 第四天习题逐题讲解与评分标准

## 评分标准（共 7 题，满分 100 分）

| 维度 | 权重 | 说明 |
|------|------|------|
| 线程池与 AQS 编码 | 25% | 配置是否正确、锁实现是否健壮、压力测试是否通过 |
| Handler/Looper 源码理解 | 25% | 对 native 唤醒机制、线程安全、消息生命周期的描述是否准确 |
| 内存泄漏分析 | 20% | 能否准确画出引用链、给出无泄漏重构、讨论替代方案 |
| AsyncTask 与迁移思维 | 15% | 序列图是否准确、泄漏根因分析是否到位、迁移方案是否务实 |
| 并发设计深度 | 15% | DCL 分析、Kotlin object 对比、Coroutine 替代讨论 |

---

## 习题 1：实现有界线程池

### 参考答案

```java
ThreadPoolExecutor pool = new ThreadPoolExecutor(
    2,                      // corePoolSize
    4,                      // maximumPoolSize
    60L, TimeUnit.SECONDS,
    new ArrayBlockingQueue<>(2), // 有界队列，容量 2
    new ThreadFactory() {
        private final AtomicInteger count = new AtomicInteger(1);
        @Override
        public Thread newThread(Runnable r) {
            return new Thread(r, "Uploader-" + count.getAndIncrement());
        }
    },
    new ThreadPoolExecutor.CallerRunsPolicy()
);
```

### 核心思路分析

- 任务 1~2：直接交给核心线程执行。
- 任务 3~4：核心线程已满，进入队列（队列容量 2）。
- 任务 5~6：队列已满，创建非核心线程（最多到 maxPoolSize=4）。
- 任务 7~10：线程数已达 4，队列也满，触发 `CallerRunsPolicy`，由提交任务的线程（caller）自己执行。

如果将拒绝策略改为 `DiscardPolicy`，第 7~10 个任务会被静默丢弃，不会执行也不会报错。这在业务上是灾难性的：用户上传了文件但没有任何反馈。因此，移动应用中的线程池几乎不应该使用 `DiscardPolicy`。

### 常见错误提醒

- 使用无界队列（如 `LinkedBlockingQueue` 无参），导致永远达不到 `maximumPoolSize`，背压失效。
- 没有解释 `CallerRunsPolicy` 的行为，误以为它是“报错”或“丢弃”。
- 没有为线程池命名，导致调试时无法区分线程来源。

---

## 习题 2：手写 AQS 互斥锁

### 参考答案

```java
public final class MiniAqsLock {
    private final Sync sync = new Sync();

    private static final class Sync extends AbstractQueuedSynchronizer {
        @Override
        protected boolean tryAcquire(int acquires) {
            return compareAndSetState(0, 1);
        }

        @Override
        protected boolean tryRelease(int releases) {
            setState(0);
            return true;
        }
    }

    public void lock() { sync.acquire(1); }
    public void unlock() { sync.release(1); }
    public boolean tryLock(long timeout, TimeUnit unit) throws InterruptedException {
        return sync.tryAcquireNanos(1, unit.toNanos(timeout));
    }
}
```

### 核心思路分析

- `tryAcquire` 使用 CAS 将 `state` 从 0 设为 1。由于是非重入锁，不需要记录持有线程。
- `tryRelease` 必须返回 `true`，否则 AQS 的 `release` 方法不会唤醒后继节点。如果忘记清除 `state`，锁将永远处于被占用状态，后续线程无法获取。

### 常见错误提醒

- 在 `tryAcquire` 中使用 `setState(1)` 而不是 CAS，导致非原子操作，多个线程可能同时获取锁。
- `tryRelease` 没有返回 `true`，导致队列中的线程永远不被唤醒。
- 没有使用 `finally { unlock(); }`，导致异常时锁无法释放。

---

## 习题 3：阅读 AOSP 源码 — Handler/Looper 唤醒机制

### 参考答案

**`Looper.loop()` 的循环体**：

1. `Message msg = queue.next();`：从消息队列中取出下一个消息。如果队列为空，阻塞等待。
2. `if (msg == null) return;`：如果消息队列已退出（`quit()`），结束循环。
3. `msg.target.dispatchMessage(msg);`：将消息分发给发送它的 Handler。
4. `msg.recycleUnchecked();`：将消息回收到对象池。

**`nativePollOnce` 的阻塞与返回**：

- 当消息队列为空，或下一个消息的 `when` 时间尚未到达时，`nativePollOnce` 会传入一个超时时间，调用 `epoll_wait` 阻塞。
- 当有新消息入队且需要立即处理时，`nativeWake` 被调用，`epoll_wait` 立即返回。
- 如果超时时间到达（如延迟消息到点了），`epoll_wait` 也会返回。

**`nativeWake` 的同步原语**：

native 层使用 Linux 的 `epoll` + `eventfd`（或 pipe）实现。`nativeWake` 向 `eventfd` 写入一个计数，`epoll_wait` 检测到可读事件后返回。

**`enqueueMessage` 的线程安全**：

`MessageQueue.enqueueMessage` 的入队逻辑被 `synchronized (this)` 包裹。因此，即使多个线程同时发送消息，入队操作也是互斥的，`mMessages` 链表不会被破坏。

### 常见错误提醒

- 认为 `Looper.loop()` 是 busy-waiting，实际上它在空队列时会通过 `epoll` 阻塞。
- 将 `nativeWake` 与 Java 层的 `Object.notify()` 混淆。
- 没有注意到 `enqueueMessage` 中的 `synchronized` 块，误以为 `MessageQueue` 是无锁的。

---

## 习题 4：消除 Handler 内存泄漏

### 参考答案

**泄漏链分析**：

- 匿名内部类 `Handler` 持有外部 `LeakyActivity` 的隐式引用。
- `Handler` 被用作 `Message.target`，因此 `Message` 持有 `Handler` 引用。
- `Message` 被加入 `MessageQueue`，而 `MessageQueue` 与主线程 `Looper` 生命周期一样长（通常等于应用生命周期）。
- 因此，即使 `LeakyActivity` 被销毁，只要 `MessageQueue` 中还有未处理的 `Message`，`LeakyActivity` 就无法被 GC 回收。

**无泄漏重构**：

```java
public class SafeActivity extends Activity {
    private final SafeHandler handler = new SafeHandler(this);

    private static class SafeHandler extends Handler {
        private final WeakReference<Activity> ref;

        SafeHandler(Activity activity) {
            super(Looper.getMainLooper());
            this.ref = new WeakReference<>(activity);
        }

        @Override
        public void handleMessage(Message msg) {
            Activity activity = ref.get();
            if (activity == null || activity.isDestroyed()) {
                return;
            }
            // 更新 UI
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
    }
}
```

**替代方案讨论**：

如果 `handleMessage` 需要更新多个 UI 控件，逐一使用 `WeakReference` 会很繁琐。更好的方案是使用 **Lifecycle-aware 组件**：

- `LiveData` + `Observer`：自动处理生命周期绑定，无需手动清理。
- Kotlin Coroutines + `lifecycleScope.launch`：协程会在生命周期销毁时自动取消。

### 常见错误提醒

- 只使用 `WeakReference` 但没有在 `onDestroy()` 中移除消息，导致 `Message` 仍在队列中循环（虽然不会泄漏 Activity，但会浪费 CPU）。
- 将 `Handler` 改为静态类但没有使用 `WeakReference`，仍然持有强引用。
- 没有解释 `Message` 和 `MessageQueue` 在泄漏链中的作用。

---

## 习题 5：AsyncTask 内部流程分析

### 参考答案

**序列图（文字版）**：

```
调用者
  |-- execute(params) -->
AsyncTask
  |-- mFuture -> SerialExecutor.execute() -->
SerialExecutor
  | 将 mFuture 包装后入队 mTasks
  | 如果 mActive == null，scheduleNext()
  |-- THREAD_POOL_EXECUTOR.execute(mActive) -->
ThreadPoolExecutor (后台线程)
  |-- WorkerRunnable.call() -->
  |-- doInBackground(params) -->
  | 结果存入 FutureTask
FutureTask 完成
  |-- InternalHandler.sendMessage(MESSAGE_POST_RESULT) -->
InternalHandler (主线程 Looper)
  |-- onPostExecute(result) -->
调用者 UI 更新
```

**`SerialExecutor` 的串行保证**：

```java
private static class SerialExecutor implements Executor {
    final ArrayDeque<Runnable> mTasks = new ArrayDeque<>();
    Runnable mActive;

    public synchronized void execute(final Runnable r) {
        mTasks.offer(new Runnable() {
            public void run() {
                try { r.run(); } finally { scheduleNext(); }
            }
        });
        if (mActive == null) scheduleNext();
    }

    protected synchronized void scheduleNext() {
        if ((mActive = mTasks.poll()) != null) {
            THREAD_POOL_EXECUTOR.execute(mActive);
        }
    }
}
```

每个任务在执行完毕后（`finally` 块中）才会触发下一个任务的调度，从而保证严格串行。

**优点**：避免多任务并发导致的共享状态竞争；**缺点**：前一个耗时任务会阻塞后续所有任务（head-of-line blocking）。

**内存泄漏根因**：

- `AsyncTask` 如果是匿名内部类，持有 `Activity` 强引用。
- `AsyncTask` 实例被 `FutureTask` 引用，`FutureTask` 被 `SerialExecutor` 的队列引用。
- 即使 `Activity` 被销毁，`SerialExecutor` 队列中的任务仍会继续执行，最终通过 `InternalHandler` 向主线程发送 `MESSAGE_POST_RESULT`。
- `MESSAGE_POST_RESULT` 的 `obj` 是 `AsyncTaskResult`，其中包含 `AsyncTask` 实例，从而间接持有 `Activity` 引用，直到消息被处理。

**迁移方案**（从低到高）：

1. 将 `AsyncTask` 替换为 `Executor` + `Handler` 组合，手动管理生命周期和回调。（成本低，但代码量增加）
2. 使用 Kotlin Coroutines（`lifecycleScope.launch` + `withContext(Dispatchers.IO)`）。（成本中等，需要 Kotlin 和协程学习曲线）
3. 对于可延迟、有保证执行需求的任务，迁移到 `WorkManager`。（成本高，但最健壮，适用于后台上传、同步等场景）

### 常见错误提醒

- 认为 `AsyncTask` 默认并行执行，没有意识到 `SerialExecutor` 的存在。
- 泄漏分析只提到 `Activity` 引用，没有追溯到 `SerialExecutor` 队列和 `InternalHandler` 消息。
- 迁移方案过于激进，没有考虑遗留代码的渐进式改造。

---

## 习题 6：并发下的单例模式

### 参考答案

**DCL + volatile 实现**：

```java
public class EventBus {
    private static volatile EventBus instance;

    private EventBus() {}

    public static EventBus getInstance() {
        if (instance == null) {
            synchronized (EventBus.class) {
                if (instance == null) {
                    instance = new EventBus();
                }
            }
        }
        return instance;
    }
}
```

**为什么必须 `volatile`**：

`new EventBus()` 在字节码层面分为三步：

1. 分配内存
2. 初始化对象（构造器执行）
3. 将引用赋值给 `instance`

如果没有 `volatile`，编译器和 CPU 可能将第 3 步重排序到第 2 步之前。此时另一个线程可能在 `instance` 尚未完全构造时就拿到引用，导致访问到未初始化的对象。

**三种实现对比**：

| 实现 | 性能 | 复杂度 | 延迟初始化 |
|------|------|--------|------------|
| synchronized 静态方法 | 中（每次获取都同步） | 低 | 是 |
| DCL + volatile | 高（首次后无同步） | 中 | 是 |
| static final 饿汉式 | 高（无同步） | 低 | 否 |

**Kotlin `object`**：

Kotlin `object` 编译后等价于 Java 的 **静态初始化块（饿汉式）**，由类加载机制保证线程安全。它不存在 DCL 的指令重排序问题，但也不支持延迟初始化（除非使用 `by lazy`）。

### 常见错误提醒

- DCL 实现中忘记加 `volatile`，导致潜在的半初始化对象问题。
- 认为 `synchronized` 静态方法性能与 DCL 相同，忽略了 DCL 在首次初始化后无锁的优势。
- 混淆 Kotlin `object` 和 `by lazy` 的线程安全机制。

---

## 习题 7：自定义 Looper 线程

### 参考答案

```java
public class WorkerActivity extends Activity {
    private HandlerThread workerThread;
    private Handler workerHandler;
    private Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        workerThread = new HandlerThread("WorkerThread");
        workerThread.start();
        workerHandler = new Handler(workerThread.getLooper());

        workerHandler.post(() -> {
            // 任务 A（后台）
            final String result = doTaskA();
            mainHandler.post(() -> {
                // 更新 UI
                updateUi(result);
                // UI 更新后，继续任务 B
                workerHandler.post(() -> doTaskB());
            });
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        workerHandler.removeCallbacksAndMessages(null);
        workerThread.quitSafely();
    }
}
```

### 核心思路分析

- `HandlerThread` 封装了 `Looper.prepare()` 和 `Looper.loop()`，简化了后台 Looper 线程的创建。
- `quitSafely()` 会等待所有已入队消息处理完毕后再退出，避免任务被强制中断。
- 使用 `mainHandler` 作为桥梁，在后台和主线程之间切换。

**与 Kotlin Coroutines 的对比**：

```kotlin
lifecycleScope.launch {
    val result = withContext(Dispatchers.IO) { doTaskA() }
    updateUi(result)
    withContext(Dispatchers.IO) { doTaskB() }
}
```

本质区别：

- `HandlerThread` 是基于消息队列和回调的异步模型，代码呈“回调地狱”趋势，任务依赖关系通过嵌套 `post` 表达。
- Coroutines 是基于挂起函数的顺序编程模型，代码看起来像同步代码，但底层仍然使用 `Handler`（`Dispatchers.Main`）和线程池（`Dispatchers.IO`）调度。

### 常见错误提醒

- 创建 `Handler` 时传入 `workerThread.getLooper()` 前没有调用 `workerThread.start()`，导致 `getLooper()` 返回 null 或阻塞。
- `onDestroy()` 中只调用 `quit()` 而不清理 `workerHandler` 的消息，可能导致任务在退出前被丢弃。
- 没有使用 `quitSafely()`，导致正在执行的后台任务被暴力中断，数据可能处于不一致状态。
