# day-85：语音交互主流程（上）—— 唤醒 → 录音 → 识别

## 学习目标

1. 能完整描述 aiuiassistant2.0 语音交互的 6 个阶段，并画出前 3 个阶段的调用链时序图。
2. 理解 MVW（语音唤醒）、SR（语音识别）、VAD（语音活动检测）三个核心语音术语的含义和作用。
3. 能在项目源码中定位到 `SpeechStateMachine` 中处理 `onWakeup()`、`onStartRecording()`、`onResult()` 的具体实现类。

## 前置知识

- day-68 状态模式：理解 `ISpeechState` 接口 + 实现类的设计（Week A3）
- day-57 ~ day-59 AIDL/Binder：理解跨进程调用 SpeechService 的基本流程（Week A1）
- day-81 ~ day-82 App 启动链路：理解 SDK 初始化完成后，语音模块如何就绪（Week B1）

## 项目文档导读

| 文档路径 | 内容摘要 |
|---------|---------|
| `analysis-docs/20-callchains/21-voice-main-flow.md` | 6 阶段语音交互主流程：①唤醒 ②录音 ③识别 ④语义分发 ⑤业务处理 ⑥结果展示 |
| `analysis-docs/25-mvw-wakeup-mechanism.md` | MVW（Multi-Vocabulary Wakeup）唤醒机制：关键词唤醒、OneShot、全时唤醒 |
| `learn-docs/03-wakeup/` | 唤醒学习资料：唤醒词配置、阈值调优、误唤醒处理 |

> 如果上述文档路径在项目中不存在，请以实际项目目录为准。核心知识点已在本文中完整呈现。

## 核心概念讲解

### 1. 语音交互 6 阶段总览

aiuiassistant2.0 的语音交互不是"一句话说完立刻出结果"那么简单。从用户说出唤醒词，到屏幕上显示结果，中间经历了 6 个阶段：

```
用户说"你好，小助手"          用户说"导航去天安门"
        │                              │
        ▼                              ▼
   ┌─────────┐                   ┌─────────┐
   │ ① 唤醒   │ ──→ ② 录音 ──→ ③ 识别 │
   │ (MVW)   │                   │  (SR)   │
   └─────────┘                   └─────────┘
                                        │
                                        ▼
   ┌─────────┐                   ┌─────────┐
   │ ⑥ 展示   │ ←── ⑤ 业务处理 ←──│ ④ 语义分发│
   │ (UI/TTS)│                   │ (NLP)   │
   └─────────┘                   └─────────┘
```

**今天聚焦前 3 个阶段**：唤醒 → 录音 → 识别。

---

### 2. 阶段 ①：唤醒（Wakeup / MVW）

#### 2.1 什么是 MVW

**MVW**（Multi-Vocabulary Wakeup，多词汇唤醒）是科大讯飞语音引擎的能力，让设备在待机状态下持续监听麦克风，当检测到预设的唤醒词（如"你好，小助手"）时，触发唤醒事件。

唤醒的三种模式：

| 模式 | 说明 | 适用场景 |
|------|------|----------|
| 关键词唤醒 | 说出唤醒词后，等待用户下一条指令 | 车载主驾场景，减少误触发 |
| OneShot | 唤醒词 + 指令连在一起说，如"你好小助手导航去天安门" | 快速交互，减少等待 |
| 全时唤醒 | 无需唤醒词，直接说指令 | 特定场景（如电话接听） |

#### 2.2 唤醒的跨进程流程

