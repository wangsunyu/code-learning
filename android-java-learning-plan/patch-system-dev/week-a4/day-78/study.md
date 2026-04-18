# Day 78（周末项目）：后台初始化 + 主线程回调 App

## 学习目标

1. 能独立完成一个完整的 Android App，使用 HandlerThread 执行耗时后台任务，通过回调接口通知主线程更新 UI。
2. 能正确处理生命周期（Activity 销毁时停止后台线程、防止内存泄漏）。
3. 能对比本项目的架构与 aiuiassistant2.0 的真实 SDK 初始化模式。

## 前置知识

- Day 74：HandlerThread 的创建、启动、安全停止。
- Day 75：线程池与 Executors。
- Day 76：跨线程通信（Handler vs 回调接口）、内存泄漏防范。
- Day 77：原子类与 volatile（状态标志）。

---

## 1. 项目需求

### 1.1 功能描述

模拟 aiuiassistant2.0 的 App 启动初始化流程，实现一个 **SDK 初始化模拟器**：

1. **启动页**：显示应用 Logo 和"开始初始化"按钮。
2. **初始化流程**：点击按钮后，在 HandlerThread 中串行执行 5 个初始化步骤：
   - 步骤 1：加载配置文件（耗时 800ms）
   - 步骤 2：检查网络连接（耗时 600ms）
   - 步骤 3：初始化数据库（耗时 1000ms）
   - 步骤 4：初始化语音 SDK（耗时 1500ms）
   - 步骤 5：UI 资源预加载（耗时 500ms）
3. **进度展示**：每个步骤开始和完成时，主线程更新进度条和步骤名称。
4. **完成回调**：所有步骤完成后，主线程显示"初始化完成"，并展示"进入应用"按钮。
5. **取消功能**：初始化过程中，用户可以点击"取消"按钮中断流程。
6. **防泄漏**：Activity 旋转或销毁时，后台线程安全停止，不崩溃、不泄漏。

### 1.2 类设计图

```
┌─────────────────────────────────────────────────────────────┐
│                         MainActivity                          │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────────┐   │
│  │ ProgressBar  │  │  TextView    │  │  Button          │   │
│  │ (进度条)      │  │ (步骤名称)    │  │ (开始/取消/进入) │   │
│  └──────────────┘  └──────────────┘  └──────────────────┘   │
│                          │                                    │
│              implements SdkInitManager.InitCallback           │
│                          │                                    │
└──────────────────────────┼────────────────────────────────────┘
                           │ 回调（主线程）
┌──────────────────────────┼────────────────────────────────────┐
│              SdkInitManager │（封装 HandlerThread + 回调接口）  │
│  ┌─────────────────────┐  │                                   │
│  │ HandlerThread       │  │                                   │
│  │ "SdkInitThread"     │  │                                   │
│  └─────────────────────┘  │                                   │
│  ┌─────────────────────┐  │                                   │
│  │ Handler             │  │                                   │
│  │ (绑定到 SdkInitThread)│  │                                   │
│  └─────────────────────┘  │                                   │
│  ┌─────────────────────┐  │                                   │
│  │ InitCallback        │◄─┘                                   │
│  │ (onProgress/onComplete/onError)                            │
│  └─────────────────────┘                                      │
└───────────────────────────────────────────────────────────────┘
```

### 1.3 与 aiuiassistant2.0 的关联

| 本项目 | aiuiassistant2.0 对应部分 |
|--------|--------------------------|
| `SdkInitManager` | `SDKLoader.initDelayedTask()` |
| `HandlerThread "SdkInitThread"` | `HandlerThread` 用于 33 步初始化 |
| `InitCallback` | `MessageListener` / 初始化回调注册 |
| `ProgressBar` 更新 | 启动页 Loading 动画 |
| `cancel()` 中断 | App 退出时 `release()` 释放资源 |

---

## 2. 核心实现讲解

### 2.1 SdkInitManager 的设计要点

