# day-87：ISpeechState 七态对比与状态转换图

## 学习目标

1. 能准确说出 aiuiassistant2.0 中 7 个 ISpeechState 实现类的名称和职责。
2. 理解 7 个状态与 24+ 交互状态（如录音中、识别中、TTS 播放中）的映射关系。
3. 能独立画出完整的状态转换图，标注每个转换的触发事件和条件。

## 前置知识

- day-68 状态模式：理解接口 + 实现类的经典结构（Week A3）
- day-85 ~ day-86 语音交互 6 阶段：理解唤醒 → 录音 → 识别 → 语义分发 → 业务处理 → 结果展示的完整流程（Week B2）
- day-69 模板方法模式：理解状态类中 onEnter() 等钩子方法的设计（Week A3）

## 项目文档导读

| 文档路径 | 内容摘要 |
|---------|---------|
| `analysis-docs/20-callchains/27-ispeechstate-impl-comparison.md` | 7 个 ISpeechState 实现类的详细对比：职责、触发事件、进入条件、退出条件 |
| `analysis-docs/20-callchains/22-state-and-handle-chain.md` | 状态机与 Filter/Handler 链的协作关系 |

> 如果上述文档路径在项目中不存在，请以实际项目目录为准。核心知识点已在本文中完整呈现。

## 核心概念讲解

### 1. ISpeechState 七态总览

aiuiassistant2.0 的语音状态机有 **7 个核心状态**（由 `ISpeechState` 的实现类表示），对应用户感知的 **24+ 交互状态**（由 UI 展示和内部子状态组成）。

#### 1.1 七态列表

| # | 状态类 | 职责 | 用户感知的状态 |
|---|--------|------|--------------|
| 1 | `SpeechIdleState` | 空闲态，等待唤醒或手动触发 | "待机中" |
| 2 | `SpeechRecordingInitState` | 录音初始化中 | "准备听" |
| 3 | `SpeechRecordingState` | 正在录音 | "我在听" |
| 4 | `SpeechContinueState` | 持续交互态（多轮对话） | "还有什么可以帮您？" |
| 5 | `SpeechBackgroundState` | 后台运行态 | "后台执行中"（无 UI） |
| 6 | `SpeechErrorState` | 错误态 | "出错了，请重试" |
| 7 | `SpeechCancelState` | 取消态 | "已取消" |

#### 1.2 为什么需要 7 个状态

车载语音场景比手机语音助手复杂得多：

- **多轮对话**：用户说"导航去天安门"，系统问"走高速还是国道？"，用户回答"高速"。这需要 `SpeechContinueState` 维持会话上下文。
- **后台执行**：用户说"打开空调"，指令执行后不需要展示结果，直接回到空闲态。但如果用户说"播放音乐"，音乐在后台播放，UI 可能回到空闲态，但音乐继续。这需要 `SpeechBackgroundState`。
- **打断与取消**：用户可以在任何阶段说"取消"或点击取消按钮，这需要 `SpeechCancelState` 做清理工作。

---

### 2. 七态详细对比

#### 2.1 SpeechIdleState（空闲态）

```java
// 源码位置: speechbusiness/src/main/java/.../state/SpeechIdleState.java
public class SpeechIdleState implements ISpeechState {

    @Override
    public void onEnter(SpeechContext ctx) {
        // 清空上次交互数据
        HandleBlackboard.clear();

        // 停止 TTS 播报（如果有）
        ctx.getSpeechService().stopTts();

        // 通知 HMI：隐藏语音交互 UI
        ctx.getHmiSdkBridge().sendMessage(HmiMsgType.HIDE_VOICE_UI, null);
    }

    @Override
    public void onWakeup(SpeechContext ctx) {
        // 被唤醒 → 进入录音初始化
        ctx.setState(new SpeechRecordingInitState());
    }

    @Override
    public void onStartRecording(SpeechContext ctx) {
        // 手动点击麦克风 → 跳过唤醒，直接录音
        ctx.setState(new SpeechRecordingState());
    }

    @Override
    public void onError(SpeechContext ctx, int errorCode) {
        // 空闲态不应该收到错误，忽略或记录异常
        Log.w("SpeechIdleState", "Unexpected error in idle: " + errorCode);
    }
}
```

**进入条件**：系统启动完成、上次交互结束、错误恢复后。
**退出条件**：收到唤醒事件、手动点击麦克风、收到后台任务完成通知。
**关键行为**：清空 HandleBlackboard、停止 TTS、隐藏 UI。

#### 2.2 SpeechRecordingInitState（录音初始化态）

```java
// 源码位置: speechbusiness/src/main/java/.../state/SpeechRecordingInitState.java
public class SpeechRecordingInitState implements ISpeechState {

    @Override
    public void onEnter(SpeechContext ctx) {
        // 申请音频焦点
        boolean focusGranted = ctx.getAudioFocusManager().requestFocus();
        if (!focusGranted) {
            Log.e("SpeechRecordingInitState", "音频焦点申请失败");
            ctx.setState(new SpeechErrorState());
            return;
        }

        // 初始化录音参数
        ctx.getSpeechService().initRecording(ctx.getSessionParams());

        // 初始化完成后自动进入录音态
        ctx.setState(new SpeechRecordingState());
    }

    @Override
    public void onWakeup(SpeechContext ctx) {
        // 初始化中再次收到唤醒，重置初始化流程
        Log.w("SpeechRecordingInitState", "初始化中收到唤醒，重置");
        onEnter(ctx);
    }
}
```

