# day-90 作业（周末项目）：追踪一条完整语音交互日志

## 项目目标

在 `aiuiassistant2.0` 项目中添加日志，追踪从"点击麦克风"到"结果显示"的完整语音交互链路，并逐条标注每个日志对应的类名、方法名和业务阶段。

## 任务分解

### 任务 1：添加日志代码（必做）

在以下类和方法中添加 `Log.d("VoiceTrace", ...)` 日志：

1. **状态机层**（至少 5 个状态类）：
   - `SpeechIdleState.onEnter()`, `onWakeup()`, `onStartRecording()`
   - `SpeechRecordingInitState.onEnter()`
   - `SpeechRecordingState.onEnter()`, `onStopRecording()`
   - `SpeechRecognizingState.onResult()`
   - `SpeechProcessingState.onEnter()`
   - `SpeechResultDisplayState.onEnter()`
   - `SpeechErrorState.onEnter()`
   - `SpeechCancelState.onEnter()`

2. **AIDL 跨进程层**（至少 2 个类）：
   - `SpeechServiceConnection.onServiceConnected()`, `onServiceDisconnected()`
   - `SpeechService.onCreate()`, `onBind()`（在 `:speech` 进程中）

3. **Filter/Handler 层**（至少 2 个类）：
   - `RecognizeFilterFactory.getFilter()`
   - `ResultHandlerFactory.getHandler()`
   - `ResultHandler.handle()`（模板方法入口）
   - 任意一个具体 Handler 的 `onHandleFilterResultLegal()`

4. **HandleBlackboard 层**：
   - `HandleBlackboard.putString()`, `getString()`, `clear()`

5. **HMI 通信层**：
   - `HmiSdkBridge.sendMessage()`

**日志格式要求**：
```java
Log.d("VoiceTrace", "[标签] 类名.方法名() - 描述, key=value");
```

示例：
```java
Log.d("VoiceTrace", "[State] SpeechIdleState.onEnter() - 进入空闲态");
Log.d("VoiceTrace", "[AIDL] SpeechService.onCreate() - PID=" + Process.myPid());
Log.d("VoiceTrace", "[Filter] RecognizeFilterFactory.getFilter() - domain=navigation, found=true");
```

**验收标准**：
- [ ] 至少添加了 20 条日志代码。
- [ ] 所有日志使用统一的 `"VoiceTrace"` 标签。
- [ ] 日志内容包含类名、方法名和关键变量值。

---

### 任务 2：执行语音交互并收集日志（必做）

1. 编译项目并安装到设备/模拟器：
   ```bash
   ./gradlew assembleChery_mega_e0yfl_8295Debug
   adb install -r app/build/outputs/apk/chery_mega_e0yfl_8295/debug/app-chery-mega-e0yfl-8295-debug.apk
   ```

2. 清除旧日志，开始收集：
   ```bash
   adb logcat -c
   adb logcat -s VoiceTrace:D > voice_trace_log.txt
   ```

3. 在设备上执行以下操作：
   - 点击麦克风按钮（或说出唤醒词）。
   - 说出指令："导航去天安门"。
   - 等待结果展示（TTS 播报 + UI 更新）。

4. 停止日志收集（Ctrl+C）。

**验收标准**：
- [ ] `voice_trace_log.txt` 文件大小大于 1KB。
- [ ] 日志中包含从 `IDLE` 到 `RESULT_DISPLAY` 的完整链路。

---

### 任务 3：标注日志（必做）

将收集到的日志整理成表格：

| # | 时间戳 | 标签 | 日志内容 | 类名 | 方法名 | 业务阶段 | 进程 |
|---|--------|------|---------|------|--------|---------|------|
| 1 | 10:23:01.234 | [State] | 进入空闲态 | SpeechIdleState | onEnter() | 空闲态 | App |
| 2 | 10:23:02.456 | [State] | 收到唤醒事件 | SpeechIdleState | onWakeup() | 唤醒 | App |
| ... | ... | ... | ... | ... | ... | ... | ... |

**要求**：
- 至少标注 15 条日志。
- "业务阶段"列必须从以下选项中选择：
  `空闲态`, `唤醒`, `录音初始化`, `录音中`, `识别中`, `语义分发`, `业务处理`, `结果展示`, `错误处理`, `取消处理`, `跨进程通信`, `Filter匹配`, `Handler执行`, `数据黑板`, `HMI通信`。
- "进程"列标注 `App` 或 `SpeechService`。

**验收标准**：
- [ ] 表格包含至少 15 条记录。
- [ ] 覆盖状态机、AIDL、Filter/Handler、Blackboard、HMI 5 个层面。
- [ ] 时间戳按顺序排列，无遗漏关键步骤。

---

### 任务 4：分析日志（必做）

根据标注的日志，回答以下问题：

1. **正常流程耗时**：从点击麦克风到结果显示，总共用了多少毫秒？哪个阶段耗时最长？
2. **状态转换次数**：一次完整的交互经历了几次状态转换？（如 `IDLE -> RECORDING_INIT` 算 1 次）
3. **跨进程调用次数**：App 进程和 SpeechService 进程之间发生了几次 AIDL 调用？
4. **数据黑板操作**：`HandleBlackboard` 被 put 了几次？被 get 了几次？哪个 key 被操作次数最多？
5. **异常路径验证**：尝试在执行过程中点击"取消"按钮，收集并标注取消路径的日志。状态如何从当前态转换到 `CANCEL` 再到 `IDLE`？

**验收标准**：
- [ ] 5 个问题全部回答。
- [ ] 每个问题有数据支撑（引用日志中的时间戳或计数）。
- [ ] 异常路径日志单独整理成表格。

---

### 任务 5：编写日志分析报告（必做）

撰写一份简短的日志分析报告（500~1000 字），包含：

1. **实验环境**：设备型号、Android 版本、项目分支/版本。
2. **实验步骤**：如何添加日志、如何收集日志、执行了哪些操作。
3. **正常流程分析**：时序图（文字版或截图）、各阶段耗时、关键发现。
4. **异常流程分析**：取消路径的状态转换、资源清理情况。
5. **问题与建议**：
   - 如果发现某个阶段耗时过长，分析可能原因。
   - 如果发现日志中有错误或警告，分析可能原因。
   - 提出优化建议（如减少跨进程调用、优化状态转换等）。

**验收标准**：
- [ ] 报告结构完整，包含 5 个部分。
- [ ] 有具体的日志数据支撑。
- [ ] 有至少 1 条优化建议。

---

## 选做题

### 任务 6：使用 LogAnalyzer 工具分析日志（进阶）

1. 使用 day-90 `examples/LogAnalyzer.java` 工具解析收集的日志。
2. 对比手动标注和工具解析的结果，检查是否有遗漏。
3. 修改 `LogAnalyzer.java`，增加以下功能：
   - 计算相邻两条日志的时间差。
   - 标记耗时超过 500ms 的阶段。
   - 输出一个简化的 Markdown 表格。

**验收标准**：
- [ ] 工具成功解析日志。
- [ ] 新增功能可用，输出符合预期。

---

## 提交物清单

1. 修改后的源码文件（只包含添加的日志代码，可用 `git diff` 导出）。
2. `voice_trace_log.txt`（原始 Logcat 输出）。
3. 日志标注表格（Excel、Markdown 或截图均可）。
4. 日志分析报告（Markdown 或 Word 均可）。
5. （选做）修改后的 `LogAnalyzer.java`。
