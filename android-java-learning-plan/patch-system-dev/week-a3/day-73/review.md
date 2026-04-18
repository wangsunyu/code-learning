# day-73 周末项目参考答案与评分标准

## 评分维度表

| 维度 | 权重 | 说明 |
|------|------|------|
| 功能完整性 | 40% | 状态流转、Filter/Handler、策略切换均正常工作 |
| 代码规范 | 20% | 命名规范、有注释、无编译警告、符合 Java 编码规范 |
| 设计合理性 | 20% | 5 种模式使用恰当，职责划分清晰，无上帝类 |
| 扩展性 | 20% | 新增业务只需新增类 + 改配置，无需改框架代码 |

---

## 参考答案

完整项目代码见 `examples/weekly-demo/` 目录。以下为核心代码摘录。

### 1. 状态机核心

```java
// state/SpeechState.java
package com.example.voiceassistant.state;

public interface SpeechState {
    void onStart(SpeechContext ctx);
    void onStop(SpeechContext ctx, String text);
    void onComplete(SpeechContext ctx, String result);
    void onError(SpeechContext ctx, String errorMsg);
    String getStateName();
}

// context/SpeechContext.java
package com.example.voiceassistant.context;

import com.example.voiceassistant.state.*;

public class SpeechContext {
    private SpeechState currentState;
    private String lastText;

    public SpeechContext() {
        this.currentState = new IdleState();
    }

    public void setState(SpeechState state) {
        System.out.println("[状态切换] " + currentState.getStateName() + " → " + state.getStateName());
        this.currentState = state;
    }

    public void start() { currentState.onStart(this); }
    public void stop(String text) {
        this.lastText = text;
        currentState.onStop(this, text);
    }
    public void complete(String result) { currentState.onComplete(this, result); }
    public void error(String msg) { currentState.onError(this, msg); }

    public String getLastText() { return lastText; }
}
```

### 2. Filter + Handler

```java
// filter/RecognizeFilter.java
package com.example.voiceassistant.filter;

public interface RecognizeFilter {
    boolean match(String text);
    String getFilterName();
}

// handler/ResultHandler.java
package com.example.voiceassistant.handler;

import com.example.voiceassistant.context.SpeechContext;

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

### 3. 工厂 + 反射

```java
// factory/HandlerFactory.java
package com.example.voiceassistant.factory;

import com.example.voiceassistant.handler.ResultHandler;
import java.io.InputStream;
import java.util.*;

public class HandlerFactory {
    private static final Map<String, Class<? extends ResultHandler>> registry = new HashMap<>();

    public static void loadConfig(String path) {
        try (InputStream is = HandlerFactory.class.getClassLoader().getResourceAsStream(path)) {
            Properties props = new Properties();
            props.load(is);
            for (String key : props.stringPropertyNames()) {
                String className = props.getProperty(key).trim();
                Class<?> clazz = Class.forName(className);
                registry.put(key, clazz.asSubclass(ResultHandler.class));
            }
        } catch (Exception e) {
            throw new RuntimeException("加载 Handler 配置失败", e);
        }
    }

    public static ResultHandler createHandler(String name) {
        Class<? extends ResultHandler> clazz = registry.get(name);
        if (clazz == null) return null;
        try {
            return clazz.getDeclaredConstructor().newInstance();
        } catch (Exception e) {
            throw new RuntimeException("创建 Handler 失败: " + name, e);
        }
    }
}
```

### 4. 门面

```java
// facade/VoiceFacade.java
package com.example.voiceassistant.facade;

import com.example.voiceassistant.context.SpeechContext;
import com.example.voiceassistant.factory.*;
import com.example.voiceassistant.filter.RecognizeFilter;
import com.example.voiceassistant.handler.ResultHandler;
import com.example.voiceassistant.strategy.DisplayStrategy;

public class VoiceFacade {
    private DisplayStrategy currentStrategy;

    public void setDisplayStrategy(DisplayStrategy strategy) {
        this.currentStrategy = strategy;
    }

    public void processVoiceResult(String text, SpeechContext ctx) {
        // 1. 查找 Filter
        for (String key : FilterFactory.getKeys()) {
            RecognizeFilter filter = FilterFactory.createFilter(key);
            if (filter != null && filter.match(text)) {
                System.out.println("[Filter] " + filter.getFilterName() + " 匹配成功");

                // 2. 查找 Handler
                ResultHandler handler = HandlerFactory.createHandler(key);
                if (handler != null) {
                    handler.handle(text, ctx);
                }

                // 3. 展示结果
                if (currentStrategy != null) {
                    currentStrategy.display(text);
                }
                return;
            }
        }
        System.out.println("[Facade] 未匹配到任何业务类型");
    }
}
```

### 5. 主程序

```java
// Main.java
package com.example.voiceassistant;

import com.example.voiceassistant.command.CommandParser;
import com.example.voiceassistant.context.SpeechContext;
import com.example.voiceassistant.facade.VoiceFacade;
import com.example.voiceassistant.factory.*;
import com.example.voiceassistant.strategy.DialogModeStrategy;

import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        // 加载配置
        FilterFactory.loadConfig("filters.properties");
        HandlerFactory.loadConfig("handlers.properties");
        StrategyFactory.loadConfig("strategies.properties");

        SpeechContext ctx = new SpeechContext();
        VoiceFacade facade = new VoiceFacade();
        facade.setDisplayStrategy(new DialogModeStrategy());
        CommandParser parser = new CommandParser(ctx, facade);

        Scanner scanner = new Scanner(System.in);
        System.out.println("=== 简易语音助手 ===");
        System.out.println("支持命令: start | stop <文本> | mode <dialog|out> | quit");

        while (true) {
            System.out.print("> ");
            String line = scanner.nextLine().trim();
            if (line.isEmpty()) continue;

            if ("quit".equals(line)) {
                System.out.println("再见！");
                break;
            }

            parser.parse(line);
        }
    }
}
```

---

## 常见错误提醒

1. **工厂加载配置文件路径错误**
   - 错误：`getResourceAsStream("filters.properties")` 但文件在 `resources/filters.properties`。
   - 正确：路径应为 `"filters.properties"`，因为 `resources` 是 classpath 根目录。

2. **反射创建实例时类名写错**
   - 错误：`com.example.filter.NavigationFilter`（包名层级不对）。
   - 正确：`com.example.voiceassistant.filter.NavigationFilter`。

3. **状态转换逻辑写在 Main 里，而不是状态类里**
   - 错误：`Main` 中判断 `if (state == "IDLE") ctx.setState(new RecordingState())`。
   - 正确：状态转换由状态类自己决定（`IdleState.onStart` 中调用 `ctx.setState(new RecordingState())`）。

4. **Handler 的模板方法没有声明 final**
   - 如果子类可以重写 `handle()`，就破坏了固定流程。

5. **门面类里写了业务判断逻辑**
   - 门面只做"调用编排"，业务判断（如 Filter 匹配）应该在 Filter/Handler 中。

6. **新增业务时修改了工厂代码**
   - 如果新增 `NewsHandler` 时需要改 `HandlerFactory.java`，说明工厂实现有误。正确做法是只改 `handlers.properties`。