**进入条件**：从 `SpeechIdleState` 被唤醒或手动触发。
**退出条件**：初始化成功（自动进入录音态）、初始化失败（进入错误态）。
**关键行为**：申请音频焦点、初始化录音参数。

#### 2.3 SpeechRecordingState（录音态）

```java
// 源码位置: speechbusiness/src/main/java/.../state/SpeechRecordingState.java
public class SpeechRecordingState implements ISpeechState {

    @Override
    public void onEnter(SpeechContext ctx) {
        // 通知 HMI：显示"我在听"动画
        ctx.getHmiSdkBridge().sendMessage(HmiMsgType.SHOW_LISTENING, null);

        // 开始采集音频
        ctx.getSpeechService().startRecording();
    }

    @Override
    public void onStopRecording(SpeechContext ctx) {
        // 用户停止说话或点击停止 → 进入识别态
        ctx.getSpeechService().stopRecording();
        ctx.setState(new SpeechRecognizingState());
    }

    @Override
    public void onVadBos(SpeechContext ctx) {
        // 检测到用户开始说话
        ctx.getHmiSdkBridge().sendMessage(HmiMsgType.SHOW_SPEAKING, null);
    }

    @Override
    public void onVadEos(SpeechContext ctx) {
        // 检测到用户说完 → 自动停止录音
        onStopRecording(ctx);
    }

    @Override
    public void onError(SpeechContext ctx, int errorCode) {
        ctx.setState(new SpeechErrorState());
    }
}
```

**进入条件**：`SpeechRecordingInitState` 初始化完成。
**退出条件**：VAD 检测到尾点、用户手动停止、录音出错。
**关键行为**：显示"我在听"UI、采集音频、监听 VAD 事件。

#### 2.4 SpeechContinueState（持续交互态 / 多轮对话态）

```java
// 源码位置: speechbusiness/src/main/java/.../state/SpeechContinueState.java
public class SpeechContinueState implements ISpeechState {

    @Override
    public void onEnter(SpeechContext ctx) {
        // 多轮对话场景：系统问用户问题，等待用户回答
        String promptTts = HandleBlackboard.getString("prompt_tts");
        if (promptTts != null) {
            ctx.getSpeechService().startTts(promptTts);
        }

        // 通知 HMI：显示多轮对话 UI（如选项列表）
        ctx.getHmiSdkBridge().sendMessage(HmiMsgType.SHOW_CONTINUE_UI,
            HandleBlackboard.getObject("continue_ui_data"));
    }

    @Override
    public void onWakeup(SpeechContext ctx) {
        // 多轮对话中再次被唤醒 → 直接进入录音（不需要重新初始化）
        ctx.setState(new SpeechRecordingState());
    }

    @Override
    public void onStartRecording(SpeechContext ctx) {
        // 用户点击继续说话
        ctx.setState(new SpeechRecordingState());
    }

    @Override
    public void onResult(SpeechContext ctx, RecognizeResult result) {
        // 收到用户回答 → 继续语义分发
        HandleBlackboard.putString("recognize_text", result.getText());
        ctx.setState(new SpeechDispatchingState());
    }

    @Override
    public void onTimeout(SpeechContext ctx) {
        // 多轮对话超时（用户长时间不回答）
        Log.d("SpeechContinueState", "多轮对话超时，回到空闲态");
        ctx.setState(new SpeechIdleState());
    }
}
```

**进入条件**：业务处理阶段需要二次确认（如导航确认、联系人选择）。
**退出条件**：用户回答、用户取消、超时。
**关键行为**：播放提示 TTS、展示多轮对话 UI、维持会话上下文。

#### 2.5 SpeechBackgroundState（后台运行态）

```java
// 源码位置: speechbusiness/src/main/java/.../state/SpeechBackgroundState.java
public class SpeechBackgroundState implements ISpeechState {

    @Override
    public void onEnter(SpeechContext ctx) {
        // 后台任务执行中，UI 回到空闲态
        ctx.getHmiSdkBridge().sendMessage(HmiMsgType.HIDE_VOICE_UI, null);

        // 但状态机保持在后台态，直到任务完成
        String taskType = HandleBlackboard.getString("background_task");
        Log.d("SpeechBackgroundState", "后台任务执行中: " + taskType);
    }

    @Override
    public void onWakeup(SpeechContext ctx) {
        // 后台任务中收到唤醒 → 新交互打断旧任务
        Log.d("SpeechBackgroundState", "新交互打断后台任务");
        ctx.setState(new SpeechRecordingInitState());
    }

    @Override
    public void onTaskComplete(SpeechContext ctx) {
        // 后台任务完成 → 回到空闲态
        Log.d("SpeechBackgroundState", "后台任务完成");
        ctx.setState(new SpeechIdleState());
    }
}
```

**进入条件**：业务处理阶段判断不需要展示结果（如"打开空调"）。
**退出条件**：新交互开始、后台任务完成。
**关键行为**：隐藏语音 UI、维持后台任务运行。

#### 2.6 SpeechErrorState（错误态）

