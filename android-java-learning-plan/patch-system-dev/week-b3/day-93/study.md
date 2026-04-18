# day-93: 新增业务的完整流程 —— 从零设计 Mock 业务

## 学习目标

1. 能独立设计一个完整的 Mock 业务（Filter + Handler + 配置 + 工厂注册），理解新增业务的最小改动集。
2. 能说明 Filter 的匹配逻辑和 Handler 的处理逻辑如何协作，画出从"语音输入 → Filter 匹配 → Handler 处理 → 结果输出"的完整链路。
3. 能在真实项目中找到 Filter/Handler 的模板类，并依葫芦画瓢写出新的业务类。

## 前置知识

- **Week A3 (day-69)**：模板方法模式。Handler 是模板方法模式的典型应用。
- **Week A3 (day-70)**：工厂模式 + 反射。Filter 和 Handler 的注册依赖工厂 + 配置。
- **Week A3 (day-73)**：简易语音助手状态机。你已经实现过 Filter + Handler + properties 配置。
- **Week B2 (day-88)**：Filter/Handler 链。你需要理解 Filter 的 `onFilter()` 和 Handler 的 `onHandleFilterResultLegal()` 的调用时机。

## 项目文档导读

| 文档路径 | 核心内容 | 今日阅读重点 |
|---------|---------|-------------|
| `analysis-docs/20-callchains/22-state-and-handle-chain.md` | Filter/Handler 调用链 | 第 2 节"Filter 匹配机制"、第 3 节"Handler 处理流程" |
| `analysis-docs/23-configuration-driven-architecture.md` | 配置驱动架构 | 第 4 节"新增业务的步骤清单" |
| `learn-docs/11-reference/design-patterns.md` | 设计模式参考 | "模板方法模式在 Handler 中的应用" |

> 阅读建议：先通读 `22-state-and-handle-chain.md` 的 Filter/Handler 章节，理解调用链的顺序；再阅读 `23-configuration-driven-architecture.md` 的"新增业务步骤"，对照今日示例验证。

## 核心概念讲解

### 1. 新增业务的完整步骤

在 `aiuiassistant2.0` 中新增一个业务（如"笑话"），需要修改的文件清单：

```
步骤 1: 创建 Filter 类
  └─ speechbusiness/src/main/java/.../filter/JokeFilter.java

步骤 2: 创建 Handler 类
  └─ speechbusiness/src/main/java/.../handler/JokeHandler.java

步骤 3: 注册到配置文件
  └─ speechbusiness/src/main/assets/subsystem/xxx/speech.properties
     添加: handler.joke=com.iflytek.aiui.assistant.speech.handler.JokeHandler

步骤 4: （可选）如果 Filter 需要动态注册
  └─ 修改 FilterFactory 或相关初始化代码

步骤 5: 编译验证
  └─ ./gradlew assembleChery_mega_e0yfl_8295Debug
```

**核心原则**：新增业务**不需要修改工厂的核心逻辑**，只需要：
1. 新增类（Filter + Handler）
2. 修改配置文件（properties）

### 2. Filter 的职责

Filter 负责判断"这条语音指令是否属于我这个业务"。

```java
public interface RecognizeFilter {
    /**
     * 判断是否匹配当前业务
     * @param nlpResult 语义理解结果（或原始文本）
     * @return true=匹配，false=不匹配
     */
    boolean onFilter(NlpResult nlpResult);

    /**
     * 获取业务类型标识
     */
    String getBizType();
}
```

Filter 的匹配方式通常有：

| 匹配方式 | 示例 | 适用场景 |
|---------|------|---------|
| 关键词匹配 | `text.contains("笑话")` | 简单指令 |
| 语义槽匹配 | `nlpResult.getSlot("category").equals("joke")` | 结构化语义 |
| 正则匹配 | `Pattern.matches("讲个.*笑话", text)` | 变体指令 |
| 置信度过滤 | `confidence > threshold` | 模糊匹配 |

### 3. Handler 的职责（模板方法模式）

Handler 负责"处理匹配到的业务指令"。采用模板方法模式，定义算法骨架：

```java
public abstract class ResultHandler {

    /**
     * 模板方法：定义处理流程，子类不能重写
     */
    public final void handle(NlpResult result, HandleBlackboard board) {
        onInit(result, board);                    // 步骤 1: 初始化
        boolean match = onFilterResult(result);   // 步骤 2: 二次过滤
        if (match) {
            onHandleFilterResultLegal(result, board); // 步骤 3: 真正处理
        }
        onFinally(result, board);                 // 步骤 4: 清理
    }

    protected abstract void onInit(NlpResult result, HandleBlackboard board);
    protected abstract boolean onFilterResult(NlpResult result);
    protected abstract void onHandleFilterResultLegal(NlpResult result, HandleBlackboard board);
    protected void onFinally(NlpResult result, HandleBlackboard board) {}
}
```

