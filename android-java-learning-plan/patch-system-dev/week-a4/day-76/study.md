# Day 76：跨线程通信 — Handler vs 回调接口

## 学习目标

1. 能根据场景选择 Handler 或回调接口作为跨线程通信方式，并说出各自的优缺点。
2. 能写出无内存泄漏风险的跨线程通信代码（static 内部类 + WeakReference）。
3. 能在 aiuiassistant2.0 的上下文中识别跨线程通信模式（SDK 初始化回调、MessageListener 注册）。

## 前置知识

- Day 10：Thread、Runnable、synchronized 基础。
- Day 39：Handler、Looper、主线程切换。
- Day 74：HandlerThread 的创建与生命周期管理。

---

## 1. 核心概念讲解

### 1.1 两种跨线程通信模式

Android 中主线程与子线程的数据传递，最常用的有两种模式：

| 模式 | 核心类 | 通信方向 | 特点 |
|------|--------|---------|------|
| Handler 模式 | `Handler` + `Looper` | 双向（主→子、子→主） | 基于消息队列，适合频繁、细粒度的通信 |
| 回调接口模式 | 自定义 `Callback` / `Listener` 接口 | 通常是子→主 | 解耦更好，适合业务层级的结果通知 |

### 1.2 Handler 模式详解

Handler 的本质是**向指定线程的消息队列插入消息**：

```java
// 主线程 → 子线程：向 HandlerThread 发送任务
HandlerThread workerThread = new HandlerThread("Worker");
workerThread.start();
Handler workerHandler = new Handler(workerThread.getLooper());

workerHandler.post(() -> {
    // 这段代码在 WorkerThread 中执行
    String result = loadData();
});

// 子线程 → 主线程：向主线程的 Looper 发送 UI 更新
Handler mainHandler = new Handler(Looper.getMainLooper());
mainHandler.post(() -> {
    textView.setText(result);
});
```

Handler 的优缺点：
- **优点**：灵活，支持延迟执行、消息去重（`removeCallbacks`）、批量操作。
- **缺点**：容易内存泄漏（内部类持有 Activity 引用）；代码分散，逻辑不直观。

### 1.3 回调接口模式详解

回调接口是更面向对象的通信方式：

```java
// 定义回调接口
public interface OnInitCallback {
    void onSuccess(String result);
    void onFailure(Exception e);
}

// 工作类在子线程执行任务，完成后调用回调
public class InitTask {
    public void execute(OnInitCallback callback) {
        new Thread(() -> {
            try {
                String result = doWork();
                // 回调通常在主线程执行
                callback.onSuccess(result);
            } catch (Exception e) {
                callback.onFailure(e);
            }
        }).start();
    }
}
```

回调接口的优缺点：
- **优点**：业务语义清晰，调用方和被调用方解耦；天然适合分层架构。
- **缺点**：需要额外处理线程切换（回调默认在子线程执行，需手动切回主线程）；接口膨胀风险（回调太多）。

### 1.4 如何选择

| 场景 | 推荐方式 | 原因 |
|------|---------|------|
| 需要延迟执行 / 定时轮询 | Handler | `postDelayed` 是原生支持 |
| 需要取消未执行的任务 | Handler | `removeCallbacksAndMessages` |
| 频繁的状态更新（如进度条） | Handler | 消息队列可批量处理 |
| 业务层的结果通知（如 SDK 初始化完成） | 回调接口 | 语义清晰，便于单元测试 |
| 多层组件通信（如 Repository → ViewModel → UI） | 回调接口 / LiveData | 解耦更好 |

**aiuiassistant2.0 的实际选择**：
- `SDKLoader.initDelayedTask()` → HandlerThread + Handler（串行执行 33 步初始化）。
- `HmiSdkBridge` 注册 `MessageListener` → 回调接口（业务层通知）。
- `BusinessTimer` → Handler（延迟超时回调）。

### 1.5 内存泄漏防范（CRITICAL）

Handler 的内存泄漏是 Android 面试高频题，也是线上崩溃的常见原因。

**泄漏原因**：
```java
// ❌ 非静态内部类持有外部 Activity 的隐式引用
public class MainActivity extends AppCompatActivity {
    private Handler mHandler = new Handler() { // 持有 MainActivity 引用
        @Override
        public void handleMessage(Message msg) {
            textView.setText("更新"); // 如果 Activity 已销毁，这里崩溃或泄漏
        }
    };
}
```

**当 Activity 销毁后**，如果 Handler 上还有未执行的 `postDelayed` 消息，MessageQueue 持有 Handler，Handler 持有 Activity，导致 Activity 无法被 GC 回收。

**解决方案 1：静态内部类 + WeakReference**

```java
public class MainActivity extends AppCompatActivity {

    private static class SafeHandler extends Handler {
        private final WeakReference<MainActivity> mRef;

        SafeHandler(MainActivity activity) {
            super(Looper.getMainLooper());
            mRef = new WeakReference<>(activity);
        }

        @Override
        public void handleMessage(Message msg) {
            MainActivity activity = mRef.get();
            if (activity == null || activity.isFinishing()) {
                return; // Activity 已销毁，不处理
            }
            activity.textView.setText("更新");
        }
    }

    private SafeHandler mHandler = new SafeHandler(this);
}
```