```java
public class SdkInitManager {

    public interface InitCallback {
        void onStepStart(int step, String stepName);
        void onStepComplete(int step, String stepName);
        void onProgress(int percent); // 0 ~ 100
        void onComplete();
        void onError(int step, Exception e);
        void onCancelled();
    }

    private HandlerThread mInitThread;
    private Handler mInitHandler;
    private Handler mMainHandler;
    private InitCallback mCallback;
    private volatile boolean mIsCancelled = false;

    public SdkInitManager(InitCallback callback) {
        mCallback = callback;
        mMainHandler = new Handler(Looper.getMainLooper());
    }

    public void start() {
        mIsCancelled = false;
        mInitThread = new HandlerThread("SdkInitThread");
        mInitThread.start();
        mInitHandler = new Handler(mInitThread.getLooper());

        // 提交 5 个串行步骤
        submitStep(0);
    }

    private void submitStep(int index) {
        if (mIsCancelled || index >= STEPS.length) {
            if (!mIsCancelled) {
                notifyComplete();
            }
            return;
        }

        final InitStep step = STEPS[index];
        mInitHandler.post(() -> {
            if (mIsCancelled) return;

            notifyStepStart(index, step.name);
            try {
                step.run();
                notifyStepComplete(index, step.name);
                notifyProgress((index + 1) * 100 / STEPS.length);

                // 串行执行下一步
                submitStep(index + 1);
            } catch (Exception e) {
                notifyError(index, e);
            }
        });
    }

    public void cancel() {
        mIsCancelled = true;
        if (mInitHandler != null) {
            mInitHandler.removeCallbacksAndMessages(null);
        }
        if (mInitThread != null) {
            mInitThread.quitSafely();
        }
        notifyCancelled();
    }

    public void release() {
        cancel();
        mCallback = null;
        mMainHandler.removeCallbacksAndMessages(null);
    }
}
```

**设计要点**：
1. **`volatile boolean mIsCancelled`**：多线程可见的取消标志。
2. **串行执行**：前一个 Runnable 执行完后再 `post` 下一个，保证步骤顺序。
3. **回调切回主线程**：所有 `notifyXxx()` 方法内部使用 `mMainHandler.post()`。
4. **安全释放**：`release()` 移除 Handler 消息、quit Looper、清空回调。

### 2.2 Activity 生命周期处理

```java
public class MainActivity extends AppCompatActivity implements SdkInitManager.InitCallback {

    private SdkInitManager mInitManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        mInitManager = new SdkInitManager(this);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        mInitManager.release(); // 必须释放，防止内存泄漏
    }
}
```

---

## 3. 完整项目代码

### 3.1 项目结构

```
examples/weekly-demo/
├── app/
│   ├── src/main/java/com/example/sdkinitdemo/
│   │   ├── MainActivity.java
│   │   ├── SdkInitManager.java
│   │   └── InitStep.java
│   ├── src/main/res/layout/activity_main.xml
│   └── build.gradle
├── gradle/
├── settings.gradle
└── README.md
```

### 3.2 SdkInitManager.java

```java
package com.example.sdkinitdemo;

import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.SystemClock;

/**
 * SDK 初始化管理器
 * 模拟 aiuiassistant2.0 的 HandlerThread 初始化模型
 */
public class SdkInitManager {

    public interface InitCallback {
        void onStepStart(int step, String stepName);
        void onStepComplete(int step, String stepName);
        void onProgress(int percent);
        void onComplete();
        void onError(int step, Exception e);
        void onCancelled();
    }

    /**
     * 初始化步骤定义
     */
    public static class InitStep {
        public final String name;
        public final long durationMs;

        public InitStep(String name, long durationMs) {
            this.name = name;
            this.durationMs = durationMs;
        }

        public void run() {
            SystemClock.sleep(durationMs);
        }
    }

    private static final InitStep[] STEPS = {
            new InitStep("加载配置文件", 800),
            new InitStep("检查网络连接", 600),
            new InitStep("初始化数据库", 1000),
            new InitStep("初始化语音 SDK", 1500),
            new InitStep("UI 资源预加载", 500)
    };

    private HandlerThread mInitThread;
    private Handler mInitHandler;
    private final Handler mMainHandler;
    private InitCallback mCallback;
    private volatile boolean mIsCancelled = false;
    private volatile int mCurrentStep = -1;

    public SdkInitManager(InitCallback callback) {
        mCallback = callback;
        mMainHandler = new Handler(Looper.getMainLooper());
    }

    /**
     * 开始初始化流程
     */
    public void start() {
        mIsCancelled = false;
        mCurrentStep = -1;

        mInitThread = new HandlerThread("SdkInitThread");
        mInitThread.start();
        mInitHandler = new Handler(mInitThread.getLooper());

        submitStep(0);
    }

    /**
     * 取消初始化
     */
    public void cancel() {
        mIsCancelled = true;
        if (mInitHandler != null) {
            mInitHandler.removeCallbacksAndMessages(null);
        }
        if (mInitThread != null) {
            mInitThread.quitSafely();
        }
        notifyCancelled();
    }

    /**
     * 释放资源（Activity 销毁时调用）
     */
    public void release() {
        cancel();
        mCallback = null;
        mMainHandler.removeCallbacksAndMessages(null);
    }

    /**
     * 获取当前步骤索引
     */
    public int getCurrentStep() {
        return mCurrentStep;
    }

    /**
     * 是否正在运行
     */
    public boolean isRunning() {
        return mInitThread != null && mInitThread.isAlive();
    }

    // ========== 内部方法：提交步骤 ==========

    private void submitStep(final int index) {
        if (mIsCancelled) {
            return;
        }
        if (index >= STEPS.length) {
            notifyComplete();
            return;
        }

        final InitStep step = STEPS[index];
        mInitHandler.post(() -> {
            if (mIsCancelled) return;

            mCurrentStep = index;
            notifyStepStart(index, step.name);

            try {
                step.run();

                if (mIsCancelled) return;

                notifyStepComplete(index, step.name);
                notifyProgress((index + 1) * 100 / STEPS.length);

                // 串行执行下一步
                submitStep(index + 1);
            } catch (Exception e) {
                notifyError(index, e);
            }
        });
    }

    // ========== 内部方法：回调通知（全部切回主线程）==========

    private void notifyStepStart(final int step, final String name) {
        if (mCallback == null) return;
        mMainHandler.post(() -> {
            if (mCallback != null) mCallback.onStepStart(step, name);
        });
    }

    private void notifyStepComplete(final int step, final String name) {
        if (mCallback == null) return;
        mMainHandler.post(() -> {
            if (mCallback != null) mCallback.onStepComplete(step, name);
        });
    }

    private void notifyProgress(final int percent) {
        if (mCallback == null) return;
        mMainHandler.post(() -> {
            if (mCallback != null) mCallback.onProgress(percent);
        });
    }

    private void notifyComplete() {
        if (mCallback == null) return;
        mMainHandler.post(() -> {
            if (mCallback != null) mCallback.onComplete();
        });
    }

    private void notifyError(final int step, final Exception e) {
        if (mCallback == null) return;
        mMainHandler.post(() -> {
            if (mCallback != null) mCallback.onError(step, e);
        });
    }

    private void notifyCancelled() {
        if (mCallback == null) return;
        mMainHandler.post(() -> {
            if (mCallback != null) mCallback.onCancelled();
        });
    }
}
```

