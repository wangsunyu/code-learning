# day-89：AIDL 三层模式对照源码

## 学习目标

1. 理解 aiuiassistant2.0 中 AIDL 接口的"三层模式"：`lib_tts_aidl` / `lib_tts_base` / `lib_tts`。
2. 能在项目中找到这三层的实际文件，说明每层的作用和依赖关系。
3. 能画出三层模式的模块依赖图，并与 day-58 学过的 AIDL Stub/Proxy 生成代码对应起来。

## 前置知识

- day-58 AIDL 语法与接口定义：理解 `.aidl` 文件、Stub、Proxy 的生成（Week A1）
- day-59 Service 绑定与跨进程调用：理解 `bindService()` 和 AIDL 回调（Week A1）
- day-62 Gradle 多模块：理解模块间依赖、`api` vs `implementation`（Week A2）

## 项目文档导读

| 文档路径 | 内容摘要 |
|---------|---------|
| `analysis-docs/40-sdk/41-aidl-base-impl-pattern.md` | AIDL 三层模式：aidl 模块定义接口，base 模块提供基础实现，impl 模块提供业务实现 |

> 如果上述文档路径在项目中不存在，请以实际项目目录为准。核心知识点已在本文中完整呈现。

## 核心概念讲解

### 1. 什么是 AIDL 三层模式

在大型 Android 项目中，AIDL 接口的管理不能把所有代码放在一个模块里。aiuiassistant2.0 采用**三层模式**组织 AIDL 相关代码：

```
┌─────────────────────────────────────────────────────────────┐
│  Layer 1: lib_tts_aidl（接口定义层）                          │
│  ├── src/main/aidl/com/iflytek/tts/ITtsService.aidl         │
│  ├── src/main/aidl/com/iflytek/tts/ITtsCallback.aidl        │
│  └── build.gradle: 纯 AIDL 模块，无业务逻辑                   │
├─────────────────────────────────────────────────────────────┤
│  Layer 2: lib_tts_base（基础实现层）                          │
│  ├── src/main/java/.../BaseTtsService.java                  │
│  ├── src/main/java/.../TtsServiceStub.java                  │
│  └── build.gradle: implementation lib_tts_aidl              │
├─────────────────────────────────────────────────────────────┤
│  Layer 3: lib_tts（业务实现层）                               │
│  ├── src/main/java/.../TtsServiceImpl.java                  │
│  ├── src/main/java/.../TtsEngine.java                       │
│  └── build.gradle: implementation lib_tts_base              │
└─────────────────────────────────────────────────────────────┘
```

**设计意图**：
1. **接口与实现分离**：`lib_tts_aidl` 只定义契约，不依赖任何业务代码。
2. **基础实现复用**：`lib_tts_base` 提供通用的 Stub 实现、工具类，可被多个业务模块复用。
3. **业务实现隔离**：`lib_tts` 包含具体的 TTS 引擎调用、业务逻辑，修改时不影响接口定义。

---

### 2. 三层详解

#### 2.1 Layer 1: lib_tts_aidl（接口定义层）

这一层只包含 `.aidl` 文件和生成的接口，没有任何业务逻辑。

```aidl
// 源码位置: lib_tts_aidl/src/main/aidl/com/iflytek/tts/ITtsService.aidl
package com.iflytek.tts;

import com.iflytek.tts.ITtsCallback;

interface ITtsService {
    void startSpeaking(String text);
    void stopSpeaking();
    boolean isSpeaking();
    void registerCallback(ITtsCallback callback);
    void unregisterCallback(ITtsCallback callback);
}
```

```aidl
// 源码位置: lib_tts_aidl/src/main/aidl/com/iflytek/tts/ITtsCallback.aidl
package com.iflytek.tts;

interface ITtsCallback {
    oneway void onSpeakBegin();
    oneway void onSpeakCompleted();
    oneway void onSpeakError(int errorCode);
}
```

**build.gradle**：

```gradle
// 源码位置: lib_tts_aidl/build.gradle
plugins {
    id 'com.android.library'
}

android {
    namespace 'com.iflytek.tts.aidl'
    compileSdk 34
}

// 注意：这一层没有任何依赖，也不包含 Java 业务代码
```

**关键点**：
- 这一层是"契约层"，Client 和 Service 都依赖它。
- 修改 AIDL 接口后，所有依赖层都需要重新编译。
- 通常将这一层发布为独立的 AAR，供其他团队使用。

