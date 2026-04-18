# Day 74：HandlerThread 与 Looper 深入

## 学习目标

1. 能独立创建、启动、安全停止一个 HandlerThread，理解其 Looper 的完整生命周期。
2. 能解释 HandlerThread 与普通 Thread + Looper.prepare()/loop() 的区别，并说出 Android 源码中的设计意图。
3. 能在 aiuiassistant2.0 的上下文中识别 HandlerThread 的使用场景（SDK 初始化、消息处理）。

## 前置知识

- Day 10：Thread、Runnable、synchronized 基础。
- Day 39：Handler、Looper、MessageQueue 的基本用法，主线程与子线程切换。
- 了解 Activity 生命周期（onCreate / onDestroy）。

---

## 1. 核心概念讲解

### 1.1 HandlerThread 是什么

HandlerThread 是 Android 提供的一个**自带 Looper 的工作线程类**。它继承自 Thread，内部自动完成了 `Looper.prepare()` 和 `Looper.loop()`，让你可以直接用 Handler 向它发送消息或 Runnable。

**典型使用模式：**

```java
// 1. 创建并启动
HandlerThread workerThread = new HandlerThread("WorkerThread");
workerThread.start();  // 内部自动创建 Looper 并进入 loop()

// 2. 创建绑定到该 Looper 的 Handler
Handler workerHandler = new Handler(workerThread.getLooper());

// 3. 向工作线程发送任务
workerHandler.post(() -> {
    // 这段代码在 WorkerThread 中执行
    doHeavyWork();
});

// 4. 安全停止
workerHandler.removeCallbacksAndMessages(null);
workerThread.quitSafely();  // 处理完已有消息后停止
```

### 1.2 Looper 的生命周期

一个子线程的 Looper 从创建到销毁经历三个阶段：

```
[线程启动] → Looper.prepare() → Looper.loop()（阻塞循环）→ quit()/quitSafely() → [线程结束]
```

| 阶段 | 方法 | 说明 |
|------|------|------|
| 准备 | `Looper.prepare()` | 创建 Looper 和 MessageQueue，绑定到当前线程 |
| 运行 | `Looper.loop()` | 无限循环，从 MessageQueue 取出消息并分发给 Handler |
| 退出 | `quit()` / `quitSafely()` | `quit()` 立即丢弃未处理消息；`quitSafely()` 等待已有消息处理完 |

**关键细节：**
- `Looper.loop()` 是**阻塞调用**，线程会在这里无限循环，直到调用 `quit()`。
- 调用 `quitSafely()` 后，Looper 会处理完消息队列中**已有**的消息，但不再接受新消息。
- HandlerThread 的 `getLooper()` 是阻塞的：如果线程还没启动完，调用方会等待。

### 1.3 正确停止 HandlerThread

**错误做法：**

```java
// ❌ 只调用 interrupt，Looper 仍在循环
workerThread.interrupt();

// ❌ 直接置 null，线程仍在后台运行
workerThread = null;
```

**正确做法（四步）：**

```java
// 1. 移除 Handler 上所有待执行的回调和消息
workerHandler.removeCallbacksAndMessages(null);

// 2. 安全退出 Looper
workerThread.quitSafely();
// 如果需要立即停止：workerThread.quit();

// 3. （可选）等待线程真正结束
workerThread.join(500);  // 最多等 500ms

// 4. 释放引用
workerHandler = null;
workerThread = null;
```

### 1.4 HandlerThread vs 普通 Thread + Looper

| 维度 | HandlerThread | 普通 Thread + Looper |
|------|---------------|---------------------|
| 代码量 | 少，内部封装了 prepare/loop | 多，需手动调用 prepare/loop |
| Looper 获取 | `getLooper()` 阻塞等待 | 自己管理同步 |
| 停止方式 | `quit()` / `quitSafely()` | 手动调用 `Looper.myLooper().quit()` |
| 优先级 | 可设置 `Process.THREAD_PRIORITY_BACKGROUND` | 需手动调用 `Process.setThreadPriority()` |
| 适用场景 | 长期运行的后台消息线程 | 需要完全自定义 Looper 行为的场景 |

### 1.5 Swift / JS 对比

**线程与消息循环对比：**

| 概念 | Java (Android) | Swift (GCD) | JavaScript |
|------|---------------|-------------|------------|
| 工作线程 + 消息队列 | `HandlerThread` + `Looper` | `DispatchQueue`（串行队列自带事件循环）| `Worker` / `MessageChannel` |
| 向工作线程发任务 | `handler.post { }` | `queue.async { }` | `worker.postMessage()` |
| 停止消息循环 | `quitSafely()` / `quit()` | 队列随进程结束，无显式 quit | `worker.terminate()` |
| 获取当前队列 | `Looper.myLooper()` | `DispatchQueue.main` / 自定义队列 | — |
| 延迟执行 | `handler.postDelayed(r, ms)` | `DispatchQueue.main.asyncAfter` | `setTimeout` |

