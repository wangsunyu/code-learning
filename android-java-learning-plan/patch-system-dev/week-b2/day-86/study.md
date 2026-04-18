# day-86：语音交互主流程（下）—— 语义分发 → 业务处理 → 结果展示 + HandleBlackboard 数据流

## 学习目标

1. 能完整描述语音交互后 3 个阶段（语义分发、业务处理、结果展示）的调用链。
2. 理解 HandleBlackboard 的设计意图：为什么用静态 Map 做跨阶段数据传递，而不是方法参数。
3. 能在项目源码中定位到语义分发入口、Filter 过滤逻辑、Handler 处理逻辑的实际代码位置。

## 前置知识

- day-85 语音交互前 3 阶段：唤醒 → 录音 → 识别（Week B2）
- day-69 模板方法模式：理解 `ResultHandler` 的 `handle()` 骨架（Week A3）
- day-70 工厂模式 + 反射：理解配置驱动的 Filter/Handler 创建（Week A3）
- day-83 HMI-SDK 通信：理解 `HmiSdkBridge` 的消息发送机制（Week B1）

## 项目文档导读

| 文档路径 | 内容摘要 |
|---------|---------|
| `analysis-docs/20-callchains/21-voice-main-flow.md` | 6 阶段语音交互主流程的后 3 阶段 |
| `analysis-docs/24-handleblackboard-and-data-flow.md` | HandleBlackboard 数据流：静态 Map 的跨阶段数据传递 |
| `analysis-docs/20-callchains/22-state-and-handle-chain.md` | Filter/Handler 链的配置驱动机制 |

> 如果上述文档路径在项目中不存在，请以实际项目目录为准。核心知识点已在本文中完整呈现。

## 核心概念讲解

### 1. 后 3 阶段总览

```
用户说"导航去天安门"
        │
        ▼
   ┌─────────┐
   │ ③ 识别   │  ← 前 3 阶段（day-85）
   │  (SR)   │     输出："导航去天安门"（文本）
   └────┬────┘
        │
        ▼
   ┌─────────┐
   │ ④ 语义分发│  ← NLP 解析意图和槽位
   │  (NLP)  │     输出：domain=navigation, action=planRoute, destination=天安门
   └────┬────┘
        │
        ▼
   ┌─────────┐
   │ ⑤ 业务处理│  ← Filter 过滤 + Handler 执行业务
   │ (Filter/│     输出：调用导航 SDK，规划路线
   │ Handler)│
   └────┬────┘
        │
        ▼
   ┌─────────┐
   │ ⑥ 结果展示│  ← TTS 播报 + UI 更新
   │ (TTS/UI)│     输出："正在为您导航去天安门"
   └─────────┘
```

---

### 2. 阶段 ④：语义分发（NLP / Semantic Dispatch）

#### 2.1 什么是语义分发

语音识别只得到了文本（"导航去天安门"），但系统需要知道：
- **意图（Intent/Domain）**：用户想做什么？→ `navigation`
- **槽位（Slots）**：做这件事需要什么参数？→ `destination=天安门`

这个过程叫**语义理解**或**NLP（Natural Language Processing）**。在 aiuiassistant2.0 中，语义理解由云端 NLP 引擎完成，结果以 JSON 格式返回。

#### 2.2 语义结果的结构

```json
{
  "domain": "navigation",
  "intent": "planRoute",
  "slots": {
    "destination": "天安门",
    "preference": "最快路线"
  },
  "confidence": 0.95,
  "raw_text": "导航去天安门"
}
```

#### 2.3 项目源码对照

