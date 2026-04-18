# day-60: AIDL 数据类型与定向标签、自定义 Parcelable

## 学习目标

1. 掌握 `in` / `out` / `inout` 三个定向标签的语义差异，能在 `aiuiassistant2.0` 的 AIDL 接口中正确选择标签。
2. 掌握自定义 `Parcelable` 的完整实现，能将复杂对象（如语音识别结果）跨进程传递。
3. 理解 `List<T>` 和 `Map<K,V>` 在 AIDL 中的限制，能处理泛型类型擦除问题。

## 前置知识

- day-58 的 AIDL 基本语法
- Java 泛型、集合基础
- `Parcelable` 接口的基本概念（已学基础）

## 核心概念讲解

### 1. 定向标签 in / out / inout

AIDL 中，非基本类型和非 `String`/`CharSequence` 的参数必须显式标注数据流向。

#### 1.1 语义定义

| 标签 | 数据流向 | 说明 |
|------|----------|------|
| `in` | Client → Service | 数据从调用方传入被调用方，被调用方的修改**不会**传回调用方 |
| `out` | Service → Client | 数据从被调用方传回调用方，调用方传入的初始值**被忽略** |
| `inout` | Client ↔ Service | 双向传递，被调用方基于传入值修改后，修改结果传回调用方 |

#### 1.2 内存行为图解

```
in 参数（只传进，不传出）
Client:  obj {a=1, b=2}  →  Parcel序列化  →  Service:  obj'{a=1, b=2}
                                                      修改 b=3
Client 的 obj 仍然是 {a=1, b=2}  ←  不返回  ←  Service 的修改不影响 Client

out 参数（只传出，忽略传入值）
Client:  obj {a=1, b=2}  →  传入值被忽略  →  Service:  收到空对象（或默认值）
                                                      设置 b=3
Client 的 obj 变成 {b=3}  ←  Parcel序列化返回  ←  Service

inout 参数（双向）
Client:  obj {a=1, b=2}  →  Parcel序列化  →  Service:  obj'{a=1, b=2}
                                                      修改 b=3
Client 的 obj 变成 {a=1, b=3}  ←  修改后返回  ←  Service
```

#### 1.3 代码示例

```aidl
// ITestService.aidl
interface ITestService {
    void modifyIn(in Bundle data);
    void modifyOut(out Bundle data);
    void modifyInOut(inout Bundle data);
}
```

```java
// Service 实现
@Override
public void modifyIn(Bundle data) {
    data.putString("key", "modified"); // Client 不会收到这个修改
}

@Override
public void modifyOut(Bundle data) {
    // data 传入时是空的（或只有默认构造的值）
    data.putString("key", "fromService"); // Client 会收到这个值
}

@Override
public void modifyInOut(Bundle data) {
    // data 包含 Client 传入的原始值
    String original = data.getString("key");
    data.putString("key", original + "+modified"); // Client 会收到修改后的值
}
```

#### 1.4 默认规则

- **基本类型**（`int`, `boolean` 等）和 **String / CharSequence**：只能作为 `in`（值传递，隐式）。
- **Parcelable 对象**：必须显式标注 `in` / `out` / `inout`。
- **AIDL 接口**：只能作为 `in`（传递的是 Binder 引用，不是对象拷贝）。
- **List / Map**：元素类型决定是否需要标注，集合本身作为 `in` / `out` / `inout`。

### 2. 自定义 Parcelable

#### 2.1 为什么需要 Parcelable

AIDL 默认不支持自定义 Java 类。要将自定义对象跨进程传递，必须实现 `Parcelable` 接口，告诉系统如何序列化和反序列化。

#### 2.2 实现步骤

**Step 1：创建 Java 类，实现 Parcelable**

