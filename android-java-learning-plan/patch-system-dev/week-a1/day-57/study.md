# day-57: Android 进程模型与 Binder 概述

## 学习目标

1. 理解 Android 中进程、线程、UID 的关系，能画出 `aiuiassistant2.0` 中 App 进程与 SpeechService 进程的边界。
2. 掌握 Binder 的 C/S 架构与驱动角色，能说明为什么 AIDL 是 Binder 的上层封装。
3. 能区分同一进程内方法调用与跨进程调用的本质差异（内存隔离、序列化、代理模式）。

## 前置知识

- Java 线程、并发基础（Handler/Looper 已学）
- Android 四大组件（Activity/Service 已学）
- 知道 `Context.bindService()` 的基本用法

## 核心概念讲解

### 1. Android 进程模型

#### 1.1 每个应用默认一个进程

Android 中，每个应用默认运行在独立的 Linux 进程中，拥有独立的虚拟地址空间和 UID。

```
+--------------------------------------------------+
|  应用 A 进程 (UID 10001)                          |
|  +----------------+  +------------------------+  |
|  |  Activity A1   |  |  Service A (本地)      |  |
|  +----------------+  +------------------------+  |
|  内存空间 A (独立)                                |
+--------------------------------------------------+

+--------------------------------------------------+
|  应用 B 进程 (UID 10002)                          |
|  +----------------+  +------------------------+  |
|  |  Activity B1   |  |  SpeechService (系统)  |  |
|  +----------------+  +------------------------+  |
|  内存空间 B (独立)                                |
+--------------------------------------------------+
```

**`aiuiassistant2.0` 实际场景**：
- 你的 App 进程（com.iflytek.aiui.assistant）
- SpeechService 进程（com.iflytek.speech，以独立进程运行，`:speech`）
- 两个进程通过 AIDL/Binder 通信

#### 1.2 进程间内存隔离

同一进程内的对象共享堆内存，直接传递对象引用即可：

```java
// 同一进程 — 直接传引用
MyObject obj = new MyObject();
service.doSomething(obj);  // 直接操作同一块内存
```

跨进程时，内存空间完全隔离。进程 A 的堆地址在进程 B 中毫无意义。必须通过**内核空间**复制数据：

```
进程 A (用户空间)          内核空间 (Binder Driver)          进程 B (用户空间)
     |                              |                              |
     |  1. 序列化数据 (Parcel)       |                              |
     | ----------------------------> |                              |
     |                              |  2. 在内核中复制数据          |
     |                              | ----------------------------> |
     |                              |                              | 3. 反序列化，重建对象
```

#### 1.3 多进程配置

在 `AndroidManifest.xml` 中通过 `android:process` 指定组件运行进程：

```xml
<!-- 主进程: com.iflytek.aiui.assistant -->
<application android:name=".App">

    <!-- 本地进程组件 -->
    <activity android:name=".MainActivity" />

    <!-- 独立进程运行 SpeechService -->
    <service
        android:name=".speech.SpeechService"
        android:process=":speech" />
        <!-- :speech → 私有进程 com.iflytek.aiui.assistant:speech -->

    <!-- 全局进程（可被其他应用绑定） -->
    <service
        android:name=".speech.GlobalSpeechService"
        android:process="com.iflytek.speech.global" />

</application>
```

| 属性值 | 含义 |
|--------|------|
| 不指定 | 运行在默认应用进程 |
| `:xxx` | 私有进程，以应用包名为前缀，其他应用不可直接访问 |
| 完整包名 | 全局进程，可被其他应用通过相同名称共享（需相同签名+sharedUserId） |

### 2. Binder 机制

#### 2.1 什么是 Binder

Binder 是 Android 专用的**进程间通信（IPC）机制**，基于 Linux 的 `ioctl` 系统调用，但做了深度优化：

- **一次内存拷贝**：传统 IPC（管道、Socket）需要两次拷贝（用户→内核→用户），Binder 通过内存映射（mmap）只需一次。
- **基于对象引用**：不同于管道/消息队列的匿名通信，Binder 支持跨进程的对象引用（类似远程指针）。
- **安全**：内核校验 UID/PID，通信双方身份可信。

#### 2.2 Binder C/S 架构

```
+-------------------------------------------------------+
|  Client 进程 (应用端)                                  |
|  +-------------------+                                |
|  |  Activity         |                                |
|  |  +--------------+ |                                |
|  |  | Proxy 代理   | |  ← 看起来是 ISpeechInterface   |
|  |  +--------------+ |     实际把调用打包发给 Binder    |
|  +-------------------+                                |
+-------------------------------------------------------+
           | Binder Driver (内核)
           v
+-------------------------------------------------------+
|  Service 进程 (服务端)                                 |
|  +-------------------+                                |
|  |  SpeechService    |                                |
|  |  +--------------+ |                                |
|  |  | Stub 实现    | |  ← 真正的业务逻辑              |
|  |  +--------------+ |                                |
|  +-------------------+                                |
+-------------------------------------------------------+
```