```java
// 源码位置: speechbusiness/src/main/java/.../state/SpeechErrorState.java
public class SpeechErrorState implements ISpeechState {

    @Override
    public void onEnter(SpeechContext ctx) {
        int errorCode = HandleBlackboard.getInt("error_code", -1);
        String errorMsg = resolveErrorMessage(errorCode);

        // 播放错误提示 TTS
        ctx.getSpeechService().startTts(errorMsg);

        // 通知 HMI：显示错误 UI
        ctx.getHmiSdkBridge().sendMessage(HmiMsgType.SHOW_ERROR,
            Collections.singletonMap("message", errorMsg));
    }

    @Override
    public void onWakeup(SpeechContext ctx) {
        // 错误态被唤醒 → 从错误恢复，重新开始
        ctx.setState(new SpeechRecordingInitState());
    }

    @Override
    public void onStartRecording(SpeechContext ctx) {
        // 用户点击重试
        ctx.setState(new SpeechRecordingInitState());
    }

    @Override
    public void onCancel(SpeechContext ctx) {
        // 用户点击取消
        ctx.setState(new SpeechIdleState());
    }

    private String resolveErrorMessage(int code) {
        switch (code) {
            case 1001: return "网络连接失败，请检查网络";
            case 1002: return "没有听清，请再说一遍";
            case 1003: return "麦克风被占用，请稍后再试";
            default: return "发生未知错误";
        }
    }
}
```

**进入条件**：录音失败、识别失败、语义理解失败、业务处理异常。
**退出条件**：用户唤醒、用户点击重试、用户点击取消。
**关键行为**：播放错误提示、展示错误 UI、等待用户操作。

#### 2.7 SpeechCancelState（取消态）

```java
// 源码位置: speechbusiness/src/main/java/.../state/SpeechCancelState.java
public class SpeechCancelState implements ISpeechState {

    @Override
    public void onEnter(SpeechContext ctx) {
        // 停止所有进行中的操作
        ctx.getSpeechService().stopRecording();
        ctx.getSpeechService().stopTts();
        ctx.getSpeechService().cancelNlp();

        // 释放音频焦点
        ctx.getAudioFocusManager().abandonFocus();

        // 通知 HMI：显示"已取消"
        ctx.getHmiSdkBridge().sendMessage(HmiMsgType.SHOW_CANCELLED, null);

        // 短暂展示后回到空闲态
        ctx.getMainHandler().postDelayed(() -> {
            ctx.setState(new SpeechIdleState());
        }, 500);
    }
}
```

**进入条件**：用户说"取消"、点击取消按钮、系统需要中断当前交互。
**退出条件**：清理完成后自动回到空闲态。
**关键行为**：停止所有操作、释放资源、展示取消提示。

---

### 3. 状态转换图

#### 3.1 完整状态转换图（文字版）

```
                              +------------------+
                              |   SpeechIdleState |
                              |     (空闲态)      |
                              +--------+---------+
                                       |
                    +------------------+------------------+
                    | wakeup()            | startRecording() |
                    | (语音唤醒)           | (手动点击)        |
                    v                     v
         +--------------------+   +-------------------+
         | SpeechRecordingInit |   | SpeechRecording   |
         |     State           |   |    State          |
         |   (录音初始化)       |   |   (直接录音)       |
         +--------+------------+   +--------+----------+
                  | initComplete()           |
                  v                          |
         +-------------------+               |
         | SpeechRecording    |<--------------+
         |     State          |
         |   (正在录音)        |
         +--------+-----------+
                  |
      +-----------+-----------+
      | stopRecording()        | onError()
      | (VAD尾点/手动停止)      | (录音出错)
      v                        v
+------------+          +-------------+
| SpeechRec- |          | SpeechError |
| ognizing   |          |    State    |
|  State     |          |  (错误态)    |
| (识别中)   |          +------+------+
+-----+------+                 |
      |                        | onWakeup() / onStartRecording()
      | onResult(final)        v
      v                 +----------------+
+------------+          | SpeechRecording|
| SpeechDis- |          |    InitState   |
| patching   |          |  (重试录音)     |
|   State    |          +----------------+
| (语义分发)  |
+-----+------+
      |
      | dispatchComplete()
      v
+------------+          +------------------+
| SpeechProc- |         | SpeechContinue   |
| essing      |         |    State         |
|   State     | needConfirm| (多轮对话)      |
| (业务处理)   +-------->+------------------+
+-----+------+          | onTimeout()
      |                 v
      | processComplete()   +-------------+
      +-------------------> | SpeechIdle  |
      |                     |   State     |
      | noUI needed         |  (超时回空闲) |
      v                     +-------------+
+------------+
| SpeechBack-|
| ground     |
|   State    |
| (后台运行)  |
+-----+------+
      | onTaskComplete()
      v
+------------+
| SpeechIdle |
|   State    |
+------------+

任意状态 ──onCancel()──> SpeechCancelState ──cleanup──> SpeechIdleState
```

#### 3.2 关键转换路径

