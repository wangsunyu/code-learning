# 第四天：Java 并发全家桶（volatile/synchronized/AQS/线程池）→ Handler/Looper/AsyncTask 源码

## 学习目标

1. 系统掌握 Java 并发编程的核心原语：`volatile`、`synchronized`、`AbstractQueuedSynchronizer`（AQS）、`ReentrantLock`、`ThreadPoolExecutor`。
2. 将这些抽象映射到 Android 的线程模型，深入理解 `Handler`、`Looper`、`MessageQueue` 的设计与源码。
3. 通过阅读 `AsyncTask` 的 deprecated 源码，理解其设计缺陷和内存泄漏根因。
4. 建立“Android 并发 bug 大多是时序 bug”的意识，能够在代码审查中识别常见的线程安全问题。

---

## 核心概念一：volatile 与 synchronized

`volatile` 和 `synchronized` 是 Java 并发编程的两大基石，但它们的语义截然不同：

- **`volatile`**：保证可见性（visibility）和禁止指令重排序（ordering），但不保证复合操作的原子性。
  - 适用场景：简单的状态标志位（如 `boolean running = true`）。
  - 不适用场景：计数器、`check-then-act` 复合操作（如 `if (a != null && a.isReady())`）。

- **`synchronized`**：提供互斥性（mutual exclusion）和可见性。
  - 每个 Java 对象都有一个 monitor（监视器锁）。
  - ART 在 ARM64 上实现 monitor 时，使用对象头中的 thin lock（通过 CAS 竞争），竞争加剧时膨胀为 heavyweight mutex（futex）。

在 ARM64 上，`volatile` 的读写成本比 x86 高得多：

- `volatile` 读：对应 `ldar`（load-acquire）或 `dmb ishld`。
- `volatile` 写：对应 `stlr`（store-release）或 `dmb ishst`。

因此，在 Android 上滥用 `volatile` 作为“轻量锁”替代是危险的。

---

## 核心概念二：AbstractQueuedSynchronizer（AQS）

AQS 是 `java.util.concurrent` 的并发基础设施，是 `ReentrantLock`、`CountDownLatch`、`Semaphore`、`ThreadPoolExecutor`  worker 管理的核心。

AQS 的设计精髓在于 **策略与机制的分离**：

- **机制**：AQS 负责线程的排队（FIFO CLH 队列）、阻塞（`LockSupport.park`）和唤醒（`LockSupport.unpark`）。
- **策略**：子类通过实现 `tryAcquire` / `tryRelease`（独占模式）或 `tryAcquireShared` / `tryReleaseShared`（共享模式）来定义状态转换规则。

AQS 使用一个 `volatile int state` 来表示同步状态。例如：

- `ReentrantLock`：`state = 0` 表示锁空闲，`state > 0` 表示锁被持有（可重入）。
- `CountDownLatch`：`state` 表示剩余的计数。

逐行解读 `acquire(int arg)` 的核心逻辑：

```java
public final void acquire(int arg) {
    if (!tryAcquire(arg) &&
        acquireQueued(addWaiter(Node.EXCLUSIVE), arg))
        selfInterrupt();
}
```

1. `tryAcquire(arg)`：子类实现，尝试获取锁。如果成功，直接返回。
2. `addWaiter(Node.EXCLUSIVE)`：将当前线程封装为 `Node`，加入 CLH 队列尾部。
3. `acquireQueued(...)`：在队列中自旋（spin）或阻塞（park），直到前驱节点释放锁并唤醒自己。
4. `selfInterrupt()`：如果在阻塞期间收到了中断信号，恢复中断状态。

---

## 核心概念三：ThreadPoolExecutor

`ThreadPoolExecutor` 是 Java 线程池的底层实现，`Executors` 的便捷方法（如 `newCachedThreadPool`、`newFixedThreadPool`）都是它的包装。核心参数：

- `corePoolSize`：核心线程数，即使空闲也会保留（除非 `allowCoreThreadTimeOut`）。
- `maximumPoolSize`：最大线程数。
- `keepAliveTime`：非核心线程的空闲存活时间。
- `workQueue`：任务等待队列。
- `threadFactory`：创建线程的工厂，建议总是使用命名的 `ThreadFactory` 以便于调试。
- `rejectedExecutionHandler`：当线程数和队列都满时的拒绝策略。

**Android 上的最佳实践**：

- 永远不要使用无界队列（如 `LinkedBlockingQueue` 无参构造），因为它会隐藏背压（backpressure），导致任务无限堆积，最终 OOM 或 ANR。
- 永远不要使用 `Executors.newCachedThreadPool()`，因为它允许创建无限数量的线程，在移动设备上极易耗尽资源。
- 推荐配置：有界队列 + `CallerRunsPolicy`，让提交任务的线程自己执行，从而自然降速。

