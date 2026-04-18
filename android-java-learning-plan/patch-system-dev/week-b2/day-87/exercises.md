# day-87 作业：ISpeechState 七态对比与状态转换图

## 必做题

### 1. 绘制完整的状态转换图（设计题）

使用任意工具（draw.io、PlantUML、纸笔拍照）绘制 aiuiassistant2.0 的七态状态转换图。

**要求**：
1. 包含全部 7 个核心状态：`IDLE`、`RECORDING_INIT`、`RECORDING`、`RECOGNIZING`、`DISPATCHING`、`PROCESSING`、`CONTINUE`、`BACKGROUND`、`ERROR`、`CANCEL`。
2. 用箭头标注状态转换的触发事件（如 `wakeup()`、`onResult(final)`、`onCancel()`）。
3. 用不同颜色或线型区分：
   - 正常流程（实线）
   - 错误/异常流程（虚线）
   - 用户主动操作（粗线）
4. 标注每个状态的"进入条件"和"退出条件"。

**验收标准**：
- [ ] 图中包含全部 7 个核心状态。
- [ ] 每个状态至少有 2 条出边（转换）。
- [ ] 用图例说明线型含义。
- [ ] 提交图片 + 一段文字说明："为什么需要 SpeechCancelState 专门做资源清理，而不是在每个状态中各自处理取消逻辑？"

---

### 2. 在项目中定位七态实现类（定位题）

在 `aiuiassistant2.0` 项目中找到以下 7 个类的完整路径：

1. `SpeechIdleState`
2. `SpeechRecordingInitState`（或项目中对应的录音初始化状态）
3. `SpeechRecordingState`
4. `SpeechRecognizingState`（或识别状态）
5. `SpeechContinueState`（或多轮对话状态）
6. `SpeechErrorState`
7. `SpeechCancelState`

对每个类，记录：
- 完整包路径。
- `onEnter()` 方法的核心逻辑（用文字概括，不超过 30 字）。
- 该类有哪些出边转换（即可以切换到哪些状态）。

**验收标准**：
- [ ] 7 个类全部找到，路径正确。
- [ ] 每个类的 `onEnter()` 逻辑概括准确。
- [ ] 出边转换列表完整。

---

### 3. 修改示例代码，模拟"后台任务被新交互打断"场景（实践题）

在 day-87 的示例代码基础上，新增一个场景：

1. 用户说"播放音乐"，系统进入 `BACKGROUND` 态（音乐在后台播放）。
2. 在后台任务完成之前，用户再次说唤醒词。
3. 验证状态流转：`BACKGROUND -> RECORDING_INIT -> RECORDING`。
4. 用户说"导航去天安门"，系统完成新交互。

**验收标准**：
- [ ] 运行新增场景，输出包含 `"[BackgroundState] 收到唤醒，打断后台任务"`。
- [ ] 最终状态为 `IDLE`。
- [ ] 主程序代码结构清晰，有注释说明场景意图。

---

## 选做题

### 4. 分析项目中 24+ 交互状态的定义（进阶）

在 `aiuiassistant2.0` 项目中：

1. 搜索 `HmiMsgType` 枚举（或类似的消息类型定义），列出所有与语音交互相关的消息类型。
2. 将这些消息类型映射到 7 个核心状态上（如 `SHOW_LISTENING` → `RECORDING`）。
3. 找出哪些消息类型可以被多个核心状态复用（如 `SHOW_ERROR` 可能在 `ERROR` 和 `CANCEL` 中都发送）。

**验收标准**：
- [ ] 列出至少 15 个语音相关的 HMI 消息类型。
- [ ] 每个消息类型标注对应的核心状态。
- [ ] 找出至少 3 个被多个状态复用的消息类型，并说明原因。