| 路径 | 触发事件 | 场景 |
|------|---------|------|
| IDLE → RECORDING_INIT | wakeup() | 用户说唤醒词 |
| IDLE → RECORDING | startRecording() | 用户点击麦克风 |
| RECORDING_INIT → RECORDING | initComplete() | 初始化完成（自动） |
| RECORDING → RECOGNIZING | stopRecording() | VAD 尾点或手动停止 |
| RECORDING → ERROR | onError() | 麦克风被占用 |
| RECOGNIZING → DISPATCHING | onResult(final) | 识别完成 |
| DISPATCHING → PROCESSING | dispatchComplete() | 语义分发完成 |
| PROCESSING → CONTINUE | needConfirm() | 需要二次确认 |
| PROCESSING → BACKGROUND | noUI needed | 后台任务 |
| PROCESSING → IDLE | processComplete() | 直接展示结果 |
| CONTINUE → RECORDING | wakeup() / startRecording() | 用户回答 |
| CONTINUE → IDLE | onTimeout() | 多轮对话超时 |
| BACKGROUND → IDLE | onTaskComplete() | 后台任务完成 |
| ANY → CANCEL | onCancel() | 用户说取消 |
| ERROR → RECORDING_INIT | wakeup() / startRecording() | 从错误恢复 |
| ERROR → IDLE | onCancel() | 取消错误提示 |
| CANCEL → IDLE | cleanup() | 清理完成（自动） |

---

### 4. 24+ 交互状态与 7 核心状态的映射

用户感知的交互状态比 7 个核心状态更细粒度：

| 用户感知状态 | 核心状态 | 说明 |
|-------------|---------|------|
| "待机中" | IDLE | 默认状态 |
| "准备听" | RECORDING_INIT | 初始化中 |
| "我在听" | RECORDING | 等待用户说话 |
| "请说" | RECORDING + VAD BOS | 检测到用户开始说话 |
| "识别中" | RECOGNIZING | 等待识别结果 |
| "思考中" | DISPATCHING | 语义理解中 |
| "处理中" | PROCESSING | 业务处理中 |
| "还有什么可以帮您？" | CONTINUE | 多轮对话等待回答 |
| "后台执行中" | BACKGROUND | 无 UI，任务在后台 |
| "出错了" | ERROR | 展示错误提示 |
| "已取消" | CANCEL | 展示取消提示 |
| "TTS 播报中" | 任意状态 | TTS 是独立子系统，可与任何状态叠加 |

**设计要点**：
- 7 个核心状态是状态机的"骨架"，决定业务逻辑走向。
- 24+ 交互状态是"皮肤"，用于 UI 展示和日志追踪。
- 一个核心状态可以对应多个交互状态（如 RECORDING 对应"我在听"和"请说"）。

---

### 5. 与 iOS / 前端架构的对比

| 维度 | Android (aiuiassistant2.0) | iOS (SiriKit) | Web (Dialogflow) |
|------|---------------------------|---------------|-----------------|
| 状态数量 | 7 核心 + 24+ 交互 | SiriKit 内部状态不透明 | Session 状态由服务端管理 |
| 多轮对话 | SpeechContinueState | INIntent 参数补全 | Context 参数 |
| 错误处理 | SpeechErrorState + TTS 提示 | 系统默认错误提示 | Fallback intent |
| 取消机制 | SpeechCancelState 做资源清理 | 系统处理 | 客户端中断请求 |
| 后台任务 | SpeechBackgroundState | 后台执行由系统管理 | 服务端 Webhook |
| 状态可视化 | 通过 HmiSdkBridge 发送 24+ 状态 | 系统提供默认 UI | 完全自定义 |

**关键差异**：
- Android 车载项目需要显式管理 7 个核心状态，因为车载场景复杂（多轮、后台、打断）。
- iOS SiriKit 的状态管理由系统封装，开发者只需实现 Intent Handler。
- Web 的语义处理通常在服务端，客户端状态简单（ mainly loading / success / error）。

---

## 完整代码示例

下面是一个**命令行可运行**的简化版七态状态机，包含所有状态转换。

### 文件结构

```
examples/
├── SevenStateMachine.java        # 主程序入口
├── state/
│   ├── ISpeechState.java         # 状态接口
│   ├── SpeechIdleState.java      # 空闲态
│   ├── SpeechRecordingInitState.java  # 录音初始化态
│   ├── SpeechRecordingState.java # 录音态
│   ├── SpeechRecognizingState.java    # 识别态
│   ├── SpeechDispatchingState.java    # 语义分发态
│   ├── SpeechProcessingState.java     # 业务处理态
│   ├── SpeechContinueState.java       # 持续交互态
│   ├── SpeechBackgroundState.java     # 后台运行态
│   ├── SpeechErrorState.java          # 错误态
│   ├── SpeechCancelState.java         # 取消态
│   └── SpeechContext.java             # 状态机上下文
└── README.md
```

### 1. `state/ISpeechState.java`

```java
package state;

/**
 * 语音状态接口，对应 aiuiassistant2.0 中的 ISpeechState。
 */
public interface ISpeechState {
    void onEnter(SpeechContext ctx);
    void onWakeup(SpeechContext ctx);
    void onStartRecording(SpeechContext ctx);
    void onStopRecording(SpeechContext ctx);
    void onResult(SpeechContext ctx, String text, boolean isFinal);
    void onError(SpeechContext ctx, String errorMsg);
    void onCancel(SpeechContext ctx);
    void onTimeout(SpeechContext ctx);
    String getStateName();
}
```

### 2. `state/SpeechContext.java`