```java
// 源码位置: speechbusiness/src/main/java/.../state/SpeechDispatchingState.java
public class SpeechDispatchingState implements ISpeechState {

    @Override
    public void onEnter(SpeechContext ctx) {
        Log.d("SpeechDispatchingState", "进入语义分发状态");

        // 1. 从 HandleBlackboard 获取识别文本
        String recognizeText = ctx.getHandleBlackboard().getString("recognize_text");
        Log.d("SpeechDispatchingState", "识别文本: " + recognizeText);

        // 2. 通过 AIDL 调用 SpeechService 进行语义理解
        try {
            ctx.getSpeechService().doNlp(recognizeText, new INlpCallback.Stub() {
                @Override
                public void onNlpResult(NlpResult result) throws RemoteException {
                    // 3. 将语义结果写入 HandleBlackboard
                    ctx.getHandleBlackboard().putObject("nlp_result", result);
                    ctx.getHandleBlackboard().putString("domain", result.getDomain());

                    // 4. 进入业务处理状态
                    ctx.setState(new SpeechProcessingState());
                }

                @Override
                public void onNlpError(int code, String msg) throws RemoteException {
                    ctx.getHandleBlackboard().putInt("error_code", code);
                    ctx.setState(new SpeechErrorState());
                }
            });
        } catch (RemoteException e) {
            Log.e("SpeechDispatchingState", "语义理解调用失败", e);
            ctx.setState(new SpeechErrorState());
        }
    }
}
```

**关键点**：
- `SpeechDispatchingState` 是识别完成后的第一个状态。
- NLP 结果包含 `domain` 字段，这个字段决定了后续由哪个 `Filter` 和 `Handler` 处理。
- 语义结果通过 `HandleBlackboard` 传递给下一个阶段，而不是通过方法参数。

---

### 3. HandleBlackboard 数据流

#### 3.1 为什么需要 HandleBlackboard

语音交互的 6 个阶段由不同的状态类处理，每个阶段都会产生数据：

| 阶段 | 产生的数据 |
|------|----------|
| 唤醒 | 唤醒词、角度 |
| 录音 | 音频数据、VAD 时间戳 |
| 识别 | 识别文本、置信度 |
| 语义分发 | domain、intent、slots |
| 业务处理 | 业务执行结果、错误码 |
| 结果展示 | TTS 文本、UI 数据 |

如果这些数据通过方法参数传递，每个状态类的接口都要不断膨胀。HandleBlackboard 用一个**静态 Map** 解决了这个问题。

#### 3.2 HandleBlackboard 的设计

```java
// 源码位置: speechbusiness/src/main/java/.../data/HandleBlackboard.java
public class HandleBlackboard {

    /**
     * 静态 Map：整个交互周期内的数据共享区。
     * 注意：每次新的语音交互开始时必须清空！
     */
    private static final Map<String, Object> blackboard = new HashMap<>();

    public static void putString(String key, String value) {
        blackboard.put(key, value);
    }

    public static String getString(String key) {
        return (String) blackboard.get(key);
    }

    public static void putObject(String key, Object value) {
        blackboard.put(key, value);
    }

    @SuppressWarnings("unchecked")
    public static <T> T getObject(String key) {
        return (T) blackboard.get(key);
    }

    public static void putInt(String key, int value) {
        blackboard.put(key, value);
    }

    public static int getInt(String key, int defaultValue) {
        Object val = blackboard.get(key);
        return val instanceof Integer ? (Integer) val : defaultValue;
    }

    /**
     * 每次新的语音交互开始时调用，清空上次的数据。
     */
    public static void clear() {
        blackboard.clear();
    }
}
```

**设计意图**：
1. **解耦**：状态类之间不需要知道彼此的存在，通过 Blackboard 间接交换数据。
2. **灵活**：任何阶段都可以写入任何数据，后续阶段按需读取。
3. **简单**：比定义一个庞大的数据载体类更简单，适合快速迭代。

**风险与应对**：
- **内存泄漏**：如果 `clear()` 没被调用，Map 会不断增长。项目中通常在 `SpeechIdleState.onEnter()` 中调用 `HandleBlackboard.clear()`。
- **类型安全**：`getObject()` 需要强制类型转换，可能抛出 `ClassCastException`。项目中通常用 `putString`/`getString` 等类型安全的方法。
- **线程安全**：如果多个语音交互并发执行（如后台唤醒和前台点击同时发生），静态 Map 会互相污染。项目中通过状态机保证同一时间只有一个交互在进行。

