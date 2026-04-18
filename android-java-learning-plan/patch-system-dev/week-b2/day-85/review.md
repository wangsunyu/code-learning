# day-85 作业答案与评分标准

## 评分维度表

| 维度 | 权重 | 说明 |
|------|------|------|
| 源码定位准确性 | 25% | 5 个文件/方法路径正确，行号准确 |
| 时序图完整性 | 30% | 5+ 参与者、状态转换清晰、AIDL 边界明确 |
| VAD 超时代码修改 | 30% | 新增方法正确、状态流转正确、输出符合预期 |
| 代码规范 | 15% | 命名规范，有适当注释，无编译错误 |
| **总分** | **100 分** | 80 分及格，95 分优秀 |

---

## 参考答案：练习 1（源码定位）

以下路径基于 aiuiassistant2.0 的典型项目结构，实际路径可能因版本不同略有差异。

### 1. `SpeechIdleState` 类

```
典型路径：speechbusiness/src/main/java/com/iflytek/aiui/speech/state/SpeechIdleState.java
包名：com.iflytek.aiui.speech.state
```

### 2. `SpeechRecordingState` 类

```
典型路径：speechbusiness/src/main/java/com/iflytek/aiui/speech/state/SpeechRecordingState.java
包名：com.iflytek.aiui.speech.state
```

### 3. `ISpeechState` 接口

```
典型路径：speechbusiness/src/main/java/com/iflytek/aiui/speech/state/ISpeechState.java
包名：com.iflytek.aiui.speech.state
```

### 4. `onWakeup()` 实现

| 状态类 | 典型行为 |
|--------|---------|
| `SpeechIdleState.onWakeup()` | 切换到 `SpeechRecordingInitState` |
| `SpeechRecordingState.onWakeup()` | 忽略或打印警告（已在录音中） |
| `SpeechErrorState.onWakeup()` | 可能从错误恢复，重新进入初始化 |

### 5. `startRecording()` AIDL 定义

```
典型路径：speech-api/src/main/aidl/com/iflytek/speech/ISpeechInterface.aidl
或：speechservice/src/main/aidl/.../ISpeechService.aidl
```

**验证方法**：在 Android Studio 中使用 `Cmd+Shift+F`（Mac）或 `Ctrl+Shift+F`（Win/Linux）全局搜索类名。

---

## 参考答案：练习 2（时序图）

### 文字版时序图

```
User        SpeechService    ISpeechCallback    SpeechStateMachine    SpeechIdleState    SpeechRecordingInitState    SpeechRecordingState    SpeechRecognizingState    HmiSdkBridge
 |               |                  |                     |                    |                        |                        |                        |                  |
 | 说唤醒词      |                  |                     |                    |                        |                        |                        |                  |
 |-------------> |                  |                     |                    |                        |                        |                        |                  |
 |               | MVW 检测到唤醒   |                     |                    |                        |                        |                        |                  |
 |               |----------------->| onWakeup()          |                    |                        |                        |                        |                  |
 |               |                  |-------------------->| getCurrentState()  |                        |                        |                        |                  |
 |               |                  |                     |------------------->| onWakeup(ctx)          |                        |                        |                  |
 |               |                  |                     |                    | ctx.setState(new SpeechRecordingInitState())       |                        |                  |
 |               |                  |                     |                    |<-----------------------| onEnter(ctx)           |                        |                  |
 |               |                  |                     |                    |                        | 申请音频焦点            |                        |                  |
 |               |                  |                     |                    |                        | startRecording() [AIDL] |                        |                  |
 |               |<-------------------------------------------------------------|                       |                        |                  |
 |               | 开始录音         |                     |                    |                        |                        |                        |                  |
 |               |                  |                     |                    |                        | ctx.setState(new SpeechRecordingState())            |                  |
 |               |                  |                     |                    |                        |<---------------------->| onEnter(ctx)           |                  |
 |               |                  |                     |                    |                        |                        |                        | sendMessage(WAKEUP)|
 |               |                  |                     |                    |                        |                        |                        |----------------->|
 |               |                  |                     |                    |                        |                        |                        | sendMessage(RECORDING_START)|
 |               |                  |                     |                    |                        |                        |                        |----------------->|
 | 说指令        |                  |                     |                    |                        |                        |                        |                  |
 |-------------> |                  |                     |                    |                        |                        |                        |                  |
 |               | VAD EOS          |                     |                    |                        |                        |                        |                  |
 |               |----------------->| onStopRecording()   |                    |                        |                        |                        |                  |
 |               |                  |-------------------->| ...                |                        |                        | onStopRecording(ctx)   |                  |
 |               |                  |                     |                    |                        |                        | ctx.setState(new SpeechRecognizingState())        |
 |               |                  |                     |                    |                        |                        |<---------------------->| onEnter(ctx)       |
 |               | 识别中...        |                     |                    |                        |                        |                        |                  |
 |               |----------------->| onResult(temp)      |                    |                        |                        |                        |                  |
 |               |----------------->| onResult(final)     |                    |                        |                        |                        |                  |
 |               |                  |-------------------->| ...                |                        |                        |                        | onResult(ctx, text, true) |
 |               |                  |                     |                    |                        |                        |                        |                        | sendMessage(RECOGNIZING_TEMP_RESULT)|
 |               |                  |                     |                    |                        |                        |                        |                        |----------------->|
```