```java
package state;

/**
 * 状态机上下文，对应 aiuiassistant2.0 中的 SpeechStateMachine。
 */
public class SpeechContext {
    private ISpeechState currentState;
    private boolean needConfirm = false;  // 模拟是否需要二次确认
    private boolean noUI = false;         // 模拟是否不需要 UI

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

    public ISpeechState getCurrentState() { return currentState; }

    public void setNeedConfirm(boolean need) { this.needConfirm = need; }
    public boolean isNeedConfirm() { return needConfirm; }

    public void setNoUI(boolean noUI) { this.noUI = noUI; }
    public boolean isNoUI() { return noUI; }

    // --- 对外暴露的事件 ---
    public void wakeup() { currentState.onWakeup(this); }
    public void startRecording() { currentState.onStartRecording(this); }
    public void stopRecording() { currentState.onStopRecording(this); }
    public void result(String text, boolean isFinal) { currentState.onResult(this, text, isFinal); }
    public void error(String msg) { currentState.onError(this, msg); }
    public void cancel() { currentState.onCancel(this); }
    public void timeout() { currentState.onTimeout(this); }
}
```

### 3. `state/SpeechIdleState.java`

```java
package state;

public class SpeechIdleState implements ISpeechState {
    @Override
    public void onEnter(SpeechContext ctx) {
        System.out.println("[IdleState] 进入空闲态，等待唤醒");
    }

    @Override
    public void onWakeup(SpeechContext ctx) {
        System.out.println("[IdleState] 收到唤醒事件");
        ctx.setState(new SpeechRecordingInitState());
    }

    @Override
    public void onStartRecording(SpeechContext ctx) {
        System.out.println("[IdleState] 收到手动开始录音");
        ctx.setState(new SpeechRecordingState());
    }

    @Override
    public void onStopRecording(SpeechContext ctx) {
        System.out.println("[IdleState] 警告：空闲态收到停止录音，忽略");
    }

    @Override
    public void onResult(SpeechContext ctx, String text, boolean isFinal) {
        System.out.println("[IdleState] 警告：空闲态收到结果，忽略");
    }

    @Override
    public void onError(SpeechContext ctx, String errorMsg) {
        System.out.println("[IdleState] 警告：空闲态收到错误，忽略");
    }

    @Override
    public void onCancel(SpeechContext ctx) {
        System.out.println("[IdleState] 警告：空闲态收到取消，忽略");
    }

    @Override
    public void onTimeout(SpeechContext ctx) {
        System.out.println("[IdleState] 警告：空闲态收到超时，忽略");
    }

    @Override
    public String getStateName() { return "IDLE"; }
}
```

### 4. `state/SpeechRecordingInitState.java`

```java
package state;

public class SpeechRecordingInitState implements ISpeechState {
    @Override
    public void onEnter(SpeechContext ctx) {
        System.out.println("[RecordingInitState] 初始化录音...");
        try { Thread.sleep(100); } catch (InterruptedException ignored) {}
        System.out.println("[RecordingInitState] 初始化完成 -> 进入录音态");
        ctx.setState(new SpeechRecordingState());
    }

    @Override
    public void onWakeup(SpeechContext ctx) {
        System.out.println("[RecordingInitState] 初始化中收到唤醒，重置");
        onEnter(ctx);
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
        ctx.setState(new SpeechErrorState());
    }

    @Override
    public void onCancel(SpeechContext ctx) {
        System.out.println("[RecordingInitState] 收到取消");
        ctx.setState(new SpeechCancelState());
    }

    @Override
    public void onTimeout(SpeechContext ctx) {
        System.out.println("[RecordingInitState] 初始化超时");
        ctx.setState(new SpeechErrorState());
    }

    @Override
    public String getStateName() { return "RECORDING_INIT"; }
}
```

### 5. `state/SpeechRecordingState.java`

```java
package state;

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
        ctx.setState(new SpeechErrorState());
    }

    @Override
    public void onCancel(SpeechContext ctx) {
        System.out.println("[RecordingState] 收到取消");
        ctx.setState(new SpeechCancelState());
    }

    @Override
    public void onTimeout(SpeechContext ctx) {
        System.out.println("[RecordingState] 录音超时");
        ctx.setState(new SpeechErrorState());
    }

    @Override
    public String getStateName() { return "RECORDING"; }
}
```

### 6. `state/SpeechRecognizingState.java`

```java
package state;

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
            ctx.setState(new SpeechDispatchingState());
        } else {
            System.out.println("[RecognizingState] 收到临时结果: " + text);
        }
    }

    @Override
    public void onError(SpeechContext ctx, String errorMsg) {
        System.out.println("[RecognizingState] 识别出错: " + errorMsg);
        ctx.setState(new SpeechErrorState());
    }

    @Override
    public void onCancel(SpeechContext ctx) {
        System.out.println("[RecognizingState] 收到取消");
        ctx.setState(new SpeechCancelState());
    }

    @Override
    public void onTimeout(SpeechContext ctx) {
        System.out.println("[RecognizingState] 识别超时");
        ctx.setState(new SpeechErrorState());
    }

    @Override
    public String getStateName() { return "RECOGNIZING"; }
}
```

### 7. `state/SpeechDispatchingState.java`

