# day-90 作业答案与评分标准

## 评分维度表

| 维度 | 权重 | 说明 |
|------|------|------|
| 日志代码完整性 | 20% | 20+ 条日志，覆盖 5 个层面，格式统一 |
| 日志收集质量 | 15% | 文件大小>1KB，包含完整链路 |
| 日志标注准确性 | 20% | 15+ 条记录，阶段和进程标注正确 |
| 日志分析深度 | 25% | 5 个问题回答有数据支撑，异常路径完整 |
| 分析报告质量 | 15% | 结构完整，有数据支撑，有优化建议 |
| LogAnalyzer 改进（选做） | 5% | 新增功能可用，输出符合预期 |
| **总分** | **100 分** | 80 分及格，95 分优秀 |

---

## 参考答案：任务 1（日志代码示例）

### 状态机层

```java
// SpeechIdleState.java
@Override
public void onEnter(SpeechContext ctx) {
    Log.d("VoiceTrace", "[State] SpeechIdleState.onEnter() - 进入空闲态, PID=" + Process.myPid());
    HandleBlackboard.clear();
}

@Override
public void onWakeup(SpeechContext ctx) {
    Log.d("VoiceTrace", "[State] SpeechIdleState.onWakeup() - 收到唤醒事件");
    ctx.setState(new SpeechRecordingInitState());
}
```

```java
// SpeechRecordingState.java
@Override
public void onEnter(SpeechContext ctx) {
    Log.d("VoiceTrace", "[State] SpeechRecordingState.onEnter() - 进入录音态");
}

@Override
public void onStopRecording(SpeechContext ctx) {
    Log.d("VoiceTrace", "[State] SpeechRecordingState.onStopRecording() - 停止录音");
    ctx.setState(new SpeechRecognizingState());
}
```

### AIDL 层

```java
// SpeechServiceConnection.java
@Override
public void onServiceConnected(ComponentName name, IBinder service) {
    Log.d("VoiceTrace", "[AIDL] SpeechServiceConnection.onServiceConnected() - 连接成功");
}
```

```java
// SpeechService.java (在 :speech 进程中)
@Override
public void onCreate() {
    Log.d("VoiceTrace", "[AIDL] SpeechService.onCreate() - PID=" + Process.myPid());
}
```

### Filter/Handler 层

```java
// RecognizeFilterFactory.java
public static RecognizeFilter getFilter(String domain) {
    RecognizeFilter filter = filterCache.get(domain);
    Log.d("VoiceTrace", "[Filter] RecognizeFilterFactory.getFilter() - domain=" + domain
        + ", found=" + (filter != null));
    return filter;
}
```

```java
// ResultHandler.java
public final void handle(HandleBlackboard blackboard) {
    Log.d("VoiceTrace", "[Handler] ResultHandler.handle() - class=" + getClass().getSimpleName());
    // ...
}
```

---

## 参考答案：任务 3（日志标注示例）

### 正常流程标注

| # | 时间戳 | 标签 | 日志内容 | 类名 | 方法名 | 业务阶段 | 进程 |
|---|--------|------|---------|------|--------|---------|------|
| 1 | 10:23:01.234 | [State] | 进入空闲态 | SpeechIdleState | onEnter() | 空闲态 | App |
| 2 | 10:23:02.456 | [State] | 收到唤醒事件 | SpeechIdleState | onWakeup() | 唤醒 | App |
| 3 | 10:23:02.457 | [State] | 进入录音初始化态 | SpeechRecordingInitState | onEnter() | 录音初始化 | App |
| 4 | 10:23:02.558 | [State] | 进入录音态 | SpeechRecordingState | onEnter() | 录音中 | App |
| 5 | 10:23:04.123 | [State] | 停止录音 | SpeechRecordingState | onStopRecording() | 录音中 | App |
| 6 | 10:23:04.124 | [State] | 进入识别态 | SpeechRecognizingState | onEnter() | 识别中 | App |
| 7 | 10:23:05.234 | [State] | 收到最终结果: 导航去天安门 | SpeechRecognizingState | onResult() | 识别中 | App |
| 8 | 10:23:05.235 | [Blackboard] | putString: key=recognize_text, value=导航去天安门 | HandleBlackboard | putString() | 数据黑板 | App |
| 9 | 10:23:05.236 | [State] | 进入语义分发态 | SpeechDispatchingState | onEnter() | 语义分发 | App |
| 10 | 10:23:05.340 | [Blackboard] | putString: key=domain, value=navigation | HandleBlackboard | putString() | 数据黑板 | App |
| 11 | 10:23:05.341 | [State] | 进入业务处理态 | SpeechProcessingState | onEnter() | 业务处理 | App |
| 12 | 10:23:05.342 | [Filter] | domain=navigation, found=true | RecognizeFilterFactory | getFilter() | Filter匹配 | App |
| 13 | 10:23:05.343 | [Handler] | class=NavigationResultHandler | ResultHandler | handle() | Handler执行 | App |
| 14 | 10:23:05.445 | [Blackboard] | putString: key=tts_text, value=正在为您导航去天安门 | HandleBlackboard | putString() | 数据黑板 | App |
| 15 | 10:23:05.446 | [State] | 进入结果展示态 | SpeechResultDisplayState | onEnter() | 结果展示 | App |
| 16 | 10:23:05.447 | [HMI] | msgType=SHOW_PAGE, data={page=navigation} | HmiSdkBridge | sendMessage() | HMI通信 | App |
| 17 | 10:23:05.448 | [State] | 进入空闲态 | SpeechIdleState | onEnter() | 空闲态 | App |

