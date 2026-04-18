# day-85 示例：语音交互前 3 阶段

## 文件结构

```
examples/
├── VoiceFlowPart1.java           # 主程序入口
├── context/
│   └── SpeechContext.java        # 状态机上下文
└── state/
    ├── ISpeechState.java         # 状态接口
    ├── SpeechIdleState.java      # 空闲态
    ├── SpeechRecordingInitState.java  # 录音初始化态
    ├── SpeechRecordingState.java # 录音态
    └── SpeechRecognizingState.java    # 识别态
```

## 编译与运行

```bash
cd examples
javac -d . VoiceFlowPart1.java context/*.java state/*.java
java VoiceFlowPart1
```

## 预期输出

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