**关键角色**：

| 角色 | 职责 | 所在进程 |
|------|------|----------|
| Client | 发起调用，持有 Proxy | 应用进程 |
| Proxy | 拦截接口方法，序列化参数，通过 Binder 发送 | 应用进程（自动生成） |
| Binder Driver | 内核模块，路由数据，一次拷贝 | 内核空间 |
| Stub | 接收 Binder 数据，反序列化，调用真实实现 | 服务进程（自动生成） |
| Service | 真正的业务实现 | 服务进程 |

#### 2.3 为什么需要 AIDL

手写 Binder IPC 非常繁琐：

```java
// 不用 AIDL — 手动写 Proxy + Stub（示意，实际更复杂）
class ManualProxy implements ISpeechInterface {
    private IBinder mRemote;

    public String recognize(byte[] audio) throws RemoteException {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        data.writeInterfaceToken("ISpeechInterface");
        data.writeByteArray(audio);
        mRemote.transact(TRANSACTION_recognize, data, reply, 0);
        String result = reply.readString();
        reply.recycle();
        data.recycle();
        return result;
    }
}
```

AIDL（Android Interface Definition Language）帮你自动生成 Proxy 和 Stub，你只需要写接口定义和业务实现。

### 3. 同一进程 vs 跨进程调用的本质差异

| 维度 | 同一进程 | 跨进程 (Binder/AIDL) |
|------|----------|----------------------|
| 对象传递 | 引用传递（共享堆内存） | 序列化/反序列化（Parcel） |
| 线程安全 | 需自行保证 | Binder 线程池自动分发 |
| 调用方式 | 直接方法调用 | 代理模式（Proxy → Binder → Stub） |
| 异常处理 | 普通异常 | `RemoteException` 必须捕获 |
| 返回值 | 任意对象 | 必须支持 Parcelable/基本类型 |
| 性能 | 纳秒级 | 毫秒级（序列化+IPC开销） |

### Swift/JS 对比

#### 进程与 IPC 概念对比

| 概念 | Android (Java) | Swift (iOS) | JavaScript (Web) | 差异说明 |
|------|----------------|-------------|------------------|----------|
| 进程模型 | 每个 App 独立 Linux 进程 | 每个 App 独立进程 | 浏览器 Tab/Worker 进程 | Android 可显式配置多进程；iOS 限制更严格 |
| IPC 机制 | Binder (内核驱动) | XPC / Mach messages | postMessage / SharedWorker | Binder 是 Android 专用，性能优化更好；XPC 更通用 |
| 跨进程对象 | AIDL Interface + IBinder | `NSXPCInterface` + Protocol | 无（结构化克隆） | Android 的 Binder 支持"远程对象引用"，JS 只能传结构化数据 |
| 服务声明 | `AndroidManifest.xml` + Service | `Info.plist` + XPC Service | 无原生服务概念 | Android Service 是系统级组件，Web 无对等概念 |
| 进程配置 | `android:process=":xxx"` | `Bundle.main.bundleIdentifier` | `new Worker(url)` | Android 可在 Manifest 静态分配进程；iOS 动态性弱 |

#### 代理模式对比（跨进程调用的客户端封装）

| 模式 | Android (AIDL) | Swift (XPC) | JavaScript | 差异说明 |
|------|----------------|-------------|------------|----------|
| 代理生成 | `aidl` 工具自动生成 Proxy | `NSXPCConnection` + Protocol | 手动封装 postMessage | Android AIDL 生成代码最完整；JS 无自动生成 |
| 调用写法 | `proxy.doSomething(arg)` | `proxy.doSomething(arg)` | `worker.postMessage({type:'do',arg})` | Android/Swift 像本地调用；JS 显式消息传递 |
| 异常类型 | `RemoteException` | `NSError` | 无（异步错误回调） | Android 强制检查 RemoteException；JS 用 Promise/catch |
| 线程模型 | Binder 线程池回调 | 主队列/指定队列回调 | 事件循环 | Android Binder 线程池默认非主线程，需 Handler 切换 |

### 设计意图

**为什么 Android 选择 Binder 而非 Unix Socket/管道？**

1. **性能**：共享内存 + 一次拷贝，比 Socket 的两次拷贝快数倍。
2. **面向对象**：Binder 支持跨进程传递对象引用（IBinder），可以像本地对象一样持有远程对象的"句柄"，后续继续调用其方法。Socket 只能传递字节流。
3. **安全**：内核自动附加调用者的 UID/PID，服务端可以精确鉴权。Socket 需要额外实现身份验证。
4. **生命周期**：Binder 死亡通知（`IBinder.DeathRecipient`）让客户端能感知服务端崩溃，Socket 需心跳检测。

**`aiuiassistant2.0` 的设计映射**：