```
+-------------------------------------------------------------+
|  App 进程 (com.iflytek.aiui.assistant)                     |
|  +-------------------+                                      |
|  | SpeechStateMachine│  ← 持有 ISpeechState currentState   |
|  | (状态机上下文)     │                                      |
|  +-------------------+                                      |
|           ▲                                                 |
|           │ onWakeup()                                      |
|  +-------------------+                                      |
|  | ISpeechStateListener.Stub │  ← AIDL 回调接口实现         |
|  +-------------------+                                      |
+-------------------------------------------------------------+
           ▲
           │ Binder IPC
           │
+-------------------------------------------------------------+
|  SpeechService 进程 (:speech)                               |
|  +-------------------+                                      |
|  | MVW 引擎          │  ← 持续监听麦克风                    |
|  | (底层 C++ 库)      │                                      |
|  +-------------------+                                      |
|           │                                                 |
|  +-------------------+                                      |
|  | ISpeechStateListener│  ← AIDL 回调，跨进程通知 App       |
|  | .Proxy             │                                      |
|  +-------------------+                                      |
+-------------------------------------------------------------+
```

#### 2.3 项目源码对照

```java
// 源码位置: speechbusiness/src/main/java/.../state/SpeechIdleState.java
public class SpeechIdleState implements ISpeechState {

    @Override
    public void onWakeup(SpeechContext ctx) {
        // 空闲态被唤醒 → 进入录音初始化态
        Log.d("SpeechIdleState", "收到唤醒事件，进入录音初始化");
        ctx.setState(new SpeechRecordingInitState());

        // 通知 HMI：显示"我在听"动画
        ctx.getHmiSdkBridge().sendMessage(HmiMsgType.WAKEUP_SUCCESS, null);
    }

    @Override
    public void onStartRecording(SpeechContext ctx) {
        // 空闲态点击麦克风按钮 → 直接进入录音态
        Log.d("SpeechIdleState", "收到手动开始录音事件");
        ctx.setState(new SpeechRecordingState());
    }
}
```

**关键点**：
- `SpeechIdleState` 是状态机的默认状态，等待唤醒或手动触发。
- 唤醒后不是直接进入录音，而是先进入 `SpeechRecordingInitState`（录音初始化态），做一些前置准备（如申请音频焦点、初始化录音参数）。
- `HmiSdkBridge` 是 Week B1 学过的门面类，负责向 HMI 发送状态消息。

---

### 3. 阶段 ②：录音（Recording）

#### 3.1 录音状态的两个子阶段

```
SpeechRecordingInitState（录音初始化）
        │
        │ 初始化完成
        ▼
SpeechRecordingState（正在录音）
        │
        │ 用户停止说话 / 点击停止 / VAD 检测到尾点
        ▼
   进入阶段 ③（识别）
```

#### 3.2 VAD（语音活动检测）

**VAD**（Voice Activity Detection）是语音引擎的核心能力，用于判断"用户什么时候开始说话"和"用户什么时候说完"。

| 事件 | 说明 | 项目中的处理 |
|------|------|-------------|
| VAD 起点（BOS） | 检测到用户开始说话 | 更新 UI：显示音量动画 |
| VAD 尾点（EOS） | 检测到用户停止说话 | 自动停止录音，进入识别 |
| VAD 超时 | 长时间没检测到语音 | 提示"没有听清"，回到空闲态 |

#### 3.3 项目源码对照

```java
// 源码位置: speechbusiness/src/main/java/.../state/SpeechRecordingInitState.java
public class SpeechRecordingInitState implements ISpeechState {

    @Override
    public void onEnter(SpeechContext ctx) {
        // 进入此状态时自动执行
        Log.d("SpeechRecordingInitState", "开始初始化录音...");

        // 1. 申请音频焦点（避免与音乐冲突）
        ctx.getAudioFocusManager().requestFocus();

        // 2. 通过 AIDL 调用 SpeechService 开始录音
        try {
            ctx.getSpeechService().startRecording(ctx.getSessionParams());
        } catch (RemoteException e) {
            Log.e("SpeechRecordingInitState", "启动录音失败", e);
            ctx.setState(new SpeechErrorState());
            return;
        }

        // 3. 初始化完成后，进入真正的录音态
        ctx.setState(new SpeechRecordingState());
    }

    @Override
    public void onWakeup(SpeechContext ctx) {
        // 初始化中再次收到唤醒，忽略或重置
        Log.w("SpeechRecordingInitState", "初始化中收到唤醒，忽略");
    }
}
```