**设计差异说明：**

- **Swift GCD**：没有显式的 "Looper" 概念。串行 `DispatchQueue` 内部有事件循环，但开发者不直接操作它。任务通过 `async` / `sync` 提交，队列由系统自动管理。
- **JavaScript**：主线程有 Event Loop，但 Web Worker 没有共享内存模型，通信靠 `postMessage`。Android 的 HandlerThread 与主线程共享进程内存，通过 MessageQueue 协调。
- **Android HandlerThread**：显式暴露 Looper，给予开发者精细控制（如延迟消息、消息优先级、安全退出）。这是车载系统等长生命周期应用需要的。

### 1.6 设计意图

HandlerThread 的存在是为了解决一个具体问题：**在 Android 中，子线程如果需要接收异步消息（如网络回调、传感器事件），必须有一个 Looper 来驱动消息循环。**

HandlerThread 将 "创建线程 + 准备 Looper + 启动循环" 封装成一步，并提供安全的退出机制。这是 Android 系统服务（如 SpeechService、LocationService）内部大量使用的模式。

---

## 2. 项目中的应用（aiuiassistant2.0）

aiuiassistant2.0 中 HandlerThread 的典型使用场景：

### 场景 1：App 启动时的 33 步 SDK 初始化

```java
// 简化自 SDKLoader.initDelayedTask() 的设计模式
public class SdkInitManager {
    private HandlerThread mInitThread;
    private Handler mInitHandler;

    public void startInit() {
        mInitThread = new HandlerThread("SdkInitThread", Process.THREAD_PRIORITY_BACKGROUND);
        mInitThread.start();
        mInitHandler = new Handler(mInitThread.getLooper());

        // 将 33 步初始化任务串行提交到工作线程
        for (int step = 1; step <= 33; step++) {
            final int stepNum = step;
            mInitHandler.post(() -> executeInitStep(stepNum));
        }
    }

    public void release() {
        if (mInitHandler != null) {
            mInitHandler.removeCallbacksAndMessages(null);
        }
        if (mInitThread != null) {
            mInitThread.quitSafely();
        }
    }
}
```

### 场景 2：HmiSdkBridge 的消息处理线程

```java
// 简化自 HmiSdkBridge 的设计
public class HmiSdkBridge {
    private HandlerThread mMsgThread;
    private Handler mMsgHandler;

    public HmiSdkBridge() {
        mMsgThread = new HandlerThread("HandleMsgFromHmiThread");
        mMsgThread.start();
        mMsgHandler = new Handler(mMsgThread.getLooper(), msg -> {
            // 处理来自 HMI 的消息
            processHmiMessage(msg);
            return true;
        });
    }
}
```

---

## 3. 完整代码示例

### 示例 1：命令行演示 HandlerThread 生命周期

文件路径：`examples/HandlerThreadLifecycleDemo.java`

```java
package com.example.day74;

import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Process;
import android.os.SystemClock;

/**
 * 命令行可运行的 HandlerThread 生命周期演示
 * 说明：本类可在 Android Studio 的单元测试或独立 Java 模块中运行
 */
public class HandlerThreadLifecycleDemo {

    public static void main(String[] args) throws InterruptedException {
        System.out.println("=== HandlerThread 生命周期演示 ===");

        // 1. 创建 HandlerThread，设置后台优先级
        HandlerThread workerThread = new HandlerThread(
                "WorkerThread",
                Process.THREAD_PRIORITY_BACKGROUND
        );

        // 2. 启动线程（内部自动执行 Looper.prepare() + Looper.loop()）
        workerThread.start();
        System.out.println("[Main] HandlerThread 已启动");

        // 3. 获取 Looper（阻塞等待，直到 Looper 准备就绪）
        Looper workerLooper = workerThread.getLooper();
        System.out.println("[Main] 获取到 Looper: " + workerLooper);

        // 4. 创建绑定到该 Looper 的 Handler
        Handler workerHandler = new Handler(workerLooper);

        // 5. 提交 3 个任务
        for (int i = 1; i <= 3; i++) {
            final int taskId = i;
            workerHandler.post(() -> {
                System.out.println("[Worker] 执行任务 " + taskId +
                        " in " + Thread.currentThread().getName());
                SystemClock.sleep(500); // 模拟耗时
            });
        }

        // 6. 提交一个延迟任务
        workerHandler.postDelayed(() -> {
            System.out.println("[Worker] 延迟任务执行（应在停止前完成）");
        }, 1000);

        // 7. 主线程等待一段时间，让任务执行
        Thread.sleep(1500);

        // 8. 安全停止：先移除未执行的任务，再 quitSafely
        System.out.println("[Main] 开始安全停止 HandlerThread...");
        workerHandler.removeCallbacksAndMessages(null);
        workerThread.quitSafely();

        // 9. 等待线程结束（最多 2 秒）
        workerThread.join(2000);
        System.out.println("[Main] HandlerThread 是否存活: " + workerThread.isAlive());

        System.out.println("=== 演示结束 ===");
    }
}
```

