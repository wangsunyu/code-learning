# day-59: Service 绑定与跨进程调用

## 学习目标

1. 掌握 `bindService()` / `unbindService()` 的完整生命周期，能在 `aiuiassistant2.0` 中正确管理 SpeechService 的连接状态。
2. 理解 `ServiceConnection` 回调的线程环境，能在回调中安全更新 UI。
3. 掌握 AIDL 回调接口（Client → Service 注册回调，Service → Client 反向通知）的实现模式。

## 前置知识

- day-57 的 Binder 架构与进程模型
- day-58 的 AIDL 语法与 Stub/Proxy 生成
- Android Service 基础（`startService` vs `bindService`）
- Handler/Looper 线程切换（已学）

## 核心概念讲解

### 1. bindService 完整流程

#### 1.1 调用链

```
Activity.bindService(intent, conn, flags)
    ↓
ActivityManagerService (AMS，系统进程)
    ↓
创建/找到目标 Service 进程
    ↓
Service.onBind() → 返回 IBinder
    ↓
AMS 将 IBinder 通过 Binder 传回 Client 进程
    ↓
ServiceConnection.onServiceConnected(ComponentName, IBinder)
```

#### 1.2 flags 详解

```java
bindService(intent, connection, Context.BIND_AUTO_CREATE);
```

| Flag | 含义 | 使用场景 |
|------|------|----------|
| `BIND_AUTO_CREATE` | 如果 Service 未运行，自动创建 | 最常用，确保服务可用 |
| `BIND_DEBUG_UNBIND` | 检测重复 unbind | 调试用，泄漏检测 |
| `BIND_NOT_FOREGROUND` | 不将 Service 提升为前台优先级 | 后台任务，避免影响系统调度 |
| `BIND_ABOVE_CLIENT` | Service 优先级高于 Client | 关键服务，避免被系统回收 |
| `BIND_ALLOW_OOM_MANAGEMENT` | 允许系统在内存不足时杀死 Service | 非关键服务 |

#### 1.3 生命周期配对

```java
public class ClientActivity extends Activity {
    private boolean bound = false;
    private ServiceConnection connection = ...;

    @Override
    protected void onStart() {
        super.onStart();
        Intent intent = new Intent(this, RemoteService.class);
        bindService(intent, connection, Context.BIND_AUTO_CREATE);
        bound = true;
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (bound) {
            unbindService(connection);
            bound = false;
        }
    }
}
```

**关键规则**：
- `bindService()` 和 `unbindService()` 必须**成对调用**。
- 重复 `unbindService()` 会抛出 `IllegalArgumentException`。
- `onServiceDisconnected()` 只在**异常断开**时调用（如 Service 崩溃），正常 `unbind` 不会触发。

### 2. 跨进程 Service 的 Intent 匹配

当 Service 运行在独立进程或不同 APK 中时，Intent 必须能精确匹配。

#### 2.1 同一 APK，不同进程

```java
Intent intent = new Intent(this, RemoteService.class);
bindService(intent, connection, Context.BIND_AUTO_CREATE);
```

#### 2.2 不同 APK（显式 Intent）

```java
// Client APK 绑定 Service APK 中的服务
Intent intent = new Intent();
// 必须设置 ComponentName：包名 + 完整类名
intent.setComponent(new ComponentName(
    "com.example.serviceapp",           // Service 所在包名
    "com.example.serviceapp.MyService"  // Service 完整类名
));
bindService(intent, connection, Context.BIND_AUTO_CREATE);
```

#### 2.3 不同 APK（隐式 Intent + Action）

```java
// Service 的 AndroidManifest.xml
<service android:name=".MyService"
    android:exported="true">
    <intent-filter>
        <action android:name="com.example.serviceapp.ACTION_BIND" />
    </intent-filter>
</service>

// Client 绑定
Intent intent = new Intent("com.example.serviceapp.ACTION_BIND");
// Android 5.0+ 必须设置包名，否则抛出 IllegalArgumentException
intent.setPackage("com.example.serviceapp");
bindService(intent, connection, Context.BIND_AUTO_CREATE);
```

> **Android 5.0 (API 21) 限制**：禁止通过隐式 Intent bindService，必须显式指定 ComponentName 或 `setPackage()`。

### 3. AIDL 回调接口（双向通信）

#### 3.1 为什么需要回调

语音识别的结果不是立即返回的，而是异步产生的。Client 需要一种方式让 Service 在结果就绪时"反向通知"自己。

