# day-58 作业答案与评分标准

## 评分标准

| 题目 | 分值 | 评分要点 |
|------|------|----------|
| 1. AIDL 接口设计 | 35 分 | 路径正确 (10)、方法完整 (15)、语法正确 (10) |
| 2. 生成代码阅读 | 35 分 | asInterface 理解 (15)、Proxy 流程 (10)、onTransact 异常处理 (10) |
| 3. oneway 对比实验 | 30 分 | 实验完成 (10)、UI 响应差异 (10)、原因解释 (10) |
| **总分** | **100 分** | 80 分及格，95 分优秀 |

---

## 1. AIDL 接口设计（参考答案）

```aidl
// src/main/aidl/com/example/aiui/ISpeechCommand.aidl
package com.example.aiui;

/**
 * 语音命令接口，定义了客户端对语音服务的基本控制操作。
 * 对应 aiuiassistant2.0 中 App 进程对 SpeechService 的调用。
 */
interface ISpeechCommand {

    /**
     * 开始录音识别。
     * 同步调用，会阻塞直到服务确认开始（通常很快）。
     */
    void startListening();

    /**
     * 停止录音。
     * 同步调用。
     */
    void stopListening();

    /**
     * 获取当前识别状态。
     * @return 0=空闲, 1=录音中, 2=识别中
     */
    int getState();

    /**
     * 设置识别语言。
     * @param language 语言代码，如 "zh_cn", "en_us"
     */
    void setLanguage(String language);

    /**
     * 向客户端推送识别结果（回调方法，day-59 详解）。
     * oneway 表示异步推送，不等待客户端确认，避免阻塞语音引擎。
     */
    oneway void onResult(String result);
}
```

**注意**：实际项目中 `onResult` 通常定义在另一个回调接口（如 `ISpeechCallback.aidl`）中，通过 `registerCallback()` 注册。这里为了练习 `oneway` 语法而直接放在同一接口中。

---

## 2. 生成代码阅读（参考答案）

### 2.1 `Stub.asInterface(IBinder)` 的行为

```java
public static ISpeechCommand asInterface(android.os.IBinder obj) {
    if (obj == null) return null;
    android.os.IInterface iin = obj.queryLocalInterface(DESCRIPTOR);
    // 同一进程：queryLocalInterface 返回非空
    if (iin != null && iin instanceof ISpeechCommand)
        return (ISpeechCommand) iin;  // 直接返回本地 Stub 实例
    // 跨进程：返回 Proxy
    return new ISpeechCommand.Stub.Proxy(obj);
}
```

- **同一进程**：`queryLocalInterface()` 返回服务端创建的 Stub 对象本身（因为 Stub 继承 Binder，在 `attachInterface()` 时把自己注册进去了）。直接返回本地实现，**不走 IPC**，性能等同于普通方法调用。
- **跨进程**：`queryLocalInterface()` 返回 null（BinderProxy 没有注册本地实现），返回 `Proxy` 对象。后续所有方法调用都会通过 `Proxy` 序列化参数、经过 Binder 驱动到达服务端。

### 2.2 Proxy 方法完整流程

以 `getState()` 为例：

```
1. Parcel data = Parcel.obtain()     // 从对象池获取发送 Parcel
2. Parcel reply = Parcel.obtain()    // 从对象池获取接收 Parcel
3. data.writeInterfaceToken(DESCRIPTOR)  // 写入接口标识，服务端校验
4. mRemote.transact(TRANSACTION_getState, data, reply, 0)
   // 进入 Binder 驱动 → 服务端 Stub.onTransact()
5. reply.readException()             // 读取服务端抛出的异常（如果有）
6. int result = reply.readInt()      // 读取返回值
7. reply.recycle(); data.recycle()   // 回收到对象池，避免 GC 压力
8. return result
```

### 2.3 `onTransact` 的异常处理

```java
@Override
public boolean onTransact(int code, Parcel data, Parcel reply, int flags) {
    switch (code) {
        case TRANSACTION_getState: { ... }
        case TRANSACTION_startListening: { ... }
        // ...
        default:
            return super.onTransact(code, data, reply, flags);
    }
}
```

如果 Client 调用了服务端不存在的方法 code（例如 Client 版本比 Service 新），会进入 `default` 分支，调用 `super.onTransact()`，最终返回 `false`。Binder 框架会将此转换为 `RemoteException` 抛出给 Client，提示 `Unknown transaction code`。