---

## 参考答案：任务 4（日志分析）

### 1. 正常流程耗时

- **总耗时**：从 `onWakeup()` 到结果展示，约 2992ms（10:23:02.456 ~ 10:23:05.448）。
- **耗时最长的阶段**：识别阶段（`SpeechRecognizingState`），约 1110ms（10:23:04.124 ~ 10:23:05.234）。
- **其他阶段耗时**：
  - 录音初始化：约 101ms
  - 录音：约 1565ms（取决于用户说话时长）
  - 语义分发：约 104ms
  - 业务处理：约 103ms
  - 结果展示：约 2ms

### 2. 状态转换次数

一次完整交互经历了 **6 次状态转换**：
1. IDLE → RECORDING_INIT
2. RECORDING_INIT → RECORDING
3. RECORDING → RECOGNIZING
4. RECOGNIZING → DISPATCHING
5. DISPATCHING → PROCESSING
6. PROCESSING → RESULT_DISPLAY → IDLE（最后一步算 1 次）

### 3. 跨进程调用次数

App 进程和 SpeechService 进程之间至少发生了 **4 次 AIDL 调用**：
1. `startRecording()`（App → SpeechService）
2. `stopRecording()`（App → SpeechService）
3. 识别结果回调 `onResult()`（SpeechService → App）
4. `startTts()`（App → SpeechService）

### 4. 数据黑板操作

- **put 次数**：至少 4 次（recognize_text, domain, tts_text, ui_page）。
- **get 次数**：至少 3 次（domain 被 Filter 和 Handler 读取，tts_text 被结果展示读取）。
- **操作次数最多的 key**：`domain`（被 put 1 次，被 get 至少 2 次）。

### 5. 异常路径（取消）

| # | 时间戳 | 标签 | 日志内容 | 类名 | 方法名 | 业务阶段 | 进程 |
|---|--------|------|---------|------|--------|---------|------|
| 1 | 10:24:01.234 | [State] | 进入录音态 | SpeechRecordingState | onEnter() | 录音中 | App |
| 2 | 10:24:02.456 | [State] | 收到取消事件 | SpeechRecordingState | onCancel() | 录音中 | App |
| 3 | 10:24:02.457 | [State] | 进入取消态 | SpeechCancelState | onEnter() | 取消处理 | App |
| 4 | 10:24:02.458 | [AIDL] | stopRecording() | SpeechService | stopRecording() | 跨进程通信 | SpeechService |
| 5 | 10:24:02.459 | [AIDL] | stopTts() | SpeechService | stopTts() | 跨进程通信 | SpeechService |
| 6 | 10:24:02.660 | [State] | 进入空闲态 | SpeechIdleState | onEnter() | 空闲态 | App |

**状态转换**：RECORDING → CANCEL → IDLE。
**资源清理**：`SpeechCancelState` 调用了 `stopRecording()`、`stopTts()`、`abandonFocus()`。

---

## 参考答案：任务 5（分析报告大纲）

### 报告结构

1. **实验环境**
   - 设备：XXX 车载设备 / Android 模拟器
   - Android 版本：Android 12 / API 31
   - 项目版本：aiuiassistant2.0 branch xxx, commit xxx

2. **实验步骤**
   - 在 8 个状态类、2 个 AIDL 类、2 个工厂类、Blackboard、HmiSdkBridge 中添加日志。
   - 编译并安装 APK。
   - 执行语音交互，收集 Logcat。

3. **正常流程分析**
   - 时序图（文字版或 PlantUML）。
   - 各阶段耗时表格。
   - 关键发现：识别阶段耗时最长，占总交互时间的 37%。

4. **异常流程分析**
   - 取消路径的状态转换：RECORDING → CANCEL → IDLE。
   - 资源清理：取消态正确停止了录音和 TTS，释放了音频焦点。

5. **问题与建议**
   - 问题：识别阶段耗时 1110ms，用户体验有延迟感。
   - 建议：考虑引入本地离线识别作为默认方案，云端识别作为高置信度场景的补充。
   - 问题：`SpeechRecordingInitState` 申请音频焦点有时失败，导致进入 ERROR 态。
   - 建议：增加音频焦点申请的 retry 机制，或降级为不申请焦点直接录音。

---

## 常见错误提醒

1. **日志标签不统一**
   - 有些日志用 `"VoiceTrace"`，有些用 `"StateMachine"`，导致收集时遗漏。

2. **日志中没有包含 PID**
   - 无法区分 App 进程和 SpeechService 进程的日志。

3. **忘记在 `SpeechCancelState` 中添加日志**
   - 取消路径不完整，无法分析资源清理情况。

4. **分析报告只有描述，没有数据**
   - 如"识别阶段耗时较长"但没有给出具体毫秒数。

5. **没有验证异常路径**
   - 只分析了正常流程，没有测试取消、错误、超时等异常场景。