```java
// 源码位置: speechbusiness/src/main/java/.../state/SpeechRecordingState.java
public class SpeechRecordingState implements ISpeechState {

    @Override
    public void onEnter(SpeechContext ctx) {
        Log.d("SpeechRecordingState", "进入录音状态，等待用户说话");
        ctx.getHmiSdkBridge().sendMessage(HmiMsgType.RECORDING_START, null);
    }

    @Override
    public void onStopRecording(SpeechContext ctx) {
        // 用户手动点击停止，或 VAD 检测到尾点
        Log.d("SpeechRecordingState", "录音停止，进入识别状态");

        try {
            ctx.getSpeechService().stopRecording();
        } catch (RemoteException e) {
            Log.e("SpeechRecordingState", "停止录音失败", e);
        }

        // 切换到识别状态
        ctx.setState(new SpeechRecognizingState());
    }

    @Override
    public void onVadBos(SpeechContext ctx) {
        // VAD 检测到起点（用户开始说话）
        Log.d("SpeechRecordingState", "VAD BOS：检测到用户开始说话");
        ctx.getHmiSdkBridge().sendMessage(HmiMsgType.VAD_BOS, null);
    }

    @Override
    public void onVadEos(SpeechContext ctx) {
        // VAD 检测到尾点（用户说完），自动停止录音
        Log.d("SpeechRecordingState", "VAD EOS：检测到用户说完，自动停止");
        onStopRecording(ctx);
    }

    @Override
    public void onError(SpeechContext ctx, int errorCode) {
        // 录音出错（如麦克风被占用）
        Log.e("SpeechRecordingState", "录音出错: " + errorCode);
        ctx.setState(new SpeechErrorState());
    }
}
```

**关键点**：
- `SpeechRecordingInitState` 负责"准备环境"，`SpeechRecordingState` 负责"采集音频"。
- VAD 的 BOS/EOS 事件由 SpeechService 通过 AIDL 回调通知 App 进程。
- 录音停止有两种触发方式：用户手动点击、VAD 自动检测尾点。

---

### 4. 阶段 ③：识别（SR / Speech Recognition）

#### 4.1 什么是 SR

**SR**（Speech Recognition，语音识别）是将采集到的音频波形转换为文本的过程。在 aiuiassistant2.0 中，识别由 SpeechService 进程中的语音引擎完成，识别结果通过 AIDL 回调返回。

识别分为两种模式：

| 模式 | 说明 | 项目中的应用 |
|------|------|-------------|
| 在线识别 | 音频上传到云端识别，准确率高 | 默认模式，需要网络 |
| 离线识别 | 本地引擎识别，无需网络 | 网络不可用时的降级方案 |

#### 4.2 识别结果的渐进返回

语音识别不是"等全部说完再一次性返回"，而是**边录边识别**，实时返回中间结果：

```
用户说："导航去天安门"

时间线：
t=0.5s  录音中 → 返回临时结果："导航"
t=1.0s  录音中 → 返回临时结果："导航去"
t=1.5s  录音中 → 返回临时结果："导航去天安"
t=2.0s  录音结束 → 返回最终结果："导航去天安门"
```

在项目中，临时结果用于 UI 实时展示（如字幕滚动），最终结果用于语义分发。

#### 4.3 项目源码对照

