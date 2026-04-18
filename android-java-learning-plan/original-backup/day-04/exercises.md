# 第四天课后习题

## 习题 1：实现有界线程池（编码题）

你正在开发一个图片上传模块，需要限制并发上传数量，同时在队列满时让提交者自己执行以自然降速。

要求：
1. 创建一个 `ThreadPoolExecutor`，参数为：`corePoolSize = 2`，`maximumPoolSize = 4`，有界队列 `ArrayBlockingQueue` 容量为 2，拒绝策略为 `CallerRunsPolicy`。
2. 提交 10 个任务，每个任务 sleep 500ms 并打印执行线程名。
3. 解释执行顺序：为什么前 4 个任务、第 5~6 个任务、第 7 个及以后的任务会有不同的执行行为？
4. 如果将拒绝策略改为 `DiscardPolicy`，观察并讨论第 7 个任务的行为变化及其对业务的影响。

---

## 习题 2：手写 AQS 互斥锁（编码题）

你需要在不使用 `synchronized` 或 `ReentrantLock` 的前提下，实现一个非重入的互斥锁。

要求：
1. 基于 `AbstractQueuedSynchronizer` 实现 `MiniAqsLock`，支持 `lock()`、`unlock()` 和 `tryLock(long timeout, TimeUnit unit)`。
2. `tryAcquire` 使用 CAS 将 `state` 从 0 设为 1；`tryRelease` 直接将 `state` 清 0。
3. 编写一个压力测试：4 个线程各对一个共享计数器执行 100,000 次自增，验证最终结果是否为 400,000。
4. 讨论：如果 `tryRelease` 没有返回 `true`，或者没有清除 `state`，会导致什么后果？

---

## 习题 3：阅读 AOSP 源码 — Handler/Looper 唤醒机制（源码阅读题）

打开 AOSP 源码中的 `android.os.Looper` 和 `android.os.MessageQueue`。

要求：
1. 用中文描述 `Looper.loop()` 的无限循环体中，每一步的职责。
2. 追踪 `MessageQueue.next()` 中的 `nativePollOnce` 调用，说明它在什么情况下会阻塞、什么情况下会立即返回。
3. 解释 `Handler.sendMessageAtTime` 如何通过 `nativeWake` 唤醒处于阻塞状态的 looper 线程；native 层使用的同步原语是什么（Linux 系统调用）？
4. 如果两个线程几乎同时调用 `handler.sendMessage(msg1)` 和 `handler.sendMessage(msg2)`，`MessageQueue.enqueueMessage` 如何保证线程安全？

---

## 习题 4：消除 Handler 内存泄漏（编码题 + 场景思考题）

你审查代码时发现以下写法：

```java
public class LeakyActivity extends Activity {
    private Handler handler = new Handler(Looper.getMainLooper()) {
        @Override
        public void handleMessage(Message msg) {
            textView.setText("Updated");
        }
    };
}
```

要求：
1. 解释为什么这个 `Handler` 会导致内存泄漏：泄漏链是什么？`Message` 和 `MessageQueue` 在其中扮演了什么角色？
2. 将其重构为完全无泄漏的写法，要求使用静态嵌套类 + `WeakReference`，并在 `onDestroy()` 中清理所有 pending 消息。
3. 讨论：如果 `handleMessage` 中需要更新多个 UI 控件，使用 `WeakReference` 逐一包装是否优雅？有没有更好的替代方案（如 Lifecycle-aware 组件）？

---

## 习题 5：AsyncTask 内部流程分析（源码阅读 + 设计分析题）

阅读 AOSP 源码 `android.os.AsyncTask`。

要求：
1. 用文字绘制一个序列图，展示从 `execute(params)` 到 `onPostExecute(result)` 的完整调用链，包括：`SerialExecutor`、`FutureTask`、`WorkerRunnable`、`doInBackground`、`InternalHandler`。
2. 指出 `SerialExecutor` 的源码实现中，它是如何保证任务串行执行的。这种设计有什么优点和缺点？
3. 分析内存泄漏的根因：`Activity` 被销毁后，为什么 `AsyncTask` 仍然可能持有它的引用？引用链具体是什么？
4. 如果你必须维护一段遗留代码，其中大量使用了 `AsyncTask`，给出三种渐进式迁移方案，按实施成本从低到高排序。

---

## 习题 6：并发下的单例模式（设计分析题）

你正在实现一个全局的 `EventBus` 单例，要求线程安全且延迟初始化。

要求：
1. 写出基于双重检查锁定（DCL）+ `volatile` 的实现。
2. 解释为什么 `instance` 必须是 `volatile` 的。如果去掉 `volatile`，在什么情况下会拿到未完全构造的对象？
3. 对比 `synchronized` 静态方法、DCL、以及 `static final` 饿汉式三种实现，从性能、复杂度、延迟初始化三个维度打分。
4. 讨论：在 Kotlin 中，`object` 关键字编译后的单例是否等同于 Java 的 DCL？它是否也存在上述的指令重排序问题？

---

## 习题 7：自定义 Looper 线程（编码题）

你需要在后台线程中执行一系列有依赖关系的任务：任务 A 完成后，在主线程更新 UI；然后任务 B 在后台继续执行。

要求：
1. 使用 `HandlerThread` 创建后台 looper 线程。
2. 在该线程的 `Handler` 中执行任务 A，任务 A 完成后通过另一个 `Handler`（主线程）更新 UI。
3. UI 更新完成后，再向后台 `Handler` 发送任务 B。
4. 在 `Activity.onDestroy()` 中正确停止 `HandlerThread` 并清理所有消息。
5. 讨论：如果用 Kotlin Coroutines 的 `withContext(Dispatchers.IO/Main)` 来实现，代码结构会有什么本质不同？
