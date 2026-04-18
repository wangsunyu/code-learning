# AIDL 深度技术详解

> 本文档基于 300 轮测试发现的 AIDL 知识盲区整理，关联 day-59~61 内容

---

## 1. AIDL 支持的数据类型

AIDL 只能传递特定类型的数据，其他类型需要转换为 Parcelable。

| 类型分类 | 支持类型 | 说明 |
|---------|---------|------|
| 基本类型 | `byte`, `short`, `int`, `long`, `float`, `double`, `boolean`, `char` | 直接使用，可不带 `in` 标记 |
| 字符串 | `String`, `CharSequence` | 按值传递 |
| 集合 | `List<T>`, `Map<K,V>` | 必须指定具体泛型，接收方转为 ArrayList/HashMap |
| Parcelable | 自定义实现类 | 必须实现 Parcelable 并创建同名 .aidl 声明 |
| AIDL 接口 | 另一个 AIDL 接口 | 按引用传递，只能作为 `in` 参数 |

**不支持的类型**：普通 Java Object、泛型通配符 `List<?>`、枚举。

---

## 2. 定向标签 in / out / inout

数据流向标记决定参数是输入、输出还是双向。

```aidl
interface ISpeechService {
    // in: 数据从 Client 传给 Service（默认）
    void setConfig(in SessionConfig config);
    
    // out: 数据从 Service 返回给 Client，传入值被忽略
    void getConfig(out SessionConfig config);
    
    // inout: 双向传递，基于传入值修改后返回
    void updateConfig(inout SessionConfig config);
}
```

**实际项目用法**：`aiuiassistant2.0` 中配置对象（如 TTS 语速、音量）通常用 `in`，结果对象（如识别结果）用 `out`。

---

## 3. oneway 关键字

异步调用，不阻塞等待返回值。

```aidl
interface IVwEventListener {
    // 异步回调，调用后立即返回
    oneway void onWakeup(String keyword);
    oneway void onResult(int code, String result);
    
    // 同步调用，会等待 Service 返回
    int getStatus();
}
```

**适用场景**：日志上报、事件通知、状态广播等不需要同步返回的场景。

**注意**：`oneway` 方法不能有返回值，不能抛出 `RemoteException` 外的 checked exception。

---

## 4. AIDL 回调机制

Client 注册回调接口，Service 在事件发生时反向通知 Client。

### 4.1 定义回调接口

```aidl
// IvwStatusListener.aidl
package com.ivia.aispeech;

oneway interface IvwStatusListener {
    void onWakeup(int wakeupId, String keyword);
    void onSpeechResult(int code, String text);
    void onError(int errorCode, String message);
}
```

### 4.2 服务端管理回调

```java
public class VwService extends Service {
    private RemoteCallbackList<IvwStatusListener> listeners = 
            new RemoteCallbackList<>();
    
    private final IVwService.Stub binder = new IVwService.Stub() {
        @Override
        public void registerListener(IvwStatusListener listener) {
            listeners.register(listener);
        }
        
        @Override
        public void unregisterListener(IvwStatusListener listener) {
            listeners.unregister(listener);
        }
    };
    
    // 广播给所有客户端
    protected void notifyWakeup(int id, String keyword) {
        int n = listeners.beginBroadcast();
        for (int i = 0; i < n; i++) {
            try {
                listeners.getBroadcastItem(i).onWakeup(id, keyword);
            } catch (RemoteException e) {
                // 死亡客户端会被自动移除
            }
        }
        listeners.finishBroadcast();
    }
}
```

### 4.3 死亡代理 DeathRecipient

处理 Service 进程崩溃或断开连接：

```java
private IBinder.DeathRecipient deathRecipient = new IBinder.DeathRecipient() {
    @Override
    public void binderDied() {
        // Service 崩溃，重新连接
        if (speechService != null) {
            speechService.asBinder().unlinkToDeath(this, 0);
            speechService = null;
        }
        // 尝试重新绑定
        bindService(intent, connection, Context.BIND_AUTO_CREATE);
    }
};

// 注册死亡代理
binder.linkToDeath(deathRecipient, 0);
```

