# day-58: AIDL 语法与接口定义

## 学习目标

1. 掌握 AIDL 文件语法，能独立编写包含基本数据类型、接口继承、异常声明的 `.aidl` 文件。
2. 理解 `aidl` 编译工具生成的 Java 代码结构（Stub/Proxy），能阅读生成的代码并定位关键逻辑。
3. 能区分 `oneway` 与普通接口，能在 `aiuiassistant2.0` 的 AIDL 接口中识别该关键字的使用场景。

## 前置知识

- day-57 的 Binder 架构（Proxy/Stub/驱动）
- Java 接口、抽象类、异常基础
- Android Studio 构建流程（Gradle 编译）

## 核心概念讲解

### 1. AIDL 是什么

AIDL（Android Interface Definition Language）是 Android 专用的接口定义语言，用于描述跨进程调用的接口规范。`aidl` 工具会根据 `.aidl` 文件自动生成 `IInterface` 实现类，包含：

- **Stub**：服务端的抽象类，你需要继承它实现业务逻辑。
- **Proxy**：客户端的代理类，封装了 `Parcel` 序列化和 `Binder.transact()` 调用。

### 2. AIDL 文件语法

#### 2.1 文件位置

```
src/main/aidl/com/example/aidldemo/ICounterService.aidl
```

> 注意：AIDL 文件必须放在 `aidl` 目录下，包名与文件路径一致。Android Studio 会自动调用 `aidl` 工具生成 Java 代码到 `build/generated/`。

#### 2.2 基本语法

```aidl
// ICounterService.aidl
package com.example.aidldemo;

// 1. 声明接口
interface ICounterService {
    // 2. 方法声明（支持基本类型、String、CharSequence、Parcelable、List、Map）
    int getCount();
    void increment();

    // 3. 带 in/out 定向标签的参数（day-60 详解）
    void setConfig(in Bundle config);

    // 4. oneway：异步调用，不等待返回
    oneway void notifyEvent(String event);
}
```

#### 2.3 完整语法要素

| 要素 | 说明 | 示例 |
|------|------|------|
| `package` | 包名，必须匹配目录结构 | `package com.example.demo;` |
| `interface` | 定义 AIDL 接口 | `interface ISpeechService {}` |
| 方法返回值 | 基本类型、String、Parcelable、List、Map、AIDL 接口 | `int`, `String`, `List<String>` |
| 参数定向标签 | `in` / `out` / `inout`（day-60 详解） | `in Bundle config` |
| `oneway` | 修饰方法或接口，调用方不阻塞等待 | `oneway void ping();` |
| `in` / `out` / `inout` | 控制数据流向 | `void swap(inout int[] data);` |
| 异常 | 方法可声明抛出 `RemoteException` | `int divide(int a, int b) throws RemoteException;` |
| 导入 | 非默认包中的 Parcelable 或 AIDL 接口需要 `import` | `import com.example.demo.User;` |

#### 2.4 默认支持的数据类型

AIDL 无需 `import` 即可直接使用：

- Java 基本类型：`byte`, `short`, `int`, `long`, `boolean`, `float`, `double`, `char`
- `String`
- `CharSequence`
- `List<T>`（T 必须是 AIDL 支持的类型，接收方收到的是 `ArrayList`）
- `Map<K, V>`（K/V 必须是 AIDL 支持的类型，接收方收到的是 `HashMap`）
- `IBinder`（跨进程传递 Binder 对象本身）
- `Parcelable`（自定义类型，需要 `import` 并创建同名 `.aidl` 声明文件）
- 其他 AIDL 接口（需要 `import`）

### 3. 生成的 Java 代码解析

以 `ICounterService.aidl` 为例，编译后生成 `ICounterService.java`：

