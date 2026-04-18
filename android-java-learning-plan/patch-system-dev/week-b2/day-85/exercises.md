# day-85 作业：语音交互主流程（上）

## 必做题

### 1. 在项目中定位关键源码（定位题）

在 `aiuiassistant2.0` 项目中找到以下类和方法，记录它们的完整路径：

1. `SpeechIdleState` 类（或项目中对应空闲态的实现类）。
2. `SpeechRecordingState` 类（或项目中对应录音态的实现类）。
3. `ISpeechState` 接口定义文件。
4. `onWakeup()` 方法的实现（至少找到 2 个不同状态类中的实现）。
5. `startRecording()` 的 AIDL 接口定义（在 SpeechService 的 AIDL 文件中）。

**验收标准**：
- [ ] 列出 5 个文件/方法的完整包路径（如 `com.iflytek.aiui.speech.state.SpeechIdleState`）。
- [ ] 对每个找到的文件，写出第 1 行有效代码所在的行号（或方法签名所在行号）。
- [ ] 截图或文字记录搜索结果。

---

### 2. 绘制唤醒 → 录音 → 识别的时序图（设计题）

使用任意工具（draw.io、PlantUML、纸笔拍照）绘制以下时序图：

**参与者**：
- `User`（用户）
- `SpeechStateMachine`（状态机）
- `SpeechIdleState` / `SpeechRecordingInitState` / `SpeechRecordingState` / `SpeechRecognizingState`
- `SpeechService`（AIDL 服务端，独立进程）
- `HmiSdkBridge`（HMI 通信门面）

**流程要求**：
1. 用户说出唤醒词。
2. `SpeechService` 通过 AIDL 回调通知 App。
3. 状态机从 `Idle` → `RecordingInit` → `Recording` → `Recognizing` 的完整流转。
4. `HmiSdkBridge` 在关键节点发送消息给 HMI（至少标注 3 个消息类型）。

**验收标准**：
- [ ] 时序图包含至少 5 个参与者。
- [ ] 状态转换的箭头标注了触发事件（如 `onWakeup()`、`onEnter()`）。
- [ ] 明确标出 AIDL 跨进程调用的边界（用虚线框或颜色区分）。

---

### 3. 修改示例代码，模拟 VAD 超时场景（实践题）

在 day-85 的示例代码基础上，做以下修改：

1. 在 `SpeechRecordingState` 中新增一个 `onVadTimeout(SpeechContext ctx)` 方法。
2. 当 VAD 超时时：
   - 打印 `"[RecordingState] VAD 超时，用户未说话"`。
   - 切换到 `SpeechIdleState`（而不是进入识别态）。
3. 在 `VoiceFlowPart1.java` 中新增一个场景：
   - 唤醒后进入录音态。
   - 模拟 VAD 超时（调用 `onVadTimeout`）。
   - 验证最终状态回到 `IDLE`。

**验收标准**：
- [ ] 运行新增场景，输出包含 `"VAD 超时"` 和 `"状态切换: RECORDING -> IDLE"`。
- [ ] `SpeechRecordingState` 的 `onVadTimeout` 方法有完整实现。
- [ ] 主程序新增场景的输出符合预期。

---

## 选做题

### 4. OneShot 模式流程分析（进阶）

OneShot 模式下，用户将唤醒词和指令连在一起说（如"你好小助手导航去天安门"）。

请分析并回答：

1. 在 aiuiassistant2.0 中，OneShot 模式和普通唤醒模式在状态流转上有什么区别？
2. `SpeechRecordingInitState` 的初始化耗时是否会导致 OneShot 模式下漏录前几个字？项目是如何解决的？
3. 如果 `SpeechRecordingInitState` 中申请音频焦点失败，OneShot 模式应该如何降级处理？

**提示**：
- 参考 `analysis-docs/25-mvw-wakeup-mechanism.md` 中关于 OneShot 的章节。
- 在项目中搜索 `oneshot` 或 `ONE_SHOT` 关键字。

**验收标准**：
- [ ] 回答不少于 200 字。
- [ ] 包含对项目源码中 OneShot 相关处理逻辑的分析。