---

## 5. Binder 线程模型

Binder 驱动为每个进程创建线程池，默认最多 16 个线程。

| 调用类型 | 线程行为 |
|---------|---------|
| 同步调用 | Client 阻塞，等待 Service 返回 |
| 异步调用（oneway） | Client 不阻塞，消息放入队列 |
| 回调 | 在 Client 端的 Binder 线程池执行，**不是主线程** |

**最佳实践**：

```java
// Service 端耗时操作必须异步处理
private HandlerThread workerThread;
private Handler workerHandler;

@Override
public void startRecognize() {
    workerHandler.post(() -> {
        // 耗时操作在后台线程执行，不阻塞其他 Client
        doRecognize();
    });
}

// Client 端回调必须切换到主线程
private IvwStatusListener.Stub callback = new IvwStatusListener.Stub() {
    @Override
    public void onResult(int code, String text) {
        runOnUiThread(() -> tvResult.setText(text)); // UI 只能在主线程更新
    }
};
```

---

## 6. Stub.asInterface() 代理模式

客户端通过 `Stub.asInterface(IBinder)` 获取代理对象。

```java
// Client 端
ServiceConnection connection = new ServiceConnection() {
    @Override
    public void onServiceConnected(ComponentName name, IBinder service) {
        // asInterface 将 IBinder 转换为代理对象
        speechService = ISpeechService.Stub.asInterface(service);
    }
};
```

**内部原理**：如果 Client 和 Service 在同一进程，返回 Binder 的原始实现（Stub）；如果在不同进程，返回 Stub.Proxy（跨进程通信代理）。

---

## 7. 完整示例

### 7.1 自定义 Parcelable

```java
// VoiceConfig.java
public class VoiceConfig implements Parcelable {
    private String language;
    private int speed;      // 0-100
    private int pitch;       // 0-100
    
    public VoiceConfig() {}
    protected VoiceConfig(Parcel in) {
        language = in.readString();
        speed = in.readInt();
        pitch = in.readInt();
    }
    
    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(language);
        dest.writeInt(speed);
        dest.writeInt(pitch);
    }
    
    @Override
    public int describeContents() { return 0; }
    
    public static final Creator<VoiceConfig> CREATOR = 
            new Creator<VoiceConfig>() {
        public VoiceConfig createFromParcel(Parcel in) {
            return new VoiceConfig(in);
        }
        public VoiceConfig[] newArray(int size) {
            return new VoiceConfig[size];
        }
    };
}
```

```aidl
// VoiceConfig.aidl
package com.ivia.aispeech;
parcelable VoiceConfig;
```

### 7.2 完整 AIDL 接口

```aidl
// IVwService.aidl
package com.ivia.aispeech;

import com.ivia.aispeech.IvwStatusListener;
import com.ivia.aispeech.VoiceConfig;

interface IVwService {
    // 配置
    void setVoiceConfig(in VoiceConfig config);
    void getVoiceConfig(out VoiceConfig config);
    
    // 语音操作
    oneway void startRecognize();
    oneway void stopRecognize();
    
    // 回调注册
    void registerListener(IvwStatusListener listener);
    void unregisterListener(IvwStatusListener listener);
}
```

---

## 总结

| 知识点 | 关键点 |
|--------|--------|
| 数据类型 | 基本类型、String、List/Map、Parcelable、AIDL 接口 |
| 定向标签 | in（默认）/ out / inout 控制数据流向 |
| oneway | 异步调用，不阻塞 |
| 回调机制 | RemoteCallbackList + DeathRecipient |
| 线程模型 | Binder 线程池，回调在子线程需切换主线程 |
| 代理模式 | Stub.asInterface() 生成跨进程代理 |

---

**关联教材**：day-59（Service 绑定与回调）、day-60（数据类型与定向标签）、day-61（AIDL 进阶）