### 3.3 MainActivity.java

```java
package com.example.sdkinitdemo;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

/**
 * 主界面：演示 SDK 初始化流程
 */
public class MainActivity extends AppCompatActivity implements SdkInitManager.InitCallback {

    private ProgressBar progressBar;
    private TextView tvStepName;
    private TextView tvStatus;
    private Button btnPrimary;
    private Button btnCancel;

    private SdkInitManager mInitManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        progressBar = findViewById(R.id.progress_bar);
        tvStepName = findViewById(R.id.tv_step_name);
        tvStatus = findViewById(R.id.tv_status);
        btnPrimary = findViewById(R.id.btn_primary);
        btnCancel = findViewById(R.id.btn_cancel);

        mInitManager = new SdkInitManager(this);

        btnPrimary.setOnClickListener(v -> startInit());
        btnCancel.setOnClickListener(v -> cancelInit());

        updateUiState(UiState.IDLE);
    }

    private void startInit() {
        mInitManager.start();
        updateUiState(UiState.RUNNING);
    }

    private void cancelInit() {
        mInitManager.cancel();
        updateUiState(UiState.IDLE);
    }

    private void enterApp() {
        tvStatus.setText("已进入应用");
        btnPrimary.setText("重新开始");
        btnPrimary.setOnClickListener(v -> {
            updateUiState(UiState.IDLE);
            btnPrimary.setOnClickListener(v2 -> startInit());
        });
    }

    // ========== InitCallback 实现 ==========

    @Override
    public void onStepStart(int step, String stepName) {
        tvStepName.setText("正在执行：" + stepName);
        tvStatus.setText(String.format("步骤 %d / 5", step + 1));
    }

    @Override
    public void onStepComplete(int step, String stepName) {
        // 步骤完成，进度条在 onProgress 中更新
    }

    @Override
    public void onProgress(int percent) {
        progressBar.setProgress(percent);
    }

    @Override
    public void onComplete() {
        updateUiState(UiState.COMPLETE);
    }

    @Override
    public void onError(int step, Exception e) {
        tvStatus.setText("步骤 " + (step + 1) + " 出错：" + e.getMessage());
        updateUiState(UiState.IDLE);
    }

    @Override
    public void onCancelled() {
        tvStatus.setText("已取消");
        progressBar.setProgress(0);
        updateUiState(UiState.IDLE);
    }

    // ========== UI 状态管理 ==========

    private enum UiState {
        IDLE, RUNNING, COMPLETE
    }

    private void updateUiState(UiState state) {
        switch (state) {
            case IDLE:
                btnPrimary.setText("开始初始化");
                btnPrimary.setEnabled(true);
                btnCancel.setVisibility(View.GONE);
                progressBar.setProgress(0);
                tvStepName.setText("准备就绪");
                break;
            case RUNNING:
                btnPrimary.setEnabled(false);
                btnCancel.setVisibility(View.VISIBLE);
                break;
            case COMPLETE:
                btnPrimary.setText("进入应用");
                btnPrimary.setEnabled(true);
                btnCancel.setVisibility(View.GONE);
                tvStepName.setText("初始化完成");
                tvStatus.setText("全部步骤执行完毕");
                btnPrimary.setOnClickListener(v -> enterApp());
                break;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        mInitManager.release();
    }
}
```