#### 2.2 Layer 2: lib_tts_base（基础实现层）

这一层提供 AIDL Stub 的基础实现、通用的工具类和常量定义。

```java
// 源码位置: lib_tts_base/src/main/java/com/iflytek/tts/base/TtsServiceStub.java
package com.iflytek.tts.base;

import com.iflytek.tts.ITtsService;
import com.iflytek.tts.ITtsCallback;
import android.os.RemoteCallbackList;
import android.os.RemoteException;
import android.util.Log;

/**
 * TTS Service 的 Stub 基础实现。
 * 提供回调管理、线程切换等通用逻辑。
 * 具体的 TTS 引擎调用由子类实现。
 */
public abstract class TtsServiceStub extends ITtsService.Stub {

    private static final String TAG = "TtsServiceStub";

    // RemoteCallbackList：线程安全的跨进程回调管理
    protected final RemoteCallbackList<ITtsCallback> callbacks = new RemoteCallbackList<>();

    @Override
    public void registerCallback(ITtsCallback callback) throws RemoteException {
        callbacks.register(callback);
        Log.d(TAG, "回调注册成功");
    }

    @Override
    public void unregisterCallback(ITtsCallback callback) throws RemoteException {
        callbacks.unregister(callback);
        Log.d(TAG, "回调注销成功");
    }

    /**
     * 通知所有注册的客户端：开始播报
     */
    protected void notifySpeakBegin() {
        int n = callbacks.beginBroadcast();
        for (int i = 0; i < n; i++) {
            try {
                callbacks.getBroadcastItem(i).onSpeakBegin();
            } catch (RemoteException e) {
                Log.e(TAG, "通知失败", e);
            }
        }
        callbacks.finishBroadcast();
    }

    /**
     * 通知所有注册的客户端：播报完成
     */
    protected void notifySpeakCompleted() {
        int n = callbacks.beginBroadcast();
        for (int i = 0; i < n; i++) {
            try {
                callbacks.getBroadcastItem(i).onSpeakCompleted();
            } catch (RemoteException e) {
                Log.e(TAG, "通知失败", e);
            }
        }
        callbacks.finishBroadcast();
    }

    /**
     * 子类必须实现：真正的开始播报逻辑
     */
    public abstract void doStartSpeaking(String text);

    /**
     * 子类必须实现：真正的停止播报逻辑
     */
    public abstract void doStopSpeaking();
}
```

**build.gradle**：

```gradle
// 源码位置: lib_tts_base/build.gradle
plugins {
    id 'com.android.library'
}

android {
    namespace 'com.iflytek.tts.base'
    compileSdk 34
}

dependencies {
    implementation project(':lib_tts_aidl')
}
```

**关键点**：
- `TtsServiceStub` 是抽象类，继承了 `ITtsService.Stub`。
- 它实现了"回调管理"等通用逻辑，但把"真正的 TTS 调用"留给子类。
- 这符合**模板方法模式**（day-69 学过）：骨架固定，步骤可变。

#### 2.3 Layer 3: lib_tts（业务实现层）

这一层包含具体的 TTS 引擎调用、业务逻辑、初始化代码。

```java
// 源码位置: lib_tts/src/main/java/com/iflytek/tts/TtsServiceImpl.java
package com.iflytek.tts;

import com.iflytek.tts.base.TtsServiceStub;
import android.os.RemoteException;
import android.util.Log;

/**
 * TTS Service 的真正实现。
 * 继承 TtsServiceStub，实现具体的 TTS 引擎调用。
 */
public class TtsServiceImpl extends TtsServiceStub {

    private static final String TAG = "TtsServiceImpl";
    private TtsEngine engine;

    public TtsServiceImpl() {
        // 初始化 TTS 引擎
        engine = new TtsEngine();
        engine.init();
    }

    @Override
    public void startSpeaking(String text) throws RemoteException {
        Log.d(TAG, "开始播报: " + text);

        // 通知客户端：开始播报
        notifySpeakBegin();

        // 调用 TTS 引擎
        engine.speak(text, new TtsEngine.Callback() {
            @Override
            public void onCompleted() {
                notifySpeakCompleted();
            }

            @Override
            public void onError(int code) {
                notifySpeakError(code);
            }
        });
    }

    @Override
    public void stopSpeaking() throws RemoteException {
        Log.d(TAG, "停止播报");
        engine.stop();
    }

    @Override
    public boolean isSpeaking() throws RemoteException {
        return engine.isSpeaking();
    }

    @Override
    public void doStartSpeaking(String text) {
        // 实际由 startSpeaking 调用，这里不需要额外实现
    }

    @Override
    public void doStopSpeaking() {
        // 实际由 stopSpeaking 调用，这里不需要额外实现
    }
}
```