#### 3.3 项目源码对照：Blackboard 的生命周期

```java
// 源码位置: speechbusiness/src/main/java/.../state/SpeechIdleState.java
public class SpeechIdleState implements ISpeechState {

    @Override
    public void onEnter(SpeechContext ctx) {
        // 每次回到空闲态，清空上次交互的数据
        HandleBlackboard.clear();
        Log.d("SpeechIdleState", "清空 HandleBlackboard，准备新的交互");
    }
}
```

```java
// 源码位置: speechbusiness/src/main/java/.../state/SpeechRecognizingState.java
public class SpeechRecognizingState implements ISpeechState {

    @Override
    public void onResult(SpeechContext ctx, RecognizeResult result) {
        if (result.isFinal()) {
            // 写入识别结果，供语义分发阶段读取
            HandleBlackboard.putString("recognize_text", result.getText());
            HandleBlackboard.putInt("recognize_confidence", result.getConfidence());
            ctx.setState(new SpeechDispatchingState());
        }
    }
}
```

```java
// 源码位置: speechbusiness/src/main/java/.../state/SpeechProcessingState.java
public class SpeechProcessingState implements ISpeechState {

    @Override
    public void onEnter(SpeechContext ctx) {
        // 读取语义分发阶段写入的数据
        String domain = HandleBlackboard.getString("domain");
        NlpResult nlpResult = HandleBlackboard.getObject("nlp_result");

        Log.d("SpeechProcessingState", "读取 Blackboard: domain=" + domain);
        // ... 进入 Filter/Handler 链
    }
}
```

---

### 4. 阶段 ⑤：业务处理（Filter + Handler 链）

#### 4.1 Filter 的作用：过滤和匹配

语义分发得到了 `domain=navigation`，但系统中有几十个 domain（导航、音乐、天气、电话、空调...）。**Filter** 负责判断"当前语义结果应该由哪个业务处理"。

```java
// 源码位置: speechbusiness/src/main/java/.../filter/RecognizeFilter.java
public interface RecognizeFilter {
    /**
     * 判断当前语义结果是否匹配本 Filter。
     * @param blackboard 当前交互的数据黑板
     * @return true 表示匹配，对应的 Handler 将被执行
     */
    boolean filter(HandleBlackboard blackboard);
}
```

```java
// 源码位置: speechbusiness/src/main/java/.../filter/NavigationFilter.java
public class NavigationFilter implements RecognizeFilter {

    @Override
    public boolean filter(HandleBlackboard blackboard) {
        String domain = blackboard.getString("domain");
        return "navigation".equals(domain);
    }
}
```

#### 4.2 Handler 的作用：执行业务

**Handler** 是模板方法模式的典型应用（day-69 学过）。每个 Handler 定义了处理某类业务的标准流程。

```java
// 源码位置: speechbusiness/src/main/java/.../handle/ResultHandler.java
public abstract class ResultHandler {

    /**
     * 模板方法：处理结果的固定流程。
     */
    public final void handle(HandleBlackboard blackboard) {
        onInit(blackboard);                           // 步骤 1：初始化
        boolean legal = onFilterResult(blackboard);   // 步骤 2：二次过滤
        if (legal) {
            onHandleFilterResultLegal(blackboard);    // 步骤 3：执行业务
        }
        onFinally(blackboard);                        // 步骤 4：收尾
    }

    protected abstract void onInit(HandleBlackboard blackboard);
    protected abstract boolean onFilterResult(HandleBlackboard blackboard);
    protected abstract void onHandleFilterResultLegal(HandleBlackboard blackboard);
    protected void onFinally(HandleBlackboard blackboard) {} // 钩子方法
}
```