**版本兼容策略**：
- 旧 Client + 新 Service：旧 Client 只发旧 code，新 Service 能处理，兼容。
- 新 Client + 旧 Service：新 Client 发新 code，旧 Service 不认识，返回 false，Client 收到异常。新 Client 应捕获异常并降级。

---

## 3. oneway 对比实验（参考答案）

### Service 实现

```java
public class TestService extends Service {
    private final ITestService.Stub binder = new ITestService.Stub() {
        @Override
        public void syncMethod() throws RemoteException {
            Log.d("TestService", "syncMethod start");
            try { Thread.sleep(2000); } catch (InterruptedException e) {}
            Log.d("TestService", "syncMethod end");
        }

        @Override
        public void asyncMethod() throws RemoteException {
            Log.d("TestService", "asyncMethod start");
            try { Thread.sleep(2000); } catch (InterruptedException e) {}
            Log.d("TestService", "asyncMethod end");
        }
    };

    @Override
    public IBinder onBind(Intent intent) { return binder; }
}
```

### Client 调用

```java
// 在主线程调用
btnSync.setOnClickListener(v -> {
    try {
        service.syncMethod();  // 阻塞 2 秒
        tvStatus.setText("sync done");
    } catch (RemoteException e) { }
});

btnAsync.setOnClickListener(v -> {
    try {
        service.asyncMethod(); // 立即返回
        tvStatus.setText("async called");
    } catch (RemoteException e) { }
});
```

### 预期结果

| 方法 | UI 是否卡顿 | 原因 |
|------|-------------|------|
| `syncMethod()` | **卡顿 2 秒** | 同步 Binder 调用，`transact` 的 flags=0，阻塞等待服务端返回 |
| `asyncMethod()` | **不卡顿** | `oneway` 调用，`transact` 的 flags=FLAG_ONEWAY，数据发送后立即返回，不等待服务端执行 |

**关键日志**：

```
// 点击 syncMethod 后，2 秒内 UI 无响应
D/TestService: syncMethod start
... 2秒后 ...
D/TestService: syncMethod end

// 点击 asyncMethod 后，UI 立即响应
D/TestService: asyncMethod start  // 客户端已经返回了
... 2秒后 ...
D/TestService: asyncMethod end
```

---

## 4. AIDL 版本兼容设计（选做参考答案）

### 策略 1：只新增方法，不修改旧方法

AIDL 生成的 `TRANSACTION_` 常量按方法定义顺序分配：

```java
static final int TRANSACTION_startListening = (IBinder.FIRST_CALL_TRANSACTION + 0);
static final int TRANSACTION_stopListening = (IBinder.FIRST_CALL_TRANSACTION + 1);
// 新增方法追加到最后
static final int TRANSACTION_setVadTimeout = (IBinder.FIRST_CALL_TRANSACTION + 4);
```

旧 Client 不会发送 code=4 的请求，旧 Service 不会收到不认识的 code（除非被新 Client 调用）。

### 策略 2：新 Client 调用前检查版本

```java
// 新 Client 在调用新方法前，先尝试调用，捕获异常降级
try {
    service.setVadTimeout(5000);
} catch (RemoteException e) {
    // 旧版 Service，不支持该方法，使用默认值
    Log.w(TAG, "旧版 Service，使用默认 VAD 超时");
}
```

### 策略 3：显式版本接口

```aidl
interface ISpeechCommand {
    int getVersion();  // 旧版就有
    // ...
}
```

Client 先调用 `getVersion()`，根据返回值决定是否调用新功能。

---

## 常见错误分析

### 错误 A：AIDL 文件名与接口名不一致

**现象**：文件名为 `SpeechCommand.aidl`，接口内写的是 `interface ISpeechCommand`。

**纠正**：AIDL 文件名必须与接口名完全一致，包括大小写。应改为 `ISpeechCommand.aidl`。

### 错误 B：在 AIDL 中使用不支持的类型

**现象**：在 AIDL 中写 `void saveDate(Date date);`，编译报错。

**纠正**：`Date` 不是 AIDL 默认支持类型。解决方案：
1. 传 `long` 时间戳；或
2. 自定义 `Parcelable` 包装 `Date`（day-60 讲解）。

### 错误 C：同一 AIDL 文件被 Client 和 Service 分别复制，版本不一致

**现象**：Client 和 Service 各自有一份 AIDL 文件，某次只修改了一方，运行时报 `BadParcelableException` 或 `RemoteException`。

**纠正**：将 AIDL 文件提取到公共模块（如 `:speech-api`），Client 和 Service 都通过 `implementation project(':speech-api')` 依赖该模块，确保接口契约唯一。
