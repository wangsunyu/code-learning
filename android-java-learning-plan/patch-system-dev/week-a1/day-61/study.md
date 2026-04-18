# day-61 (Weekend): 项目 - 跨进程计数器应用

## 学习目标

1. 独立完成 Client/Service 双 APK 项目，完整实践 AIDL 接口定义、Service 绑定、跨进程方法调用、回调注册。
2. 掌握双向通信（Client → Service 控制计数，Service → Client 推送状态变更）。
3. 能在真实设备或模拟器上同时运行两个 APK，验证跨进程通信的完整流程。

## 前置知识

- day-57 ~ day-60 的全部内容
- Android Studio 多 Module 构建
- Gradle 基础配置

## 核心概念讲解

### 1. 项目架构

```
weekly-demo/
├── counter-api/              # 公共 AIDL 模块（Client 和 Service 共同依赖）
│   ├── build.gradle
│   └── src/main/aidl/com/example/counter/
│       ├── ICounterService.aidl
│       └── ICounterCallback.aidl
├── service-app/              # Service APK（独立进程运行计数服务）
│   ├── build.gradle
│   └── src/main/
│       ├── AndroidManifest.xml
│       └── java/com/example/counterservice/
│           └── CounterService.java
└── client-app/               # Client APK（UI 控制端）
    ├── build.gradle
    └── src/main/
        ├── AndroidManifest.xml
        └── java/com/example/counterclient/
            └── MainActivity.java
```

**为什么提取 `counter-api` 模块？**

- AIDL 接口是 Client 和 Service 的**契约**，必须完全一致。
- 提取公共模块避免"复制粘贴导致版本不一致"的问题。
- `aiuiassistant2.0` 中，`speech-api` 模块就是同样的设计。

### 2. 接口设计

```
Client App                          Service App (:counter)
    |                                     |
    |  bindService()                      |
    | -------------------------------->   |
    |                                     |
    |  increment() / decrement() / reset()|
    | -------------------------------->   |
    |                                     |
    |  registerCallback(ICounterCallback) |
    | -------------------------------->   |
    |                                     |
    |          onCountChanged(int count)  |
    | <--------------------------------   |
    |     （Service 主动推送计数变更）       |
```

### 3. 关键实现点

1. **Service 运行在独立进程**：`android:process=":counter"`
2. **Service exported=true**：允许其他 APK 绑定。
3. **Intent 匹配**：Client 使用 `setPackage("com.example.counterservice")` 显式绑定。
4. **回调线程切换**：Service 通过 `RemoteCallbackList` 管理回调，Client 在回调中切主线程更新 UI。
5. **死亡感知**：Client 注册 `DeathRecipient`，Service 崩溃时自动重连或提示。

### Swift/JS 对比

| 概念 | Android (双 APK AIDL) | Swift (XPC Service) | JavaScript (Web) | 差异说明 |
|------|----------------------|---------------------|------------------|----------|
| 项目结构 | 多 Module Gradle 工程 | Xcode Target + XPC Service Target | 前端 + 后端（或 Web Worker） | Android 用 Gradle 模块隔离；Swift XPC 在同一 Project 中 |
| 公共契约 | `:counter-api` AIDL 模块 | `NSXPCInterface` + Protocol | OpenAPI / TypeScript 接口 | Android 显式公共模块；Web 通常用类型定义而非编译期契约 |
| 服务安装 | 两个 APK 分别安装 | 主 App Bundle 包含 XPC Service | 统一部署 | Android 双 APK 需要分别安装或系统预装 |
| 进程隔离 | `android:process` | XPC 自动独立进程 | 浏览器/Node 进程模型 | Android 显式配置进程；XPC 自动管理 |
| 回调管理 | `RemoteCallbackList` | 手动数组管理 | EventEmitter / WebSocket | Android 提供专用工具类 |
| 死亡重连 | `DeathRecipient` + 手动重连 | `interruptionHandler` | WebSocket onclose + 重连 | 都需要手动实现重连逻辑 |

## 完整代码示例

### 项目根目录 build.gradle

```gradle
// weekly-demo/build.gradle (Project level)
plugins {
    id 'com.android.application' version '8.2.0' apply false
    id 'com.android.library' version '8.2.0' apply false
}
```

### counter-api 模块