```java
public class RecognizeResult implements Parcelable {
    private String text;
    private int confidence;
    private boolean isFinal;

    // 普通构造
    public RecognizeResult(String text, int confidence, boolean isFinal) {
        this.text = text;
        this.confidence = confidence;
        this.isFinal = isFinal;
    }

    // ====== Parcelable 实现 ======

    // 从 Parcel 中读取数据，重建对象
    protected RecognizeResult(Parcel in) {
        text = in.readString();
        confidence = in.readInt();
        isFinal = in.readByte() != 0;
    }

    // 将对象数据写入 Parcel
    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(text);
        dest.writeInt(confidence);
        dest.writeByte((byte) (isFinal ? 1 : 0));
    }

    @Override
    public int describeContents() {
        return 0; // 如果有文件描述符返回 CONTENTS_FILE_DESCRIPTOR
    }

    // CREATOR：Parcelable.Creator 接口的实现
    public static final Creator<RecognizeResult> CREATOR = new Creator<RecognizeResult>() {
        @Override
        public RecognizeResult createFromParcel(Parcel in) {
            return new RecognizeResult(in);
        }

        @Override
        public RecognizeResult[] newArray(int size) {
            return new RecognizeResult[size];
        }
    };

    // Getter
    public String getText() { return text; }
    public int getConfidence() { return confidence; }
    public boolean isFinal() { return isFinal; }
}
```

**Step 2：创建同名 AIDL 声明文件**

```aidl
// src/main/aidl/com/example/aidldemo/RecognizeResult.aidl
package com.example.aidldemo;

parcelable RecognizeResult;
```

> 注意：这个 `.aidl` 文件只声明 `parcelable` 类型，没有接口。它告诉 AIDL 编译器 `RecognizeResult` 是一个合法的跨进程类型。

**Step 3：在接口中使用**

```aidl
// ISpeechService.aidl
package com.example.aidldemo;

import com.example.aidldemo.RecognizeResult;

interface ISpeechService {
    RecognizeResult getLastResult();
    void submitResult(in RecognizeResult result);
}
```

#### 2.3 读写顺序必须一致

```java
// 写顺序
out.writeString(text);
out.writeInt(confidence);
out.writeByte((byte) (isFinal ? 1 : 0));

// 读顺序必须完全一致
this.text = in.readString();
this.confidence = in.readInt();
this.isFinal = in.readByte() != 0;
```

**顺序不一致会导致数据错乱或 `BadParcelableException`。**

#### 2.4 包含复杂类型的 Parcelable

```java
public class SessionConfig implements Parcelable {
    private String language;
    private List<String> keywords; // 列表
    private Bundle extras;          // Bundle

    protected SessionConfig(Parcel in) {
        language = in.readString();
        keywords = in.createStringArrayList(); // 读取 String List
        extras = in.readBundle(getClass().getClassLoader()); // 读取 Bundle
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(language);
        dest.writeStringList(keywords);
        dest.writeBundle(extras);
    }
    // ... CREATOR
}
```

### 3. List 和 Map 的使用

#### 3.1 支持类型

```aidl
interface IDataService {
    List<String> getStringList();
    void setStringList(in List<String> list);

    Map<String, String> getStringMap();
    void setStringMap(in Map<String, String> map);
}
```

**限制**：
- 元素必须是 AIDL 支持类型（基本类型、String、Parcelable、AIDL 接口）。
- 接收方实际收到的是 `ArrayList`（List）或 `HashMap`（Map），不是原始实现类。
- 不支持泛型通配符（`List<? extends Foo>` 不行）。

#### 3.2 Parcelable 列表

```aidl
import com.example.aidldemo.RecognizeResult;

interface IDataService {
    List<RecognizeResult> getResults();
    void setResults(in List<RecognizeResult> results);
}
```

### Swift/JS 对比

#### 定向标签 / 数据流向对比