```java
// 源码位置: speechbusiness/src/main/java/.../handle/NavigationResultHandler.java
public class NavigationResultHandler extends ResultHandler {

    @Override
    protected void onInit(HandleBlackboard blackboard) {
        Log.d("NavHandler", "初始化导航服务");
    }

    @Override
    protected boolean onFilterResult(HandleBlackboard blackboard) {
        // 二次过滤：确认 slots 中包含 destination
        NlpResult result = blackboard.getObject("nlp_result");
        return result != null && result.getSlots().containsKey("destination");
    }

    @Override
    protected void onHandleFilterResultLegal(HandleBlackboard blackboard) {
        NlpResult result = blackboard.getObject("nlp_result");
        String destination = result.getSlots().get("destination");

        // 调用导航 SDK
        NavSdk.planRoute(destination);

        // 将处理结果写回 Blackboard，供结果展示阶段使用
        blackboard.putString("tts_text", "正在为您导航去" + destination);
        blackboard.putString("ui_page", "navigation_page");
    }

    @Override
    protected void onFinally(HandleBlackboard blackboard) {
        Log.d("NavHandler", "导航处理完成");
    }
}
```

#### 4.3 Filter/Handler 链的执行

```java
// 源码位置: speechbusiness/src/main/java/.../state/SpeechProcessingState.java
public class SpeechProcessingState implements ISpeechState {

    @Override
    public void onEnter(SpeechContext ctx) {
        Log.d("SpeechProcessingState", "进入业务处理状态");

        // 1. 获取所有已注册的 Filter
        List<RecognizeFilter> filters = RecognizeFilterFactory.getAllFilters();

        // 2. 遍历 Filter，找到第一个匹配当前语义结果的
        RecognizeFilter matchedFilter = null;
        for (RecognizeFilter filter : filters) {
            if (filter.filter(ctx.getHandleBlackboard())) {
                matchedFilter = filter;
                break;
            }
        }

        if (matchedFilter == null) {
            Log.w("SpeechProcessingState", "没有匹配的 Filter，进入错误态");
            ctx.setState(new SpeechErrorState());
            return;
        }

        // 3. 根据 Filter 找到对应的 Handler
        String filterName = matchedFilter.getClass().getSimpleName();
        ResultHandler handler = ResultHandlerFactory.getHandler(filterName);

        if (handler == null) {
            Log.e("SpeechProcessingState", "Filter 匹配但找不到 Handler: " + filterName);
            ctx.setState(new SpeechErrorState());
            return;
        }

        // 4. 执行 Handler
        handler.handle(ctx.getHandleBlackboard());

        // 5. 处理完成后，进入结果展示状态
        ctx.setState(new SpeechResultDisplayState());
    }
}
```

**关键点**：
- Filter 是"匹配器"，Handler 是"执行器"。
- Filter/Handler 的注册通过配置文件 + 反射工厂实现（day-70 学过，day-88 深入）。
- Handler 的执行结果（如 TTS 文本、UI 页面名）写回 HandleBlackboard，供下一阶段读取。

---

### 5. 阶段 ⑥：结果展示（TTS + UI）

#### 5.1 TTS（Text To Speech）

**TTS** 是将文本转换为语音播报的技术。在车载场景中，结果展示通常同时包含：
- **TTS 播报**：语音告诉用户结果（如"正在为您导航去天安门"）。
- **UI 更新**：屏幕上显示导航界面、路线信息等。

```java
// 源码位置: speechbusiness/src/main/java/.../state/SpeechResultDisplayState.java
public class SpeechResultDisplayState implements ISpeechState {

    @Override
    public void onEnter(SpeechContext ctx) {
        Log.d("SpeechResultDisplayState", "进入结果展示状态");

        // 1. 从 Blackboard 读取业务处理阶段写入的数据
        String ttsText = ctx.getHandleBlackboard().getString("tts_text");
        String uiPage = ctx.getHandleBlackboard().getString("ui_page");

        // 2. 发送 TTS 播报请求（通过 AIDL 调用 SpeechService）
        if (ttsText != null && !ttsText.isEmpty()) {
            try {
                ctx.getSpeechService().startTts(ttsText);
            } catch (RemoteException e) {
                Log.e("SpeechResultDisplayState", "TTS 调用失败", e);
            }
        }

        // 3. 通过 HmiSdkBridge 通知 HMI 更新 UI
        if (uiPage != null) {
            ctx.getHmiSdkBridge().sendMessage(HmiMsgType.SHOW_PAGE,
                    Collections.singletonMap("page", uiPage));
        }

        // 4. 展示完成后，回到空闲态，等待下一次交互
        // 注意：如果有多轮对话需求，可能进入 SpeechContinueState（day-94 讲解）
        ctx.setState(new SpeechIdleState());
    }
}
```

