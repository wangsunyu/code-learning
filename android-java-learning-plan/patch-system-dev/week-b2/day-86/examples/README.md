# day-86 示例：语音交互后 3 阶段 + HandleBlackboard

## 文件结构

```
examples/
├── VoiceFlowPart2.java           # 主程序入口
├── data/
│   └── HandleBlackboard.java     # 数据黑板
├── state/
│   ├── ISpeechState.java         # 状态接口
│   ├── SpeechContext.java        # 状态机上下文
│   ├── SpeechIdleState.java      # 空闲态
│   ├── SpeechDispatchingState.java   # 语义分发态
│   ├── SpeechProcessingState.java    # 业务处理态
│   └── SpeechResultDisplayState.java # 结果展示态
├── filter/
│   ├── RecognizeFilter.java      # Filter 接口
│   ├── NavigationFilter.java     # 导航 Filter
│   └── MusicFilter.java          # 音乐 Filter
└── handler/
    ├── ResultHandler.java        # Handler 抽象类（模板方法）
    ├── NavigationResultHandler.java  # 导航 Handler
    └── MusicResultHandler.java   # 音乐 Handler
```

## 编译与运行

```bash
cd examples
javac -d . VoiceFlowPart2.java data/*.java state/*.java filter/*.java handler/*.java
java VoiceFlowPart2
```

## 预期输出

```
=== 场景 1：导航指令 ===

[IdleState] 进入空闲态，清空 Blackboard
[Context] 状态切换: IDLE -> DISPATCHING
[DispatchingState] 进入语义分发态
[DispatchingState] 识别文本: 导航去天安门
[DispatchingState] NLP 完成，domain=navigation
[Context] 状态切换: DISPATCHING -> PROCESSING
[ProcessingState] 进入业务处理态
[ProcessingState] 匹配到 Filter: NavigationFilter
[NavHandler] 初始化导航服务
[NavHandler] 执行导航业务逻辑
[NavHandler] 导航处理完成
[Context] 状态切换: PROCESSING -> RESULT_DISPLAY
[ResultDisplayState] 进入结果展示态
[ResultDisplayState] TTS 播报: "正在为您导航去天安门"
[ResultDisplayState] UI 跳转: navigation
[Context] 状态切换: RESULT_DISPLAY -> IDLE
[IdleState] 进入空闲态，清空 Blackboard

最终状态: IDLE
[Blackboard] 当前数据: {}

=== 场景 2：音乐指令 ===
...
```