```java
// 源码位置: speechbusiness/src/main/java/.../state/SpeechRecognizingState.java
public class SpeechRecognizingState implements ISpeechState {

    @Override
    public void onEnter(SpeechContext ctx) {
        Log.d("SpeechRecognizingState", "进入识别状态，等待识别结果");
        ctx.getHmiSdkBridge().sendMessage(HmiMsgType.RECOGNIZING_START, null);
    }

    @Override
    public void onResult(SpeechContext ctx, RecognizeResult result) {
        // 收到识别结果（可能是临时结果或最终结果）
        Log.d("SpeechRecognizingState", "收到识别结果: " + result.getText()
                + ", 是否最终: " + result.isFinal());

        if (result.isFinal()) {
            // 最终结果 → 进入语义分发阶段
            Log.d("SpeechRecognizingState", "识别完成，进入语义分发");

            // 将识别文本放入 HandleBlackboard，供后续 Filter/Handler 使用
            ctx.getHandleBlackboard().putString("recognize_text", result.getText());

            // 切换到语义分发状态（day-86 详细讲解）
            ctx.setState(new SpeechDispatchingState());
        } else {
            // 临时结果 → 更新 UI 字幕
            ctx.getHmiSdkBridge().sendMessage(HmiMsgType.RECOGNIZING_TEMP_RESULT,
                    Collections.singletonMap("text", result.getText()));
        }
    }

    @Override
    public void onError(SpeechContext ctx, int errorCode) {
        // 识别失败（如网络超时、音频质量差）
        Log.e("SpeechRecognizingState", "识别出错: " + errorCode);
        ctx.getHandleBlackboard().putInt("error_code", errorCode);
        ctx.setState(new SpeechErrorState());
    }
}
```

**关键点**：
- `RecognizeResult.isFinal()` 区分临时结果和最终结果。
- 最终结果会被写入 `HandleBlackboard`（项目的内存数据黑板，day-86 详解）。
- 识别成功后进入 `SpeechDispatchingState`，开始语义分发。

---

### 5. 与 iOS / 前端架构的对比

| 维度 | Android (aiuiassistant2.0) | iOS (SiriKit / 自研语音) | Web (Web Speech API) |
|------|---------------------------|-------------------------|---------------------|
| 唤醒机制 | MVW 引擎（C++，独立进程） | CoreML / 自研唤醒模型 | 无原生唤醒，需手动点击 |
| 录音控制 | AudioRecord + VAD 引擎 | AVAudioEngine + VAD | MediaRecorder API |
| 识别模式 | 在线 + 离线双引擎 | 主要在线（Apple 服务器）| 在线（浏览器厂商服务器）|
| 状态管理 | ISpeechState 七态状态机 | 通常用 delegate 模式 | Promise / async-await |
| 跨进程通信 | AIDL / Binder IPC | XPC（进程间）| 无（单进程）|
| 实时字幕 | 渐进结果通过 AIDL 回调 | 通过 delegate 渐进回调 | onresult 事件渐进返回 |

**关键差异**：
- Android 车载项目通常把语音引擎放在独立进程（`:speech`），避免引擎崩溃拖垮主 App；iOS 由于系统限制，语音服务通常在同一进程或系统服务。
- Web Speech API 没有唤醒能力，必须用户主动触发（如点击按钮）。
- Android 的状态机设计比 iOS 的 delegate 模式更复杂，但更适合处理车载场景下的大量状态转换（打断、多轮、后台等）。

---

## 完整代码示例

下面是一个**命令行可运行**的简化版语音交互前 3 阶段模拟，对应 aiuiassistant2.0 的核心状态流转。

### 文件结构

```
examples/
├── VoiceFlowPart1.java           # 主程序入口
├── state/
│   ├── ISpeechState.java         # 状态接口
│   ├── SpeechIdleState.java      # 空闲态（等待唤醒）
│   ├── SpeechRecordingInitState.java  # 录音初始化态
│   ├── SpeechRecordingState.java # 录音态
│   └── SpeechRecognizingState.java    # 识别态
├── context/
│   └── SpeechContext.java        # 状态机上下文
└── README.md
```

### 1. `state/ISpeechState.java`

```java
package state;

import context.SpeechContext;

/**
 * 语音状态接口，对应 aiuiassistant2.0 中的 ISpeechState。
 */
public interface ISpeechState {
    /** 进入状态时调用 */
    void onEnter(SpeechContext ctx);

    /** 唤醒事件 */
    void onWakeup(SpeechContext ctx);

    /** 开始录音 */
    void onStartRecording(SpeechContext ctx);

    /** 停止录音 */
    void onStopRecording(SpeechContext ctx);

    /** 识别结果返回 */
    void onResult(SpeechContext ctx, String text, boolean isFinal);

    /** 错误事件 */
    void onError(SpeechContext ctx, String errorMsg);

    /** 状态名称 */
    String getStateName();
}
```

