# Day 75：线程池与 Executors

## 学习目标

1. 能根据业务特征选择正确的线程池类型（Cached / Fixed / Scheduled / Single）。
2. 能正确配置线程池参数（核心线程数、最大线程数、队列、拒绝策略）。
3. 能在 aiuiassistant2.0 的上下文中识别线程池的适用场景（并发初始化、定时任务）。

## 前置知识

- Day 10：Thread、Runnable、synchronized 基础；ExecutorService 初识。
- Day 39：Handler、主线程切换、后台任务执行。
- Day 74：HandlerThread 的创建与生命周期管理。

---

## 1. 核心概念讲解

### 1.1 为什么需要线程池

频繁创建和销毁线程的开销很大：
- **创建开销**：JVM 需要分配线程栈、向操作系统申请内核线程。
- **销毁开销**：回收资源、通知 GC。
- **调度开销**：线程数过多会导致 CPU 频繁上下文切换。

线程池的核心思想是**复用**：创建一批线程，任务来了分配给空闲线程，任务完成后线程不销毁，继续等待下一个任务。

### 1.2 Executors 工厂方法

Java 的 `java.util.concurrent.Executors` 提供了 4 种常用工厂方法：

| 工厂方法 | 核心线程 | 最大线程 | 队列 | 适用场景 |
|----------|---------|---------|------|----------|
| `newCachedThreadPool()` | 0 | `Integer.MAX_VALUE` | SynchronousQueue | 大量短异步任务 |
| `newFixedThreadPool(n)` | n | n | LinkedBlockingQueue | 长期稳定的并发任务 |
| `newSingleThreadExecutor()` | 1 | 1 | LinkedBlockingQueue | 需要串行执行的任务 |
| `newScheduledThreadPool(n)` | n | `Integer.MAX_VALUE` | DelayedWorkQueue | 定时/周期性任务 |

#### CachedThreadPool

```java
ExecutorService executor = Executors.newCachedThreadPool();

// 提交 100 个短任务，线程池会自动创建所需线程，任务完成后线程缓存 60 秒
for (int i = 0; i < 100; i++) {
    final int taskId = i;
    executor.execute(() -> {
        System.out.println("Task " + taskId + " in " + Thread.currentThread().getName());
    });
}
```

**特点**：
- 线程数无上限（实际受系统限制）。
- 空闲线程 60 秒后回收。
- 适合**大量、短生命周期**的任务。
- **风险**：如果任务提交速度远大于处理速度，会创建大量线程导致 OOM。

#### FixedThreadPool

```java
// 创建固定 4 个线程的线程池
ExecutorService executor = Executors.newFixedThreadPool(4);

// 提交 10 个下载任务，最多同时 4 个并行
for (String url : imageUrls) {
    executor.execute(() -> downloadImage(url));
}
```

**特点**：
- 线程数固定，不会膨胀。
- 多余任务进入无界队列 `LinkedBlockingQueue` 等待。
- 适合**长期、稳定并发**的任务。
- **风险**：队列无界，如果任务堆积过多会消耗大量内存。

#### SingleThreadExecutor

```java
ExecutorService executor = Executors.newSingleThreadExecutor();

// 所有任务按提交顺序串行执行
executor.execute(() -> step1());
executor.execute(() -> step2());
executor.execute(() -> step3());
```

**特点**：
- 只有一个工作线程，保证任务串行执行。
- 与 HandlerThread 的区别：没有 Looper/Message 机制，纯 Runnable 队列。

#### ScheduledThreadPool

```java
ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2);

// 延迟 3 秒后执行
scheduler.schedule(() -> {
    System.out.println("3 秒后执行一次");
}, 3, TimeUnit.SECONDS);

// 首次延迟 1 秒，之后每 2 秒执行一次
scheduler.scheduleAtFixedRate(() -> {
    System.out.println("周期性任务");
}, 1, 2, TimeUnit.SECONDS);

// 上一次执行完毕后，间隔 2 秒再执行下一次
scheduler.scheduleWithFixedDelay(() -> {
    System.out.println("固定延迟任务");
}, 1, 2, TimeUnit.SECONDS);
```

**三种定时模式的区别**：

| 模式 | 方法 | 说明 |
|------|------|------|
| 固定频率 | `scheduleAtFixedRate` | 按固定时间间隔触发，不管上次是否执行完 |
| 固定延迟 | `scheduleWithFixedDelay` | 上次执行完后，等待固定延迟再触发 |
| 单次延迟 | `schedule` | 只执行一次 |

**aiuiassistant2.0 关联**：`BusinessTimer` 使用 Handler 做超时回调，但如果需要更灵活的定时任务调度（如周期性的心跳检测），ScheduledThreadPool 是更好的选择。

