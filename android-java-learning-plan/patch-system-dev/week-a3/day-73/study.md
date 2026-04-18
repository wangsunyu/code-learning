# day-73（周末）：项目 —— 简易语音助手状态机

## 学习目标

1. 综合运用本周学过的 5 种设计模式（状态、模板方法、工厂 + 反射、门面、策略），构建一个完整的命令行应用。
2. 理解 aiuiassistant2.0 的核心架构：配置驱动的状态机 + Filter/Handler 处理链。
3. 能够独立设计并实现一个"可扩展的业务处理框架"：新增业务只需新增类 + 改配置。

## 前置知识

- 状态模式（day-68）
- 模板方法模式（day-69）
- 工厂模式 + 反射（day-70）
- 门面模式（day-71）
- 策略模式（day-72）
- Java 集合、IO、异常处理（day-06 ~ day-08）

---

## 项目概述

### 项目名称

**SimpleVoiceAssistant** —— 简易语音助手状态机

### 项目目标

实现一个命令行语音助手模拟器，完整模拟 aiuiassistant2.0 的核心交互链路：

```
用户输入命令 → 状态机流转 → Filter 过滤 → Handler 处理 → 策略展示结果
```

### 核心流程

```
[IDLE] --start--> [RECORDING] --stop--> [PROCESSING] --complete--> [IDLE]
                                          │
                                          ▼
                                    Filter 判断业务类型
                                          │
                                          ▼
                                    Handler 处理业务逻辑
                                          │
                                          ▼
                                    Strategy 展示结果
```

### 架构图

```
┌─────────────────────────────────────────────────────────────┐
│                        VoiceAssistant                        │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────────┐  │
│  │ StateMachine │  │   Facade     │  │  CommandParser   │  │
│  │  (状态模式)   │  │  (门面模式)   │  │   (输入解析)      │  │
│  └──────┬───────┘  └──────┬───────┘  └──────────────────┘  │
│         │                 │                                  │
│         ▼                 ▼                                  │
│  ┌──────────────┐  ┌──────────────┐                         │
│  │ SpeechState  │  │ VoiceFacade  │                         │
│  │  接口+实现    │  │  封装子系统   │                         │
│  └──────────────┘  └──────────────┘                         │
│                                                               │
│  ┌──────────────────────────────────────────────────────┐   │
│  │              Business Processing Chain                │   │
│  │  ┌────────────┐    ┌────────────┐    ┌────────────┐ │   │
│  │  │ FilterFactory│ -> │ ResultHandler│ -> │ DisplayStrategy│ │   │
│  │  │ (工厂+反射)  │    │ (模板方法)   │    │ (策略模式)   │ │   │
│  │  └────────────┘    └────────────┘    └────────────┘ │   │
│  └──────────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────┘
```

---

## 项目结构

```
weekly-demo/
├── src/
│   └── main/
│       ├── java/
│       │   └── com/
│       │       └── example/
│       │           └── voiceassistant/
│       │               ├── Main.java                          # 程序入口
│       │               ├── VoiceAssistant.java                # 总控类
│       │               ├── command/
│       │               │   └── CommandParser.java             # 命令解析器
│       │               ├── state/
│       │               │   ├── SpeechState.java               # 状态接口
│       │               │   ├── IdleState.java                 # 空闲态
│       │               │   ├── RecordingState.java            # 录音态
│       │               │   ├── ProcessingState.java           # 处理态
│       │               │   └── ErrorState.java                # 错误态
│       │               ├── context/
│       │               │   └── SpeechContext.java             # 状态上下文
│       │               ├── facade/
│       │               │   └── VoiceFacade.java               # 语音门面
│       │               ├── filter/
│       │               │   ├── RecognizeFilter.java           # Filter 接口
│       │               │   ├── NavigationFilter.java          # 导航过滤
│       │               │   ├── MusicFilter.java               # 音乐过滤
│       │               │   └── WeatherFilter.java             # 天气过滤
│       │               ├── handler/
│       │               │   ├── ResultHandler.java             # Handler 抽象类（模板方法）
│       │               │   ├── NavigationHandler.java         # 导航处理
│       │               │   ├── MusicHandler.java              # 音乐处理
│       │               │   └── WeatherHandler.java            # 天气处理
│       │               ├── strategy/
│       │               │   ├── DisplayStrategy.java           # 展示策略接口
│       │               │   ├── DialogModeStrategy.java        # 对话模式
│       │               │   └── OutModeStrategy.java           # 输出模式
│       │               └── factory/
│       │                   ├── FilterFactory.java             # Filter 工厂
│       │                   ├── HandlerFactory.java            # Handler 工厂
│       │                   └── StrategyFactory.java           # Strategy 工厂
│       └── resources/
│           ├── filters.properties                             # Filter 配置
│           ├── handlers.properties                            # Handler 配置
│           └── strategies.properties                          # Strategy 配置
├── build.gradle                                               # Gradle 构建文件
└── README.md                                                  # 项目说明
```

---

## 核心类说明

### 1. 状态模式：语音状态机

```java
// state/SpeechState.java
public interface SpeechState {
    void onStart(SpeechContext ctx);
    void onStop(SpeechContext ctx);
    void onComplete(SpeechContext ctx, String result);
    void onError(SpeechContext ctx, String errorMsg);
    String getStateName();
}
```

