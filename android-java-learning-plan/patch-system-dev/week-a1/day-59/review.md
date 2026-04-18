# day-59 作业答案与评分标准

## 评分标准

| 题目 | 分值 | 评分要点 |
|------|------|----------|
| 1. 生命周期管理 | 30 分 | 解绑逻辑正确 (15)、重复解绑保护 (10)、状态重置 (5) |
| 2. 跨 APK 绑定 | 35 分 | 双 Module 结构 (10)、Intent 匹配正确 (15)、结果正确 (10) |
| 3. 回调线程分析 | 35 分 | 线程名正确 (10)、Toast 崩溃原因 (15)、onServiceConnected 线程 (10) |
| **总分** | **100 分** | 80 分及格，95 分优秀 |

---

## 1. 生命周期管理（参考答案）

### 关键代码

```java
public class MainActivity extends Activity {
    private ISpeechService speechService;
    private boolean bound = false;
    private TextView tvStatus;

    private ServiceConnection connection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            speechService = ISpeechService.Stub.asInterface(service);
            bound = true;
            tvStatus.setText("已连接");
        }
        @Override
        public void onServiceDisconnected(ComponentName name) {
            speechService = null;
            bound = false;
            tvStatus.setText("Service 异常断开");
        }
    };

    // 绑定按钮
    private void bind() {
        if (bound) return;
        Intent intent = new Intent(this, SpeechService.class);
        bindService(intent, connection, Context.BIND_AUTO_CREATE);
    }

    // 解绑按钮
    private void unbind() {
        if (!bound) {
            tvStatus.setText("已经是未连接状态");
            return;
        }
        if (speechService != null) {
            try {
                speechService.unregisterCallback(callback);
            } catch (RemoteException ignored) {}
        }
        unbindService(connection);
        speechService = null;
        bound = false;
        tvStatus.setText("已解绑");
    }

    // 开始识别按钮
    private void startListening() {
        if (!bound || speechService == null) {
            tvStatus.setText("未连接，无法开始");
            return;
        }
        try {
            speechService.startListening();
            tvStatus.setText("识别中...");
        } catch (RemoteException e) {
            tvStatus.setText("错误：" + e.getMessage());
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (bound) {
            unbind(); // 复用解绑逻辑
        }
    }
}
```

**核心要点**：
- `bound` 标记是状态机的核心，所有操作前检查该标记。
- 解绑时先 `unregisterCallback()`，再 `unbindService()`，最后重置状态。
- `onDestroy()` 中必须解绑，否则 Activity 泄漏。

---

## 2. 跨 APK 绑定（参考答案）

### service-app 结构

```
service-app/
├── build.gradle
├── src/main/
│   ├── AndroidManifest.xml
│   ├── aidl/com/example/serviceapp/
│   │   └── IComputeService.aidl
│   └── java/com/example/serviceapp/
│       └── ComputeService.java
```

```aidl
// IComputeService.aidl
package com.example.serviceapp;

interface IComputeService {
    int add(int a, int b);
}
```

```java
// ComputeService.java
package com.example.serviceapp;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;
import android.os.RemoteException;

public class ComputeService extends Service {
    private final IComputeService.Stub binder = new IComputeService.Stub() {
        @Override
        public int add(int a, int b) throws RemoteException {
            return a + b;
        }
    };

    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }
}
```

```xml
<!-- AndroidManifest.xml -->
<service android:name=".ComputeService"
    android:exported="true">
    <intent-filter>
        <action android:name="com.example.serviceapp.ACTION_COMPUTE" />
    </intent-filter>
</service>
```

### client-app 结构

```
client-app/
├── build.gradle
├── src/main/
│   ├── AndroidManifest.xml
│   ├── aidl/com/example/serviceapp/     <!-- 包名必须一致 -->
│   │   └── IComputeService.aidl         <!-- 同一文件副本 -->
│   └── java/com/example/clientapp/
│       └── MainActivity.java
```

```java
// MainActivity.java
package com.example.clientapp;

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

import com.example.serviceapp.IComputeService;

public class MainActivity extends Activity {
    private IComputeService computeService;
    private boolean bound = false;
    private TextView tvResult;

    private ServiceConnection connection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            computeService = IComputeService.Stub.asInterface(service);
            bound = true;
            tvResult.setText("已连接");
        }
        @Override
        public void onServiceDisconnected(ComponentName name) {
            computeService = null;
            bound = false;
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(40, 40, 40, 40);

        tvResult = new TextView(this);
        tvResult.setText("未连接");

        Button btnBind = new Button(this);
        btnBind.setText("绑定 Service");
        btnBind.setOnClickListener(v -> {
            Intent intent = new Intent("com.example.serviceapp.ACTION_COMPUTE");
            intent.setPackage("com.example.serviceapp"); // Android 5.0+ 必须
            bindService(intent, connection, Context.BIND_AUTO_CREATE);
        });

        Button btnCompute = new Button(this);
        btnCompute.setText("3 + 5 = ?");
        btnCompute.setOnClickListener(v -> {
            if (bound) {
                try {
                    int result = computeService.add(3, 5);
                    tvResult.setText("结果：" + result);
                } catch (RemoteException e) {
                    tvResult.setText("错误：" + e.getMessage());
                }
            }
        });

        layout.addView(tvResult);
        layout.addView(btnBind);
        layout.addView(btnCompute);
        setContentView(layout);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (bound) {
            unbindService(connection);
            bound = false;
        }
    }
}
```