```
Client 进程                              Service 进程
    |                                         |
    |  1. registerCallback(ICallback)         |
    | -------------------------------------->  |
    |                                         |
    |  2. startListening()                    |
    | -------------------------------------->  |
    |                                         |
    |            3. 录音、识别...               |
    |            （耗时操作）                   |
    |                                         |
    |  4. onResult(String result)             |
    | <--------------------------------------  |
    |     通过回调接口反向通知                   |
```

#### 3.2 回调接口定义

```aidl
// ISpeechCallback.aidl
package com.example.aidldemo;

interface ISpeechCallback {
    oneway void onResult(String result);
    oneway void onError(int code, String message);
}
```

```aidl
// ISpeechService.aidl
package com.example.aidldemo;

import com.example.aidldemo.ISpeechCallback;

interface ISpeechService {
    void startListening();
    void stopListening();
    void registerCallback(ISpeechCallback callback);
    void unregisterCallback(ISpeechCallback callback);
}
```

#### 3.3 服务端管理回调

```java
public class SpeechService extends Service {
    // RemoteCallbackList：线程安全的跨进程回调管理
    private final RemoteCallbackList<ISpeechCallback> callbacks
            = new RemoteCallbackList<>();

    private final ISpeechService.Stub binder = new ISpeechService.Stub() {
        @Override
        public void startListening() throws RemoteException {
            // 开始识别...
        }

        @Override
        public void stopListening() throws RemoteException {
            // 停止识别...
        }

        @Override
        public void registerCallback(ISpeechCallback callback) throws RemoteException {
            callbacks.register(callback);
        }

        @Override
        public void unregisterCallback(ISpeechCallback callback) throws RemoteException {
            callbacks.unregister(callback);
        }
    };

    // 通知所有注册的客户端
    private void notifyResult(String result) {
        int n = callbacks.beginBroadcast();
        for (int i = 0; i < n; i++) {
            try {
                callbacks.getBroadcastItem(i).onResult(result);
            } catch (RemoteException e) {
                // 该客户端已死亡，RemoteCallbackList 会自动清理
            }
        }
        callbacks.finishBroadcast();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }
}
```

#### 3.4 客户端实现回调

```java
public class MainActivity extends Activity {
    private ISpeechService speechService;

    private ISpeechCallback.Stub callback = new ISpeechCallback.Stub() {
        @Override
        public void onResult(String result) throws RemoteException {
            // ⚠️ 注意：此方法运行在 Binder 线程，不是主线程！
            runOnUiThread(() -> {
                tvResult.setText(result);
            });
        }

        @Override
        public void onError(int code, String message) throws RemoteException {
            runOnUiThread(() -> {
                tvResult.setText("Error: " + message);
            });
        }
    };

    private ServiceConnection connection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            speechService = ISpeechService.Stub.asInterface(service);
            try {
                speechService.registerCallback(callback);
            } catch (RemoteException e) {
                e.printStackTrace();
            }
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            speechService = null;
        }
    };

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (speechService != null) {
            try {
                speechService.unregisterCallback(callback);
            } catch (RemoteException e) {
                e.printStackTrace();
            }
            unbindService(connection);
        }
    }
}
```

### 4. 线程模型与线程安全

#### 4.1 Binder 回调的线程

| 回调 | 运行线程 | 说明 |
|------|----------|------|
| `ServiceConnection.onServiceConnected()` | 主线程 | 可以安全更新 UI |
| `ServiceConnection.onServiceDisconnected()` | 主线程 | 可以安全更新 UI |
| AIDL 回调接口方法（如 `onResult()`） | Binder 线程池 | **不可直接更新 UI**，需 Handler/runOnUiThread |
| AIDL 服务端方法（如 `startListening()`） | Binder 线程池 | 如果耗时，需自己开线程处理，避免阻塞其他 Client |

#### 4.2 服务端耗时操作的处理

```java
// WRONG: 在 Binder 线程执行耗时操作，阻塞所有 Client 调用
@Override
public void startListening() throws RemoteException {
    Thread.sleep(10000); // 阻塞！其他 Client 无法调用任何方法
}

// CORRECT: 提交到工作线程
private HandlerThread workerThread = new HandlerThread("SpeechWorker");
private Handler workerHandler;

@Override
public void startListening() throws RemoteException {
    workerHandler.post(() -> {
        // 耗时操作在后台线程
        doRealListening();
    });
}
```

### Swift/JS 对比

#### Service 绑定与生命周期对比