| 概念 | Android (AIDL) | Swift (XPC) | JavaScript | 差异说明 |
|------|----------------|-------------|------------|----------|
| 参数方向 | `in` / `out` / `inout` | `inout`（Swift 原生） | 无（对象引用共享） | AIDL 显式声明跨进程拷贝方向；Swift `inout` 是同一进程内的引用传递 |
| 序列化行为 | `in` 只序列化传入，`out` 只序列化返回 | XPC 自动序列化 `Codable` | Structured Clone | AIDL 的定向标签让开发者精确控制性能；Swift/JS 自动全量序列化 |
| 对象修改回传 | `inout` 或返回值 | `inout` 参数 | 直接修改共享对象（Worker 中不行） | Android 跨进程必须通过 `inout` 或返回值回传；JS 同一进程直接改 |
| 性能优化 | `in` 避免回传拷贝 | 无对等优化 | 无 | AIDL 的 `in` 是性能优化点：大数据对象只传进不传出，减少一次序列化 |

#### 自定义序列化对比

| 概念 | Android (Parcelable) | Swift (Codable / NSSecureCoding) | JavaScript | 差异说明 |
|------|----------------------|----------------------------------|------------|----------|
| 接口名 | `Parcelable` | `Codable` / `NSSecureCoding` | 无（原生对象直接传） | Android 必须显式实现；Swift `Codable` 可自动生成 |
| 代码生成 | 手动实现 `writeToParcel` / `CREATOR` | `Codable` 编译器生成 | 无 | Android 最繁琐；Swift 最简洁 |
| 声明文件 | 需要同名 `.aidl` 声明文件 | 无需额外声明 | 无需额外声明 | Android 需要显式声明让 AIDL 编译器识别 |
| 读写顺序 | 必须严格一致 | `Codable` 自动处理键值 | 自动处理 | Android 手动维护顺序，容易出错 |
| 类型安全 | 运行时（顺序错则崩溃） | 编译期（`Codable`） | 运行时 | Swift `Codable` 类型安全最好 |
| 嵌套对象 | 手动处理 `ClassLoader` | 自动递归 | 自动递归 | Android 读 Bundle/Parcelable 需显式传 ClassLoader |

### 设计意图

**为什么 AIDL 要强制标注 `in` / `out` / `inout`，而不是像 Java RMI 那样全部 `inout`？**

1. **性能优化**：跨进程序列化是昂贵操作。`in` 标签告诉系统"不需要把修改传回来"，避免不必要的反向序列化。对于大数据对象（如音频字节数组），这能显著减少 IPC 开销。
2. **明确契约**：开发者必须显式思考数据的流向，减少"修改了对象但对方没收到"的隐蔽 Bug。
3. **安全边界**：`out` 参数确保服务端不会误读客户端的敏感数据（传入值被忽略），`in` 参数确保客户端不会意外暴露内部状态给服务端修改。

**`aiuiassistant2.0` 中的实践**：

- 音频数据（`byte[]`）作为 `in` 传入识别引擎，引擎不修改音频，只返回文本结果。
- 配置对象（`SessionConfig`）作为 `inout`，客户端传入默认配置，服务端根据实际能力修改后回传（如最终生效的采样率）。
- 识别结果列表（`List<RecognizeResult>`）作为 `out` 从 Service 返回给 Client。

## 完整代码示例

### 示例 1：定向标签对比实验

#### AIDL 接口

```aidl
// IDirectTest.aidl
package com.example.aidldemo;

import android.os.Bundle;

interface IDirectTest {
    void testIn(in Bundle data);
    void testOut(out Bundle data);
    void testInOut(inout Bundle data);
}
```

#### Service 实现

```java
public class DirectTestService extends Service {
    private final IDirectTest.Stub binder = new IDirectTest.Stub() {
        @Override
        public void testIn(Bundle data) {
            Log.d("DirectTest", "testIn received: " + data.getString("key"));
            data.putString("key", "modifiedByService");
            // Client 不会收到这个修改
        }

        @Override
        public void testOut(Bundle data) {
            Log.d("DirectTest", "testOut received: " + data.getString("key"));
            // data 传入时 key 可能是 null，因为 out 忽略传入值
            data.putString("key", "setByService");
        }

        @Override
        public void testInOut(Bundle data) {
            Log.d("DirectTest", "testInOut received: " + data.getString("key"));
            data.putString("key", data.getString("key") + "+modified");
        }
    };

    @Override
    public IBinder onBind(Intent intent) { return binder; }
}
```