子类只需要实现抽象方法，无需关心调用顺序。

### 4. 从语音输入到结果输出的完整链路

```
用户说: "讲个笑话"
    │
    ▼
[语音识别] → 文本: "讲个笑话"
    │
    ▼
[语义理解 NLP] → NlpResult { bizType: "joke", slots: {} }
    │
    ▼
[Filter 匹配] ───────────────────────────┐
    │                                     │
    ▼                                     │
NavigationFilter.onFilter() → false       │
MusicFilter.onFilter() → false            │
JokeFilter.onFilter() → true  ◄───────────┘
    │
    ▼
[工厂创建 Handler]
HandlerFactory.create("joke") → JokeHandler
    │
    ▼
[Handler 处理]
JokeHandler.handle(result, board)
    ├── onInit() → 准备资源
    ├── onFilterResult() → true（确认匹配）
    ├── onHandleFilterResultLegal() → 查询笑话内容，写入 board
    └── onFinally() → 释放资源
    │
    ▼
[结果展示]
从 board 读取笑话文本 → TTS 播报
```

### 「项目源码对照」

#### 对照 1：Filter 接口与实现

源码位置：`speechbusiness/src/main/java/com/iflytek/aiui/assistant/speech/filter/RecognizeFilter.java`

```java
package com.iflytek.aiui.assistant.speech.filter;

import com.iflytek.aiui.assistant.nlp.NlpResult;

/**
 * 识别过滤器接口
 * 每个业务模块实现此接口，用于判断语义结果是否属于该业务
 */
public interface RecognizeFilter {

    /**
     * 过滤判断
     * @param nlpResult 语义理解结果
     * @return true 表示该语义结果应由本业务处理
     */
    boolean onFilter(NlpResult nlpResult);

    /**
     * 获取业务类型，用于日志和调试
     */
    String getBizType();

    /**
     * 获取优先级，数字越小优先级越高
     * 用于多个 Filter 同时匹配时的排序
     */
    default int getPriority() {
        return 100;
    }
}
```

#### 对照 2：Handler 抽象类

源码位置：`speechbusiness/src/main/java/com/iflytek/aiui/assistant/speech/handler/ResultHandler.java`

```java
package com.iflytek.aiui.assistant.speech.handler;

import com.iflytek.aiui.assistant.nlp.NlpResult;
import com.iflytek.aiui.assistant.speech.HandleBlackboard;

/**
 * 结果处理器抽象类（模板方法模式）
 * 子类只需实现抽象方法，无需关心调用顺序和异常处理
 */
public abstract class ResultHandler {

    private static final String TAG = "ResultHandler";

    /**
     * 模板方法：定义处理流程
     * final 修饰，子类不可重写
     */
    public final void handle(NlpResult result, HandleBlackboard board) {
        try {
            onInit(result, board);

            boolean match = onFilterResult(result);
            if (match) {
                onHandleFilterResultLegal(result, board);
            } else {
                Log.d(TAG, getClass().getSimpleName() + " 二次过滤未通过");
            }
        } catch (Exception e) {
            Log.e(TAG, "Handler 处理异常: " + getClass().getSimpleName(), e);
            onError(result, board, e);
        } finally {
            onFinally(result, board);
        }
    }

    protected abstract void onInit(NlpResult result, HandleBlackboard board);
    protected abstract boolean onFilterResult(NlpResult result);
    protected abstract void onHandleFilterResultLegal(NlpResult result, HandleBlackboard board);

    protected void onError(NlpResult result, HandleBlackboard board, Exception e) {
        // 默认错误处理：将错误信息写入 blackboard
        board.putString("error", e.getMessage());
    }

    protected void onFinally(NlpResult result, HandleBlackboard board) {
        // 子类可选择性重写
    }
}
```

#### 对照 3：已有的 Handler 实现（如 NavigationHandler）

源码位置：`speechbusiness/src/main/java/com/iflytek/aiui/assistant/speech/handler/NavigationHandler.java`