```java
public interface ICounterService extends android.os.IInterface {

    // ====== 服务端实现：继承 Stub ======
    public static abstract class Stub extends android.os.Binder implements ICounterService {
        private static final String DESCRIPTOR = "com.example.aidldemo.ICounterService";

        public Stub() {
            this.attachInterface(this, DESCRIPTOR);
        }

        // 将 IBinder 转换为 ICounterService 接口
        public static ICounterService asInterface(android.os.IBinder obj) {
            if (obj == null) return null;
            android.os.IInterface iin = obj.queryLocalInterface(DESCRIPTOR);
            // 同一进程：直接返回本地实现，避免代理开销
            if (iin != null && iin instanceof ICounterService)
                return (ICounterService) iin;
            // 跨进程：返回 Proxy
            return new ICounterService.Stub.Proxy(obj);
        }

        @Override
        public android.os.IBinder asBinder() {
            return this;
        }

        // 服务端收到 transact 后分发到具体方法
        @Override
        public boolean onTransact(int code, Parcel data, Parcel reply, int flags)
                throws RemoteException {
            switch (code) {
                case TRANSACTION_getCount: {
                    data.enforceInterface(DESCRIPTOR);
                    int result = this.getCount();  // 调用真实实现
                    reply.writeNoException();
                    reply.writeInt(result);
                    return true;
                }
                // ... 其他 case
            }
            return super.onTransact(code, data, reply, flags);
        }

        // ====== 客户端代理 ======
        private static class Proxy implements ICounterService {
            private android.os.IBinder mRemote;

            Proxy(android.os.IBinder remote) {
                mRemote = remote;
            }

            @Override
            public int getCount() throws RemoteException {
                Parcel data = Parcel.obtain();
                Parcel reply = Parcel.obtain();
                int result;
                try {
                    data.writeInterfaceToken(DESCRIPTOR);
                    mRemote.transact(Stub.TRANSACTION_getCount, data, reply, 0);
                    reply.readException();
                    result = reply.readInt();
                } finally {
                    reply.recycle();
                    data.recycle();
                }
                return result;
            }
            // ...
        }
    }
}
```

**关键理解**：

1. **`asInterface()` 的进程判断**：如果 `queryLocalInterface()` 返回非空，说明 Binder 对象在**同一进程**，直接强转为本地实现，避免走代理。这是性能优化点。
2. **`onTransact()` 是服务端入口**：Binder 驱动把客户端请求路由到这里，通过 `code` 分发到不同方法。
3. **`Proxy` 是客户端出口**：封装了 `Parcel` 的创建、写入参数、`transact` 调用、读取返回值和异常。

### 4. oneway 关键字

#### 4.1 作用

`oneway` 修饰的方法调用是**异步**的：客户端把请求发送给 Binder 驱动后立即返回，不等待服务端执行完毕，也没有返回值。

```aidl
interface ICounterService {
    int getCount();                  // 同步：阻塞等待返回值
    oneway void notifyEvent(String event);  // 异步：立即返回
}
```

#### 4.2 使用限制

- `oneway` 方法**不能有返回值**（只能是 `void`）。
- `oneway` 方法**不能声明 `out` / `inout` 参数**（因为调用方不会等结果）。
- 如果整个接口声明为 `oneway interface IService {}`，则接口中所有方法都是异步的。

#### 4.3 在 `aiuiassistant2.0` 中的场景

语音唤醒事件、状态变更通知等"单向通知"适合用 `oneway`：

```aidl
interface ISpeechInterface {
    // 同步：获取当前状态，需要返回值
    int getCurrentState();

    // 异步：通知唤醒结果，不需要等待确认
    oneway void onWakeup(String wakeupWord, int angle);
}
```

### Swift/JS 对比

#### AIDL 接口定义对比