#### Client 测试

```java
public class MainActivity extends Activity {
    private IDirectTest service;
    private TextView tvLog;

    private void testIn() throws RemoteException {
        Bundle data = new Bundle();
        data.putString("key", "original");
        service.testIn(data);
        tvLog.setText("testIn 后: " + data.getString("key")); // 仍然是 "original"
    }

    private void testOut() throws RemoteException {
        Bundle data = new Bundle();
        data.putString("key", "original");
        service.testOut(data);
        tvLog.setText("testOut 后: " + data.getString("key")); // "setByService"
    }

    private void testInOut() throws RemoteException {
        Bundle data = new Bundle();
        data.putString("key", "original");
        service.testInOut(data);
        tvLog.setText("testInOut 后: " + data.getString("key")); // "original+modified"
    }
}
```

### 示例 2：完整的自定义 Parcelable 项目

#### 项目结构

```
parcelable-demo/
├── build.gradle
├── src/main/
│   ├── AndroidManifest.xml
│   ├── aidl/com/example/parcelabledemo/
│   │   ├── IResultService.aidl
│   │   └── RecognizeResult.aidl
│   └── java/com/example/parcelabledemo/
│       ├── MainActivity.java
│       ├── ResultService.java
│       └── RecognizeResult.java
```

#### RecognizeResult.java

```java
package com.example.parcelabledemo;

import android.os.Parcel;
import android.os.Parcelable;

public class RecognizeResult implements Parcelable {
    private final String text;
    private final int confidence;
    private final boolean isFinal;

    public RecognizeResult(String text, int confidence, boolean isFinal) {
        this.text = text;
        this.confidence = confidence;
        this.isFinal = isFinal;
    }

    protected RecognizeResult(Parcel in) {
        text = in.readString();
        confidence = in.readInt();
        isFinal = in.readByte() != 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(text);
        dest.writeInt(confidence);
        dest.writeByte((byte) (isFinal ? 1 : 0));
    }

    @Override
    public int describeContents() {
        return 0;
    }

    public static final Creator<RecognizeResult> CREATOR = new Creator<RecognizeResult>() {
        @Override
        public RecognizeResult createFromParcel(Parcel in) {
            return new RecognizeResult(in);
        }

        @Override
        public RecognizeResult[] newArray(int size) {
            return new RecognizeResult[size];
        }
    };

    public String getText() { return text; }
    public int getConfidence() { return confidence; }
    public boolean isFinal() { return isFinal; }

    @Override
    public String toString() {
        return "RecognizeResult{text='" + text + "', confidence=" + confidence + ", isFinal=" + isFinal + "}";
    }
}
```

#### RecognizeResult.aidl

```aidl
package com.example.parcelabledemo;

parcelable RecognizeResult;
```

#### IResultService.aidl

```aidl
package com.example.parcelabledemo;

import com.example.parcelabledemo.RecognizeResult;

interface IResultService {
    RecognizeResult recognize(in String audioPath);
    List<RecognizeResult> getHistory();
}
```

#### ResultService.java

```java
package com.example.parcelabledemo;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;
import android.os.RemoteException;

import java.util.ArrayList;
import java.util.List;

public class ResultService extends Service {
    private final List<RecognizeResult> history = new ArrayList<>();

    private final IResultService.Stub binder = new IResultService.Stub() {
        @Override
        public RecognizeResult recognize(String audioPath) throws RemoteException {
            // 模拟识别
            RecognizeResult result = new RecognizeResult(
                    "识别结果：" + audioPath,
                    95,
                    true
            );
            history.add(result);
            return result;
        }

        @Override
        public List<RecognizeResult> getHistory() throws RemoteException {
            return new ArrayList<>(history); // 返回拷贝
        }
    };

    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }
}
```