```gradle
// weekly-demo/counter-api/build.gradle
plugins {
    id 'com.android.library'
}

android {
    namespace 'com.example.counter'
    compileSdk 34

    defaultConfig {
        minSdk 24
        targetSdk 34
    }

    compileOptions {
        sourceCompatibility JavaVersion.VERSION_17
        targetCompatibility JavaVersion.VERSION_17
    }

    buildFeatures {
        aidl true
    }
}
```

```aidl
// weekly-demo/counter-api/src/main/aidl/com/example/counter/ICounterCallback.aidl
package com.example.counter;

interface ICounterCallback {
    oneway void onCountChanged(int count);
    oneway void onServiceStopped();
}
```

```aidl
// weekly-demo/counter-api/src/main/aidl/com/example/counter/ICounterService.aidl
package com.example.counter;

import com.example.counter.ICounterCallback;

interface ICounterService {
    void increment();
    void decrement();
    void reset();
    int getCount();
    void registerCallback(ICounterCallback callback);
    void unregisterCallback(ICounterCallback callback);
}
```

### service-app 模块

```gradle
// weekly-demo/service-app/build.gradle
plugins {
    id 'com.android.application'
}

android {
    namespace 'com.example.counterservice'
    compileSdk 34

    defaultConfig {
        applicationId "com.example.counterservice"
        minSdk 24
        targetSdk 34
        versionCode 1
        versionName "1.0"
    }

    compileOptions {
        sourceCompatibility JavaVersion.VERSION_17
        targetCompatibility JavaVersion.VERSION_17
    }
}

dependencies {
    implementation project(':counter-api')
}
```

```xml
<!-- weekly-demo/service-app/src/main/AndroidManifest.xml -->
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    package="com.example.counterservice">

    <application
        android:label="CounterService"
        android:theme="@android:style/Theme.NoDisplay">

        <service
            android:name=".CounterService"
            android:process=":counter"
            android:exported="true">
            <intent-filter>
                <action android:name="com.example.counterservice.ACTION_COUNTER" />
            </intent-filter>
        </service>
    </application>
</manifest>
```

```java
// weekly-demo/service-app/src/main/java/com/example/counterservice/CounterService.java
package com.example.counterservice;

import android.app.Service;
import android.content.Intent;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.RemoteException;
import android.util.Log;

import com.example.counter.ICounterCallback;
import com.example.counter.ICounterService;

import java.util.concurrent.atomic.AtomicInteger;

public class CounterService extends Service {
    private static final String TAG = "CounterService";

    private final AtomicInteger count = new AtomicInteger(0);
    private final RemoteCallbackList<ICounterCallback> callbacks = new RemoteCallbackList<>();

    private HandlerThread workerThread;
    private Handler workerHandler;

    private final ICounterService.Stub binder = new ICounterService.Stub() {
        @Override
        public void increment() throws RemoteException {
            int newCount = count.incrementAndGet();
            Log.d(TAG, "increment -> " + newCount);
            notifyCountChanged(newCount);
        }

        @Override
        public void decrement() throws RemoteException {
            int newCount = count.decrementAndGet();
            Log.d(TAG, "decrement -> " + newCount);
            notifyCountChanged(newCount);
        }

        @Override
        public void reset() throws RemoteException {
            int newCount = count.getAndSet(0);
            Log.d(TAG, "reset -> 0");
            notifyCountChanged(0);
        }

        @Override
        public int getCount() throws RemoteException {
            return count.get();
        }

        @Override
        public void registerCallback(ICounterCallback callback) throws RemoteException {
            callbacks.register(callback);
            Log.d(TAG, "callback registered, total=" + callbacks.getRegisteredCallbackCount());
            // 立即推送当前值
            try {
                callback.onCountChanged(count.get());
            } catch (RemoteException e) {
                Log.e(TAG, "initial notify failed", e);
            }
        }

        @Override
        public void unregisterCallback(ICounterCallback callback) throws RemoteException {
            callbacks.unregister(callback);
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        workerThread = new HandlerThread("CounterWorker");
        workerThread.start();
        workerHandler = new Handler(workerThread.getLooper());
        Log.d(TAG, "Service created, PID=" + android.os.Process.myPid());
    }

    private void notifyCountChanged(final int newCount) {
        workerHandler.post(() -> {
            int n = callbacks.beginBroadcast();
            for (int i = 0; i < n; i++) {
                try {
                    callbacks.getBroadcastItem(i).onCountChanged(newCount);
                } catch (RemoteException e) {
                    Log.e(TAG, "notify failed", e);
                }
            }
            callbacks.finishBroadcast();
        });
    }

    @Override
    public IBinder onBind(Intent intent) {
        Log.d(TAG, "onBind called");
        return binder;
    }

    @Override
    public boolean onUnbind(Intent intent) {
        Log.d(TAG, "onUnbind called");
        return super.onUnbind(intent);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        workerThread.quitSafely();
        Log.d(TAG, "Service destroyed");
    }
}
```

