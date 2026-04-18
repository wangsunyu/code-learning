# day-87 作业答案与评分标准

## 评分维度表

| 维度 | 权重 | 说明 |
|------|------|------|
| 状态转换图完整性 | 35% | 7 个状态齐全，转换边完整，线型区分清晰 |
| 源码定位准确性 | 20% | 7 个类路径正确，onEnter 概括准确，出边完整 |
| 后台打断场景代码 | 25% | 新增场景输出正确，状态流转符合预期 |
| 代码规范 | 10% | 命名规范，有适当注释，无编译错误 |
| HMI 消息类型分析（选做） | 10% | 15+ 消息类型，映射正确，复用分析合理 |
| **总分** | **100 分** | 80 分及格，95 分优秀 |

---

## 参考答案：练习 1（状态转换图）

### 文字版状态转换图（供对照）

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
      +------------------->| SpeechIdle  |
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

任意状态 --onCancel()--> SpeechCancelState --cleanup--> SpeechIdleState
```

### 为什么需要 SpeechCancelState

**统一资源清理**：取消操作可能发生在任何状态（录音中、识别中、业务处理中），每个状态的资源占用不同：
- 录音中：需要停止录音、释放音频焦点
- 识别中：需要取消识别请求
- 业务处理中：需要取消网络请求、回滚数据库操作

如果让每个状态自己处理取消逻辑，代码会高度重复，且容易遗漏（如某个新加状态忘记处理取消）。`SpeechCancelState` 作为统一的"清理态"，集中处理所有资源的释放，然后自动回到空闲态。

**另一个好处**：`SpeechCancelState` 可以展示"已取消"的 UI 提示，给用户明确的反馈。

---

## 参考答案：练习 2（源码定位）

### 典型路径与出边

| 类 | 典型路径 | onEnter 核心逻辑 | 出边转换 |
|----|---------|-----------------|---------|
| SpeechIdleState | `.../state/SpeechIdleState.java` | 清空 Blackboard，停止 TTS | RECORDING_INIT, RECORDING |
| SpeechRecordingInitState | `.../state/SpeechRecordingInitState.java` | 申请音频焦点，初始化录音 | RECORDING, ERROR, CANCEL |
| SpeechRecordingState | `.../state/SpeechRecordingState.java` | 显示"我在听"，开始录音 | RECOGNIZING, ERROR, CANCEL |
| SpeechRecognizingState | `.../state/SpeechRecognizingState.java` | 显示"识别中"，等待结果 | DISPATCHING, ERROR, CANCEL |
| SpeechDispatchingState | `.../state/SpeechDispatchingState.java` | 调用 NLP，解析语义 | PROCESSING, ERROR, CANCEL |
| SpeechProcessingState | `.../state/SpeechProcessingState.java` | 执行 Filter/Handler 链 | IDLE, CONTINUE, BACKGROUND, ERROR, CANCEL |
| SpeechContinueState | `.../state/SpeechContinueState.java` | 播放提示 TTS，等待回答 | RECORDING, DISPATCHING, ERROR, IDLE(timeout), CANCEL |
| SpeechBackgroundState | `.../state/SpeechBackgroundState.java` | 隐藏 UI，后台执行任务 | IDLE(taskComplete), RECORDING_INIT(wakeup), CANCEL |
| SpeechErrorState | `.../state/SpeechErrorState.java` | 播放错误 TTS，显示错误 UI | RECORDING_INIT, IDLE(cancel), IDLE(timeout) |
| SpeechCancelState | `.../state/SpeechCancelState.java` | 停止所有操作，释放资源 | IDLE(auto) |

---

## 参考答案：练习 3（后台打断场景）

### 新增场景代码

```java
System.out.println("\n=== 场景 6：后台任务被新交互打断 ===\n");
SpeechContext ctx6 = new SpeechContext();
ctx6.setNoUI(true);
ctx6.wakeup();                           // IDLE -> RECORDING_INIT -> RECORDING
ctx6.stopRecording();                     // RECORDING -> RECOGNIZING
ctx6.result("播放音乐", true);             // RECOGNIZING -> DISPATCHING -> PROCESSING -> BACKGROUND

// 在后台任务完成前，模拟用户再次唤醒
try { Thread.sleep(100); } catch (InterruptedException ignored) {}
ctx6.wakeup();                           // BACKGROUND -> RECORDING_INIT -> RECORDING
ctx6.stopRecording();                     // RECORDING -> RECOGNIZING
ctx6.result("导航去天安门", true);          // RECOGNIZING -> DISPATCHING -> PROCESSING -> IDLE

System.out.println("\n最终状态: " + ctx6.getCurrentState().getStateName());
```

**注意**：`SpeechBackgroundState.onEnter()` 中启动的后台线程会在 500ms 后自动回到 `IDLE`。如果新交互在 500ms 内发生，状态会被强制切换到 `RECORDING_INIT`，后台线程的 `setState(IDLE)` 会被忽略（因为状态已经变了）。

实际项目中，通常会在 `SpeechContext.setState()` 中增加状态合法性检查：

```java
public void setState(ISpeechState state) {
    if (this.currentState instanceof SpeechCancelState) {
        // 取消态不允许被其他状态覆盖
        return;
    }
    // ...
}
```

---

## 常见错误提醒

1. **状态转换图遗漏了 `SpeechCancelState` 的自动回到 `IDLE`**
   - `SpeechCancelState` 不是用户主动离开的，而是清理完成后自动离开。必须标注这个自动转换。

2. **混淆 `SpeechRecordingInitState` 和 `SpeechRecordingState` 的出边**
   - `SpeechRecordingInitState` 只能进入 `RECORDING`（成功）或 `ERROR`（失败）。
   - `SpeechRecordingState` 可以进入 `RECOGNIZING`、`ERROR`、`CANCEL`。

3. **后台打断场景中，`SpeechBackgroundState` 没有处理 `wakeup()`**
   - 如果 `SpeechBackgroundState.onWakeup()` 没有实现，新交互会被忽略，用户无法打断后台任务。

4. **状态转换图中没有标注触发事件的条件**
   - 如 `PROCESSING -> IDLE` 和 `PROCESSING -> CONTINUE` 的触发条件不同（`processComplete()` vs `needConfirm()`），必须在箭头上标注清楚。
