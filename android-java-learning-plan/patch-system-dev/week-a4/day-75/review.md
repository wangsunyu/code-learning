# Day 75 习题参考答案与评分标准

## 评分维度表

| 维度 | 权重 | 说明 |
|------|------|------|
| 线程池配置正确性 | 30% | 核心/最大线程数、队列、拒绝策略符合要求 |
| 回调与线程切换 | 25% | 子线程下载后正确切回主线程回调 |
| 定时任务管理 | 25% | 周期/单次任务正确调度、取消、防重复 |
| 生命周期管理 | 10% | shutdown 正确，无内存泄漏风险 |
| 代码规范 | 10% | 命名清晰、有注释、线程安全考虑 |

---

## 练习 1 参考答案：ImageLoader

```java
package com.example.day75;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 图片下载器，使用自定义 ThreadPoolExecutor
 */
public class ImageLoader {

    public interface DownloadCallback {
        void onSuccess(String url, long durationMs);
        void onFailure(String url, Exception e);
    }

    private final ThreadPoolExecutor mExecutor;
    private final Handler mMainHandler = new Handler(Looper.getMainLooper());

    public ImageLoader() {
        int cpuCount = Runtime.getRuntime().availableProcessors();
        int corePoolSize = cpuCount;
        int maximumPoolSize = cpuCount * 2;

        mExecutor = new ThreadPoolExecutor(
            corePoolSize,
            maximumPoolSize,
            30L, TimeUnit.SECONDS,
            new LinkedBlockingQueue<>(20),
            new ThreadFactory() {
                private final AtomicInteger counter = new AtomicInteger(0);
                @Override
                public Thread newThread(Runnable r) {
                    Thread t = new Thread(r, "ImageLoader-" + counter.incrementAndGet());
                    t.setPriority(Thread.MIN_PRIORITY);
                    return t;
                }
            },
            new ThreadPoolExecutor.CallerRunsPolicy()
        );
    }

    public void download(String url, DownloadCallback callback) {
        mExecutor.execute(() -> {
            long start = System.currentTimeMillis();
            try {
                // 模拟下载
                SystemClock.sleep(300);
                long duration = System.currentTimeMillis() - start;
                mMainHandler.post(() -> callback.onSuccess(url, duration));
            } catch (Exception e) {
                mMainHandler.post(() -> callback.onFailure(url, e));
            }
        });
    }

    public int getQueueSize() {
        return mExecutor.getQueue().size();
    }

    public int getActiveCount() {
        return mExecutor.getActiveCount();
    }

    public void shutdown() {
        mExecutor.shutdownNow();
        mMainHandler.removeCallbacksAndMessages(null);
    }
}
```

### 关键设计点

1. **CPU 核心数动态计算**：`Runtime.getRuntime().availableProcessors()` 获取核心数，适配不同设备。
2. **有界队列**：容量 20，防止任务无限堆积导致 OOM。
3. **CallerRunsPolicy**：队列满后由提交线程（主线程）自己执行，起到背压效果，防止任务丢失。
4. **后台优先级**：`Thread.MIN_PRIORITY` 降低下载任务对 UI 的影响。

---

## 练习 2 参考答案：TaskScheduler