### client-app 模块

```gradle
// weekly-demo/client-app/build.gradle
plugins {
    id 'com.android.application'
}

android {
    namespace 'com.example.counterclient'
    compileSdk 34

    defaultConfig {
        applicationId "com.example.counterclient"
        minSdk 24
        targetSdk 34
        versionCode 1
        versionName "1.0"
    }

    compileOptions {
        sourceCompatibility JavaVersion.VERSION_17
        targetCompatibility JavaVersion.VERSION_17
    }
}

dependencies {
    implementation project(':counter-api')
}
```

```xml
<!-- weekly-demo/client-app/src/main/AndroidManifest.xml -->
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    package="com.example.counterclient">

    <application
        android:label="CounterClient"
        android:theme="@android:style/Theme.DeviceDefault.Light.DarkActionBar">

        <activity
            android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
```

```java
// weekly-demo/client-app/src/main/java/com/example/counterclient/MainActivity.java
package com.example.counterclient;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.RemoteException;
import android.util.Log;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.example.counter.ICounterCallback;
import com.example.counter.ICounterService;

public class MainActivity extends Activity {
    private static final String TAG = "CounterClient";
    private static final String SERVICE_PKG = "com.example.counterservice";
    private static final String SERVICE_ACTION = "com.example.counterservice.ACTION_COUNTER";

    private ICounterService counterService;
    private boolean bound = false;
    private TextView tvCount;
    private TextView tvStatus;
    private Button btnBind;
    private Button btnIncrement;
    private Button btnDecrement;
    private Button btnReset;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private final ICounterCallback.Stub callback = new ICounterCallback.Stub() {
        @Override
        public void onCountChanged(int count) {
            // Binder 线程回调，切主线程
            mainHandler.post(() -> tvCount.setText(String.valueOf(count)));
        }

        @Override
        public void onServiceStopped() {
            mainHandler.post(() -> {
                tvStatus.setText("Service 已停止");
                resetUIState();
            });
        }
    };

    private final IBinder.DeathRecipient deathRecipient = () -> {
        Log.w(TAG, "Service 死亡！");
        mainHandler.post(() -> {
            tvStatus.setText("Service 断开，尝试重连...");
            counterService = null;
            bound = false;
            // 3 秒后重连
            mainHandler.postDelayed(this::bindService, 3000);
        });
    };

    private final ServiceConnection connection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            Log.d(TAG, "onServiceConnected");
            counterService = ICounterService.Stub.asInterface(service);
            bound = true;

            try {
                service.linkToDeath(deathRecipient, 0);
                counterService.registerCallback(callback);
            } catch (RemoteException e) {
                Log.e(TAG, "setup failed", e);
            }

            tvStatus.setText("已连接");
            updateButtonState(true);
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            Log.d(TAG, "onServiceDisconnected");
            counterService = null;
            bound = false;
            tvStatus.setText("Service 异常断开");
            updateButtonState(false);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(40, 40, 40, 40);

        tvStatus = new TextView(this);
        tvStatus.setText("未连接");
        tvStatus.setTextSize(16);

        tvCount = new TextView(this);
        tvCount.setText("0");
        tvCount.setTextSize(64);
        tvCount.setPadding(0, 40, 0, 40);

        btnBind = new Button(this);
        btnBind.setText("绑定 Service");
        btnBind.setOnClickListener(v -> bindService());

        btnIncrement = new Button(this);
        btnIncrement.setText("+1");
        btnIncrement.setEnabled(false);
        btnIncrement.setOnClickListener(v -> {
            if (bound) {
                try {
                    counterService.increment();
                } catch (RemoteException e) {
                    Toast.makeText(this, "调用失败", Toast.LENGTH_SHORT).show();
                }
            }
        });

        btnDecrement = new Button(this);
        btnDecrement.setText("-1");
        btnDecrement.setEnabled(false);
        btnDecrement.setOnClickListener(v -> {
            if (bound) {
                try {
                    counterService.decrement();
                } catch (RemoteException e) {
                    Toast.makeText(this, "调用失败", Toast.LENGTH_SHORT).show();
                }
            }
        });

        btnReset = new Button(this);
        btnReset.setText("重置");
        btnReset.setEnabled(false);
        btnReset.setOnClickListener(v -> {
            if (bound) {
                try {
                    counterService.reset();
                } catch (RemoteException e) {
                    Toast.makeText(this, "调用失败", Toast.LENGTH_SHORT).show();
                }
            }
        });

        layout.addView(tvStatus);
        layout.addView(tvCount);
        layout.addView(btnBind);
        layout.addView(btnIncrement);
        layout.addView(btnDecrement);
        layout.addView(btnReset);
        setContentView(layout);
    }

    private void bindService() {
        if (bound) return;
        Intent intent = new Intent(SERVICE_ACTION);
        intent.setPackage(SERVICE_PKG);
        boolean success = bindService(intent, connection, Context.BIND_AUTO_CREATE);
        Log.d(TAG, "bindService success=" + success);
        if (!success) {
            tvStatus.setText("绑定失败，请确认 Service APK 已安装");
        }
    }

    private void updateButtonState(boolean connected) {
        btnBind.setEnabled(!connected);
        btnIncrement.setEnabled(connected);
        btnDecrement.setEnabled(connected);
        btnReset.setEnabled(connected);
    }

    private void resetUIState() {
        updateButtonState(false);
        tvCount.setText("0");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (bound && counterService != null) {
            try {
                counterService.unregisterCallback(callback);
            } catch (RemoteException ignored) {}
            unbindService(connection);
            bound = false;
        }
        mainHandler.removeCallbacksAndMessages(null);
    }
}
```