---

## 核心概念四：Handler、Looper、MessageQueue

Android 的主线程消息循环是 UI 线程模型的核心：

- **`Looper`**：每个线程最多一个，负责从 `MessageQueue` 中取出消息并分发给 `Handler`。
- **`MessageQueue`**：底层由 native 代码实现的优先级队列（按 `when` 时间排序）。
- **`Handler`**：消息的发送者和处理者。每个 `Handler` 在构造时绑定到一个 `Looper`。

逐行解读 `Looper.loop()`：

```java
public static void loop() {
    final Looper me = myLooper();
    if (me == null) {
        throw new RuntimeException("No Looper; Looper.prepare() wasn't called on this thread.");
    }
    final MessageQueue queue = me.mQueue;
    for (;;) {
        Message msg = queue.next(); // might block
        if (msg == null) {
            return;
        }
        msg.target.dispatchMessage(msg);
        msg.recycleUnchecked();
    }
}
```

1. `queue.next()`：从消息队列中取出下一个消息。如果队列为空，调用 `nativePollOnce` 进入阻塞。
2. `msg.target.dispatchMessage(msg)`：`target` 是发送该消息的 `Handler`，`dispatchMessage` 根据 `msg.callback`（Runnable）或 `Handler.handleMessage` 分发。
3. `msg.recycleUnchecked()`：将消息回收到对象池，避免频繁创建 `Message` 对象。

**native 层的唤醒机制**：

- `MessageQueue.next()` 调用 `nativePollOnce(ptr, timeoutMillis)`。
- native 层使用 Linux 的 `epoll_wait`（或 `kevent` on macOS）阻塞在一个 pipe/eventfd 上。
- 当 `Handler.sendMessageAtTime` 被调用时，会触发 `nativeWake(mPtr)`，向 pipe 写入一个字节，使 `epoll_wait` 返回，从而唤醒 looper 线程。

---

## 核心概念五：AsyncTask 的设计与缺陷

`AsyncTask` 在 API 30 中被正式废弃，其内部结构是理解 Android 并发演进的经典案例：

```java
public abstract class AsyncTask<Params, Progress, Result> {
    private final WorkerRunnable<Params, Result> mWorker;
    private final FutureTask<Result> mFuture;
    private static InternalHandler sHandler;
    ...
}
```

执行流程：

1. `execute(params)` -> 调用 `SerialExecutor.execute(mFuture)`。
2. `SerialExecutor` 使用 `ArrayDeque` 保证任务串行执行：前一个任务完成后，才提交下一个。
3. `mWorker` 在后台线程中执行 `doInBackground(params)`。
4. 结果通过 `sHandler`（绑定主线程 looper）发送 `MESSAGE_POST_RESULT`，最终调用 `onPostExecute(result)`。

**设计缺陷**：

- **串行执行**：默认 `SerialExecutor` 导致任务排队，前一个耗时任务会阻塞后续所有任务。
- **内存泄漏**：如果 `AsyncTask` 是匿名内部类，它会隐式持有外部 `Activity` 引用。当 `Activity` 被销毁但 `AsyncTask` 仍在执行时，`MESSAGE_POST_RESULT` 在 `sHandler` 中排队，导致 `Activity` 无法被回收。
- **配置变化**：屏幕旋转等配置变化会销毁并重建 `Activity`，旧的 `AsyncTask` 回调会更新已销毁的 `Activity` UI，导致 crash 或泄漏。

---

## 源码分析：AQS acquire 逻辑逐行解读

```java
public final void acquire(int arg) {
    if (!tryAcquire(arg) &&
        acquireQueued(addWaiter(Node.EXCLUSIVE), arg))
        selfInterrupt();
}
```

1. `tryAcquire(arg)`：快速路径。如果锁空闲，通过 CAS 将 `state` 从 0 设为 1，并设置 `exclusiveOwnerThread` 为当前线程。
2. `addWaiter(Node.EXCLUSIVE)`：慢速路径。创建一个新 `Node`，通过 CAS 将其设为队列尾部。如果 CAS 失败，进入 `enq(node)` 自旋直到成功。
3. `acquireQueued(node, arg)`：节点进入队列后，检查前驱是否是头节点。如果是，再次尝试 `tryAcquire`。如果失败，调用 `shouldParkAfterFailedAcquire` 将前驱状态设为 `SIGNAL`，然后调用 `LockSupport.park(this)` 阻塞。
4. 当前驱节点释放锁时，会调用 `unparkSuccessor`，唤醒后继节点。被唤醒的线程从 `park` 返回，再次尝试 `tryAcquire`。

这就是 `ReentrantLock.lock()` 的底层实现。

---

