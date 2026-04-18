# Day-68 示例：状态模式（State Pattern）

## 文件说明

本目录包含一个命令行可运行的简化版语音助手状态机，演示状态模式的核心思想。

## 文件结构

```
examples/
├── VoiceAssistantStateMachine.java   # 主程序入口
├── state/
│   ├── SpeechState.java              # 状态接口
│   ├── SpeechContext.java            # 上下文（持有当前状态）
│   ├── IdleState.java                # 空闲态
│   ├── RecordingState.java           # 录音态
│   └── ProcessingState.java          # 处理态
└── README.md
```

## 编译与运行

```bash
cd day-68/examples
javac -d . VoiceAssistantStateMachine.java state/*.java
java VoiceAssistantStateMachine
```

## 预期输出

程序模拟了三种场景：
1. 正常交互：Idle → Recording → Processing → Idle
2. 录音出错：Idle → Recording → Error → Idle
3. 处理中打断：Idle → Recording → Processing → Recording → Processing → Idle

## 与 aiuiassistant2.0 的对应关系

| 示例类 | 项目中的对应类 | 说明 |
|--------|--------------|------|
| `SpeechState` | `ISpeechState` | 状态接口 |
| `SpeechContext` | `SpeechStateMachine` | 状态机上下文 |
| `IdleState` | `SpeechIdleState` | 空闲态 |
| `RecordingState` | `SpeechRecordingState` | 录音态 |
| `ProcessingState` | 结果回调中的处理逻辑 | 语义处理阶段 |