### settings.gradle

```gradle
// weekly-demo/settings.gradle
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "weekly-demo"
include ':counter-api'
include ':service-app'
include ':client-app'
```

## 运行步骤

### 1. 导入项目

在 Android Studio 中打开 `weekly-demo` 文件夹，Gradle 同步后应看到 3 个 Module：
- `counter-api` (Library)
- `service-app` (Application)
- `client-app` (Application)

### 2. 安装 Service APK

```bash
# 方式 1：Android Studio 中选择 service-app，点击 Run
# 方式 2：命令行
./gradlew :service-app:installDebug
```

### 3. 安装 Client APK

```bash
# 方式 1：Android Studio 中选择 client-app，点击 Run
# 方式 2：命令行
./gradlew :client-app:installDebug
```

### 4. 验证跨进程通信

1. 打开 Client App（CounterClient）。
2. 点击"绑定 Service"。
3. 观察 Status 变为"已连接"，Count 显示当前值（Service 会立即推送一次）。
4. 点击 "+1" / "-1" / "重置"，观察 Count 变化。
5. 查看 Logcat，确认 Client PID 与 Service PID 不同：

```
D/CounterService: Service created, PID=12389
D/CounterClient: onServiceConnected
D/CounterService: increment -> 1
D/CounterService: callback registered, total=1
```

### 5. 验证死亡重连

1. 在 Android Studio 的 Logcat 中筛选 `CounterService`。
2. 进入系统设置 → 应用 → CounterService → 强制停止。
3. 观察 Client Logcat：

```
W/CounterClient: Service 死亡！
D/CounterClient: Service 断开，尝试重连...
```

4. 3 秒后 Client 自动尝试重连（如果 Service 被系统杀死且未自启，重连可能失败，这是预期行为）。

## 常见错误

### 错误 1：Client 绑定失败，`bindService` 返回 false

**原因**：
- Service APK 未安装。
- `setPackage()` 包名写错。
- Service 的 `android:exported="false"`。
- Android 5.0+ 未使用显式 Intent。

**排查**：
```bash
adb shell pm list packages | grep counter
# 确认 com.example.counterservice 已安装
```

### 错误 2：`ClassNotFoundException` 或 `BadParcelableException`

**原因**：Client 和 Service 使用的 `counter-api` 模块版本不一致，或 AIDL 文件路径不同。

**修正**：确保两个 app 都依赖同一个 `:counter-api` 模块，不要各自复制 AIDL 文件。

### 错误 3：点击按钮后计数不更新

**原因**：回调运行在 Binder 线程，未切换到主线程更新 UI。

**修正**：在 `ICounterCallback.Stub` 中使用 `Handler` 或 `runOnUiThread()`。

## 今日作业

请完成 [exercises.md](./exercises.md) 中的题目。