```java
package state;

public class SpeechDispatchingState implements ISpeechState {
    @Override
    public void onEnter(SpeechContext ctx) {
        System.out.println("[DispatchingState] 语义分发中...");
        // 模拟语义分发耗时
        try { Thread.sleep(100); } catch (InterruptedException ignored) {}
        System.out.println("[DispatchingState] 语义分发完成 -> 进入业务处理态");
        ctx.setState(new SpeechProcessingState());
    }

    @Override
    public void onWakeup(SpeechContext ctx) {
        System.out.println("[DispatchingState] 分发中收到唤醒，忽略");
    }

    @Override
    public void onStartRecording(SpeechContext ctx) {
        System.out.println("[DispatchingState] 分发中收到开始录音，忽略");
    }

    @Override
    public void onStopRecording(SpeechContext ctx) {
        System.out.println("[DispatchingState] 分发中收到停止录音，忽略");
    }

    @Override
    public void onResult(SpeechContext ctx, String text, boolean isFinal) {
        System.out.println("[DispatchingState] 分发中收到结果，忽略");
    }

    @Override
    public void onError(SpeechContext ctx, String errorMsg) {
        System.out.println("[DispatchingState] 分发出错: " + errorMsg);
        ctx.setState(new SpeechErrorState());
    }

    @Override
    public void onCancel(SpeechContext ctx) {
        System.out.println("[DispatchingState] 收到取消");
        ctx.setState(new SpeechCancelState());
    }

    @Override
    public void onTimeout(SpeechContext ctx) {
        System.out.println("[DispatchingState] 分发超时");
        ctx.setState(new SpeechErrorState());
    }

    @Override
    public String getStateName() { return "DISPATCHING"; }
}
```

### 8. `state/SpeechProcessingState.java`

```java
package state;

public class SpeechProcessingState implements ISpeechState {
    @Override
    public void onEnter(SpeechContext ctx) {
        System.out.println("[ProcessingState] 业务处理中...");

        // 模拟业务处理逻辑
        if (ctx.isNeedConfirm()) {
            System.out.println("[ProcessingState] 需要二次确认 -> 进入持续交互态");
            ctx.setState(new SpeechContinueState());
        } else if (ctx.isNoUI()) {
            System.out.println("[ProcessingState] 不需要 UI -> 进入后台运行态");
            ctx.setState(new SpeechBackgroundState());
        } else {
            System.out.println("[ProcessingState] 处理完成 -> 回到空闲态");
            ctx.setState(new SpeechIdleState());
        }
    }

    @Override
    public void onWakeup(SpeechContext ctx) {
        System.out.println("[ProcessingState] 处理中收到唤醒，忽略");
    }

    @Override
    public void onStartRecording(SpeechContext ctx) {
        System.out.println("[ProcessingState] 处理中收到开始录音，忽略");
    }

    @Override
    public void onStopRecording(SpeechContext ctx) {
        System.out.println("[ProcessingState] 处理中收到停止录音，忽略");
    }

    @Override
    public void onResult(SpeechContext ctx, String text, boolean isFinal) {
        System.out.println("[ProcessingState] 处理中收到结果，忽略");
    }

    @Override
    public void onError(SpeechContext ctx, String errorMsg) {
        System.out.println("[ProcessingState] 处理出错: " + errorMsg);
        ctx.setState(new SpeechErrorState());
    }

    @Override
    public void onCancel(SpeechContext ctx) {
        System.out.println("[ProcessingState] 收到取消");
        ctx.setState(new SpeechCancelState());
    }

    @Override
    public void onTimeout(SpeechContext ctx) {
        System.out.println("[ProcessingState] 处理超时");
        ctx.setState(new SpeechErrorState());
    }

    @Override
    public String getStateName() { return "PROCESSING"; }
}
```

### 9. `state/SpeechContinueState.java`

```java
package state;

public class SpeechContinueState implements ISpeechState {
    @Override
    public void onEnter(SpeechContext ctx) {
        System.out.println("[ContinueState] 进入持续交互态，等待用户回答...");
    }

    @Override
    public void onWakeup(SpeechContext ctx) {
        System.out.println("[ContinueState] 收到唤醒 -> 进入录音态");
        ctx.setState(new SpeechRecordingState());
    }

    @Override
    public void onStartRecording(SpeechContext ctx) {
        System.out.println("[ContinueState] 收到开始录音 -> 进入录音态");
        ctx.setState(new SpeechRecordingState());
    }

    @Override
    public void onStopRecording(SpeechContext ctx) {
        System.out.println("[ContinueState] 收到停止录音 -> 进入识别态");
        ctx.setState(new SpeechRecognizingState());
    }

    @Override
    public void onResult(SpeechContext ctx, String text, boolean isFinal) {
        System.out.println("[ContinueState] 收到用户回答: " + text);
        ctx.setState(new SpeechDispatchingState());
    }

    @Override
    public void onError(SpeechContext ctx, String errorMsg) {
        System.out.println("[ContinueState] 出错: " + errorMsg);
        ctx.setState(new SpeechErrorState());
    }

    @Override
    public void onCancel(SpeechContext ctx) {
        System.out.println("[ContinueState] 收到取消");
        ctx.setState(new SpeechCancelState());
    }

    @Override
    public void onTimeout(SpeechContext ctx) {
        System.out.println("[ContinueState] 多轮对话超时 -> 回到空闲态");
        ctx.setState(new SpeechIdleState());
    }

    @Override
    public String getStateName() { return "CONTINUE"; }
}
```