| 概念 | Android (AIDL) | Swift (XPC) | JavaScript | 差异说明 |
|------|----------------|-------------|------------|----------|
| 服务启动 | `bindService(intent, conn, flags)` | `NSXPCConnection.resume()` | `new Worker(url)` | Android 需要显式 Intent 和 Connection；XPC 用对象连接；Worker 用 URL |
| 生命周期管理 | `unbindService(conn)` 成对 | `connection.invalidate()` | `worker.terminate()` | Android 必须严格成对，否则崩溃；XPC/Worker 较宽松 |
| 连接断开回调 | `onServiceDisconnected()` | `connection.interruptionHandler` | `worker.onerror` | Android 只在异常断开时回调；正常 unbind 不触发 |
| 跨 APK 绑定 | 显式 ComponentName / setPackage | XPC Service 在 App Bundle 内 | 跨域限制严格 | Android 支持不同 APK 绑定；Web Worker 受同源策略限制 |
| 服务发现 | Intent + Action / Component | `NSXPCConnection(serviceName:)` | 无（直接 URL） | Android 的 Intent 系统更灵活，但也更复杂 |

#### 双向回调对比

| 概念 | Android (AIDL) | Swift (XPC) | JavaScript | 差异说明 |
|------|----------------|-------------|------------|----------|
| 回调注册 | `registerCallback(ICallback)` | `connection.remoteObjectInterface` + Protocol | `worker.postMessage` + `onmessage` | Android 显式注册/注销；XPC 用 Protocol 双向；JS 用消息事件 |
| 回调线程 | Binder 线程池 | 指定 `dispatchQueue` | Worker 事件循环 / 主线程 | Android 默认非主线程，必须切换；JS Worker 与主线程天然隔离 |
| 回调管理 | `RemoteCallbackList` | 手动数组管理 | 无（单实例） | Android 提供 `RemoteCallbackList` 专门处理跨进程回调的线程安全和死亡清理 |
| 死亡清理 | `RemoteCallbackList` 自动处理 | 需手动处理 | `worker.onerror` | Android 的 `RemoteCallbackList` 会在 Binder 死亡时自动移除回调 |

### 设计意图

**为什么 Android 用 `RemoteCallbackList` 而不是普通 `List<ICallback>`？**

1. **线程安全**：`RemoteCallbackList` 内部使用同步机制，支持并发注册/注销/遍历。
2. **Binder 死亡自动清理**：当客户端进程崩溃或解绑时，Binder 驱动会通知 `RemoteCallbackList`，自动移除失效的回调，避免通知时抛出异常。
3. **beginBroadcast / finishBroadcast 配对**：确保遍历期间回调列表不被修改，防止并发修改异常。

**`aiuiassistant2.0` 中的实践**：

- `SpeechService` 使用 `RemoteCallbackList<ISpeechStateListener>` 管理多个客户端的状态监听。
- 每个车载应用（导航、音乐、空调）都可能注册自己的回调，Service 需要同时向所有注册方广播状态变更。
- `onServiceDisconnected()` 中不执行 `unbindService()`（系统已经处理了），只做状态重置。

## 完整代码示例

### 示例：完整的双向通信 Demo（同一 APK 内跨进程）

#### 项目结构

```
bind-callback-demo/
├── build.gradle
├── src/main/
│   ├── AndroidManifest.xml
│   ├── aidl/com/example/callbackdemo/
│   │   ├── ISpeechService.aidl
│   │   └── ISpeechCallback.aidl
│   └── java/com/example/callbackdemo/
│       ├── MainActivity.java
│       └── SpeechService.java
```

#### AIDL 接口

```aidl
// ISpeechCallback.aidl
package com.example.callbackdemo;

interface ISpeechCallback {
    oneway void onResult(String result);
}
```

```aidl
// ISpeechService.aidl
package com.example.callbackdemo;

import com.example.callbackdemo.ISpeechCallback;

interface ISpeechService {
    void startListening();
    void registerCallback(ISpeechCallback callback);
    void unregisterCallback(ISpeechCallback callback);
}
```

#### Service 实现

```java
package com.example.callbackdemo;

import android.app.Service;
import android.content.Intent;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.RemoteException;
import android.os.SystemClock;
import android.util.Log;

public class SpeechService extends Service {
    private static final String TAG = "SpeechService";

    private final RemoteCallbackList<ISpeechCallback> callbacks
            = new RemoteCallbackList<>();

    private HandlerThread workerThread;
    private Handler workerHandler;

    private final ISpeechService.Stub binder = new ISpeechService.Stub() {
        @Override
        public void startListening() throws RemoteException {
            Log.d(TAG, "startListening called");
            workerHandler.post(() -> {
                // 模拟 3 秒识别过程
                SystemClock.sleep(3000);
                notifyResult("识别结果：你好，世界");
            });
        }

        @Override
        public void registerCallback(ISpeechCallback callback) throws RemoteException {
            callbacks.register(callback);
            Log.d(TAG, "callback registered, count=" + callbacks.getRegisteredCallbackCount());
        }

        @Override
        public void unregisterCallback(ISpeechCallback callback) throws RemoteException {
            callbacks.unregister(callback);
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        workerThread = new HandlerThread("SpeechWorker");
        workerThread.start();
        workerHandler = new Handler(workerThread.getLooper());
    }

    private void notifyResult(String result) {
        int n = callbacks.beginBroadcast();
        for (int i = 0; i < n; i++) {
            try {
                callbacks.getBroadcastItem(i).onResult(result);
            } catch (RemoteException e) {
                Log.e(TAG, "notify failed", e);
            }
        }
        callbacks.finishBroadcast();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        workerThread.quitSafely();
    }
}
```