### 2. `context/SpeechContext.java`

```java
package context;

import state.ISpeechState;
import state.SpeechIdleState;

/**
 * 状态机上下文，对应 aiuiassistant2.0 中的 SpeechStateMachine。
 */
public class SpeechContext {
    private ISpeechState currentState;

    public SpeechContext() {
        this.currentState = new SpeechIdleState();
        currentState.onEnter(this);
    }

    public void setState(ISpeechState state) {
        System.out.println("[Context] 状态切换: " + currentState.getStateName()
                + " -> " + state.getStateName());
        this.currentState = state;
        state.onEnter(this);
    }

    public ISpeechState getCurrentState() {
        return currentState;
    }

    // --- 对外暴露的事件 ---
    public void wakeup() { currentState.onWakeup(this); }
    public void startRecording() { currentState.onStartRecording(this); }
    public void stopRecording() { currentState.onStopRecording(this); }
    public void result(String text, boolean isFinal) { currentState.onResult(this, text, isFinal); }
    public void error(String msg) { currentState.onError(this, msg); }
}
```

### 3. `state/SpeechIdleState.java`

```java
package state;

import context.SpeechContext;

/**
 * 空闲态：等待唤醒或手动触发。
 * 对应 aiuiassistant2.0 中的 SpeechIdleState。
 */
public class SpeechIdleState implements ISpeechState {

    @Override
    public void onEnter(SpeechContext ctx) {
        System.out.println("[IdleState] 进入空闲态，等待唤醒");
    }

    @Override
    public void onWakeup(SpeechContext ctx) {
        System.out.println("[IdleState] 收到唤醒事件 -> 进入录音初始化");
        ctx.setState(new SpeechRecordingInitState());
    }

    @Override
    public void onStartRecording(SpeechContext ctx) {
        System.out.println("[IdleState] 收到手动开始录音 -> 直接进入录音态");
        ctx.setState(new SpeechRecordingState());
    }

    @Override
    public void onStopRecording(SpeechContext ctx) {
        System.out.println("[IdleState] 警告：空闲态收到停止录音，忽略");
    }

    @Override
    public void onResult(SpeechContext ctx, String text, boolean isFinal) {
        System.out.println("[IdleState] 警告：空闲态收到识别结果，忽略");
    }

    @Override
    public void onError(SpeechContext ctx, String errorMsg) {
        System.out.println("[IdleState] 警告：空闲态收到错误，忽略");
    }

    @Override
    public String getStateName() { return "IDLE"; }
}
```

### 4. `state/SpeechRecordingInitState.java`

```java
package state;

import context.SpeechContext;

/**
 * 录音初始化态：准备录音环境。
 * 对应 aiuiassistant2.0 中的 SpeechRecordingInitState。
 */
public class SpeechRecordingInitState implements ISpeechState {

    @Override
    public void onEnter(SpeechContext ctx) {
        System.out.println("[RecordingInitState] 初始化录音参数...");
        // 模拟初始化耗时
        try { Thread.sleep(100); } catch (InterruptedException ignored) {}
        System.out.println("[RecordingInitState] 初始化完成 -> 进入录音态");
        ctx.setState(new SpeechRecordingState());
    }

    @Override
    public void onWakeup(SpeechContext ctx) {
        System.out.println("[RecordingInitState] 初始化中收到唤醒，忽略");
    }

    @Override
    public void onStartRecording(SpeechContext ctx) {
        System.out.println("[RecordingInitState] 已经在初始化中");
    }

    @Override
    public void onStopRecording(SpeechContext ctx) {
        System.out.println("[RecordingInitState] 初始化中收到停止，忽略");
    }

    @Override
    public void onResult(SpeechContext ctx, String text, boolean isFinal) {
        System.out.println("[RecordingInitState] 警告：初始化中收到结果，忽略");
    }

    @Override
    public void onError(SpeechContext ctx, String errorMsg) {
        System.out.println("[RecordingInitState] 初始化失败: " + errorMsg);
    }

    @Override
    public String getStateName() { return "RECORDING_INIT"; }
}
```