### 10. `state/SpeechBackgroundState.java`

```java
package state;

public class SpeechBackgroundState implements ISpeechState {
    @Override
    public void onEnter(SpeechContext ctx) {
        System.out.println("[BackgroundState] 进入后台运行态，隐藏 UI");
        // 模拟后台任务完成后自动回到空闲态
        new Thread(() -> {
            try { Thread.sleep(500); } catch (InterruptedException ignored) {}
            System.out.println("[BackgroundState] 后台任务完成");
            ctx.setState(new SpeechIdleState());
        }).start();
    }

    @Override
    public void onWakeup(SpeechContext ctx) {
        System.out.println("[BackgroundState] 收到唤醒，打断后台任务 -> 进入录音初始化");
        ctx.setState(new SpeechRecordingInitState());
    }

    @Override
    public void onStartRecording(SpeechContext ctx) {
        System.out.println("[BackgroundState] 收到开始录音，打断后台任务");
        ctx.setState(new SpeechRecordingState());
    }

    @Override
    public void onStopRecording(SpeechContext ctx) {
        System.out.println("[BackgroundState] 忽略停止录音");
    }

    @Override
    public void onResult(SpeechContext ctx, String text, boolean isFinal) {
        System.out.println("[BackgroundState] 忽略结果");
    }

    @Override
    public void onError(SpeechContext ctx, String errorMsg) {
        System.out.println("[BackgroundState] 后台任务出错: " + errorMsg);
        ctx.setState(new SpeechErrorState());
    }

    @Override
    public void onCancel(SpeechContext ctx) {
        System.out.println("[BackgroundState] 收到取消");
        ctx.setState(new SpeechCancelState());
    }

    @Override
    public void onTimeout(SpeechContext ctx) {
        System.out.println("[BackgroundState] 后台任务超时");
        ctx.setState(new SpeechIdleState());
    }

    @Override
    public String getStateName() { return "BACKGROUND"; }
}
```

### 11. `state/SpeechErrorState.java`

```java
package state;

public class SpeechErrorState implements ISpeechState {
    @Override
    public void onEnter(SpeechContext ctx) {
        System.out.println("[ErrorState] 进入错误态，播放错误提示");
    }

    @Override
    public void onWakeup(SpeechContext ctx) {
        System.out.println("[ErrorState] 收到唤醒 -> 从错误恢复");
        ctx.setState(new SpeechRecordingInitState());
    }

    @Override
    public void onStartRecording(SpeechContext ctx) {
        System.out.println("[ErrorState] 收到开始录音 -> 从错误恢复");
        ctx.setState(new SpeechRecordingInitState());
    }

    @Override
    public void onStopRecording(SpeechContext ctx) {
        System.out.println("[ErrorState] 忽略停止录音");
    }

    @Override
    public void onResult(SpeechContext ctx, String text, boolean isFinal) {
        System.out.println("[ErrorState] 忽略结果");
    }

    @Override
    public void onError(SpeechContext ctx, String errorMsg) {
        System.out.println("[ErrorState] 再次出错: " + errorMsg);
    }

    @Override
    public void onCancel(SpeechContext ctx) {
        System.out.println("[ErrorState] 收到取消 -> 回到空闲态");
        ctx.setState(new SpeechIdleState());
    }

    @Override
    public void onTimeout(SpeechContext ctx) {
        System.out.println("[ErrorState] 错误态超时 -> 回到空闲态");
        ctx.setState(new SpeechIdleState());
    }

    @Override
    public String getStateName() { return "ERROR"; }
}
```

### 12. `state/SpeechCancelState.java`

```java
package state;

public class SpeechCancelState implements ISpeechState {
    @Override
    public void onEnter(SpeechContext ctx) {
        System.out.println("[CancelState] 进入取消态，清理资源...");
        // 模拟清理完成后回到空闲态
        try { Thread.sleep(200); } catch (InterruptedException ignored) {}
        System.out.println("[CancelState] 清理完成 -> 回到空闲态");
        ctx.setState(new SpeechIdleState());
    }

    @Override
    public void onWakeup(SpeechContext ctx) {
        System.out.println("[CancelState] 收到唤醒，忽略");
    }

    @Override
    public void onStartRecording(SpeechContext ctx) {
        System.out.println("[CancelState] 收到开始录音，忽略");
    }

    @Override
    public void onStopRecording(SpeechContext ctx) {
        System.out.println("[CancelState] 收到停止录音，忽略");
    }

    @Override
    public void onResult(SpeechContext ctx, String text, boolean isFinal) {
        System.out.println("[CancelState] 收到结果，忽略");
    }

    @Override
    public void onError(SpeechContext ctx, String errorMsg) {
        System.out.println("[CancelState] 收到错误，忽略");
    }

    @Override
    public void onCancel(SpeechContext ctx) {
        System.out.println("[CancelState] 再次收到取消，忽略");
    }

    @Override
    public void onTimeout(SpeechContext ctx) {
        System.out.println("[CancelState] 超时，忽略");
    }

    @Override
    public String getStateName() { return "CANCEL"; }
}
```

### 13. `SevenStateMachine.java`

