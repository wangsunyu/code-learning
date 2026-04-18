# day-87 示例：ISpeechState 七态状态机

## 文件结构

```
examples/
├── SevenStateMachine.java        # 主程序入口
└── state/
    ├── ISpeechState.java         # 状态接口
    ├── SpeechContext.java        # 状态机上下文
    ├── SpeechIdleState.java      # 空闲态
    ├── SpeechRecordingInitState.java  # 录音初始化态
    ├── SpeechRecordingState.java # 录音态
    ├── SpeechRecognizingState.java    # 识别态
    ├── SpeechDispatchingState.java    # 语义分发态
    ├── SpeechProcessingState.java     # 业务处理态
    ├── SpeechContinueState.java       # 持续交互态
    ├── SpeechBackgroundState.java     # 后台运行态
    ├── SpeechErrorState.java          # 错误态
    └── SpeechCancelState.java         # 取消态
```

## 编译与运行

```bash
cd examples
javac -d . SevenStateMachine.java state/*.java
java SevenStateMachine
```

## 预期输出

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