| 概念 | Android (AIDL) | Swift (XPC) | JavaScript | 差异说明 |
|------|----------------|-------------|------------|----------|
| 接口定义文件 | `.aidl` 文件 | `NSXPCInterface` + Protocol | 无（直接写对象方法） | AIDL 是专用 IDL，编译期生成代码；Swift 用 Objective-C Protocol |
| 代码生成 | `aidl` 工具生成 Stub/Proxy | 运行时由 `NSXPCConnection` 封装 | 无生成 | Android 显式代码生成，可读生成的 Java 源码 |
| 异步声明 | `oneway` 关键字 | 方法返回 `void`，调用即异步 | 天然异步（Promise/回调） | AIDL 需要显式标记 oneway；JS 所有 IPC 都是异步 |
| 进程判断 | `queryLocalInterface()` | `connection.remoteObjectProxy` | `window` / `worker` | Android 同一进程可短路为本地调用；Swift 代理总是远程 |
| 异常类型 | `RemoteException` | `NSError` | 无（Promise reject） | Android 强制受检异常；JS 用 Promise 错误处理 |

#### 代理模式实现对比

| 层面 | Android (AIDL 生成) | Swift (NSXPC) | JavaScript | 差异说明 |
|------|---------------------|---------------|------------|----------|
| 代理类 | `IInterface.Stub.Proxy`（自动生成） | `NSXPCConnection.remoteObjectProxy` | `worker.postMessage` 封装 | Android 代理是编译生成的 Java 类；Swift 是运行时代理 |
| 序列化 | `Parcel`（手动/自动生成） | `NSSecureCoding` / `Codable` | Structured Clone Algorithm | Parcel 是 Android 专用，性能高但只能用于 Android |
| 方法分发 | `onTransact() + switch(code)` | Objective-C Runtime 消息转发 | 事件监听 `onmessage` | Android 用整数 code 分发；Swift 用运行时消息；JS 用事件 |
| 线程安全 | Binder 线程池（默认非主线程） | 指定 `dispatchQueue` | 事件循环单线程 | Android 回调默认在 Binder 线程，需 Handler 切主线程 |

### 设计意图

**为什么 AIDL 要显式定义接口，而不是像 Java RMI 那样直接序列化对象？**

1. **明确的契约**：`.aidl` 文件是 Client 和 Service 的契约，双方必须一致。任何一方修改接口，编译时就能发现不兼容。
2. **版本兼容**：AIDL 通过 `DESCRIPTOR` 和 `transact` 的 `code` 值实现接口版本控制。新增方法只需追加 `code`，旧客户端调用不存在的方法会收到异常。
3. **性能可控**：显式声明 `in/out/inout` 让开发者清楚知道数据拷贝方向，避免不必要的序列化开销。
4. **与 Android 构建集成**：AIDL 编译是 Gradle 的标准步骤，与资源编译、Java 编译无缝衔接。

**`aiuiassistant2.0` 中的实践**：

- AIDL 文件通常放在 `speech-api/src/main/aidl/` 模块中，作为独立模块供 Client 和 Service 共同依赖。
- 接口命名规范：`ISpeechInterface.aidl`、`IWakeupCallback.aidl`。
- `oneway` 用于状态通知类方法，避免阻塞语音引擎的主循环。

## 完整代码示例

### 示例 1：最小 AIDL 接口项目

#### 项目结构

```
minimal-aidl/
├── build.gradle
├── src/main/
│   ├── AndroidManifest.xml
│   ├── aidl/com/example/minimalaidl/
│   │   └── ICounterService.aidl
│   └── java/com/example/minimalaidl/
│       ├── MainActivity.java
│       └── CounterService.java
```

#### AIDL 文件

```aidl
// src/main/aidl/com/example/minimalaidl/ICounterService.aidl
package com.example.minimalaidl;

interface ICounterService {
    int getCount();
    void increment();
    void reset();
}
```

#### Service 实现

```java
// src/main/java/com/example/minimalaidl/CounterService.java
package com.example.minimalaidl;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;
import android.os.RemoteException;

public class CounterService extends Service {
    private int count = 0;

    private final ICounterService.Stub binder = new ICounterService.Stub() {
        @Override
        public int getCount() throws RemoteException {
            return count;
        }

        @Override
        public void increment() throws RemoteException {
            count++;
        }

        @Override
        public void reset() throws RemoteException {
            count = 0;
        }
    };

    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }
}
```

#### Client Activity