### 3.4 activity_main.xml

```xml
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="vertical"
    android:gravity="center"
    android:padding="32dp">

    <TextView
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="SDK 初始化模拟器"
        android:textSize="24sp"
        android:textStyle="bold"
        android:layout_marginBottom="32dp" />

    <ProgressBar
        android:id="@+id/progress_bar"
        style="@style/Widget.AppCompat.ProgressBar.Horizontal"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:max="100"
        android:progress="0"
        android:layout_marginBottom="16dp" />

    <TextView
        android:id="@+id/tv_step_name"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="准备就绪"
        android:textSize="16sp"
        android:layout_marginBottom="8dp" />

    <TextView
        android:id="@+id/tv_status"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="点击开始初始化"
        android:textSize="14sp"
        android:textColor="@android:color/darker_gray"
        android:layout_marginBottom="32dp" />

    <Button
        android:id="@+id/btn_primary"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="开始初始化"
        android:layout_marginBottom="16dp" />

    <Button
        android:id="@+id/btn_cancel"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="取消"
        android:visibility="gone" />

</LinearLayout>
```

### 3.5 build.gradle (app)

```gradle
plugins {
    id 'com.android.application'
}

android {
    namespace 'com.example.sdkinitdemo'
    compileSdk 34

    defaultConfig {
        applicationId "com.example.sdkinitdemo"
        minSdk 24
        targetSdk 34
        versionCode 1
        versionName "1.0"
    }

    buildTypes {
        release {
            minifyEnabled false
            proguardFiles getDefaultProguardFile('proguard-android-optimize.txt'), 'proguard-rules.pro'
        }
    }
    compileOptions {
        sourceCompatibility JavaVersion.VERSION_1_8
        targetCompatibility JavaVersion.VERSION_1_8
    }
}

dependencies {
    implementation 'androidx.appcompat:appcompat:1.6.1'
    implementation 'com.google.android.material:material:1.11.0'
    implementation 'androidx.constraintlayout:constraintlayout:2.1.4'
}
```

### 3.6 settings.gradle

```gradle
pluginManagement {
    repositories {
        maven { url 'https://maven.aliyun.com/repository/public' }
        maven { url 'https://maven.aliyun.com/repository/google' }
        google()
        mavenCentral()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        maven { url 'https://maven.aliyun.com/repository/public' }
        maven { url 'https://maven.aliyun.com/repository/google' }
        google()
        mavenCentral()
    }
}

rootProject.name = "SdkInitDemo"
include ':app'
```

---

## 4. 验收 Checklist

- [ ] 点击"开始初始化"后，进度条从 0% 平滑增长到 100%。
- [ ] 每个步骤的名称正确显示（加载配置文件 → 检查网络连接 → ... → UI 资源预加载）。
- [ ] 步骤串行执行：日志中线程名一致，不会出现步骤 2 在步骤 1 之前完成的情况。
- [ ] 点击"取消"后，当前步骤执行完不再继续，UI 回到初始状态。
- [ ] 初始化完成后，"进入应用"按钮可点击。
- [ ] 旋转屏幕（配置变更）后，后台线程被正确停止，不崩溃、不泄漏。
- [ ] 使用 Android Studio Profiler 观察：Activity 销毁后 `SdkInitThread` 不再存活。

---

## 5. 常见错误

### 错误 1：步骤并行执行

```java
// ❌ 一次性 post 所有步骤，变成并行
for (int i = 0; i < STEPS.length; i++) {
    final int index = i;
    mInitHandler.post(() -> runStep(index));
}
```

**修正**：前一个 Runnable 执行完后再 post 下一个，或使用 Message 机制按序号执行。

### 错误 2：Activity 销毁后回调导致崩溃

```java
// ❌ 直接在回调中操作 UI，Activity 销毁后崩溃
public void onComplete() {
    btnPrimary.setText("进入应用"); // Activity 已销毁，NPE！
}
```

**修正**：在 `SdkInitManager` 的 `release()` 中置空 `mCallback`，并在每个 `notifyXxx()` 中判空。

### 错误 3：cancel 后线程未停止

```java
// ❌ 只设置了标志位，没有 quit Looper
public void cancel() {
    mIsCancelled = true;
}
```

**修正**：`cancel()` 必须同时执行 `removeCallbacksAndMessages(null)` 和 `quitSafely()`。

---

## 6. 今日作业

见 `exercises.md`。