```java
package com.iflytek.aiui.assistant.speech.handler;

import com.iflytek.aiui.assistant.nlp.NlpResult;
import com.iflytek.aiui.assistant.speech.HandleBlackboard;

/**
 * 导航处理器
 */
public class NavigationHandler extends ResultHandler {

    @Override
    protected void onInit(NlpResult result, HandleBlackboard board) {
        Log.d("NavigationHandler", "初始化导航处理");
    }

    @Override
    protected boolean onFilterResult(NlpResult result) {
        // 二次确认：语义类型必须是导航
        return "navigation".equals(result.getBizType());
    }

    @Override
    protected void onHandleFilterResultLegal(NlpResult result, HandleBlackboard board) {
        // 提取目的地
        String destination = result.getSlotValue("destination");
        if (destination == null) {
            destination = result.getRawText(); // 兜底：使用原始文本
        }

        // 写入 blackboard，供后续展示/TTS 使用
        board.putString("tts_text", "正在为您规划到" + destination + "的路线");
        board.putString("action", "start_navigation");
        board.putString("destination", destination);

        Log.i("NavigationHandler", "导航目的地: " + destination);
    }
}
```

## 完整代码示例

### 示例 1：Mock "笑话" 业务的完整实现

以下是一个独立的 Java 命令行项目，模拟新增"笑话"业务的完整流程：

```java
// examples/MockBusinessDemo.java
package com.example.mockbusiness;

import java.util.*;

/**
 * 模拟在 aiuiassistant2.0 中新增一个"笑话"业务
 * 包含：Filter + Handler + 配置 + 工厂
 */
public class MockBusinessDemo {

    // ========== 1. 领域层接口/基类（sysDomain）==========

    interface RecognizeFilter {
        boolean onFilter(String text);
        String getBizType();
    }

    static abstract class ResultHandler {
        public final void handle(String text, HandleBlackboard board) {
            onInit(text, board);
            boolean match = onFilterResult(text);
            if (match) {
                onHandleFilterResultLegal(text, board);
            }
            onFinally(text, board);
        }
        protected abstract void onInit(String text, HandleBlackboard board);
        protected abstract boolean onFilterResult(String text);
        protected abstract void onHandleFilterResultLegal(String text, HandleBlackboard board);
        protected void onFinally(String text, HandleBlackboard board) {}
    }

    static class HandleBlackboard {
        private Map<String, String> data = new HashMap<>();
        public void putString(String key, String value) { data.put(key, value); }
        public String getString(String key) { return data.get(key); }
    }

    // ========== 2. 已有业务（导航、音乐）==========

    static class NavigationFilter implements RecognizeFilter {
        public boolean onFilter(String text) { return text.contains("导航"); }
        public String getBizType() { return "navigation"; }
    }

    static class MusicFilter implements RecognizeFilter {
        public boolean onFilter(String text) { return text.contains("播放"); }
        public String getBizType() { return "music"; }
    }

    static class NavigationHandler extends ResultHandler {
        protected void onInit(String text, HandleBlackboard board) {}
        protected boolean onFilterResult(String text) { return text.contains("导航"); }
        protected void onHandleFilterResultLegal(String text, HandleBlackboard board) {
            board.putString("result", "[导航] 规划路线");
        }
    }

    static class MusicHandler extends ResultHandler {
        protected void onInit(String text, HandleBlackboard board) {}
        protected boolean onFilterResult(String text) { return text.contains("播放"); }
        protected void onHandleFilterResultLegal(String text, HandleBlackboard board) {
            board.putString("result", "[音乐] 播放歌曲");
        }
    }

    // ========== 3. 新增业务：笑话（这是你需要写的部分）==========

    static class JokeFilter implements RecognizeFilter {
        @Override
        public boolean onFilter(String text) {
            // 匹配关键词：笑话、段子、讲个
            return text.contains("笑话") || text.contains("段子");
        }

        @Override
        public String getBizType() {
            return "joke";
        }
    }

    static class JokeHandler extends ResultHandler {
        private static final List<String> JOKES = Arrays.asList(
            "为什么程序员总是分不清圣诞节和万圣节？因为 31 OCT = 25 DEC。",
            "一个 SQL 语句走进酒吧，走到两张表旁边问：'我可以 join 你们吗？'",
            "程序员最讨厌的四件事：写注释、写文档、别人不写注释、别人不写文档。"
        );

        @Override
        protected void onInit(String text, HandleBlackboard board) {
            System.out.println("[JokeHandler] 初始化笑话处理");
        }

        @Override
        protected boolean onFilterResult(String text) {
            // 二次确认
            return text.contains("笑话") || text.contains("段子");
        }

        @Override
        protected void onHandleFilterResultLegal(String text, HandleBlackboard board) {
            Random random = new Random();
            String joke = JOKES.get(random.nextInt(JOKES.size()));
            board.putString("result", "[笑话] " + joke);
            board.putString("tts_text", joke);
            System.out.println("[JokeHandler] 返回笑话: " + joke);
        }

        @Override
        protected void onFinally(String text, HandleBlackboard board) {
            System.out.println("[JokeHandler] 处理完成");
        }
    }

    // ========== 4. 工厂与配置（模拟）==========

    static class FilterFactory {
        private static List<RecognizeFilter> filters = new ArrayList<>();
        static {
            filters.add(new NavigationFilter());
            filters.add(new MusicFilter());
            filters.add(new JokeFilter()); // 新增：注册笑话 Filter
        }
        public static List<RecognizeFilter> getFilters() { return filters; }
    }

    static class HandlerFactory {
        private static Map<String, ResultHandler> handlers = new HashMap<>();
        static {
            handlers.put("navigation", new NavigationHandler());
            handlers.put("music", new MusicHandler());
            handlers.put("joke", new JokeHandler()); // 新增：注册笑话 Handler
        }
        public static ResultHandler getHandler(String bizType) {
            return handlers.get(bizType);
        }
    }

    // ========== 5. 主流程模拟 ==========

    public static void main(String[] args) {
        String[] testInputs = {
            "导航到天安门",
            "播放周杰伦的歌",
            "讲个笑话",
            "来个段子"
        };

        for (String input : testInputs) {
            System.out.println("\n============================");
            System.out.println("用户输入: " + input);

            // 1. Filter 匹配
            String matchedBiz = null;
            for (RecognizeFilter filter : FilterFactory.getFilters()) {
                if (filter.onFilter(input)) {
                    matchedBiz = filter.getBizType();
                    System.out.println("[Filter] " + filter.getClass().getSimpleName() + " 匹配成功");
                    break; // 简单场景：取第一个匹配
                }
            }

            if (matchedBiz == null) {
                System.out.println("[Filter] 无匹配业务");
                continue;
            }

            // 2. Handler 处理
            ResultHandler handler = HandlerFactory.getHandler(matchedBiz);
            if (handler != null) {
                HandleBlackboard board = new HandleBlackboard();
                handler.handle(input, board);
                System.out.println("[结果] " + board.getString("result"));
            }
        }
    }
}
```