---

### 6. 与 iOS / 前端架构的对比

| 维度 | Android (aiuiassistant2.0) | iOS (SiriKit / 自研) | Web (Dialogflow / 自研) |
|------|---------------------------|---------------------|------------------------|
| 语义分发 | 云端 NLP + 本地 domain 映射 | SiriKit Intent / 自研 NLP | 云端 NLP API |
| 数据传递 | HandleBlackboard（静态 Map）| Intent 对象传递 | Redux / Context 全局状态 |
| 业务处理 | Filter + Handler 模板方法链 | Intent Handler 协议 | Webhook / Cloud Function |
| 结果展示 | TTS 引擎 + HmiSdkBridge | AVSpeechSynthesizer + UIKit | Web Speech API + DOM |
| 多轮对话 | SpeechContinueState | SiriKit Parameters | Session 上下文 |

**关键差异**：
- Android 的 HandleBlackboard 类似于前端的全局状态管理（Redux/Vuex），但更简单（纯 Map），没有不可变约束。
- iOS 的 SiriKit 用 `INIntent` 对象封装语义结果，通过 `INIntentHandler` 协议分发，类型安全更好。
- Web 的语义处理通常在服务端完成，客户端只负责展示结果。

---

## 完整代码示例

下面是一个**命令行可运行**的简化版后 3 阶段模拟，包含 HandleBlackboard、Filter、Handler 和状态流转。

### 文件结构

```
examples/
├── VoiceFlowPart2.java           # 主程序入口
├── data/
│   └── HandleBlackboard.java     # 数据黑板
├── state/
│   ├── ISpeechState.java         # 状态接口
│   ├── SpeechIdleState.java      # 空闲态
│   ├── SpeechDispatchingState.java   # 语义分发态
│   ├── SpeechProcessingState.java    # 业务处理态
│   └── SpeechResultDisplayState.java # 结果展示态
├── filter/
│   ├── RecognizeFilter.java      # Filter 接口
│   ├── NavigationFilter.java     # 导航 Filter
│   └── MusicFilter.java          # 音乐 Filter
├── handler/
│   ├── ResultHandler.java        # Handler 抽象类（模板方法）
│   ├── NavigationResultHandler.java  # 导航 Handler
│   └── MusicResultHandler.java   # 音乐 Handler
└── README.md
```

### 1. `data/HandleBlackboard.java`

```java
package data;

import java.util.HashMap;
import java.util.Map;

/**
 * 数据黑板：跨阶段数据共享。
 * 对应 aiuiassistant2.0 中的 HandleBlackboard。
 */
public class HandleBlackboard {
    private static final Map<String, Object> board = new HashMap<>();

    public static void putString(String key, String value) {
        board.put(key, value);
    }

    public static String getString(String key) {
        return (String) board.get(key);
    }

    public static void putObject(String key, Object value) {
        board.put(key, value);
    }

    @SuppressWarnings("unchecked")
    public static <T> T getObject(String key) {
        return (T) board.get(key);
    }

    public static void clear() {
        board.clear();
    }

    public static void printAll() {
        System.out.println("[Blackboard] 当前数据: " + board);
    }
}
```

### 2. `filter/RecognizeFilter.java`

```java
package filter;

import data.HandleBlackboard;

/**
 * Filter 接口：判断语义结果是否匹配本业务。
 * 对应 aiuiassistant2.0 中的 RecognizeFilter。
 */
public interface RecognizeFilter {
    boolean filter(HandleBlackboard blackboard);
}
```

