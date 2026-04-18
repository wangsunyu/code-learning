# Day 74 习题参考答案与评分标准

## 评分维度表

| 维度 | 权重 | 说明 |
|------|------|------|
| 功能完整性 | 40% | SafeHandlerThreadManager 四个方法均正确实现 |
| 生命周期管理 | 30% | 正确创建、安全停止，无内存泄漏风险 |
| SDK 初始化模拟 | 20% | 5 步串行执行 + 主线程回调正确 |
| 代码规范 | 10% | 命名清晰、有注释、线程安全考虑 |

---

## 练习 1 参考答案：SafeHandlerThreadManager

```java
package com.example.day74;

import android.os.Handler;
import android.os.HandlerThread;
import android.os.Process;

/**
 * 安全封装的 HandlerThread 管理器
 */
public class SafeHandlerThreadManager {

    private HandlerThread mWorkerThread;
    private Handler mWorkerHandler;
    private final Object mLock = new Object();

    /**
     * 启动工作线程
     */
    public void start() {
        synchronized (mLock) {
            if (mWorkerThread != null && mWorkerThread.isAlive()) {
                return; // 已启动，避免重复
            }
            mWorkerThread = new HandlerThread("BackgroundWorker", Process.THREAD_PRIORITY_BACKGROUND);
            mWorkerThread.start();
            mWorkerHandler = new Handler(mWorkerThread.getLooper());
        }
    }

    /**
     * 提交任务到工作线程
     */
    public void execute(Runnable task) {
        synchronized (mLock) {
            if (mWorkerHandler == null) {
                throw new IllegalStateException("Manager not started. Call start() first.");
            }
            mWorkerHandler.post(task);
        }
    }

    /**
     * 延迟提交任务
     */
    public void executeDelayed(Runnable task, long delayMillis) {
        synchronized (mLock) {
            if (mWorkerHandler == null) {
                throw new IllegalStateException("Manager not started. Call start() first.");
            }
            mWorkerHandler.postDelayed(task, delayMillis);
        }
    }

    /**
     * 安全停止工作线程（不阻塞调用线程）
     */
    public void shutdown() {
        synchronized (mLock) {
            if (mWorkerHandler != null) {
                // 1. 移除所有待执行的回调和消息
                mWorkerHandler.removeCallbacksAndMessages(null);
                mWorkerHandler = null;
            }
            if (mWorkerThread != null) {
                // 2. 安全退出 Looper
                mWorkerThread.quitSafely();
                // 3. 不调用 join()，避免阻塞主线程
                mWorkerThread = null;
            }
        }
    }

    /**
     * 判断工作线程是否存活
     */
    public boolean isRunning() {
        synchronized (mLock) {
            return mWorkerThread != null && mWorkerThread.isAlive();
        }
    }
}
```

### 关键设计点

1. **`synchronized (mLock)`**：`shutdown()` 可能在任意线程被调用（如 Activity 的 `onDestroy()` 在主线程，而业务逻辑可能在子线程触发），加锁保证线程安全。
2. **先 `removeCallbacksAndMessages(null)`，再 `quitSafely()`**：防止已入队的延迟消息在 Activity 销毁后执行。
3. **不调用 `join()`**：避免在 `onDestroy()` 中阻塞主线程导致 ANR。
4. **置空引用**：帮助 GC 回收对象。

---

## 练习 2 参考答案：SDK 初始化流水线