## 源码分析：Handler/Looper 源码逐行解读

`Handler.sendMessageAtTime` 的调用链：

```java
public boolean sendMessageAtTime(Message msg, long uptimeMillis) {
    MessageQueue queue = mQueue;
    if (queue == null) {
        return false;
    }
    return enqueueMessage(queue, msg, uptimeMillis);
}

private boolean enqueueMessage(MessageQueue queue, Message msg, long uptimeMillis) {
    msg.target = this;
    return queue.enqueueMessage(msg, uptimeMillis);
}
```

`MessageQueue.enqueueMessage` 将消息按 `when` 插入队列，并调用 `nativeWake`：

```java
boolean enqueueMessage(Message msg, long when) {
    synchronized (this) {
        msg.when = when;
        Message p = mMessages;
        if (p == null || when == 0 || when < p.when) {
            msg.next = p;
            mMessages = msg;
            needWake = mBlocked;
        } else {
            // 按时间顺序插入中间
            ...
        }
        if (needWake) {
            nativeWake(mPtr);
        }
    }
    return true;
}
```

关键结论：

- `MessageQueue` 的入队和出队操作都受 `synchronized (this)` 保护。
- `nativeWake` 只在 looper 线程处于阻塞状态（`mBlocked = true`）时才会调用，避免不必要的系统调用。

---

## 最佳实践

1. `volatile` 仅用于简单的状态标志；永远不要用于计数器或复合条件检查。
2. 需要超时、可中断或公平锁时，优先使用 `ReentrantLock` 而不是 `synchronized`。
3. 在 Android 上，网络请求、磁盘 IO、复杂计算必须放在后台线程；使用 `HandlerThread`、`ThreadPoolExecutor` 或 Kotlin Coroutines。
4. 在 `Activity.onDestroy()` 或 `Fragment.onDestroyView()` 中，务必调用 `handler.removeCallbacksAndMessages(null)`，清除所有待处理的消息和 Runnable。
5. 直接使用 `ThreadPoolExecutor` 而不是 `Executors` 的便捷方法；必须指定有界队列、命名 `ThreadFactory` 和明确的拒绝策略。
6. 避免在后台线程中直接操作 UI；始终通过 `Handler`、`runOnUiThread` 或 `View.post` 切回主线程。
7. 不要在新代码中使用 `AsyncTask`；已有代码应逐步迁移到 `Executor` + `Handler`、Kotlin Coroutines 或 `WorkManager`。

---

## 常见坑点

1. **把 `volatile` 当轻量锁用**：`volatile` 不保证原子性，`i++` 在 `volatile int i` 上仍然是线程不安全的。
2. **Handler 内存泄漏**：非静态内部 `Handler` 持有外部 `Activity` 的隐式引用。应使用静态嵌套类 + `WeakReference`。
3. **ThreadPoolExecutor 无界队列**：任务在高峰期无限堆积，最终导致 OOM 或主线程 ANR。
4. **误以为 `AsyncTask` 默认并行执行**：默认是串行的。调用 `executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR, ...)` 才会并行，但这会改变行为且容易遗漏。
5. **在子线程中创建 `Handler` 未调用 `Looper.prepare()`**：抛出 `RuntimeException`。应使用 `HandlerThread` 或在创建 `Handler` 前正确准备 Looper。
6. **`removeCallbacksAndMessages(null)` 的粒度问题**：`null` 表示移除该 `Handler` 的所有消息。如果需要保留某些消息，应使用特定 `token` 或 `what` 进行精确移除。
7. **在 `synchronized` 块中执行耗时操作**：持有 monitor 期间执行网络请求或磁盘 IO，会导致其他线程长时间阻塞，降低并发度。

---

## 知识延伸

- **Kotlin Coroutines 的 Dispatcher 映射**：`Dispatchers.Main` 本质上就是一个绑定主线程 `Looper` 的 `Handler`。`Dispatchers.Default` 是一个基于 `ForkJoinPool` 理念的工作窃取线程池，在 Android 上由 `java.util.concurrent` 实现。
- **ART 的 Monitor 实现**：ART 的对象头（object header）包含 lock word。轻量级锁使用 CAS 竞争 lock word；竞争失败后，lock word 被替换为指向 monitor 对象的指针，进入重量级锁（futex）。
- **Java 19+ 虚拟线程（Project Loom）**：虚拟线程目前不在 Android 路线图中。Android 开发者应继续以线程池、HandlerThread、Coroutines 为主要并发工具。
- **MessageQueue.IdleHandler**：当消息队列空闲时（即 `next()` 阻塞前），会调用注册的 `IdleHandler`。这是实现延迟初始化、低优先级任务调度的利器，但不要在 `IdleHandler` 中执行耗时操作。