### 1.3 ThreadPoolExecutor 手动配置

`Executors` 工厂方法虽然方便，但生产环境推荐手动创建 `ThreadPoolExecutor`，明确控制每个参数：

```java
ThreadPoolExecutor executor = new ThreadPoolExecutor(
    4,                      // 核心线程数
    8,                      // 最大线程数
    60L,                    // 空闲线程存活时间
    TimeUnit.SECONDS,       // 时间单位
    new LinkedBlockingQueue<>(100), // 有界队列，容量 100
    new ThreadFactory() {   // 自定义线程工厂
        private final AtomicInteger counter = new AtomicInteger(0);
        @Override
        public Thread newThread(Runnable r) {
            Thread t = new Thread(r, "Worker-" + counter.incrementAndGet());
            t.setPriority(Thread.NORM_PRIORITY);
            return t;
        }
    },
    new ThreadPoolExecutor.CallerRunsPolicy() // 拒绝策略：由调用线程自己执行
);
```

**参数详解**：

| 参数 | 说明 |
|------|------|
| corePoolSize | 核心线程数，即使空闲也保留 |
| maximumPoolSize | 最大线程数，队列满后才会创建超过 corePoolSize 的线程 |
| keepAliveTime | 非核心线程的空闲存活时间 |
| workQueue | 任务等待队列，有界队列可防止 OOM |
| threadFactory | 自定义线程创建逻辑（命名、优先级、守护状态） |
| handler | 拒绝策略，当线程数和队列都满时的处理方式 |

**拒绝策略**：

| 策略 | 行为 |
|------|------|
| `AbortPolicy` | 默认，直接抛出 RejectedExecutionException |
| `CallerRunsPolicy` | 由提交任务的线程（通常是主线程）自己执行 |
| `DiscardPolicy` | 静默丢弃任务 |
| `DiscardOldestPolicy` | 丢弃队列中最老的任务，然后重试提交 |

### 1.4 关闭线程池

```java
// 优雅关闭：不再接受新任务，等待已有任务完成
executor.shutdown();

// 等待最多 5 秒
if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
    // 强制关闭
    executor.shutdownNow();
}
```

**注意**：Android 的 Activity/Fragment 中使用线程池，必须在 `onDestroy()` 中关闭，否则会造成内存泄漏。

### 1.5 Swift / JS 对比

| 概念 | Java | Swift (GCD) | JavaScript |
|------|------|-------------|------------|
| 线程池 | `ThreadPoolExecutor` | `DispatchQueue.global(qos:)` | 无显式线程池，底层由引擎管理 |
| 固定并发数 | `newFixedThreadPool(n)` | `DispatchSemaphore(value: n)` | `Promise.all` + 手动控制并发 |
| 定时任务 | `ScheduledExecutorService` | `DispatchSourceTimer` | `setInterval` / `setTimeout` |
| 任务取消 | `Future.cancel()` / `shutdownNow()` | `DispatchWorkItem.cancel()` | `clearTimeout` / `AbortController` |
| 拒绝策略 | `ThreadPoolExecutor.CallerRunsPolicy` 等 | 队列满时阻塞提交 | 无队列概念，任务进入 Event Loop |

**设计差异说明**：

- **Swift GCD**：没有显式的 "线程池" API。`DispatchQueue.global()` 底层由系统管理线程池，开发者只能指定 QoS（Quality of Service），无法控制线程数、队列大小、拒绝策略。Android 的 `ThreadPoolExecutor` 给予更精细的控制。
- **JavaScript**：没有多线程（Web Worker 除外），所有任务进入 Event Loop。没有 "队列满" 的概念，也没有拒绝策略。`Promise.all` 可并行发起请求，但并发数由浏览器/Node.js 的网络层控制。
- **Android 场景**：车载系统需要精确控制资源（CPU、内存），因此显式配置线程池参数是必要的。例如 SR + TTS + MVW 同时初始化时，需要限制并发数避免抢占资源。

### 1.6 设计意图

线程池是 **"资源池化"** 思想的典型应用：
- **复用**：减少线程创建销毁开销。
- **限流**：通过队列和最大线程数限制并发，防止系统过载。
- **解耦**：任务提交方不需要关心由哪个线程执行、何时执行。

在 aiuiassistant2.0 中，线程池适用于：
- **并发初始化**：SR、TTS、MVW 三个 SDK 可以同时初始化，但最多 2 个并行。
- **定时任务**：心跳检测、日志上报等周期性任务。
- **异步 IO**：文件读写、数据库操作。

---

## 2. 项目中的应用（aiuiassistant2.0）

### 场景 1：限制并发数的 SDK 初始化