### 5. `state/SpeechRecordingState.java`

```java
package state;

import context.SpeechContext;

/**
 * 录音态：正在采集用户语音。
 * 对应 aiuiassistant2.0 中的 SpeechRecordingState。
 */
public class SpeechRecordingState implements ISpeechState {

    @Override
    public void onEnter(SpeechContext ctx) {
        System.out.println("[RecordingState] 开始录音，等待用户说话...");
    }

    @Override
    public void onWakeup(SpeechContext ctx) {
        System.out.println("[RecordingState] 录音中收到唤醒，忽略");
    }

    @Override
    public void onStartRecording(SpeechContext ctx) {
        System.out.println("[RecordingState] 已经在录音中");
    }

    @Override
    public void onStopRecording(SpeechContext ctx) {
        System.out.println("[RecordingState] 停止录音 -> 进入识别态");
        ctx.setState(new SpeechRecognizingState());
    }

    @Override
    public void onResult(SpeechContext ctx, String text, boolean isFinal) {
        System.out.println("[RecordingState] 警告：录音中收到结果，忽略");
    }

    @Override
    public void onError(SpeechContext ctx, String errorMsg) {
        System.out.println("[RecordingState] 录音出错: " + errorMsg);
    }

    @Override
    public String getStateName() { return "RECORDING"; }
}
```

### 6. `state/SpeechRecognizingState.java`

```java
package state;

import context.SpeechContext;

/**
 * 识别态：等待语音识别结果。
 * 对应 aiuiassistant2.0 中的 SpeechRecognizingState。
 */
public class SpeechRecognizingState implements ISpeechState {

    @Override
    public void onEnter(SpeechContext ctx) {
        System.out.println("[RecognizingState] 进入识别态，等待结果...");
    }

    @Override
    public void onWakeup(SpeechContext ctx) {
        System.out.println("[RecognizingState] 识别中收到唤醒，忽略");
    }

    @Override
    public void onStartRecording(SpeechContext ctx) {
        System.out.println("[RecognizingState] 识别中收到开始录音，忽略");
    }

    @Override
    public void onStopRecording(SpeechContext ctx) {
        System.out.println("[RecognizingState] 识别中收到停止录音，忽略");
    }

    @Override
    public void onResult(SpeechContext ctx, String text, boolean isFinal) {
        if (isFinal) {
            System.out.println("[RecognizingState] 收到最终结果: " + text);
            System.out.println("[RecognizingState] 识别完成 -> 进入语义分发（day-86 继续）");
            // 实际项目中：ctx.setState(new SpeechDispatchingState());
        } else {
            System.out.println("[RecognizingState] 收到临时结果: " + text);
        }
    }

    @Override
    public void onError(SpeechContext ctx, String errorMsg) {
        System.out.println("[RecognizingState] 识别出错: " + errorMsg);
    }

    @Override
    public String getStateName() { return "RECOGNIZING"; }
}
```

### 7. `VoiceFlowPart1.java`

```java
import context.SpeechContext;

/**
 * 主程序：模拟语音交互前 3 阶段。
 *
 * 编译与运行：
 *   javac -d . VoiceFlowPart1.java context/*.java state/*.java
 *   java VoiceFlowPart1
 */
public class VoiceFlowPart1 {

    public static void main(String[] args) {
        System.out.println("=== 场景 1：正常流程（唤醒 -> 录音 -> 识别） ===\n");
        SpeechContext ctx1 = new SpeechContext();
        ctx1.wakeup();                           // IDLE -> RECORDING_INIT -> RECORDING
        ctx1.stopRecording();                    // RECORDING -> RECOGNIZING
        ctx1.result("导航去天安门", false);       // 临时结果
        ctx1.result("导航去天安门", true);        // 最终结果

        System.out.println("\n=== 场景 2：手动点击麦克风（跳过唤醒） ===\n");
        SpeechContext ctx2 = new SpeechContext();
        ctx2.startRecording();                   // IDLE -> RECORDING
        ctx2.stopRecording();                    // RECORDING -> RECOGNIZING
        ctx2.result("播放周杰伦的歌", true);      // 最终结果

        System.out.println("\n=== 场景 3：OneShot 模式（唤醒词+指令一起说） ===\n");
        // OneShot 模式下，唤醒后立即开始录音，用户不松手继续说指令
        SpeechContext ctx3 = new SpeechContext();
        ctx3.wakeup();                           // 唤醒
        // 模拟 VAD 自动检测到尾点
        ctx3.stopRecording();
        ctx3.result("打开空调", true);
    }
}
```