#### Client Activity

```java
package com.example.callbackdemo;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Bundle;
import android.os.IBinder;
import android.os.RemoteException;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    private ISpeechService speechService;
    private boolean bound = false;
    private TextView tvStatus;

    private ISpeechCallback.Stub callback = new ISpeechCallback.Stub() {
        @Override
        public void onResult(String result) {
            // Binder 线程回调，切换到主线程更新 UI
            runOnUiThread(() -> tvStatus.setText("结果：" + result));
        }
    };

    private ServiceConnection connection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            speechService = ISpeechService.Stub.asInterface(service);
            bound = true;
            try {
                speechService.registerCallback(callback);
            } catch (RemoteException e) {
                e.printStackTrace();
            }
            tvStatus.setText("已连接，等待开始...");
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            speechService = null;
            bound = false;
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
        tvStatus.setTextSize(20);

        Button btnBind = new Button(this);
        btnBind.setText("绑定 Service");
        btnBind.setOnClickListener(v -> {
            Intent intent = new Intent(this, SpeechService.class);
            bindService(intent, connection, Context.BIND_AUTO_CREATE);
        });

        Button btnStart = new Button(this);
        btnStart.setText("开始识别");
        btnStart.setOnClickListener(v -> {
            if (bound) {
                try {
                    speechService.startListening();
                    tvStatus.setText("识别中...");
                } catch (RemoteException e) {
                    tvStatus.setText("错误：" + e.getMessage());
                }
            }
        });

        layout.addView(tvStatus);
        layout.addView(btnBind);
        layout.addView(btnStart);
        setContentView(layout);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (bound && speechService != null) {
            try {
                speechService.unregisterCallback(callback);
            } catch (RemoteException ignored) {}
            unbindService(connection);
            bound = false;
        }
    }
}
```

#### AndroidManifest.xml

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    package="com.example.callbackdemo">

    <application android:label="CallbackDemo">
        <activity android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>

        <service android:name=".SpeechService"
            android:process=":speech"
            android:exported="false" />
    </application>
</manifest>
```

#### build.gradle

```gradle
plugins {
    id 'com.android.application'
}

android {
    namespace 'com.example.callbackdemo'
    compileSdk 34
    defaultConfig {
        applicationId "com.example.callbackdemo"
        minSdk 24
        targetSdk 34
    }
    compileOptions {
        sourceCompatibility JavaVersion.VERSION_17
        targetCompatibility JavaVersion.VERSION_17
    }
}
```

## 常见错误

### 错误 1：在 `onServiceDisconnected()` 里调用 `unbindService()`

```java
// WRONG
@Override
public void onServiceDisconnected(ComponentName name) {
    unbindService(connection); // 崩溃！系统已经处理了 unbind
}
```

**原因**：`onServiceDisconnected()` 只在 Service 异常死亡时由系统调用，此时连接已经断开，不需要也不应该再调用 `unbindService()`。

**修正**：只重置状态。

```java
@Override
public void onServiceDisconnected(ComponentName name) {
    speechService = null;
    bound = false;
}
```

### 错误 2：AIDL 回调中直接更新 UI

```java
// WRONG: 在 Binder 线程直接操作 UI
callback = new ISpeechCallback.Stub() {
    @Override
    public void onResult(String result) {
        tvStatus.setText(result); // 可能崩溃！
    }
};
```

**原因**：AIDL 回调运行在 Binder 线程池，不是主线程。

**修正**：使用 `runOnUiThread()` 或 Handler 切换到主线程。

### 错误 3：忘记 `unregisterCallback()`

```java
// WRONG: 直接 unbind，不注销回调
@Override
protected void onDestroy() {
    unbindService(connection); // Service 仍持有回调引用，导致内存泄漏
}
```

**原因**：Service 端的 `RemoteCallbackList` 持有客户端回调的 Binder 引用。如果客户端不注销，Service 会一直保留该引用，客户端 Activity 无法被回收。

**修正**：先 `unregisterCallback()`，再 `unbindService()`。

## 今日作业

请完成 [exercises.md](./exercises.md) 中的题目。