```java
package com.example.day74;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

/**
 * 模拟 SDK 初始化流水线
 */
public class SdkInitPipeline {

    public interface InitStep {
        String getName();
        void execute() throws InterruptedException;
    }

    // ========== 5 个初始化步骤 ==========

    public static class Step1_ConfigLoad implements InitStep {
        @Override public String getName() { return "加载配置"; }
        @Override public void execute() throws InterruptedException {
            SystemClock.sleep(200);
            System.out.println("[" + Thread.currentThread().getName() + "] 配置加载完成");
        }
    }

    public static class Step2_NetworkCheck implements InitStep {
        @Override public String getName() { return "网络检查"; }
        @Override public void execute() throws InterruptedException {
            SystemClock.sleep(200);
            System.out.println("[" + Thread.currentThread().getName() + "] 网络检查完成");
        }
    }

    public static class Step3_DatabaseInit implements InitStep {
        @Override public String getName() { return "数据库初始化"; }
        @Override public void execute() throws InterruptedException {
            SystemClock.sleep(200);
            System.out.println("[" + Thread.currentThread().getName() + "] 数据库初始化完成");
        }
    }

    public static class Step4_SpeechSdkInit implements InitStep {
        @Override public String getName() { return "语音SDK初始化"; }
        @Override public void execute() throws InterruptedException {
            SystemClock.sleep(200);
            System.out.println("[" + Thread.currentThread().getName() + "] 语音SDK初始化完成");
        }
    }

    public static class Step5_UiReady implements InitStep {
        @Override public String getName() { return "UI就绪"; }
        @Override public void execute() throws InterruptedException {
            SystemClock.sleep(200);
            System.out.println("[" + Thread.currentThread().getName() + "] UI就绪");
        }
    }

    // ========== 流水线控制 ==========

    private final SafeHandlerThreadManager mManager = new SafeHandlerThreadManager();
    private final Handler mMainHandler = new Handler(Looper.getMainLooper());
    private final InitStep[] mSteps;
    private volatile int mProgress = 0;
    private volatile boolean mIsShuttingDown = false;

    public SdkInitPipeline() {
        mSteps = new InitStep[] {
                new Step1_ConfigLoad(),
                new Step2_NetworkCheck(),
                new Step3_DatabaseInit(),
                new Step4_SpeechSdkInit(),
                new Step5_UiReady()
        };
    }

    public void start() {
        mManager.start();
        mProgress = 0;
        mIsShuttingDown = false;
        runStep(0);
    }

    private void runStep(int index) {
        if (mIsShuttingDown || index >= mSteps.length) {
            if (index >= mSteps.length) {
                notifyComplete();
            }
            return;
        }

        final InitStep step = mSteps[index];
        mManager.execute(() -> {
            try {
                System.out.println("[Pipeline] 开始执行: " + step.getName());
                step.execute();
                mProgress = index + 1;
                // 串行执行下一步
                runStep(index + 1);
            } catch (InterruptedException e) {
                System.out.println("[Pipeline] 步骤中断: " + step.getName());
                Thread.currentThread().interrupt();
            }
        });
    }

    private void notifyComplete() {
        mMainHandler.post(() -> {
            System.out.println("[" + Thread.currentThread().getName() + "] SDK 初始化完成！");
        });
    }

    public int getProgress() {
        return mProgress;
    }

    public void shutdown() {
        mIsShuttingDown = true;
        mManager.shutdown();
    }
}
```

---

## 常见错误提醒

### 错误 1：`getLooper()` 阻塞导致 ANR

```java
HandlerThread thread = new HandlerThread("Worker");
// ❌ 漏了 thread.start();
Handler handler = new Handler(thread.getLooper()); // 永远阻塞！
```

**原因**：`HandlerThread.getLooper()` 内部使用 `synchronized + wait()`，直到 `run()` 方法中 `Looper.prepare()` 完成后才 `notifyAll()`。不调用 `start()` 就会永远等待。

### 错误 2：`shutdown()` 中先 `quitSafely()` 再 `removeCallbacksAndMessages()`

```java
// ❌ 顺序错误
mCounterThread.quitSafely();
mCounterHandler.removeCallbacksAndMessages(null); // quit 后 Handler 可能已失效
```

**原因**：`quitSafely()` 会将 Looper 标记为退出状态，之后 `removeCallbacksAndMessages()` 虽然不会崩溃，但逻辑上应该先清理消息再退出循环。正确顺序：先 remove，再 quit。

### 错误 3：在 `onDestroy()` 中调用 `join()`

```java
// ❌ 阻塞主线程
mCounterThread.quitSafely();
mCounterThread.join(); // 如果工作线程还有任务，主线程被阻塞，可能导致 ANR
```

**修正**：`quitSafely()` 后直接返回，不阻塞。如果需要确认线程结束，可另开线程执行 `join()`。

### 错误 4：串行执行写成并行

```java
// ❌ 5 个任务同时 post，变成并行执行
for (InitStep step : steps) {
    mManager.execute(() -> step.execute());
}
```

**修正**：前一个 Runnable 执行完后再 post 下一个，或使用 Message + handleMessage 的方式按序号执行。

### 错误 5：Handler 内存泄漏（非静态内部类）

```java
// ❌ Activity 作为外部类被 Handler 隐式持有
public class MyActivity extends AppCompatActivity {
    private Handler mHandler = new Handler() { // 非静态内部类，持有 Activity 引用
        @Override public void handleMessage(Message msg) { ... }
    };
}
```

**修正**：使用 `static class` + `WeakReference`，或直接使用 `new Handler(Looper.getMainLooper())`（不持有 Activity 引用）。
