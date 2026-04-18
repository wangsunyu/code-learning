# Day 78 周末项目参考答案与评分标准

## 评分维度表

| 维度 | 权重 | 说明 |
|------|------|------|
| 功能完整性 | 40% | 5 步初始化、进度更新、取消、完成回调均正确 |
| 生命周期管理 | 20% | Activity 销毁时无泄漏、无崩溃 |
| 扩展功能 | 20% | 错误模拟、耗时统计、双版本切换 |
| 代码规范 | 10% | 命名清晰、有注释、符合编码规范 |
| 设计合理性 | 10% | 架构分层清晰、接口设计合理 |

---

## 练习 1 参考答案

参考答案代码见 `study.md` 中的完整项目代码，包含：
- `SdkInitManager.java`
- `MainActivity.java`
- `activity_main.xml`
- `build.gradle`
- `settings.gradle`

### 关键实现要点

1. **串行执行**：`submitStep(index)` 在当前步骤的 Runnable 内部调用 `submitStep(index + 1)`，保证串行。
2. **回调切主线程**：所有 `notifyXxx()` 方法使用 `mMainHandler.post()`。
3. **安全释放**：`release()` 执行 `cancel()` + `mCallback = null` + `removeCallbacksAndMessages(null)`。
4. **旋转屏幕处理**：`onDestroy()` 中调用 `release()`，旧 Activity 的回调被置空，后台线程停止。

---

## 练习 2 参考答案

### 2.1 错误模拟与重试

```java
public class SdkInitManager {

    public static class InitStep {
        public final String name;
        public final long durationMs;
        public final double errorRate;

        public InitStep(String name, long durationMs, double errorRate) {
            this.name = name;
            this.durationMs = durationMs;
            this.errorRate = errorRate;
        }

        public void run() {
            SystemClock.sleep(durationMs);
            if (Math.random() < errorRate) {
                throw new RuntimeException("步骤 [" + name + "] 发生模拟错误");
            }
        }
    }

    private static final InitStep[] STEPS = {
            new InitStep("加载配置文件", 800, 0.2),
            new InitStep("检查网络连接", 600, 0.2),
            new InitStep("初始化数据库", 1000, 0.2),
            new InitStep("初始化语音 SDK", 1500, 0.2),
            new InitStep("UI 资源预加载", 500, 0.2)
    };
}
```

### 2.2 耗时统计

```java
public class SdkInitManager {

    private final AtomicLong[] mStepDurations = new AtomicLong[STEPS.length];

    public SdkInitManager(InitCallback callback) {
        mCallback = callback;
        mMainHandler = new Handler(Looper.getMainLooper());
        for (int i = 0; i < mStepDurations.length; i++) {
            mStepDurations[i] = new AtomicLong(0);
        }
    }

    private void submitStep(final int index) {
        // ... 省略前置检查 ...
        final InitStep step = STEPS[index];
        mInitHandler.post(() -> {
            long start = System.currentTimeMillis();
            try {
                step.run();
                long duration = System.currentTimeMillis() - start;
                mStepDurations[index].set(duration);
                // ... 省略后续逻辑 ...
            } catch (Exception e) {
                // ...
            }
        });
    }

    public void printStats() {
        for (int i = 0; i < STEPS.length; i++) {
            System.out.println("步骤 " + (i + 1) + " [" + STEPS[i].name + "]: "
                    + mStepDurations[i].get() + "ms");
        }
    }
}
```

### 2.3 双版本切换（工厂方法）

```java
/**
 * SDK 初始化管理器工厂
 */
public class SdkInitManagerFactory {

    public enum Type {
        HANDLER_THREAD,   // 使用 HandlerThread，支持 Looper/Message
        EXECUTOR_SERVICE  // 使用 ExecutorService，更轻量
    }

    public static SdkInitManager create(Type type, SdkInitManager.InitCallback callback) {
        switch (type) {
            case HANDLER_THREAD:
                return new HandlerThreadSdkInitManager(callback);
            case EXECUTOR_SERVICE:
                return new ExecutorSdkInitManager(callback);
            default:
                throw new IllegalArgumentException("Unknown type: " + type);
        }
    }
}

/**
 * ExecutorService 版本
 */
public class ExecutorSdkInitManager extends SdkInitManager {

    private ExecutorService mExecutor;

    public ExecutorSdkInitManager(InitCallback callback) {
        super(callback);
    }

    @Override
    public void start() {
        mIsCancelled = false;
        mCurrentStep = -1;
        mExecutor = Executors.newSingleThreadExecutor(r ->
                new Thread(r, "SdkInitThread"));
        submitStep(0);
    }

    @Override
    protected void postToWorker(Runnable r) {
        if (mExecutor != null && !mExecutor.isShutdown()) {
            mExecutor.execute(r);
        }
    }

    @Override
    public void cancel() {
        mIsCancelled = true;
        if (mExecutor != null) {
            mExecutor.shutdownNow();
        }
        notifyCancelled();
    }
}
```

### 两种方案对比

| 维度 | HandlerThread | ExecutorService |
|------|---------------|-----------------|
| 消息机制 | 有 Looper/Message，支持延迟任务 | 无 Looper，纯 Runnable 队列 |
| 延迟执行 | `postDelayed` 原生支持 | 需配合 ScheduledExecutorService |
| 线程名 | 启动后固定 | 通过 ThreadFactory 自定义 |
| 停止方式 | `quitSafely()` / `quit()` | `shutdown()` / `shutdownNow()` |
| 适用场景 | 需要消息循环的长期后台线程 | 一次性或短期任务队列 |

---

## 常见错误提醒

### 错误 1：步骤并行执行

```java
// ❌ 一次性提交所有步骤
for (InitStep step : STEPS) {
    mInitHandler.post(() -> step.run());
}
```

**修正**：串行提交，前一个执行完再提交下一个。

### 错误 2：cancel 后未停止 Looper/Executor

```java
// ❌ 只设置了标志位
public void cancel() {
    mIsCancelled = true;
}
```

**修正**：同时执行 `removeCallbacksAndMessages(null)` + `quitSafely()` 或 `shutdownNow()`。

### 错误 3：Activity 旋转后旧回调仍然执行

```java
// ❌ 没有置空 callback
public void release() {
    cancel();
    // 漏了 mCallback = null;
}
```

**修正**：`release()` 中必须 `mCallback = null`，并在每个 `notifyXxx()` 中判空。

### 错误 4：使用普通 int 记录耗时

```java
// ❌ 普通 int 非线程安全
private long[] durations = new long[5];
```

**修正**：使用 `AtomicLong` 数组，或在主线程汇总（因为耗时记录发生在工作线程，汇总发生在主线程回调中）。

### 错误 5：错误发生后未重置状态

```java
// ❌ 错误后进度条停留在中间，按钮状态错乱
public void onError(int step, Exception e) {
    tvStatus.setText("出错：" + e.getMessage());
    // 漏了更新按钮状态
}
```

**修正**：错误后调用 `updateUiState(UiState.IDLE)`，重置所有 UI 状态。
