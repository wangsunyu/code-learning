# day-60 作业答案与评分标准

## 评分标准

| 题目 | 分值 | 评分要点 |
|------|------|----------|
| 1. 定向标签实验 | 30 分 | 实验记录完整 (15)、场景举例正确 (15) |
| 2. 自定义 Parcelable | 40 分 | Parcelable 实现正确 (20)、AIDL 声明正确 (10)、Client 显示正确 (10) |
| 3. List 传递 | 30 分 | 接口定义正确 (10)、List 传递成功 (15)、实际类型说明 (5) |
| **总分** | **100 分** | 80 分及格，95 分优秀 |

---

## 1. 定向标签实验（参考答案）

### 实验记录表

| 方法 | 调用前 `key` | Service 收到的 `key` | 调用后 `key` | 说明 |
|------|-------------|---------------------|-------------|------|
| `testIn` | "original" | "original" | "original" | 修改不返回 |
| `testOut` | "original" | `null`（或不存在） | "setByService" | 传入值被忽略，只返回 Service 的设置 |
| `testInOut` | "original" | "original" | "original+modified" | 双向传递，修改返回 |

### `out` 参数机制解释

当参数标记为 `out` 时，AIDL 生成的 Proxy 代码在发送请求前**不会序列化该参数的内容**，只传递一个"空壳"。服务端收到后，基于这个空对象进行设置，最后将设置后的对象序列化返回。因此：

- Client 传入的初始值对 Service 不可见。
- Service 必须负责初始化该对象的所有有效字段。
- 适合"Service 作为生产者，向 Client 输出数据"的场景。

### `aiuiassistant2.0` 场景举例

| 标签 | 场景 | 说明 |
|------|------|------|
| `in` | 向 SpeechService 发送音频数据 `byte[]` | 音频数据只进不出，Service 不修改音频 |
| `out` | 从 SpeechService 获取识别结果列表 | Service 生产结果，Client 只接收 |
| `inout` | 向 SpeechService 发送 SessionConfig，Service 根据实际能力修改后回传 | 双方协作修改配置 |

---

## 2. 自定义 Parcelable（参考答案）

### WakeupInfo.java

```java
package com.example.aidldemo;

import android.os.Parcel;
import android.os.Parcelable;

public class WakeupInfo implements Parcelable {
    private final String wakeupWord;
    private final int angle;
    private final float score;
    private final long timestamp;

    public WakeupInfo(String wakeupWord, int angle, float score, long timestamp) {
        this.wakeupWord = wakeupWord;
        this.angle = angle;
        this.score = score;
        this.timestamp = timestamp;
    }

    protected WakeupInfo(Parcel in) {
        wakeupWord = in.readString();
        angle = in.readInt();
        score = in.readFloat();
        timestamp = in.readLong();
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(wakeupWord);
        dest.writeInt(angle);
        dest.writeFloat(score);
        dest.writeLong(timestamp);
    }

    @Override
    public int describeContents() {
        return 0;
    }

    public static final Creator<WakeupInfo> CREATOR = new Creator<WakeupInfo>() {
        @Override
        public WakeupInfo createFromParcel(Parcel in) {
            return new WakeupInfo(in);
        }

        @Override
        public WakeupInfo[] newArray(int size) {
            return new WakeupInfo[size];
        }
    };

    // Getters
    public String getWakeupWord() { return wakeupWord; }
    public int getAngle() { return angle; }
    public float getScore() { return score; }
    public long getTimestamp() { return timestamp; }

    @Override
    public String toString() {
        return "WakeupInfo{word='" + wakeupWord + "', angle=" + angle
                + ", score=" + score + ", ts=" + timestamp + "}";
    }
}
```

### WakeupInfo.aidl

```aidl
package com.example.aidldemo;

parcelable WakeupInfo;
```

### IWakeupService.aidl

```aidl
package com.example.aidldemo;

import com.example.aidldemo.WakeupInfo;

interface IWakeupService {
    WakeupInfo getLastWakeup();
    List<WakeupInfo> getWakeupHistory(int limit);
}
```

### Service 实现

```java
public class WakeupService extends Service {
    private final List<WakeupInfo> history = new ArrayList<>();

    {
        // 预置模拟数据
        history.add(new WakeupInfo("你好小奇", 45, 0.95f, System.currentTimeMillis()));
        history.add(new WakeupInfo("打开导航", 120, 0.88f, System.currentTimeMillis() - 60000));
    }

    private final IWakeupService.Stub binder = new IWakeupService.Stub() {
        @Override
        public WakeupInfo getLastWakeup() throws RemoteException {
            return history.isEmpty() ? null : history.get(history.size() - 1);
        }

        @Override
        public List<WakeupInfo> getWakeupHistory(int limit) throws RemoteException {
            int end = Math.min(limit, history.size());
            return new ArrayList<>(history.subList(0, end));
        }
    };

    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }
}
```

### Client 调用

