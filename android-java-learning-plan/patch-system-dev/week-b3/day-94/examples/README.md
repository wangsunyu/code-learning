# day-94 示例代码

## MultiTurnDialogDemo.java

模拟 `aiuiassistant2.0` 的多轮对话机制，包含 `SpeechContinueState` + `ManualSelectHandler` + `HandleBlackboard`。

### 编译运行

```bash
cd /Users/wsy/Desktop/code/自由项目/学习/安卓学习/android-java-learning-plan/patch-system-dev/week-b3/day-94/examples
javac MultiTurnDialogDemo.java
java com.example.multiturn.MultiTurnDialogDemo
```

### 预期输出

```
[State] 进入 IDLE

========== 第一轮 ==========
[用户] 播放周杰伦的歌
[Filter] MusicFilter 匹配
[MusicHandler] 返回歌曲列表
[State] 进入 SPEAKING: 找到以下歌曲：1.稻香 2.青花瓷 3.晴天，请说第几个
[TTS] 播报完成
[State] 进入 CONTINUE（续说态，等待用户选择，10秒超时）

========== 第二轮 ==========
[用户] 第二个
[Filter] ManualSelectFilter 匹配
[ManualSelectHandler] 选择第 2 首: 青花瓷
[State] 进入 SPEAKING: 正在播放青花瓷
[TTS] 播报完成
[State] 进入 IDLE

========== 结束 ==========
```

### 设计说明

- `ISpeechState` + `IdleState` / `SpeakingState` / `ContinueState`：模拟项目中的语音状态机。
- `ContinueState`：续说态，TTS 播报完成后进入，保持唤醒等待用户选择，支持 10 秒超时自动回到 IDLE。
- `ManualSelectFilter`：只在 `interaction_mode = manual_select` 时匹配选择指令（如"第一个"、"第二个"），支持"取消"指令退出选择模式。
- `ManualSelectHandler`：处理选择指令，从 `HandleBlackboard` 读取上一轮保存的 `song_list`，执行选择后重置 `interaction_mode`。
- `HandleBlackboard`：模拟项目中的数据黑板，用于多轮对话间的数据传递。