### 3. `filter/NavigationFilter.java`

```java
package filter;

import data.HandleBlackboard;

public class NavigationFilter implements RecognizeFilter {
    @Override
    public boolean filter(HandleBlackboard blackboard) {
        String domain = HandleBlackboard.getString("domain");
        return "navigation".equals(domain);
    }
}
```

### 4. `filter/MusicFilter.java`

```java
package filter;

import data.HandleBlackboard;

public class MusicFilter implements RecognizeFilter {
    @Override
    public boolean filter(HandleBlackboard blackboard) {
        String domain = HandleBlackboard.getString("domain");
        return "music".equals(domain);
    }
}
```

### 5. `handler/ResultHandler.java`

```java
package handler;

import data.HandleBlackboard;

/**
 * Handler 抽象类：模板方法模式。
 * 对应 aiuiassistant2.0 中的 ResultHandler。
 */
public abstract class ResultHandler {

    public final void handle(HandleBlackboard blackboard) {
        onInit(blackboard);
        boolean legal = onFilterResult(blackboard);
        if (legal) {
            onHandleFilterResultLegal(blackboard);
        }
        onFinally(blackboard);
    }

    protected abstract void onInit(HandleBlackboard blackboard);
    protected abstract boolean onFilterResult(HandleBlackboard blackboard);
    protected abstract void onHandleFilterResultLegal(HandleBlackboard blackboard);
    protected void onFinally(HandleBlackboard blackboard) {}
}
```

### 6. `handler/NavigationResultHandler.java`

```java
package handler;

import data.HandleBlackboard;

public class NavigationResultHandler extends ResultHandler {

    @Override
    protected void onInit(HandleBlackboard blackboard) {
        System.out.println("[NavHandler] 初始化导航服务");
    }

    @Override
    protected boolean onFilterResult(HandleBlackboard blackboard) {
        String destination = HandleBlackboard.getString("destination");
        return destination != null && !destination.isEmpty();
    }

    @Override
    protected void onHandleFilterResultLegal(HandleBlackboard blackboard) {
        String destination = HandleBlackboard.getString("destination");
        System.out.println("[NavHandler] 调用导航 SDK: 规划去 " + destination + " 的路线");

        // 写回结果，供展示阶段使用
        HandleBlackboard.putString("tts_text", "正在为您导航去" + destination);
        HandleBlackboard.putString("ui_page", "navigation");
    }

    @Override
    protected void onFinally(HandleBlackboard blackboard) {
        System.out.println("[NavHandler] 导航处理完成");
    }
}
```

### 7. `handler/MusicResultHandler.java`

```java
package handler;

import data.HandleBlackboard;

public class MusicResultHandler extends ResultHandler {

    @Override
    protected void onInit(HandleBlackboard blackboard) {
        System.out.println("[MusicHandler] 初始化音乐服务");
    }

    @Override
    protected boolean onFilterResult(HandleBlackboard blackboard) {
        String song = HandleBlackboard.getString("song_name");
        return song != null && !song.isEmpty();
    }

    @Override
    protected void onHandleFilterResultLegal(HandleBlackboard blackboard) {
        String song = HandleBlackboard.getString("song_name");
        System.out.println("[MusicHandler] 调用音乐 SDK: 播放 " + song);

        HandleBlackboard.putString("tts_text", "正在为您播放" + song);
        HandleBlackboard.putString("ui_page", "music_player");
    }

    @Override
    protected void onFinally(HandleBlackboard blackboard) {
        System.out.println("[MusicHandler] 音乐处理完成");
    }
}
```

### 8. `state/ISpeechState.java`

```java
package state;

public interface ISpeechState {
    void onEnter(SpeechContext ctx);
    String getStateName();
}
```

### 9. `state/SpeechContext.java`