编译运行：

```bash
cd examples
javac MockBusinessDemo.java
java com.example.mockbusiness.MockBusinessDemo
```

预期输出：

```
============================
用户输入: 导航到天安门
[Filter] NavigationFilter 匹配成功
[结果] [导航] 规划路线

============================
用户输入: 播放周杰伦的歌
[Filter] MusicFilter 匹配成功
[结果] [音乐] 播放歌曲

============================
用户输入: 讲个笑话
[Filter] JokeFilter 匹配成功
[JokeHandler] 初始化笑话处理
[JokeHandler] 返回笑话: 为什么程序员总是分不清圣诞节和万圣节？因为 31 OCT = 25 DEC。
[JokeHandler] 处理完成
[结果] [笑话] 为什么程序员总是分不清圣诞节和万圣节？因为 31 OCT = 25 DEC。

============================
用户输入: 来个段子
[Filter] JokeFilter 匹配成功
[JokeHandler] 初始化笑话处理
[JokeHandler] 返回笑话: 一个 SQL 语句走进酒吧...
[JokeHandler] 处理完成
[结果] [笑话] 一个 SQL 语句走进酒吧...
```

## 常见错误

### 错误 1：Filter 匹配逻辑过于宽泛，导致误匹配

```java
// WRONG: 匹配条件太宽泛
public boolean onFilter(String text) {
    return text.contains("个"); // "个"字太常见，会误匹配大量指令
}
```

**原因**：Filter 的匹配条件应该足够具体，避免与其他业务冲突。

**修正**：使用更具体的关键词组合，或结合语义类型判断。

```java
public boolean onFilter(String text) {
    return text.contains("笑话") || text.contains("段子");
}
```

### 错误 2：Handler 中直接操作 UI，导致跨线程异常

```java
// WRONG: 在 Handler 中直接更新 UI
protected void onHandleFilterResultLegal(String text, HandleBlackboard board) {
    textView.setText("笑话内容"); // Handler 可能在后台线程执行！
}
```

**原因**：Handler 的处理逻辑通常在后台线程（Binder 线程池或工作线程）中执行。

**修正**：将结果写入 `HandleBlackboard`，由主线程的回调读取并更新 UI。

### 错误 3：新增 Handler 后忘记注册到工厂或配置

```java
// WRONG: 写了 JokeHandler 类，但工厂/配置中没有注册
// Filter 匹配到了 "joke"，但 HandlerFactory.create("joke") 返回 null
```

**原因**：配置驱动架构要求"类 + 配置"双注册。只写类不注册，工厂找不到实现。

**修正**：新增类后，务必检查：
1. Filter 是否已加入 Filter 列表（或配置）
2. Handler 是否已在 `speech.properties` 中配置
3. 是否已重新编译

## 今日作业

请完成 [exercises.md](./exercises.md) 中的题目。
