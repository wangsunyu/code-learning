# 简易语音助手状态机（SimpleVoiceAssistant）

## 项目说明

本项目是 Week A3 的周末项目，综合运用本周学过的 5 种设计模式：

- **状态模式**：管理语音交互的生命周期状态（Idle → Recording → Processing → Idle）
- **模板方法模式**：定义 ResultHandler 的处理流程骨架
- **工厂 + 反射**：从 properties 配置文件动态创建 Filter/Handler/Strategy
- **门面模式**：VoiceFacade 封装复杂的子系统调用
- **策略模式**：运行时切换对话模式（DialogMode）和输出模式（OutMode）

## 项目结构

```
weekly-demo/
├── src/main/java/com/example/voiceassistant/
│   ├── Main.java                          # 程序入口
│   ├── VoiceAssistant.java                # 总控类
│   ├── command/CommandParser.java         # 命令解析器
│   ├── state/                             # 状态模式
│   ├── context/SpeechContext.java         # 状态上下文
│   ├── facade/VoiceFacade.java            # 门面模式
│   ├── filter/                            # Filter 接口与实现
│   ├── handler/                           # Handler 模板方法与实现
│   ├── strategy/                          # 策略模式
│   └── factory/                           # 工厂 + 反射
└── src/main/resources/
    ├── filters.properties                 # Filter 配置
    ├── handlers.properties                # Handler 配置
    └── strategies.properties              # Strategy 配置
```

## 编译与运行

### 命令行方式

```bash
cd weekly-demo/src/main/java
javac -d ../../../build com/example/voiceassistant/**/*.java
java -cp ../../../build:../../../src/main/resources com.example.voiceassistant.Main
```

### 交互命令

- `start` — 开始录音（IDLE → RECORDING）
- `stop <文本>` — 停止录音并处理（RECORDING → PROCESSING → IDLE）
- `mode <dialog|out>` — 切换展示模式
- `quit` — 退出程序

## 扩展方式

新增业务（如"新闻"）只需三步：

1. 新建 `NewsFilter.java` 实现 `RecognizeFilter`
2. 新建 `NewsHandler.java` 继承 `ResultHandler`
3. 在 `filters.properties` 和 `handlers.properties` 中添加配置

**不需要修改任何工厂代码。**
