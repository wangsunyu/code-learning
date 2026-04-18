# day-72 习题参考答案与评分标准

## 评分维度表

| 维度 | 权重 | 说明 |
|------|------|------|
| SilentModeStrategy 正确实现 | 25% | 实现 DisplayStrategy，输出符合静默语义 |
| StrategyFactory 实现 | 25% | 工厂缓存策略实例，支持默认回退 |
| 模板方法 + 策略组合（选做） | 20% | ResultProcessor 骨架正确，策略动态切换 |
| 代码规范 | 15% | 命名规范，无编译错误，注释清晰 |
| 设计理解 | 15% | 能区分状态模式与策略模式的适用场景 |

---

## 参考答案：练习 1

### `strategy/SilentModeStrategy.java`

```java
package strategy;

public class SilentModeStrategy implements DisplayStrategy {
    @Override
    public void display(String text) {
        System.out.println("[SilentMode] 静默处理，不展示: " + text);
    }

    @Override
    public String getModeName() {
        return "SILENTMODE";
    }
}
```

### `CombinedPatternApp.java` 验证片段

```java
System.out.println("========== 场景：静默模式 ==========");
VoiceSdkFacade facade = new VoiceSdkFacade();
facade.setDisplayStrategy(new SilentModeStrategy());

VoiceContext ctx = new VoiceContext(facade);
ctx.setLastResult("测试文本");
ctx.sendEvent("START");
ctx.sendEvent("STOP");
```

---

## 参考答案：练习 2

### `factory/StrategyFactory.java`

```java
package factory;

import strategy.*;
import java.util.HashMap;
import java.util.Map;

public class StrategyFactory {
    private static final Map<String, DisplayStrategy> cache = new HashMap<>();

    static {
        cache.put("DIALOGMODE", new DialogModeStrategy());
        cache.put("OUTMODE", new OutModeStrategy());
        cache.put("SILENTMODE", new SilentModeStrategy());
    }

    public static DisplayStrategy getStrategy(String mode) {
        DisplayStrategy strategy = cache.get(mode);
        if (strategy == null) {
            System.out.println("[StrategyFactory] 未知模式: " + mode + "，使用默认 DIALOGMODE");
            return cache.get("DIALOGMODE");
        }
        return strategy;
    }
}
```

### `CombinedPatternApp.java` 使用工厂

```java
DisplayStrategy strategy = StrategyFactory.getStrategy("SILENTMODE");
facade.setDisplayStrategy(strategy);
```

---

## 参考答案：练习 3（选做）

### `processor/ResultProcessor.java`

```java
package processor;

import facade.VoiceSdkFacade;
import factory.StrategyFactory;
import strategy.DisplayStrategy;

public abstract class ResultProcessor {
    protected final VoiceSdkFacade facade;

    public ResultProcessor(VoiceSdkFacade facade) {
        this.facade = facade;
    }

    /**
     * 模板方法：定义处理结果的固定流程。
     */
    public final void process(String result, String mode) {
        onBeforeProcess();

        DisplayStrategy strategy = StrategyFactory.getStrategy(mode);
        facade.setDisplayStrategy(strategy);

        onProcess(result);
        facade.showResult(result);

        onAfterProcess();
    }

    protected void onBeforeProcess() {
        // 钩子：默认空实现
    }

    protected abstract void onProcess(String result);

    protected void onAfterProcess() {
        // 钩子：默认空实现
    }
}
```

### `processor/NavigationProcessor.java`

```java
package processor;

import facade.VoiceSdkFacade;

public class NavigationProcessor extends ResultProcessor {
    public NavigationProcessor(VoiceSdkFacade facade) {
        super(facade);
    }

    @Override
    protected void onProcess(String result) {
        System.out.println("[NavigationProcessor] 规划路线到: " + result);
    }
}
```

### `processor/MusicProcessor.java`

```java
package processor;

import facade.VoiceSdkFacade;

public class MusicProcessor extends ResultProcessor {
    public MusicProcessor(VoiceSdkFacade facade) {
        super(facade);
    }

    @Override
    protected void onProcess(String result) {
        System.out.println("[MusicProcessor] 搜索歌曲: " + result);
    }
}
```

### 测试片段

```java
VoiceSdkFacade facade = new VoiceSdkFacade();

ResultProcessor nav = new NavigationProcessor(facade);
nav.process("天安门", "DIALOGMODE");
System.out.println();
nav.process("天安门", "OUTMODE");
```

---

## 常见错误提醒

1. **策略工厂返回的实例被多个线程共享时出问题**
   - 如果策略类内部有可变状态（如计数器），缓存会导致线程安全问题。
   - 解决：策略保持无状态，或每次新建实例（不缓存）。

2. **模板方法中把策略选择写死**
   - 错误现象：`process(String result)` 内部硬编码 `new DialogModeStrategy()`。
   - 原因：这就失去了策略模式的意义。策略应该通过参数传入或从配置读取。

3. **SilentModeStrategy 里还是做了展示操作**
   - 错误现象：`display()` 里调用了 `System.out.println(...)` 之外，还调用了其他 UI 操作。
   - 原因：静默模式的语义是"完全不展示"，任何 UI 操作都违反语义。

4. **分不清何时用状态模式、何时用策略模式**
   - 状态模式：对象内部状态变化导致行为变化（如录音态 vs 空闲态）。
   - 策略模式：外部选择不同算法做同一件事（如对话展示 vs 直接执行）。
   - 判断方法：如果切换是"对象生命周期的一部分"，用状态模式；如果是"用户/配置的选择"，用策略模式。