```java
WakeupInfo info = service.getLastWakeup();
tvResult.setText(info.toString());
// 输出: WakeupInfo{word='你好小奇', angle=45, score=0.95, ts=1713456789012}
```

---

## 3. List<Parcelable> 传递（参考答案）

已经在上述 `IWakeupService` 中实现。关键注意点：

1. AIDL 文件中需要 `import com.example.aidldemo.WakeupInfo;`。
2. 返回的 `List<WakeupInfo>` 在 Client 端实际类型是 `ArrayList<WakeupInfo>`。
3. 每个 `WakeupInfo` 元素都会通过 `WakeupInfo.CREATOR` 反序列化重建。

**实际类型说明**：

```java
List<WakeupInfo> list = service.getWakeupHistory(10);
Log.d("Client", "List type: " + list.getClass().getName());
// 输出: List type: java.util.ArrayList
```

AIDL 的 `List` 映射为 `ArrayList`，`Map` 映射为 `HashMap`。这是 AIDL 规范决定的，不能自定义实现类。

---

## 4. Bundle vs 自定义 Parcelable（选做参考答案）

### Bundle 的优势

1. **灵活性高**：可以动态放入任意键值对，不需要预先定义字段。
2. **版本兼容性好**：新增字段不会影响旧代码，旧代码只是读不到新 key。
3. **系统原生支持**：AIDL 中无需额外声明，直接作为 `in`/`out`/`inout` 使用。

### Bundle 的劣势

1. **类型不安全**：编译期无法检查 key 是否正确，运行时 `getString("key")` 可能返回 null 或类型不匹配。
2. **可读性差**：调用方不知道 Bundle 里应该放什么字段，需要查文档。
3. **性能略低**：Bundle 内部使用 `ArrayMap`，比直接字段访问慢。

### 自定义 Parcelable 的优势

1. **类型安全**：字段是强类型的，编译期检查。
2. **可读性好**：`new WakeupInfo("你好", 45, 0.9f, ts)` 一目了然。
3. **性能高**：直接读写字段，无哈希查找开销。

### 自定义 Parcelable 的劣势

1. **版本兼容差**：新增字段需要修改 AIDL 和 Java 类，旧 Client 可能不认识新字段。
2. **实现繁琐**：需要写 `writeToParcel`、`CREATOR`、同名 `.aidl` 文件。

### 选择建议

| 场景 | 推荐方案 |
|------|----------|
| 配置项多且动态变化 | `Bundle` |
| 结构化数据、核心 API | 自定义 `Parcelable` |
| 内部模块通信、快速迭代 | `Bundle` |
| 跨团队/跨版本公共接口 | 自定义 `Parcelable` + 版本号字段 |

**`aiuiassistant2.0` 的映射**：

- `assets/subsystem/*.properties` 是静态配置，启动时读取到 `Bundle` 中传递给 Service。
- 核心识别结果（`RecognizeResult`、`WakeupInfo`）使用自定义 Parcelable，确保类型安全和性能。

---

## 5. 嵌套 Parcelable（选做参考答案）

```java
public class SessionContext implements Parcelable {
    private final String sessionId;
    private final SessionConfig config;
    private final List<RecognizeResult> results;

    protected SessionContext(Parcel in) {
        sessionId = in.readString();
        config = in.readParcelable(SessionConfig.class.getClassLoader());
        results = in.createTypedArrayList(RecognizeResult.CREATOR);
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(sessionId);
        dest.writeParcelable(config, flags);
        dest.writeTypedList(results);
    }

    // ... CREATOR
}
```

**关键注意点**：
- 读嵌套 Parcelable 时需要传入 `ClassLoader`：`in.readParcelable(SessionConfig.class.getClassLoader())`。
- 读 Parcelable 列表时用 `createTypedArrayList(CREATOR)`，不要用 `readArrayList()`（后者会丢失类型）。
- 写列表时用 `writeTypedList()` 配对。

---

## 常见错误分析

### 错误 A：`.aidl` 声明文件中写成了 `parcelable RecognizeResult;` 但包名路径不一致

**现象**：编译报错 `couldn't find import for class com.example.xxx.RecognizeResult`。

**纠正**：`.aidl` 文件的包声明和文件路径必须与 `.java` 文件一致。且 `.aidl` 文件必须在 `aidl/` 目录下，`.java` 文件在 `java/` 目录下。

### 错误 B：读 Parcelable 列表时用了 `readArrayList()`

**现象**：编译通过，运行时 `ClassCastException` 或字段为 null。

**纠正**：Parcelable 列表必须用 `createTypedArrayList(CREATOR)` 和 `writeTypedList()` 配对。

### 错误 C：`out` 参数在 Service 端假设传入值有效

**现象**：Service 中读取 `out` 参数的字段，得到 null 或默认值，逻辑异常。

**纠正**：`out` 参数在 Service 端收到的是空对象，必须自己初始化所有字段。如果业务需要传入值，改用 `inout`。