```java
// 源码位置: lib_tts/src/main/java/com/iflytek/tts/TtsService.java
package com.iflytek.tts;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;

/**
 * TTS Service 的 Android 组件入口。
 */
public class TtsService extends Service {

    private final TtsServiceImpl impl = new TtsServiceImpl();

    @Override
    public IBinder onBind(Intent intent) {
        return impl;  // 返回 Stub 实现，供 Client 绑定
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        // 释放 TTS 引擎资源
    }
}
```

**build.gradle**：

```gradle
// 源码位置: lib_tts/build.gradle
plugins {
    id 'com.android.library'
}

android {
    namespace 'com.iflytek.tts'
    compileSdk 34
}

dependencies {
    implementation project(':lib_tts_base')
    // 可能还有其他依赖，如 TTS SDK、网络库等
}
```

**关键点**：
- `TtsServiceImpl` 是最终的业务实现，包含 TTS 引擎的初始化和调用。
- `TtsService` 是 Android 的 `Service` 组件，负责生命周期管理。
- Client 模块只需要依赖 `lib_tts_aidl`，不需要依赖 `lib_tts`（实现细节对 Client 隐藏）。

---

### 3. 模块依赖关系

```
┌─────────────────────────────────────────────┐
│  Client 模块（如 speechbusiness）              │
│  ├── 使用 ITtsService 接口调用 TTS            │
│  └── build.gradle: implementation lib_tts_aidl│
└──────────────────┬──────────────────────────┘
                   │ 依赖 AIDL 接口（契约）
                   ▼
┌─────────────────────────────────────────────┐
│  lib_tts_aidl                                │
│  ├── ITtsService.aidl                        │
│  ├── ITtsCallback.aidl                       │
│  └── 生成的 ITtsService.java（Stub + Proxy）  │
└──────────────────┬──────────────────────────┘
                   │ 被 base 层依赖
                   ▼
┌─────────────────────────────────────────────┐
│  lib_tts_base                                │
│  ├── TtsServiceStub（抽象 Stub 实现）         │
│  └── 通用工具类                               │
└──────────────────┬──────────────────────────┘
                   │ 被 impl 层依赖
                   ▼
┌─────────────────────────────────────────────┐
│  lib_tts（或 lib_tts_impl）                   │
│  ├── TtsServiceImpl（真正业务实现）            │
│  ├── TtsService（Android Service 组件）       │
│  └── TtsEngine（TTS 引擎封装）                │
└─────────────────────────────────────────────┘
```

**依赖方向**：
- Client → `lib_tts_aidl`（只需要接口）
- `lib_tts_base` → `lib_tts_aidl`（需要 Stub 基类）
- `lib_tts` → `lib_tts_base`（需要基础实现）

**注意**：Client 不直接依赖 `lib_tts`，这样 Client 模块的编译不会受 `lib_tts` 内部修改的影响。

---

### 4. 与 AIDL 生成代码的对应关系

day-58 学过，AIDL 编译后生成 `ITtsService.java`，包含：

```java
// 生成的代码（位于 lib_tts_aidl/build/generated/...）
public interface ITtsService extends android.os.IInterface {

    // ====== Layer 1: 接口定义 ======
    public void startSpeaking(String text) throws RemoteException;
    public void stopSpeaking() throws RemoteException;
    // ...

    // ====== Layer 2: Stub 基类 ======
    public static abstract class Stub extends android.os.Binder implements ITtsService {
        // asInterface, onTransact, Proxy...
    }
}
```

三层模式与生成代码的对应：

| 三层模式 | 对应生成代码 | 作用 |
|---------|------------|------|
| `lib_tts_aidl` | `ITtsService` 接口 + `Stub` 抽象类 | 定义契约，生成 Stub/Proxy |
| `lib_tts_base` | 继承 `ITtsService.Stub` 的抽象类 | 在生成代码基础上添加通用逻辑 |
| `lib_tts` | 继承 `TtsServiceStub` 的具体类 | 实现真正的业务逻辑 |

---

### 5. 与 iOS / 前端架构的对比

