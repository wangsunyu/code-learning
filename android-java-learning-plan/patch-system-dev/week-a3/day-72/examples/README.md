# Day-72 示例：策略模式 + 组合应用

## 文件说明

本目录包含一个命令行可运行的"语音结果展示框架"，综合演示状态模式、策略模式和门面模式的组合应用。

## 文件结构

```
examples/
├── CombinedPatternApp.java           # 主程序入口
├── VoiceContext.java                 # 语音上下文（协调状态与门面）
├── state/
│   ├── SpeechState.java              # 状态接口
│   ├── IdleState.java                # 空闲态
│   └── RecordingState.java           # 录音态
├── strategy/
│   ├── DisplayStrategy.java          # 策略接口
│   ├── DialogModeStrategy.java       # 对话模式
│   └── OutModeStrategy.java          # 输出模式
└── facade/
    └── VoiceSdkFacade.java           # 门面：封装 SDK 调用
```

## 编译与运行

```bash
cd day-72/examples
javac -d . CombinedPatternApp.java VoiceContext.java state/*.java strategy/*.java facade/*.java
java CombinedPatternApp
```

## 预期输出

程序演示了三种场景：
1. 对话模式：展示对话气泡和按钮
2. 输出模式：直接执行指令
3. 运行时切换策略：同一次会话中动态改变展示方式

## 与 aiuiassistant2.0 的对应关系

| 示例类 | 项目中的对应类 | 说明 |
|--------|--------------|------|
| `SpeechState` / `IdleState` / `RecordingState` | `ISpeechState` / `SpeechIdleState` / `SpeechRecordingState` | 状态模式 |
| `DisplayStrategy` / `DialogModeStrategy` / `OutModeStrategy` | `DialogStrategy` / `DialogModeStrategy` / `OutModeStrategy` | 策略模式 |
| `VoiceSdkFacade` | `HmiSdkBridge` | 门面模式 |
| `VoiceContext` | `SpeechContext` / `SpeechStateMachine` | 上下文，协调各模式 |