```java
package state;

import data.HandleBlackboard;

public class SpeechContext {
    private ISpeechState currentState;

    public SpeechContext() {
        HandleBlackboard.clear();
        this.currentState = new SpeechIdleState();
        currentState.onEnter(this);
    }

    public void setState(ISpeechState state) {
        System.out.println("[Context] 状态切换: " + currentState.getStateName()
                + " -> " + state.getStateName());
        this.currentState = state;
        state.onEnter(this);
    }

    public ISpeechState getCurrentState() {
        return currentState;
    }
}
```

### 10. `state/SpeechIdleState.java`

```java
package state;

import data.HandleBlackboard;

public class SpeechIdleState implements ISpeechState {
    @Override
    public void onEnter(SpeechContext ctx) {
        HandleBlackboard.clear();
        System.out.println("[IdleState] 进入空闲态，清空 Blackboard");
    }

    @Override
    public String getStateName() { return "IDLE"; }
}
```

### 11. `state/SpeechDispatchingState.java`

```java
package state;

import data.HandleBlackboard;

public class SpeechDispatchingState implements ISpeechState {

    @Override
    public void onEnter(SpeechContext ctx) {
        System.out.println("[DispatchingState] 进入语义分发态");

        String text = HandleBlackboard.getString("recognize_text");
        System.out.println("[DispatchingState] 识别文本: " + text);

        // 模拟 NLP 结果（实际项目中通过 AIDL 调用云端 NLP）
        if (text.contains("导航")) {
            HandleBlackboard.putString("domain", "navigation");
            HandleBlackboard.putString("destination", "天安门");
        } else if (text.contains("播放") || text.contains("歌")) {
            HandleBlackboard.putString("domain", "music");
            HandleBlackboard.putString("song_name", "青花瓷");
        }

        System.out.println("[DispatchingState] NLP 完成，domain=" + HandleBlackboard.getString("domain"));
        ctx.setState(new SpeechProcessingState());
    }

    @Override
    public String getStateName() { return "DISPATCHING"; }
}
```

### 12. `state/SpeechProcessingState.java`

```java
package state;

import data.HandleBlackboard;
import filter.NavigationFilter;
import filter.RecognizeFilter;
import filter.MusicFilter;
import handler.NavigationResultHandler;
import handler.MusicResultHandler;
import handler.ResultHandler;

import java.util.ArrayList;
import java.util.List;

public class SpeechProcessingState implements ISpeechState {

    @Override
    public void onEnter(SpeechContext ctx) {
        System.out.println("[ProcessingState] 进入业务处理态");

        // 1. 构建 Filter 列表（实际项目中通过工厂 + 配置加载）
        List<RecognizeFilter> filters = new ArrayList<>();
        filters.add(new NavigationFilter());
        filters.add(new MusicFilter());

        // 2. 找到匹配的 Filter
        RecognizeFilter matched = null;
        for (RecognizeFilter filter : filters) {
            if (filter.filter(HandleBlackboard)) {
                matched = filter;
                break;
            }
        }

        if (matched == null) {
            System.out.println("[ProcessingState] 没有匹配的 Filter");
            return;
        }

        System.out.println("[ProcessingState] 匹配到 Filter: " + matched.getClass().getSimpleName());

        // 3. 找到对应的 Handler 并执行（简化版，实际用工厂）
        ResultHandler handler = null;
        if (matched instanceof NavigationFilter) {
            handler = new NavigationResultHandler();
        } else if (matched instanceof MusicFilter) {
            handler = new MusicResultHandler();
        }

        if (handler != null) {
            handler.handle(HandleBlackboard);
        }

        // 4. 进入结果展示态
        ctx.setState(new SpeechResultDisplayState());
    }

    @Override
    public String getStateName() { return "PROCESSING"; }
}
```

### 13. `state/SpeechResultDisplayState.java`

```java
package state;

import data.HandleBlackboard;

public class SpeechResultDisplayState implements ISpeechState {

    @Override
    public void onEnter(SpeechContext ctx) {
        System.out.println("[ResultDisplayState] 进入结果展示态");

        String ttsText = HandleBlackboard.getString("tts_text");
        String uiPage = HandleBlackboard.getString("ui_page");

        if (ttsText != null) {
            System.out.println("[ResultDisplayState] TTS 播报: \"" + ttsText + "\"");
        }
        if (uiPage != null) {
            System.out.println("[ResultDisplayState] UI 跳转: " + uiPage);
        }

        // 展示完成后回到空闲态
        ctx.setState(new SpeechIdleState());
    }

    @Override
    public String getStateName() { return "RESULT_DISPLAY"; }
}
```