**解决方案 2：使用 `new Handler(Looper.getMainLooper())`（不持有 Activity 引用）**

```java
// ✅ 这个 Handler 是独立对象，不持有 Activity 引用
private Handler mHandler = new Handler(Looper.getMainLooper());
```

**解决方案 3：在 `onDestroy()` 中移除所有回调**

```java
@Override
protected void onDestroy() {
    super.onDestroy();
    mHandler.removeCallbacksAndMessages(null);
}
```

**回调接口的内存泄漏防范**：

```java
// ❌ Activity 直接实现回调接口，被工作线程长期持有
public class MainActivity extends AppCompatActivity implements OnInitCallback {
    // 如果 InitTask 是单例，它会长期持有 MainActivity 引用
}

// ✅ 使用 WeakReference 包装回调
public class WeakInitCallback implements OnInitCallback {
    private final WeakReference<OnInitCallback> mRef;

    public WeakInitCallback(OnInitCallback callback) {
        mRef = new WeakReference<>(callback);
    }

    @Override
    public void onSuccess(String result) {
        OnInitCallback callback = mRef.get();
        if (callback != null) {
            callback.onSuccess(result);
        }
    }

    @Override
    public void onFailure(Exception e) {
        OnInitCallback callback = mRef.get();
        if (callback != null) {
            callback.onFailure(e);
        }
    }
}
```

### 1.6 Swift / JS 对比

| 概念 | Java (Android) | Swift (GCD) | JavaScript |
|------|---------------|-------------|------------|
| 子线程 → 主线程通信 | `Handler.post` / `runOnUiThread` | `DispatchQueue.main.async` | 天然单线程，无需切换 |
| 回调接口 | 自定义 `interface` | `closure` / `delegate` | `callback` / `Promise` |
| 内存泄漏风险 | Handler 持有 Activity 引用 | `self` 被闭包强引用捕获 | EventEmitter 监听未移除 |
| 弱引用回调 | `WeakReference<Activity>` | `[weak self]` | 无强引用循环（单线程） |
| 消息取消 | `removeCallbacksAndMessages` | `DispatchWorkItem.cancel()` | `clearTimeout` |

**设计差异说明**：

- **Swift**：闭包默认强引用捕获 `self`，需显式写 `[weak self]` 避免循环引用。这与 Android Handler 的内存泄漏机制类似，但 Swift 的语法更简洁。
- **JavaScript**：没有多线程（Web Worker 除外），所有代码在主线程 Event Loop 中执行。"跨线程通信" 的概念在 JS 中主要表现为异步回调（Promise、async/await）。
- **Android**：显式区分主线程和子线程，通信机制更复杂，但也更灵活。车载系统中长生命周期的 Service 与短生命周期的 Activity 之间，必须精心设计通信接口以避免泄漏。

### 1.7 设计意图

Handler 和回调接口不是互斥的，而是**分层协作**的关系：
- **底层机制层**：Handler 是 Android 的消息传递基础设施，负责线程间调度。
- **业务抽象层**：回调接口是业务语义封装，让调用方不必关心底层线程细节。

在 aiuiassistant2.0 中，`SDKLoader` 用 HandlerThread + Handler 做底层任务调度，然后通过 `OnSdkInitListener` 回调接口通知上层业务。这种分层设计让业务代码不需要直接操作 Handler。

---

## 2. 项目中的应用（aiuiassistant2.0）

### 场景：SDK 初始化完成后通知 UI

```java
// 简化自 aiuiassistant2.0 的初始化回调设计
public class SdkInitializer {

    public interface OnInitListener {
        void onStepComplete(int step, String stepName);
        void onAllComplete();
        void onError(int step, Exception e);
    }

    private HandlerThread mInitThread;
    private Handler mInitHandler;
    private Handler mMainHandler = new Handler(Looper.getMainLooper());
    private OnInitListener mListener;

    public void setListener(OnInitListener listener) {
        mListener = listener;
    }

    public void start() {
        mInitThread = new HandlerThread("SdkInit");
        mInitThread.start();
        mInitHandler = new Handler(mInitThread.getLooper());

        for (int i = 1; i <= 5; i++) {
            final int step = i;
            mInitHandler.post(() -> {
                try {
                    doInitStep(step);
                    notifyStepComplete(step, "Step" + step);
                } catch (Exception e) {
                    notifyError(step, e);
                }
            });
        }
    }

    private void notifyStepComplete(int step, String name) {
        mMainHandler.post(() -> {
            if (mListener != null) {
                mListener.onStepComplete(step, name);
                if (step == 5) {
                    mListener.onAllComplete();
                }
            }
        });
    }

    private void notifyError(int step, Exception e) {
        mMainHandler.post(() -> {
            if (mListener != null) {
                mListener.onError(step, e);
            }
        });
    }

    public void release() {
        if (mInitHandler != null) {
            mInitHandler.removeCallbacksAndMessages(null);
        }
        if (mInitThread != null) {
            mInitThread.quitSafely();
        }
        mListener = null;
    }
}
```

