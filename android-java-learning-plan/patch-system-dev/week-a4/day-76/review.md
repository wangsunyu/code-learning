# Day 76 习题参考答案与评分标准

## 评分维度表

| 维度 | 权重 | 说明 |
|------|------|------|
| 内存泄漏防范 | 35% | WeakReference + 生命周期判断正确 |
| 线程切换正确性 | 30% | 子线程执行、主线程回调无误 |
| 接口设计 | 20% | 回调接口语义清晰、类型安全 |
| 生命周期管理 | 10% | cancelAll / shutdown 正确 |
| 代码规范 | 5% | 命名清晰、有注释 |

---

## 练习 1 参考答案：LeakSafeHandler

```java
package com.example.day76;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import java.lang.ref.WeakReference;

/**
 * 无内存泄漏风险的 Handler 封装
 * @param <T> 目标类型，需实现 ProgressTarget 接口
 */
public class LeakSafeHandler<T extends LeakSafeHandler.ProgressTarget> extends Handler {

    public interface ProgressTarget {
        void onProgress(int progress);
        void onComplete(String result);
    }

    private static final int MSG_PROGRESS = 1;
    private static final int MSG_COMPLETE = 2;

    private final WeakReference<T> mTargetRef;

    public LeakSafeHandler(T target) {
        super(Looper.getMainLooper());
        mTargetRef = new WeakReference<>(target);
    }

    public void sendProgress(int progress) {
        obtainMessage(MSG_PROGRESS, progress, 0).sendToTarget();
    }

    public void sendComplete(String result) {
        obtainMessage(MSG_COMPLETE, result).sendToTarget();
    }

    @Override
    public void handleMessage(Message msg) {
        T target = mTargetRef.get();
        if (target == null) {
            return; // 目标已被回收，静默丢弃
        }

        // 如果目标是 Activity，判断其生命周期状态
        if (target instanceof Activity) {
            Activity activity = (Activity) target;
            if (activity.isFinishing()) {
                return;
            }
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.JELLY_BEAN_MR1) {
                if (activity.isDestroyed()) {
                    return;
                }
            }
        }

        switch (msg.what) {
            case MSG_PROGRESS:
                target.onProgress(msg.arg1);
                break;
            case MSG_COMPLETE:
                target.onComplete((String) msg.obj);
                break;
        }
    }
}
```

### 关键设计点

1. **泛型约束**：`T extends ProgressTarget`，编译期保证目标对象实现了所需接口。
2. **`WeakReference`**：不阻止目标对象被 GC 回收。
3. **生命周期判断**：`isFinishing()` + `isDestroyed()`（API 17+），防止对已销毁的 Activity 操作 UI。
4. **类型安全的发送方法**：`sendProgress` / `sendComplete`，避免调用方直接构造 `Message` 出错。

---

## 练习 2 参考答案：BackgroundExecutor

```java
package com.example.day76;

import android.os.Handler;
import android.os.Looper;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

/**
 * 封装"子线程执行 + 主线程回调"的执行器
 */
public class BackgroundExecutor {

    public interface BackgroundTask<T> {
        T run() throws Exception;
    }

    public interface Callback<T> {
        void onSuccess(T result);
        void onFailure(Exception e);
    }

    private final ExecutorService mExecutor;
    private final Handler mMainHandler = new Handler(Looper.getMainLooper());
    private final List<Future<?>> mFutures = new CopyOnWriteArrayList<>();

    public BackgroundExecutor() {
        mExecutor = Executors.newFixedThreadPool(2, r -> {
            Thread t = new Thread(r, "BackgroundExecutor-Worker");
            t.setPriority(Thread.MIN_PRIORITY);
            return t;
        });
    }

    public <T> void execute(BackgroundTask<T> task, Callback<T> callback) {
        final WeakReference<Callback<T>> weakCallback = new WeakReference<>(callback);

        Future<?> future = mExecutor.submit(() -> {
            try {
                T result = task.run();
                postSuccess(weakCallback, result);
            } catch (Exception e) {
                postFailure(weakCallback, e);
            }
        });

        mFutures.add(future);
    }

    private <T> void postSuccess(WeakReference<Callback<T>> weakCallback, T result) {
        mMainHandler.post(() -> {
            Callback<T> cb = weakCallback.get();
            if (cb != null) {
                cb.onSuccess(result);
            }
        });
    }

    private <T> void postFailure(WeakReference<Callback<T>> weakCallback, Exception e) {
        mMainHandler.post(() -> {
            Callback<T> cb = weakCallback.get();
            if (cb != null) {
                cb.onFailure(e);
            }
        });
    }

    public void cancelAll() {
        for (Future<?> future : mFutures) {
            if (future != null && !future.isDone()) {
                future.cancel(false); // 不中断正在执行的任务
            }
        }
        mFutures.clear();
        mExecutor.shutdownNow();
        mMainHandler.removeCallbacksAndMessages(null);
    }
}
```

### 关键设计点

1. **`WeakReference<Callback<T>>`**：即使调用方 Activity 已销毁，也不会阻止 GC 回收。
2. **`CopyOnWriteArrayList`**：线程安全的 Future 列表，支持并发遍历和修改。
3. **`future.cancel(false)`**：不中断正在执行的任务，避免数据不一致。
4. **泛型接口**：`BackgroundTask<T>` 和 `Callback<T>` 支持任意返回类型，类型安全。

---

## 常见错误提醒

### 错误 1：Handler 作为非静态内部类

```java
// ❌ 持有外部 Activity 引用，导致内存泄漏
public class MainActivity extends AppCompatActivity {
    private Handler mHandler = new Handler() {
        @Override public void handleMessage(Message msg) {
            textView.setText("更新");
        }
    };
}
```

**修正**：使用 `static class` + `WeakReference`，或 `new Handler(Looper.getMainLooper())`。

### 错误 2：WeakReference 获取后不做空判断

```java
// ❌ target.get() 可能返回 null
T target = mTargetRef.get();
target.onProgress(50); // NullPointerException!
```

**修正**：每次使用前先判空。

### 错误 3：回调接口在子线程直接更新 UI

```java
// ❌ BackgroundTask 的回调默认在子线程
task.execute(() -> {
    // 子线程
    return loadData();
}, result -> {
    textView.setText(result); // 崩溃！
});
```

**修正**：在框架层统一通过 `Handler(Looper.getMainLooper())` 切回主线程。

### 错误 4：Activity 销毁后未移除 Handler 的延迟消息

```java
// ❌ onDestroy 中没有 removeCallbacksAndMessages
@Override
protected void onDestroy() {
    super.onDestroy();
    // 漏了 mHandler.removeCallbacksAndMessages(null);
}
```

**修正**：`onDestroy()` 中必须清理 Handler 的所有消息和回调。

### 错误 5：使用强引用保存 Callback

```java
// ❌ 工作线程长期持有 Activity 引用
public class Worker {
    private Callback mCallback; // 强引用

    public void setCallback(Callback callback) {
        mCallback = callback;
    }
}
```

**修正**：使用 `WeakReference<Callback>`，或在 Activity 销毁时主动置空。