### 14. `VoiceFlowPart2.java`

```java
import data.HandleBlackboard;
import state.SpeechContext;
import state.SpeechDispatchingState;

/**
 * 主程序：模拟语音交互后 3 阶段。
 *
 * 编译与运行：
 *   javac -d . VoiceFlowPart2.java data/*.java state/*.java filter/*.java handler/*.java
 *   java VoiceFlowPart2
 */
public class VoiceFlowPart2 {

    public static void main(String[] args) {
        System.out.println("=== 场景 1：导航指令 ===\n");
        simulateInteraction("导航去天安门");

        System.out.println("\n=== 场景 2：音乐指令 ===\n");
        simulateInteraction("播放青花瓷");
    }

    private static void simulateInteraction(String recognizeText) {
        SpeechContext ctx = new SpeechContext();

        // 模拟识别完成后的状态：写入识别文本，进入语义分发
        HandleBlackboard.putString("recognize_text", recognizeText);
        ctx.setState(new SpeechDispatchingState());

        System.out.println("\n最终状态: " + ctx.getCurrentState().getStateName());
        HandleBlackboard.printAll();
    }
}
```

### 编译与运行

```bash
cd examples
javac -d . VoiceFlowPart2.java data/*.java state/*.java filter/*.java handler/*.java
java VoiceFlowPart2
```

**预期输出**：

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
[NavHandler] 调用导航 SDK: 规划去 天安门 的路线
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

---

## 常见错误

### 错误 1：忘记在每次交互开始时清空 HandleBlackboard

```java
// 错误：新的交互开始时没有 clear，导致读到上次的数据
public void onEnter(SpeechContext ctx) {
    // 没有调用 HandleBlackboard.clear()！
    String domain = HandleBlackboard.getString("domain");
    // 如果上次是 navigation，这次用户说"播放音乐"，
    // 但 domain 可能还是 "navigation"（如果 NLP 没覆盖）
}
```

**原因**：HandleBlackboard 是静态 Map，生命周期不绑定于单次交互。如果不手动清空，数据会跨交互残留。

**修正**：在 `SpeechIdleState.onEnter()` 中始终调用 `HandleBlackboard.clear()`。

### 错误 2：Filter 匹配成功但 Handler 找不到

```java
// 错误：Filter 和 Handler 的注册名称不一致
// config/filters.properties:
navigation=com.example.NavigationFilter

// config/handlers.properties:
nav=com.example.NavigationResultHandler  // 名称不一致！
```

**原因**：项目中 Filter 和 Handler 通常通过名称关联。如果配置文件中的 key 不一致，`ResultHandlerFactory.getHandler(filterName)` 会返回 null。

**修正**：确保 Filter 的类名（或配置 key）与 Handler 的配置 key 一致。

### 错误 3：在 Handler 中直接操作 UI，没有通过 HmiSdkBridge

```java
// 错误：Handler 中直接更新 UI
public class NavigationResultHandler extends ResultHandler {
    @Override
    protected void onHandleFilterResultLegal(HandleBlackboard blackboard) {
        MainActivity.getInstance().showNavigationPage();  // 严重错误！
    }
}
```

**原因**：
1. Handler 运行在主线程，但业务处理可能涉及耗时操作（如网络请求），阻塞主线程会导致 ANR。
2. Handler 不应该直接依赖 Activity，这会导致内存泄漏和模块耦合。

**修正**：Handler 只负责执行业务逻辑和写入 Blackboard。UI 更新由 `SpeechResultDisplayState` 通过 `HmiSdkBridge` 统一处理。

---

## 今日作业

请完成 [exercises.md](./exercises.md) 中的练习题。