```java
package com.example.day75;

import java.util.Map;
import java.util.concurrent.*;

/**
 * 基于 ScheduledThreadPoolExecutor 的定时任务管理器
 */
public class TaskScheduler {

    private final ScheduledThreadPoolExecutor mExecutor;
    private final Map<String, ScheduledFuture<?>> mTasks = new ConcurrentHashMap<>();

    public TaskScheduler() {
        // 单线程调度器：定时任务通常需要串行执行，避免竞态
        mExecutor = new ScheduledThreadPoolExecutor(1, r -> {
            Thread t = new Thread(r, "TaskScheduler");
            t.setDaemon(true);
            return t;
        });
        // 取消周期性任务后，从队列中移除
        mExecutor.setRemoveOnCancelPolicy(true);
    }

    /**
     * 延迟执行一次
     */
    public void scheduleOnce(String taskId, Runnable task, long delayMs) {
        cancel(taskId); // 同一 ID 重复调度时，先取消旧任务
        ScheduledFuture<?> future = mExecutor.schedule(task, delayMs, TimeUnit.MILLISECONDS);
        mTasks.put(taskId, future);
    }

    /**
     * 按固定间隔周期性执行
     */
    public void scheduleInterval(String taskId, Runnable task, long intervalMs) {
        cancel(taskId);
        ScheduledFuture<?> future = mExecutor.scheduleAtFixedRate(
                task, intervalMs, intervalMs, TimeUnit.MILLISECONDS);
        mTasks.put(taskId, future);
    }

    /**
     * 取消指定任务
     */
    public void cancel(String taskId) {
        ScheduledFuture<?> future = mTasks.remove(taskId);
        if (future != null && !future.isDone()) {
            future.cancel(false); // 不中断正在执行的任务
        }
    }

    /**
     * 取消所有任务并关闭
     */
    public void shutdown() {
        for (ScheduledFuture<?> future : mTasks.values()) {
            if (future != null && !future.isDone()) {
                future.cancel(false);
            }
        }
        mTasks.clear();
        mExecutor.shutdownNow();
    }

    public boolean isShutdown() {
        return mExecutor.isShutdown();
    }
}
```

### 关键设计点

1. **单线程调度器**：定时任务通常涉及共享状态（如计数器、标志位），单线程执行天然避免竞态，无需额外同步。
2. **`setRemoveOnCancelPolicy(true)`**：JDK 1.7+ 支持，取消任务后从延迟队列中移除，防止内存泄漏。
3. **重复调度防重**：同一 `taskId` 再次调度时，先 `cancel` 旧任务，再注册新任务。
4. **`ConcurrentHashMap`**：线程安全的任务映射表，支持并发读写。

---

## 常见错误提醒

### 错误 1：使用 `Executors.newCachedThreadPool()` 导致 OOM

```java
// ❌ 允许无限线程，在任务爆发时会创建大量线程
ExecutorService executor = Executors.newCachedThreadPool();
```

**修正**：使用 `ThreadPoolExecutor` 手动配置最大线程数和有界队列。

### 错误 2：`submit()` 的异常被静默吞掉

```java
// ❌ 异常不会打印，也不会崩溃
executor.submit(() -> {
    throw new RuntimeException("error");
});
```

**修正**：使用 `execute()` 或在 Runnable 内部 try-catch。`submit()` 的异常封装在 `Future` 中，必须调用 `future.get()` 才会抛出。

### 错误 3：忘记在 `onDestroy()` 中关闭线程池

```java
// ❌ Activity 退出后线程池继续运行，导致内存泄漏
public class MyActivity extends AppCompatActivity {
    private ExecutorService executor = Executors.newFixedThreadPool(4);
}
```

**修正**：在 `onDestroy()` 中调用 `shutdownNow()`。

### 错误 4：`scheduleAtFixedRate` 的任务执行时间超过间隔

```java
// ❌ 如果任务执行 3 秒，间隔 1 秒，会导致任务堆积
scheduler.scheduleAtFixedRate(() -> {
    doWork(); // 耗时 3s
}, 0, 1, TimeUnit.SECONDS);
```

**修正**：如果任务执行时间可能超过间隔，使用 `scheduleWithFixedDelay`，它保证上一次执行完后等待固定延迟再执行下一次。

### 错误 5：在定时任务中直接更新 UI

```java
// ❌ ScheduledThreadPoolExecutor 的线程不是主线程
scheduler.scheduleAtFixedRate(() -> {
    textView.setText("更新"); // 崩溃！
}, 0, 1, TimeUnit.SECONDS);
```

**修正**：通过 `Handler(Looper.getMainLooper()).post(...)` 或 `runOnUiThread(...)` 切回主线程。