---

## 参考答案：练习 3（VAD 超时修改）

### 修改 `SpeechRecordingState.java`

```java
@Override
public void onVadTimeout(SpeechContext ctx) {
    System.out.println("[RecordingState] VAD 超时，用户未说话");
    ctx.setState(new SpeechIdleState());
}
```

### 修改 `ISpeechState.java`

```java
/** VAD 超时 */
void onVadTimeout(SpeechContext ctx);
```

### 在其他状态类中添加默认实现

```java
// SpeechIdleState、SpeechRecordingInitState、SpeechRecognizingState 中：
@Override
public void onVadTimeout(SpeechContext ctx) {
    System.out.println("[" + getStateName() + "] 忽略 VAD 超时");
}
```

### 修改 `VoiceFlowPart1.java`，新增场景

```java
System.out.println("\n=== 场景 4：VAD 超时 ===\n");
SpeechContext ctx4 = new SpeechContext();
ctx4.wakeup();                           // IDLE -> RECORDING_INIT -> RECORDING
ctx4.getCurrentState().onVadTimeout(ctx4); // RECORDING -> IDLE
System.out.println("最终状态: " + ctx4.getCurrentState().getStateName());
```

**注意**：`ctx4.getCurrentState()` 返回的是 `ISpeechState`，需要在 `SpeechContext` 中暴露一个调用当前状态 `onVadTimeout` 的方法，或者直接在主程序中通过状态对象调用。

更简洁的做法是在 `SpeechContext` 中新增：

```java
public void vadTimeout() { currentState.onVadTimeout(this); }
```

---

## 常见错误提醒

1. **源码定位时混淆 `SpeechRecordingInitState` 和 `SpeechRecordingState`**
   - 有些项目可能将两者合并为一个状态。如果找不到 `SpeechRecordingInitState`，说明项目中可能只有 `SpeechRecordingState`，初始化逻辑放在 `onEnter()` 中完成。

2. **时序图中遗漏 `HmiSdkBridge` 的消息**
   - 车载语音交互中，HMI 同步是重要环节。时序图必须包含至少 3 个 HMI 消息（唤醒成功、开始录音、识别临时结果）。

3. **VAD 超时后错误地进入 `SpeechErrorState`**
   - VAD 超时是"用户没说话"，不是系统错误。正确的处理是回到 `SpeechIdleState`，等待下一次唤醒。进入 `SpeechErrorState` 会展示错误 UI，给用户造成困扰。

4. **在 `SpeechRecordingState` 中直接 `new SpeechIdleState()` 但不调用 `ctx.setState()`**
   - 只创建对象不切换状态，后续事件仍被 `SpeechRecordingState` 处理。