### 关键注意点

1. **AIDL 文件必须完全一致**：包括包名、接口名、方法签名。通常提取到公共模块，但双 APK 演示时可以各自复制。
2. **`setPackage()` 必须**：Android 5.0+ 不允许纯隐式 Intent bindService。
3. **Service 必须 `exported="true"`**：否则其他应用无法绑定。

---

## 3. 回调线程分析（参考答案）

### 实验代码

```java
callback = new ISpeechCallback.Stub() {
    @Override
    public void onResult(String result) throws RemoteException {
        Log.d("Callback", "Thread=" + Thread.currentThread().getName()
                + ", isMain=" + (Looper.getMainLooper().getThread() == Thread.currentThread()));
        // 直接 Toast
        // Toast.makeText(MainActivity.this, result, Toast.LENGTH_SHORT).show(); // 崩溃！
    }
};
```

### 预期输出

```
D/Callback: Thread=Binder:12345_2, isMain=false
```

### 问题回答

1. **回调方法运行在 Binder 线程池中的某个线程**，线程名格式为 `Binder:PID_XX`（如 `Binder:12345_2`）。

2. **直接 `Toast.makeText(...).show()` 会崩溃**，抛出 `RuntimeException: Can't create handler inside thread that has not called Looper.prepare()`。因为 Toast 需要 Handler 和 Looper 来调度显示/隐藏，而 Binder 线程没有初始化 Looper。

3. **`onServiceConnected()` 运行在主线程**。AMS 在收到 Service 返回的 IBinder 后，通过主线程的 Handler 将回调 post 到 UI 线程。这是系统设计，因为开发者通常需要在连接成功后更新 UI。而 AIDL 回调是"反向"的（Service → Client），Binder 驱动直接将数据路由到客户端的 Binder 线程池，没有自动切换到主线程。

---

## 4. DeathRecipient（选做参考答案）

```java
public class MainActivity extends Activity {
    private IBinder serviceBinder;
    private DeathRecipient deathRecipient = new IBinder.DeathRecipient() {
        @Override
        public void binderDied() {
            Log.w(TAG, "Service 死亡！");
            serviceBinder.unlinkToDeath(this, 0);
            serviceBinder = null;
            bound = false;
            // 延迟重连
            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                Log.d(TAG, "尝试重连...");
                bindService();
            }, 3000);
        }
    };

    private ServiceConnection connection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            serviceBinder = service;
            try {
                service.linkToDeath(deathRecipient, 0);
            } catch (RemoteException e) {
                e.printStackTrace();
            }
            // ...
        }
        // ...
    };
}
```

**调用时机**：
- `linkToDeath()`：在 `onServiceConnected()` 中，获取到有效 IBinder 后立即注册。
- `unlinkToDeath()`：在 `binderDied()` 中（系统已断开，需要清理）或正常解绑前。

---

## 5. 多客户端并发（选做参考答案）

核心已经在今天的 `RemoteCallbackList` 示例中体现。关键验证点：

```java
// Service 中向所有客户端广播
private void notifyAllClients(String msg) {
    int n = callbacks.beginBroadcast();
    Log.d(TAG, "通知 " + n + " 个客户端");
    for (int i = 0; i < n; i++) {
        try {
            callbacks.getBroadcastItem(i).onResult(msg);
        } catch (RemoteException e) {
            // 自动清理
        }
    }
    callbacks.finishBroadcast();
}
```

**验证步骤**：
1. 安装 Service APK。
2. 安装 Client APK，启动第一个实例，绑定 Service。
3. 通过 `adb shell am start -n com.example.clientapp/.MainActivity --activity-new-task` 启动第二个实例（新任务栈）。
4. 第一个 Client 点击"开始识别"，观察两个 Client 都收到结果。
5. 第二个 Client 解绑，第一个 Client 再次点击，确认仍然正常。

---

## 常见错误分析

### 错误 A：`onServiceDisconnected()` 里更新 UI 时 Service 已经死了

**现象**：在 `onServiceDisconnected()` 中调用 Service 方法，抛出 `DeadObjectException`。

**纠正**：`onServiceDisconnected()` 只重置状态，不再调用 Service 方法。

### 错误 B：跨 APK 时 AIDL 包名不一致

**现象**：`ClassCastException` 或 `BadParcelableException`。

**纠正**：Client 和 Service 的 AIDL 文件必须放在**完全相同的包路径**下。建议提取公共模块。

### 错误 C：`RemoteCallbackList` 遍历时不使用 `beginBroadcast()`

**现象**：并发修改异常，或通知不到所有客户端。

**纠正**：必须严格配对使用 `beginBroadcast()` / `finishBroadcast()`，遍历期间列表被锁定。