```java
// 模拟 aiuiassistant2.0 中同时初始化多个 SDK，但限制最大并发数
public class SdkInitExecutor {
    // 最多同时初始化 2 个 SDK
    private final ThreadPoolExecutor mExecutor = new ThreadPoolExecutor(
        2, 2, 0L, TimeUnit.MILLISECONDS,
        new LinkedBlockingQueue<>(10),
        r -> new Thread(r, "SdkInit-" + r.hashCode()),
        new ThreadPoolExecutor.CallerRunsPolicy()
    );

    public void initAll(List<SdkInitTask> tasks, Runnable onAllComplete) {
        CountDownLatch latch = new CountDownLatch(tasks.size());
        for (SdkInitTask task : tasks) {
            mExecutor.execute(() -> {
                try {
                    task.run();
                } finally {
                    latch.countDown();
                }
            });
        }
        // 在后台线程等待全部完成，再回调主线程
        new Thread(() -> {
            try {
                latch.await();
                new Handler(Looper.getMainLooper()).post(onAllComplete);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }).start();
    }
}
```

### 场景 2：替换 BusinessTimer 的 Handler 方案

```java
// BusinessTimer 当前使用 Handler 做超时回调
// 如果需要管理多个定时器，ScheduledThreadPool 更清晰
public class TimerManager {
    private final ScheduledExecutorService mScheduler =
        Executors.newScheduledThreadPool(2);

    public ScheduledFuture<?> setTimeout(Runnable task, long delayMs) {
        return mScheduler.schedule(task, delayMs, TimeUnit.MILLISECONDS);
    }

    public ScheduledFuture<?> setInterval(Runnable task, long periodMs) {
        return mScheduler.scheduleAtFixedRate(task, periodMs, periodMs, TimeUnit.MILLISECONDS);
    }

    public void cancel(ScheduledFuture<?> future) {
        if (future != null && !future.isDone()) {
            future.cancel(false); // false = 不中断正在执行的任务
        }
    }

    public void shutdown() {
        mScheduler.shutdownNow();
    }
}
```

---

## 3. 完整代码示例

### 示例 1：命令行演示 4 种线程池

文件路径：`examples/ThreadPoolComparison.java`

```java
package com.example.day75;

import java.util.concurrent.*;

/**
 * 命令行演示 4 种线程池的差异
 */
public class ThreadPoolComparison {

    public static void main(String[] args) throws Exception {
        System.out.println("=== 1. CachedThreadPool ===");
        demoCachedThreadPool();

        System.out.println("\n=== 2. FixedThreadPool ===");
        demoFixedThreadPool();

        System.out.println("\n=== 3. SingleThreadExecutor ===");
        demoSingleThreadExecutor();

        System.out.println("\n=== 4. ScheduledThreadPool ===");
        demoScheduledThreadPool();
    }

    private static void demoCachedThreadPool() throws InterruptedException {
        ExecutorService executor = Executors.newCachedThreadPool();
        for (int i = 0; i < 10; i++) {
            final int id = i;
            executor.execute(() -> {
                System.out.println("Cached task " + id + " in " + Thread.currentThread().getName());
                sleep(100);
            });
        }
        executor.shutdown();
        executor.awaitTermination(5, TimeUnit.SECONDS);
    }

    private static void demoFixedThreadPool() throws InterruptedException {
        ExecutorService executor = Executors.newFixedThreadPool(3);
        for (int i = 0; i < 8; i++) {
            final int id = i;
            executor.execute(() -> {
                System.out.println("Fixed task " + id + " in " + Thread.currentThread().getName());
                sleep(200);
            });
        }
        executor.shutdown();
        executor.awaitTermination(5, TimeUnit.SECONDS);
    }

    private static void demoSingleThreadExecutor() throws InterruptedException {
        ExecutorService executor = Executors.newSingleThreadExecutor();
        for (int i = 0; i < 5; i++) {
            final int id = i;
            executor.execute(() -> {
                System.out.println("Single task " + id + " in " + Thread.currentThread().getName());
                sleep(100);
            });
        }
        executor.shutdown();
        executor.awaitTermination(5, TimeUnit.SECONDS);
    }

    private static void demoScheduledThreadPool() throws InterruptedException {
        ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2);

        // 延迟 500ms 执行
        scheduler.schedule(() -> {
            System.out.println("[Scheduled] 延迟任务执行");
        }, 500, TimeUnit.MILLISECONDS);

        // 每 300ms 执行一次，共 3 次
        ScheduledFuture<?> future = scheduler.scheduleAtFixedRate(() -> {
            System.out.println("[Scheduled] 周期任务 in " + Thread.currentThread().getName());
        }, 0, 300, TimeUnit.MILLISECONDS);

        sleep(1000);
        future.cancel(false);
        scheduler.shutdown();
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
```