四个状态实现类：`IdleState`、`RecordingState`、`ProcessingState`、`ErrorState`。

### 2. 模板方法模式：结果处理器

```java
// handler/ResultHandler.java
public abstract class ResultHandler {
    public final void handle(String result, SpeechContext ctx) {
        onInit();
        boolean match = onFilterResult(result);
        if (match) {
            onHandleFilterResultLegal(result, ctx);
        }
        onFinally();
    }

    protected abstract void onInit();
    protected abstract boolean onFilterResult(String result);
    protected abstract void onHandleFilterResultLegal(String result, SpeechContext ctx);
    protected void onFinally() {}
}
```

### 3. 工厂 + 反射：配置驱动创建

```java
// factory/FilterFactory.java
public class FilterFactory {
    public static void loadConfig(String path) { /* 从 properties 加载 */ }
    public static RecognizeFilter createFilter(String name) { /* 反射创建 */ }
}
```

同理实现 `HandlerFactory` 和 `StrategyFactory`。

### 4. 门面模式：统一封装

```java
// facade/VoiceFacade.java
public class VoiceFacade {
    private final FilterFactory filterFactory;
    private final HandlerFactory handlerFactory;
    private final StrategyFactory strategyFactory;

    public void processVoiceResult(String text, String mode) {
        // 1. 查找匹配的 Filter
        // 2. 通过 Handler 处理
        // 3. 使用 Strategy 展示
    }
}
```

### 5. 策略模式：展示方式切换

```java
// strategy/DisplayStrategy.java
public interface DisplayStrategy {
    void display(String text);
}
```

实现类：`DialogModeStrategy`（对话气泡）、`OutModeStrategy`（直接执行）。

---

## 配置文件说明

### filters.properties

```properties
navigation=com.example.voiceassistant.filter.NavigationFilter
music=com.example.voiceassistant.filter.MusicFilter
weather=com.example.voiceassistant.filter.WeatherFilter
```

### handlers.properties

```properties
navigation=com.example.voiceassistant.handler.NavigationHandler
music=com.example.voiceassistant.handler.MusicHandler
weather=com.example.voiceassistant.handler.WeatherHandler
```

### strategies.properties

```properties
dialog=com.example.voiceassistant.strategy.DialogModeStrategy
out=com.example.voiceassistant.strategy.OutModeStrategy
```

---

## 交互说明

程序启动后，显示命令提示符：

```
=== 简易语音助手 ===
支持命令: start | stop <文本> | mode <dialog|out> | quit
当前状态: IDLE | 当前模式: DIALOGMODE
> start
[状态切换] IDLE → RECORDING
开始录音...

> stop 导航到天安门
[状态切换] RECORDING → PROCESSING
[Filter] NavigationFilter 匹配成功
[Handler] NavigationHandler: 规划路线到 天安门
[Facade] 使用策略: DIALOGMODE
[DialogMode] 展示对话气泡: 「正在导航到天安门」
[状态切换] PROCESSING → IDLE

> mode out
切换展示模式为: OUTMODE

> start
[状态切换] IDLE → RECORDING
开始录音...

> stop 播放周杰伦的歌
[状态切换] RECORDING → PROCESSING
[Filter] MusicFilter 匹配成功
[Handler] MusicHandler: 搜索歌曲 周杰伦
[Facade] 使用策略: OUTMODE
[OutMode] 直接执行: 播放周杰伦的歌
[状态切换] PROCESSING → IDLE

> quit
再见！
```

---

## 编译与运行

### 使用命令行

```bash
cd weekly-demo/src/main/java
javac -d ../../../build com/example/voiceassistant/**/*.java
java -cp ../../../build:../../../src/main/resources com.example.voiceassistant.Main
```

### 使用 Gradle

```bash
cd weekly-demo
./gradlew run
```

---

## 验收 Checklist

- [ ] 程序能正确编译并运行
- [ ] 支持 `start` → `stop <文本>` 的完整交互流程
- [ ] 状态转换正确：IDLE ↔ RECORDING ↔ PROCESSING
- [ ] Filter 能根据文本内容匹配到正确的业务类型
- [ ] Handler 能处理匹配到的业务并输出处理结果
- [ ] 支持 `mode dialog` 和 `mode out` 两种展示模式切换
- [ ] 新增一个 Filter + Handler 不需要修改工厂代码，只需新增类 + 改配置
- [ ] 代码中包含 5 种设计模式的明确使用

---

## 评分维度

| 维度 | 权重 | 说明 |
|------|------|------|
| 功能完整性 | 40% | 状态流转、Filter/Handler、策略切换均正常工作 |
| 代码规范 | 20% | 命名规范、有注释、无编译警告、符合 Java 编码规范 |
| 设计合理性 | 20% | 5 种模式使用恰当，职责划分清晰，无上帝类 |
| 扩展性 | 20% | 新增业务只需新增类 + 改配置，无需改框架代码 |

---

## 今日作业

本项目即为周末作业。请按照上述结构完成代码实现，确保可编译运行。

完成后，请：
1. 运行程序，执行至少 3 条不同的语音指令（导航、音乐、天气）。
2. 切换展示模式，验证两种模式的输出差异。
3. 尝试新增一个 `NewsFilter` + `NewsHandler`，只修改配置文件，不修改工厂代码，验证扩展性。