```java
// src/main/java/com/example/minimalaidl/MainActivity.java
package com.example.minimalaidl;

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
    private ICounterService counterService;
    private boolean bound = false;
    private TextView tvCount;

    private ServiceConnection connection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            // asInterface 自动判断同一进程还是跨进程
            counterService = ICounterService.Stub.asInterface(service);
            bound = true;
            updateCount();
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            counterService = null;
            bound = false;
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(40, 40, 40, 40);

        tvCount = new TextView(this);
        tvCount.setText("Count: ?");
        tvCount.setTextSize(24);

        Button btnBind = new Button(this);
        btnBind.setText("绑定 Service");
        btnBind.setOnClickListener(v -> bindService());

        Button btnInc = new Button(this);
        btnInc.setText("+1");
        btnInc.setOnClickListener(v -> {
            if (bound) {
                try {
                    counterService.increment();
                    updateCount();
                } catch (RemoteException e) {
                    tvCount.setText("Error: " + e.getMessage());
                }
            }
        });

        layout.addView(tvCount);
        layout.addView(btnBind);
        layout.addView(btnInc);
        setContentView(layout);
    }

    private void bindService() {
        Intent intent = new Intent(this, CounterService.class);
        bindService(intent, connection, Context.BIND_AUTO_CREATE);
    }

    private void updateCount() {
        if (bound) {
            try {
                tvCount.setText("Count: " + counterService.getCount());
            } catch (RemoteException e) {
                tvCount.setText("Error: " + e.getMessage());
            }
        }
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

#### AndroidManifest.xml

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    package="com.example.minimalaidl">

    <application android:label="MinimalAIDL">
        <activity android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>

        <service android:name=".CounterService"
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
    namespace 'com.example.minimalaidl'
    compileSdk 34

    defaultConfig {
        applicationId "com.example.minimalaidl"
        minSdk 24
        targetSdk 34
    }

    compileOptions {
        sourceCompatibility JavaVersion.VERSION_17
        targetCompatibility JavaVersion.VERSION_17
    }
}
```

### 示例 2：查看生成的 Java 代码

编译后，在 Android Studio 中按 `Cmd+点击`（Mac）或 `Ctrl+点击`（Win/Linux）`ICounterService.Stub.asInterface()`，即可跳转到生成的代码：

```
build/generated/aidl_source_output_dir/debug/out/com/example/minimalaidl/ICounterService.java
```

**阅读任务**：
1. 找到 `TRANSACTION_getCount` 常量，理解方法如何映射为整数 code。
2. 找到 `Proxy.getCount()`，观察 `Parcel.obtain()`、`transact()`、`readInt()` 的完整流程。
3. 找到 `Stub.onTransact()` 中的 `case TRANSACTION_getCount:`，观察服务端如何反序列化参数并调用真实实现。

## 常见错误

### 错误 1：AIDL 文件放错目录

```
WRONG: src/main/java/com/example/ICounterService.aidl
CORRECT: src/main/aidl/com/example/ICounterService.aidl
```

**现象**：编译报错 `Could not find file ...` 或 `package com.example does not match the path ...`。

**修正**：AIDL 文件必须放在 `src/main/aidl/` 下，包路径与文件路径一致。

### 错误 2：修改 AIDL 后未重新编译

**现象**：Client 调用新方法时提示 `NoSuchMethodError` 或 `Transaction failed`。

**原因**：AIDL 修改后，生成的 Java 代码需要重新生成。如果 Client 和 Service 使用不同版本的 AIDL 文件，接口契约不一致。

**修正**：
- 修改 AIDL 后执行 `Build > Rebuild Project`。
- 确保 Client 和 Service 引用的 AIDL 文件完全一致（通常提取到公共模块）。

### 错误 3：oneway 方法写了返回值

```aidl
// WRONG: oneway 不能有返回值
oneway int getCount();

// CORRECT
int getCount();
oneway void notify(String msg);
```

**现象**：编译报错 `oneway method cannot return a value`。

**修正**：`oneway` 只能用于 `void` 方法。

## 今日作业

请完成 [exercises.md](./exercises.md) 中的题目。