---

## 3. 完整代码示例

### 示例 1：Handler vs 回调接口对比演示

文件路径：`examples/CommunicationComparisonActivity.java`

```java
package com.example.day76;

import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.SystemClock;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import java.lang.ref.WeakReference;

/**
 * 对比 Handler 直接通信 vs 回调接口通信
 */
public class CommunicationComparisonActivity extends AppCompatActivity {

    private TextView tvResult;
    private Button btnHandlerWay;
    private Button btnCallbackWay;

    private HandlerThread mWorkerThread;
    private Handler mWorkerHandler;
    private SafeHandler mSafeHandler;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_communication_comparison);

        tvResult = findViewById(R.id.tv_result);
        btnHandlerWay = findViewById(R.id.btn_handler_way);
        btnCallbackWay = findViewById(R.id.btn_callback_way);

        initWorkerThread();
        mSafeHandler = new SafeHandler(this);

        btnHandlerWay.setOnClickListener(v -> useHandlerWay());
        btnCallbackWay.setOnClickListener(v -> useCallbackWay());
    }

    private void initWorkerThread() {
        mWorkerThread = new HandlerThread("WorkerThread");
        mWorkerThread.start();
        mWorkerHandler = new Handler(mWorkerThread.getLooper());
    }

    // ========== 方式 1：Handler 直接通信 ==========

    private void useHandlerWay() {
        tvResult.setText("Handler 方式：执行中...");

        mWorkerHandler.post(() -> {
            String result = doBackgroundWork("Handler");
            // 子线程直接通过 Handler 发消息到主线程
            mSafeHandler.sendResult(result);
        });
    }

    // 静态内部类 + WeakReference，防止内存泄漏
    private static class SafeHandler extends Handler {
        private final WeakReference<CommunicationComparisonActivity> mRef;

        SafeHandler(CommunicationComparisonActivity activity) {
            super(Looper.getMainLooper());
            mRef = new WeakReference<>(activity);
        }

        void sendResult(String result) {
            post(() -> {
                CommunicationComparisonActivity activity = mRef.get();
                if (activity != null && !activity.isFinishing()) {
                    activity.tvResult.setText(result);
                }
            });
        }
    }

    // ========== 方式 2：回调接口通信 ==========

    private void useCallbackWay() {
        tvResult.setText("回调接口方式：执行中...");

        BackgroundTask task = new BackgroundTask();
        task.execute("Callback", new BackgroundTask.Callback() {
            @Override
            public void onResult(String result) {
                // 回调默认在子线程，需要切回主线程
                runOnUiThread(() -> tvResult.setText(result));
            }
        });
    }

    public static class BackgroundTask {
        interface Callback {
            void onResult(String result);
        }

        void execute(String tag, Callback callback) {
            new Thread(() -> {
                String result = doBackgroundWork(tag);
                if (callback != null) {
                    callback.onResult(result);
                }
            }).start();
        }
    }

    // ========== 公共方法 ==========

    private static String doBackgroundWork(String tag) {
        SystemClock.sleep(1000);
        return "[" + tag + "] 后台任务完成于 " + Thread.currentThread().getName();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (mWorkerHandler != null) {
            mWorkerHandler.removeCallbacksAndMessages(null);
        }
        if (mWorkerThread != null) {
            mWorkerThread.quitSafely();
        }
        mSafeHandler.removeCallbacksAndMessages(null);
    }
}
```

布局文件：`examples/res/layout/activity_communication_comparison.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="vertical"
    android:gravity="center"
    android:padding="24dp">

    <TextView
        android:id="@+id/tv_result"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="点击按钮开始"
        android:textSize="16sp"
        android:layout_marginBottom="32dp" />

    <Button
        android:id="@+id/btn_handler_way"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="Handler 方式"
        android:layout_marginBottom="16dp" />

    <Button
        android:id="@+id/btn_callback_way"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="回调接口方式" />
</LinearLayout>
```

---

## 4. 常见错误

### 错误 1：Handler 作为非静态内部类导致内存泄漏

```java
// ❌ 持有 Activity 引用
private Handler mHandler = new Handler() {
    @Override public void handleMessage(Message msg) {
        textView.setText("更新");
    }
};
```

**修正**：使用静态内部类 + WeakReference，或直接使用 `new Handler(Looper.getMainLooper())`。

### 错误 2：回调接口在子线程执行，直接更新 UI

```java
// ❌ 回调在子线程，直接更新 UI 会崩溃
task.execute(result -> {
    textView.setText(result); // CalledFromWrongThreadException!
});
```

**修正**：在回调实现中使用 `runOnUiThread()` 或 `Handler(Looper.getMainLooper()).post()`。

### 错误 3：Activity 销毁后回调仍然执行

```java
// ❌ Activity 销毁后，弱引用已失效，但如果不判空会 NPE
public void onResult(String result) {
    textView.setText(result); // textView 可能已随 Activity 销毁
}
```

**修正**：在回调中判断 Activity 是否存活，或使用 WeakReference。

---

## 5. 今日作业

见 `exercises.md`。