- `SpeechService` 作为独立进程运行，避免语音引擎崩溃拖垮主 App。
- AIDL 接口 `ISpeechInterface` 定义了 7 个状态机的跨进程操作。
- `IBinder.DeathRecipient` 用于监听 SpeechService 异常退出，触发重连逻辑。

## 完整代码示例

### 示例 1：查看当前进程信息

```java
// examples/ProcessInfoActivity.java
package com.example.binderdemo;

import android.app.Activity;
import android.os.Bundle;
import android.os.Process;
import android.widget.TextView;

public class ProcessInfoActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        TextView tv = new TextView(this);

        String info = "进程名: " + getPackageName() + "\n"
                + "进程 ID (PID): " + Process.myPid() + "\n"
                + "用户 ID (UID): " + Process.myUid() + "\n"
                + "线程 ID (TID): " + android.os.Process.myTid() + "\n"
                + "主线程? " + (android.os.Looper.getMainLooper().isCurrentThread() ? "是" : "否");

        tv.setText(info);
        tv.setPadding(40, 40, 40, 40);
        setContentView(tv);
    }
}
```

### 示例 2：配置多进程并观察 PID 变化

```xml
<!-- examples/AndroidManifest.xml -->
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    package="com.example.binderdemo">

    <application android:label="BinderDemo">
        <activity android:name=".ProcessInfoActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>

        <!-- 独立进程 Service -->
        <service android:name=".RemoteService"
            android:process=":remote" />
    </application>
</manifest>
```

```java
// examples/RemoteService.java
package com.example.binderdemo;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;
import android.os.Process;
import android.util.Log;

public class RemoteService extends Service {
    private static final String TAG = "RemoteService";

    @Override
    public void onCreate() {
        super.onCreate();
        Log.d(TAG, "RemoteService PID=" + Process.myPid()
                + ", 进程名=" + getApplicationInfo().processName);
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null; // 明天再实现 AIDL
    }
}
```

### 示例 3：绑定远程 Service 并对比 PID

```java
// examples/BindActivity.java
package com.example.binderdemo;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Bundle;
import android.os.IBinder;
import android.os.Process;
import android.os.RemoteException;
import android.util.Log;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class BindActivity extends Activity {
    private static final String TAG = "BindActivity";
    private TextView tvStatus;

    private ServiceConnection connection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            // 这里的 service 就是 Binder 驱动返回的代理
            Log.d(TAG, "收到 IBinder: " + service.getClass().getName());
            tvStatus.setText("已连接\n客户端 PID=" + Process.myPid()
                    + "\nIBinder 类名=" + service.getClass().getSimpleName());
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            tvStatus.setText("已断开");
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(40, 40, 40, 40);

        tvStatus = new TextView(this);
        tvStatus.setText("客户端 PID=" + Process.myPid());

        Button btnBind = new Button(this);
        btnBind.setText("绑定远程 Service");
        btnBind.setOnClickListener(v -> {
            Intent intent = new Intent(this, RemoteService.class);
            bindService(intent, connection, Context.BIND_AUTO_CREATE);
        });

        Button btnUnbind = new Button(this);
        btnUnbind.setText("解绑");
        btnUnbind.setOnClickListener(v -> {
            unbindService(connection);
            tvStatus.setText("已解绑");
        });

        layout.addView(tvStatus);
        layout.addView(btnBind);
        layout.addView(btnUnbind);
        setContentView(layout);
    }
}
```

> **运行观察**：绑定后 Logcat 中可以看到 Client PID 与 Service PID 不同，且 `service.getClass().getName()` 显示为 `android.os.BinderProxy`，这就是 Binder 自动生成的代理对象。

## 常见错误

### 错误 1：以为跨进程传递的是同一个对象

```java
// WRONG: 跨进程时，这不会修改客户端的 original
MyData data = new MyData();
data.value = 10;
remoteService.modify(data);  // Service 收到的是副本
// data.value 仍然是 10！
```

**原因**：跨进程时对象被序列化为 Parcel，在服务端反序列化出一个全新对象。修改的是副本。

**修正**：使用返回值或回调接口（AIDL callback）。

### 错误 2：在主线程执行阻塞式 Binder 调用

```java
// WRONG: 主线程调用耗时远程方法，导致 ANR
String result = speechService.longRunningRecognize(audio); // 可能耗时 5s
```

**原因**：Binder 调用是同步阻塞的（`transact` 的 flag=0），会阻塞当前线程直到服务端返回。

**修正**：放在后台线程，或使用 oneway 关键字（day-58 讲解）。

### 错误 3：混淆进程名与包名

```xml
<!-- WRONG: 以冒号开头但写成了全局包名格式 -->
<service android:process="com.iflytek.speech" />
<!-- 这实际上是全局进程，任何签名相同的应用都能跑进来 -->
```

**原因**：`android:process` 不以 `:` 开头时，是全局共享进程。

**修正**：私有进程用 `:speech`，全局进程用完整包名并确保签名安全。

## 今日作业

请完成 [exercises.md](./exercises.md) 中的题目。