```java
import state.SpeechContext;

/**
 * 主程序：演示七态状态机的完整转换。
 *
 * 编译与运行：
 *   javac -d . SevenStateMachine.java state/*.java
 *   java SevenStateMachine
 */
public class SevenStateMachine {

    public static void main(String[] args) {
        System.out.println("=== 场景 1：正常流程（唤醒 -> 录音 -> 识别 -> 空闲） ===\n");
        SpeechContext ctx1 = new SpeechContext();
        ctx1.wakeup();
        ctx1.stopRecording();
        ctx1.result("导航去天安门", true);

        System.out.println("\n=== 场景 2：多轮对话（需要二次确认） ===\n");
        SpeechContext ctx2 = new SpeechContext();
        ctx2.setNeedConfirm(true);  // 设置需要二次确认
        ctx2.wakeup();
        ctx2.stopRecording();
        ctx2.result("导航去天安门", true);  // 会进入 PROCESSING -> CONTINUE
        ctx2.result("高速", true);         // 用户回答 -> DISPATCHING -> PROCESSING -> IDLE

        System.out.println("\n=== 场景 3：后台任务（不需要 UI） ===\n");
        SpeechContext ctx3 = new SpeechContext();
        ctx3.setNoUI(true);  // 设置不需要 UI
        ctx3.wakeup();
        ctx3.stopRecording();
        ctx3.result("打开空调", true);  // 会进入 PROCESSING -> BACKGROUND -> IDLE

        System.out.println("\n=== 场景 4：录音中取消 ===\n");
        SpeechContext ctx4 = new SpeechContext();
        ctx4.wakeup();
        ctx4.cancel();  // RECORDING -> CANCEL -> IDLE

        System.out.println("\n=== 场景 5：录音中出错 ===\n");
        SpeechContext ctx5 = new SpeechContext();
        ctx5.wakeup();
        ctx5.error("麦克风被占用");  // RECORDING_INIT 或 RECORDING -> ERROR
    }
}
```

### 编译与运行

```bash
cd examples
javac -d . SevenStateMachine.java state/*.java
java SevenStateMachine
```

**预期输出**：

```
=== 场景 1：正常流程（唤醒 -> 录音 -> 识别 -> 空闲） ===

[IdleState] 进入空闲态，等待唤醒
[IdleState] 收到唤醒事件
[Context] 状态切换: IDLE -> RECORDING_INIT
[RecordingInitState] 初始化录音...
[RecordingInitState] 初始化完成 -> 进入录音态
[Context] 状态切换: RECORDING_INIT -> RECORDING
[RecordingState] 开始录音，等待用户说话...
[RecordingState] 停止录音 -> 进入识别态
[Context] 状态切换: RECORDING -> RECOGNIZING
[RecognizingState] 进入识别态，等待结果...
[RecognizingState] 收到最终结果: 导航去天安门
[Context] 状态切换: RECOGNIZING -> DISPATCHING
[DispatchingState] 语义分发中...
[DispatchingState] 语义分发完成 -> 进入业务处理态
[Context] 状态切换: DISPATCHING -> PROCESSING
[ProcessingState] 业务处理中...
[ProcessingState] 处理完成 -> 回到空闲态
[Context] 状态切换: PROCESSING -> IDLE
[IdleState] 进入空闲态，等待唤醒

=== 场景 2：多轮对话（需要二次确认） ===
...
```

---

## 常见错误

### 错误 1：混淆 SpeechRecordingInitState 和 SpeechRecordingState

```java
// 错误：唤醒后直接进入 RecordingState，跳过初始化
public void onWakeup(SpeechContext ctx) {
    ctx.setState(new SpeechRecordingState());  // 少了初始化步骤！
}
```

**原因**：初始化步骤包含申请音频焦点、配置录音参数等关键操作。跳过可能导致录音失败或与音乐冲突。

**修正**：严格按照 `IDLE -> RECORDING_INIT -> RECORDING` 的顺序。

### 错误 2：多轮对话中忘记维持上下文

```java
// 错误：多轮对话回到 IdleState，清空了上下文
public void onResult(SpeechContext ctx, String text, boolean isFinal) {
    ctx.setState(new SpeechIdleState());  // 错了！多轮对话需要保持上下文
}
```

**原因**：`SpeechContinueState` 的设计目的是维持会话上下文（如导航目的地）。如果直接回到 `IdleState`，`HandleBlackboard.clear()` 会清空所有数据，用户回答"高速"时系统不知道要去哪里。

**修正**：`SpeechContinueState` 收到用户回答后，应进入 `SpeechDispatchingState`，而不是 `SpeechIdleState`。

### 错误 3：在 SpeechCancelState 中清理资源不完整

```java
// 错误：只停止了录音，没有释放音频焦点
public void onEnter(SpeechContext ctx) {
    ctx.getSpeechService().stopRecording();
    // 忘记释放音频焦点！
    ctx.setState(new SpeechIdleState());
}
```

**原因**：取消操作需要释放所有资源，否则音频焦点一直被占用，下次唤醒时可能申请失败。

**修正**：`SpeechCancelState.onEnter()` 中必须调用 `stopRecording()`、`stopTts()`、`cancelNlp()`、`abandonFocus()` 等所有清理操作。

---

## 今日作业

请完成 [exercises.md](./exercises.md) 中的练习题。