### 示例 2：Android App — 图片下载器（限制并发数）

文件路径：`examples/ImageDownloadActivity.java`

```java
package com.example.day75;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 演示：使用 FixedThreadPool 限制图片下载并发数
 */
public class ImageDownloadActivity extends AppCompatActivity {

    private TextView tvStatus;
    private Button btnDownload;

    // 手动配置的线程池：核心 2，最大 4，队列 10
    private ThreadPoolExecutor mExecutor;
    private Handler mMainHandler = new Handler(Looper.getMainLooper());
    private AtomicInteger mCompletedCount = new AtomicInteger(0);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_image_download);

        tvStatus = findViewById(R.id.tv_status);
        btnDownload = findViewById(R.id.btn_download);

        initThreadPool();

        btnDownload.setOnClickListener(v -> startDownloads());
    }

    private void initThreadPool() {
        mExecutor = new ThreadPoolExecutor(
            2,                      // 核心线程数
            4,                      // 最大线程数
            30L, TimeUnit.SECONDS,  // 空闲存活时间
            new LinkedBlockingQueue<>(10), // 有界队列
            new ThreadFactory() {
                private final AtomicInteger counter = new AtomicInteger(0);
                @Override
                public Thread newThread(Runnable r) {
                    return new Thread(r, "ImageDownload-" + counter.incrementAndGet());
                }
            },
            new ThreadPoolExecutor.CallerRunsPolicy() // 队列满后由主线程执行
        );
    }

    private void startDownloads() {
        mCompletedCount.set(0);
        tvStatus.setText("开始下载 8 张图片...");
        btnDownload.setEnabled(false);

        String[] urls = {"img1", "img2", "img3", "img4", "img5", "img6", "img7", "img8"};

        for (int i = 0; i < urls.length; i++) {
            final int index = i;
            mExecutor.execute(() -> {
                // 模拟下载
                SystemClock.sleep(500 + (index * 100)); // 不同耗时

                int completed = mCompletedCount.incrementAndGet();
                mMainHandler.post(() -> {
                    tvStatus.setText("已完成: " + completed + "/" + urls.length);
                    if (completed == urls.length) {
                        tvStatus.setText("全部下载完成！活跃线程: " + mExecutor.getPoolSize());
                        btnDownload.setEnabled(true);
                    }
                });
            });
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (mExecutor != null && !mExecutor.isShutdown()) {
            mExecutor.shutdownNow();
        }
        mMainHandler.removeCallbacksAndMessages(null);
    }
}
```

布局文件：`examples/res/layout/activity_image_download.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="vertical"
    android:gravity="center"
    android:padding="24dp">

    <TextView
        android:id="@+id/tv_status"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="点击开始下载"
        android:textSize="18sp"
        android:layout_marginBottom="24dp" />

    <Button
        android:id="@+id/btn_download"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="下载 8 张图片" />
</LinearLayout>
```

---

## 4. 常见错误

### 错误 1：使用 Executors 的默认配置导致 OOM

```java
// ❌ CachedThreadPool 允许无限线程
ExecutorService executor = Executors.newCachedThreadPool();
// 如果任务提交速度远大于处理速度，会创建成千上万个线程

// ❌ FixedThreadPool 使用无界队列
ExecutorService executor = Executors.newFixedThreadPool(4);
// 如果任务堆积，队列会无限增长，最终 OOM
```

**修正**：生产环境使用 `ThreadPoolExecutor` 手动配置，设置有界队列和合理的最大线程数。

### 错误 2：忘记关闭线程池

```java
// ❌ Activity 销毁后线程池仍在运行
public class MyActivity extends AppCompatActivity {
    private ExecutorService executor = Executors.newFixedThreadPool(4);
    // 没有在 onDestroy() 中 shutdown
}
```

**修正**：在 `onDestroy()` 中调用 `shutdownNow()` 并移除 Handler 回调。

### 错误 3：`submit()` 的异常被吞掉

```java
// ❌ 异常不会抛出，也不会打印
executor.submit(() -> {
    throw new RuntimeException("出错啦");
});
```

**原因**：`submit()` 返回 `Future`，异常被封装在 `Future` 中。如果不调用 `future.get()`，异常就被静默吞掉了。

**修正**：
```java
// 方式 1：使用 execute()，异常会抛出并由线程的 UncaughtExceptionHandler 处理
executor.execute(() -> { ... });

// 方式 2：在 Runnable 内部 try-catch
executor.submit(() -> {
    try {
        // 业务逻辑
    } catch (Exception e) {
        e.printStackTrace();
    }
});
```

---

## 5. 今日作业

见 `exercises.md`。