### 编译与运行

```bash
cd examples
javac -d . VoiceFlowPart1.java context/*.java state/*.java
java VoiceFlowPart1
```

**预期输出**：

```
=== 场景 1：正常流程（唤醒 -> 录音 -> 识别） ===

[IdleState] 进入空闲态，等待唤醒
[IdleState] 收到唤醒事件 -> 进入录音初始化
[Context] 状态切换: IDLE -> RECORDING_INIT
[RecordingInitState] 初始化录音参数...
[RecordingInitState] 初始化完成 -> 进入录音态
[Context] 状态切换: RECORDING_INIT -> RECORDING
[RecordingState] 开始录音，等待用户说话...
[RecordingState] 停止录音 -> 进入识别态
[Context] 状态切换: RECORDING -> RECOGNIZING
[RecognizingState] 进入识别态，等待结果...
[RecognizingState] 收到临时结果: 导航去天安门
[RecognizingState] 收到最终结果: 导航去天安门
[RecognizingState] 识别完成 -> 进入语义分发（day-86 继续）

=== 场景 2：手动点击麦克风（跳过唤醒） ===
...
```

---

## 常见错误

### 错误 1：混淆唤醒后的状态流转顺序

```java
// 错误理解：唤醒后直接进录音态
ctx.setState(new SpeechRecordingState());  // 少了初始化步骤！
```

**原因**：aiuiassistant2.0 中唤醒后先进入 `SpeechRecordingInitState`，完成音频焦点申请、参数配置等准备工作后，才进入 `SpeechRecordingState`。直接跳过初始化可能导致录音参数错误。

**修正**：严格按照 `IDLE -> RECORDING_INIT -> RECORDING -> RECOGNIZING` 的顺序。

### 错误 2：在识别态收到临时结果时误当成最终结果处理

```java
// 错误：没有判断 isFinal，临时结果就进入语义分发
public void onResult(SpeechContext ctx, RecognizeResult result) {
    ctx.setState(new SpeechDispatchingState());  // 错了！临时结果不能分发
}
```

**原因**：临时结果（`isFinal=false`）是识别过程中的中间猜测，可能变化。如果基于临时结果做语义分发，会导致"用户还没说完就执行了错误指令"。

**修正**：必须判断 `result.isFinal()`，只有最终结果才进入语义分发。

### 错误 3：在 AIDL 回调中直接操作状态机，没有切到主线程

```java
// 错误：Binder 线程直接调用状态机
private ISpeechCallback.Stub callback = new ISpeechCallback.Stub() {
    @Override
    public void onResult(RecognizeResult result) {
        // 危险！这可能运行在 Binder 线程
        stateMachine.getCurrentState().onResult(stateMachine, result);
    }
};
```

**原因**：AIDL 回调运行在 Binder 线程池，而状态机通常需要在主线程操作（涉及 UI 更新、HandleBlackboard 的线程安全）。

**修正**：使用 Handler 将事件投递到主线程后再处理。

```java
@Override
public void onResult(RecognizeResult result) {
    mainHandler.post(() -> {
        stateMachine.getCurrentState().onResult(stateMachine, result);
    });
}
```

---

## 今日作业

请完成 [exercises.md](./exercises.md) 中的练习题。