| 维度 | Android (AIDL 三层模式) | iOS (XPC / Framework) | Web (WebSocket / REST) |
|------|------------------------|----------------------|----------------------|
| 接口定义 | `.aidl` 文件（编译期生成 Java）| `.h` / Swift Protocol | OpenAPI / Protobuf |
| 接口模块 | 独立 `lib_tts_aidl` 模块 | Framework 中的 Public Headers | npm package（共享类型定义）|
| 基础实现 | `lib_tts_base` 抽象类 | Framework 中的 Base Class | 基础 SDK 包 |
| 业务实现 | `lib_tts` 具体类 | App 中的具体实现 | 业务服务实现 |
| 模块依赖 | Gradle `implementation` | CocoaPods / SPM `dependency` | npm `dependencies` |
| 跨进程通信 | AIDL / Binder | XPC / Mach messages | 无（通常单进程）|

**关键差异**：
- Android 的 AIDL 三层模式是大型系统项目的典型做法，强调"接口与实现分离"和"模块间最小依赖"。
- iOS 的 Framework 也有类似的层次结构（Public Headers / Private Implementation），但 XPC 的接口定义不像 AIDL 那样有独立的编译步骤。
- Web 通常用 npm 包共享接口定义（TypeScript 类型），但没有跨进程通信的复杂性。

---

## 完整代码示例

下面是一个**简化可运行**的 AIDL 三层模式模拟项目。由于 AIDL 需要 Android 编译环境，这里用 Java 接口模拟三层结构。

### 文件结构

```
examples/
├── AidlThreeLayerApp.java        # 主程序入口
├── aidl/
│   └── ITtsService.java          # 模拟 AIDL 接口（Layer 1）
├── base/
│   └── TtsServiceStub.java       # 基础 Stub 实现（Layer 2）
├── impl/
│   ├── TtsServiceImpl.java       # 业务实现（Layer 3）
│   └── TtsEngine.java            # TTS 引擎模拟
└── README.md
```

### 1. `aidl/ITtsService.java`

```java
package aidl;

/**
 * 模拟 AIDL 接口（Layer 1: 接口定义）。
 * 对应 aiuiassistant2.0 中的 ITtsService.aidl 生成的接口。
 */
public interface ITtsService {
    void startSpeaking(String text);
    void stopSpeaking();
    boolean isSpeaking();
}
```

### 2. `base/TtsServiceStub.java`

```java
package base;

import aidl.ITtsService;

/**
 * 模拟 Stub 基础实现（Layer 2: 基础实现）。
 * 对应 aiuiassistant2.0 中的 TtsServiceStub。
 */
public abstract class TtsServiceStub implements ITtsService {

    /**
     * 模板方法：定义播报的固定流程。
     */
    public final void speakWithLifecycle(String text) {
        onBeforeSpeak(text);
        doStartSpeaking(text);  // 抽象方法，子类实现
        onAfterSpeak(text);
    }

    protected void onBeforeSpeak(String text) {
        System.out.println("[TtsServiceStub] 播报前准备: " + text);
    }

    protected void onAfterSpeak(String text) {
        System.out.println("[TtsServiceStub] 播报后清理");
    }

    /**
     * 子类必须实现：真正的开始播报逻辑。
     */
    public abstract void doStartSpeaking(String text);
}
```

### 3. `impl/TtsEngine.java`

```java
package impl;

/**
 * 模拟 TTS 引擎。
 */
public class TtsEngine {

    public void init() {
        System.out.println("[TtsEngine] 引擎初始化完成");
    }

    public void speak(String text) {
        System.out.println("[TtsEngine] 引擎播报: " + text);
    }

    public void stop() {
        System.out.println("[TtsEngine] 引擎停止");
    }

    public boolean isSpeaking() {
        return false;  // 简化版
    }
}
```

### 4. `impl/TtsServiceImpl.java`

```java
package impl;

import base.TtsServiceStub;

/**
 * TTS Service 的真正实现（Layer 3: 业务实现）。
 * 对应 aiuiassistant2.0 中的 TtsServiceImpl。
 */
public class TtsServiceImpl extends TtsServiceStub {

    private final TtsEngine engine;

    public TtsServiceImpl() {
        this.engine = new TtsEngine();
        this.engine.init();
    }

    @Override
    public void startSpeaking(String text) {
        // 调用模板方法，复用 Stub 的生命周期管理
        speakWithLifecycle(text);
    }

    @Override
    public void doStartSpeaking(String text) {
        // 真正的业务逻辑：调用 TTS 引擎
        engine.speak(text);
    }

    @Override
    public void stopSpeaking() {
        engine.stop();
    }

    @Override
    public boolean isSpeaking() {
        return engine.isSpeaking();
    }
}
```