### 示例 2：Android App — 后台计数器

文件路径：`examples/HandlerThreadCounterActivity.java`

```java
package com.example.day74;

import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Process;
import android.os.SystemClock;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

/**
 * 演示：HandlerThread 执行后台计数，通过 Handler 切回主线程更新 UI
 */
public class HandlerThreadCounterActivity extends AppCompatActivity {

    private TextView tvStatus;
    private TextView tvCount;
    private Button btnStart;
    private Button btnStop;

    private HandlerThread mCounterThread;
    private Handler mCounterHandler;
    private Handler mMainHandler;

    private int mCount = 0;
    private volatile boolean mIsRunning = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_handler_thread_counter);

        tvStatus = findViewById(R.id.tv_status);
        tvCount = findViewById(R.id.tv_count);
        btnStart = findViewById(R.id.btn_start);
        btnStop = findViewById(R.id.btn_stop);

        mMainHandler = new Handler(getMainLooper());

        btnStart.setOnClickListener(v -> startCounter());
        btnStop.setOnClickListener(v -> stopCounter());
    }

    private void startCounter() {
        if (mIsRunning) return;
        mIsRunning = true;
        mCount = 0;

        // 创建并启动 HandlerThread
        mCounterThread = new HandlerThread("CounterThread", Process.THREAD_PRIORITY_BACKGROUND);
        mCounterThread.start();
        mCounterHandler = new Handler(mCounterThread.getLooper());

        tvStatus.setText("状态：运行中");
        btnStart.setEnabled(false);
        btnStop.setEnabled(true);

        // 提交计数任务
        mCounterHandler.post(new Runnable() {
            @Override
            public void run() {
                if (!mIsRunning) return;

                mCount++;
                final int current = mCount;

                // 切回主线程更新 UI
                mMainHandler.post(() -> tvCount.setText("计数: " + current));

                // 每 500ms 自增一次
                if (mCounterHandler != null) {
                    mCounterHandler.postDelayed(this, 500);
                }
            }
        });
    }

    private void stopCounter() {
        mIsRunning = false;

        // 四步安全停止
        if (mCounterHandler != null) {
            mCounterHandler.removeCallbacksAndMessages(null);
            mCounterHandler = null;
        }
        if (mCounterThread != null) {
            mCounterThread.quitSafely();
            // 不阻塞主线程等待 join，实际项目中可放到 AsyncTask/线程池 中执行 join
            mCounterThread = null;
        }

        tvStatus.setText("状态：已停止");
        btnStart.setEnabled(true);
        btnStop.setEnabled(false);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Activity 销毁时必须清理，防止内存泄漏
        stopCounter();
        mMainHandler.removeCallbacksAndMessages(null);
    }
}
```

布局文件：`examples/res/layout/activity_handler_thread_counter.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="vertical"
    android:padding="24dp"
    android:gravity="center">

    <TextView
        android:id="@+id/tv_status"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="状态：就绪"
        android:textSize="18sp"
        android:layout_marginBottom="16dp" />

    <TextView
        android:id="@+id/tv_count"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="计数: 0"
        android:textSize="48sp"
        android:textStyle="bold"
        android:layout_marginBottom="32dp" />

    <LinearLayout
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:orientation="horizontal">

        <Button
            android:id="@+id/btn_start"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="开始计数"
            android:layout_marginEnd="16dp" />

        <Button
            android:id="@+id/btn_stop"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="停止"
            android:enabled="false" />
    </LinearLayout>
</LinearLayout>
```

---

## 4. 常见错误

### 错误 1：忘记调用 start()

```java
HandlerThread thread = new HandlerThread("Worker");
// ❌ 漏了 thread.start();
Handler handler = new Handler(thread.getLooper()); // 这里会永远阻塞！
```

HandlerThread 的 `getLooper()` 内部使用 `synchronized + wait()` 阻塞，直到 `run()` 中调用 `notifyAll()`。如果没调用 `start()`，主线程会永远卡在这里。

### 错误 2：只 quit 不移除 Handler 的回调

```java
// ❌ 只 quit，不移除回调
mCounterThread.quitSafely();
// 如果 Handler 上还有 postDelayed 的任务，消息可能已入队，quitSafely 会等它们执行完
// 但 Activity 已销毁，UI 更新会导致崩溃
```

**正确做法**：先 `removeCallbacksAndMessages(null)`，再 `quitSafely()`。

### 错误 3：在 onDestroy 中阻塞主线程 join()

```java
// ❌ 在主线程调用 join() 可能导致 ANR
mCounterThread.quitSafely();
mCounterThread.join(); // 如果工作线程还有耗时任务，主线程被阻塞
```

**正确做法**：`quitSafely()` 后立即返回，不阻塞主线程。如果需要确认线程结束，可另开一个线程执行 `join()`，或使用 `CountDownLatch` 等同步工具。

---

## 5. 今日作业

见 `exercises.md`。