#### MainActivity.java

```java
package com.example.parcelabledemo;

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

import java.util.List;

public class MainActivity extends Activity {
    private IResultService service;
    private boolean bound = false;
    private TextView tvLog;

    private ServiceConnection connection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            MainActivity.this.service = IResultService.Stub.asInterface(service);
            bound = true;
        }
        @Override
        public void onServiceDisconnected(ComponentName name) {
            service = null;
            bound = false;
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(40, 40, 40, 40);

        tvLog = new TextView(this);
        tvLog.setText("未连接");

        Button btnBind = new Button(this);
        btnBind.setText("绑定");
        btnBind.setOnClickListener(v -> {
            Intent intent = new Intent(this, ResultService.class);
            bindService(intent, connection, Context.BIND_AUTO_CREATE);
            tvLog.setText("已绑定");
        });

        Button btnRecognize = new Button(this);
        btnRecognize.setText("识别");
        btnRecognize.setOnClickListener(v -> {
            if (bound) {
                try {
                    RecognizeResult result = service.recognize("/sdcard/test.pcm");
                    tvLog.setText(result.toString());
                } catch (RemoteException e) {
                    tvLog.setText("错误：" + e.getMessage());
                }
            }
        });

        Button btnHistory = new Button(this);
        btnHistory.setText("历史记录");
        btnHistory.setOnClickListener(v -> {
            if (bound) {
                try {
                    List<RecognizeResult> list = service.getHistory();
                    tvLog.setText("历史：" + list.size() + " 条");
                } catch (RemoteException e) {
                    tvLog.setText("错误：" + e.getMessage());
                }
            }
        });

        layout.addView(tvLog);
        layout.addView(btnBind);
        layout.addView(btnRecognize);
        layout.addView(btnHistory);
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

#### AndroidManifest.xml

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    package="com.example.parcelabledemo">

    <application android:label="ParcelableDemo">
        <activity android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>

        <service android:name=".ResultService"
            android:process=":remote"
            android:exported="false" />
    </application>
</manifest>
```

## 常见错误

### 错误 1：Parcelable 读写顺序不一致

```java
// WRONG: 写和读的顺序不一致
@Override
public void writeToParcel(Parcel dest, int flags) {
    dest.writeString(text);
    dest.writeInt(confidence);
    dest.writeByte((byte) (isFinal ? 1 : 0));
}

protected MyClass(Parcel in) {
    confidence = in.readInt();   // 错误！先读 int，但实际先写的是 String
    text = in.readString();
    // ...
}
```

**现象**：数据错乱，或 `BadParcelableException`。

**修正**：严格保持 `writeToParcel` 和构造方法中的读写顺序一致。

### 错误 2：忘记创建 `.aidl` 声明文件

```
WRONG: 只在 java 目录下创建了 RecognizeResult.java
CORRECT: 还需要在 aidl 目录下创建 RecognizeResult.aidl，内容为 parcelable RecognizeResult;
```

**现象**：编译 AIDL 接口时报错 `unknown type RecognizeResult`。

**修正**：每个自定义 Parcelable 都需要同名 `.aidl` 声明文件。

### 错误 3：对基本类型使用 `inout`

```aidl
// WRONG: 基本类型不能用 inout
void setValue(inout int value);

// CORRECT: 基本类型只能 in（值传递）
void setValue(int value);
int getValue();
```

**现象**：编译报错 `inout is not supported for primitive types`。

**修正**：基本类型和 String 只能作为 `in`（隐式），如果需要双向传递，用返回值或封装成 Parcelable。

## 今日作业

请完成 [exercises.md](./exercises.md) 中的题目。