### 5. `AidlThreeLayerApp.java`

```java
import impl.TtsServiceImpl;
import aidl.ITtsService;

/**
 * 主程序：演示 AIDL 三层模式。
 *
 * 编译与运行：
 *   javac -d . AidlThreeLayerApp.java aidl/*.java base/*.java impl/*.java
 *   java AidlThreeLayerApp
 */
public class AidlThreeLayerApp {

    public static void main(String[] args) {
        System.out.println("=== AIDL 三层模式演示 ===\n");

        // Client 只依赖 ITtsService 接口（Layer 1）
        ITtsService ttsService = new TtsServiceImpl();

        System.out.println("--- 场景 1：开始播报 ---");
        ttsService.startSpeaking("正在为您导航去天安门");

        System.out.println("\n--- 场景 2：停止播报 ---");
        ttsService.stopSpeaking();

        System.out.println("\n=== 三层模式总结 ===");
        System.out.println("Layer 1 (aidl): 定义 ITtsService 接口");
        System.out.println("Layer 2 (base):  TtsServiceStub 提供模板方法和通用逻辑");
        System.out.println("Layer 3 (impl):  TtsServiceImpl 实现真正的 TTS 引擎调用");
        System.out.println("Client 只依赖 Layer 1，不感知 Layer 2/3 的存在");
    }
}
```

### 编译与运行

```bash
cd examples
javac -d . AidlThreeLayerApp.java aidl/*.java base/*.java impl/*.java
java AidlThreeLayerApp
```

**预期输出**：

```
=== AIDL 三层模式演示 ===

--- 场景 1：开始播报 ---
[TtsEngine] 引擎初始化完成
[TtsServiceStub] 播报前准备: 正在为您导航去天安门
[TtsEngine] 引擎播报: 正在为您导航去天安门
[TtsServiceStub] 播报后清理

--- 场景 2：停止播报 ---
[TtsEngine] 引擎停止

=== 三层模式总结 ===
Layer 1 (aidl): 定义 ITtsService 接口
Layer 2 (base):  TtsServiceStub 提供模板方法和通用逻辑
Layer 3 (impl):  TtsServiceImpl 实现真正的 TTS 引擎调用
Client 只依赖 Layer 1，不感知 Layer 2/3 的存在
```

---

## 常见错误

### 错误 1：Client 模块直接依赖了 lib_tts（实现层）

```gradle
// 错误：Client 依赖了实现层
dependencies {
    implementation project(':lib_tts')  // 错了！应该只依赖 aidl 层
}
```

**原因**：Client 只需要调用接口，不需要知道实现细节。直接依赖 `lib_tts` 会导致：
- Client 的编译时间增加（要编译 `lib_tts` 及其所有依赖）。
- `lib_tts` 的内部修改会影响 Client 的编译。
- 违反了"依赖倒置原则"。

**修正**：Client 只依赖 `lib_tts_aidl`。

```gradle
dependencies {
    implementation project(':lib_tts_aidl')
}
```

### 错误 2：在 lib_tts_aidl 中写了业务逻辑

```java
// 错误：在 aidl 层写了业务代码
public interface ITtsService {
    default void startSpeaking(String text) {
        // 业务逻辑不应该出现在接口层！
        TtsEngine.getInstance().speak(text);
    }
}
```

**原因**：`lib_tts_aidl` 的职责是"定义契约"，不应该包含任何业务逻辑。业务逻辑应该在 `lib_tts` 中实现。

**修正**：接口层只声明方法签名，不实现逻辑。

### 错误 3：lib_tts_base 中引入了 lib_tts 的依赖

```gradle
// 错误：base 层依赖了 impl 层
dependencies {
    implementation project(':lib_tts_base')
    implementation project(':lib_tts')  // 循环依赖！
}
```

**原因**：依赖方向必须是 `aidl -> base -> impl`，不能反向。如果 `lib_tts_base` 依赖了 `lib_tts`，会形成循环依赖，编译失败。

**修正**：`lib_tts_base` 只依赖 `lib_tts_aidl`。

---

## 今日作业

请完成 [exercises.md](./exercises.md) 中的练习题。
