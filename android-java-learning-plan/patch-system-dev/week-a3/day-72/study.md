# day-72：策略模式 + 组合应用

## 学习目标

1. 理解策略模式的核心思想：定义算法族，分别封装起来，让它们可以互相替换。
2. 能将状态模式、模板方法、工厂、门面、策略模式组合使用，构建可扩展的业务框架。
3. 能在 aiuiassistant2.0 中识别不同 dialogMode（DIALOGMODE / OUTMODE）的策略切换机制。

## 前置知识

- 状态模式（day-68）
- 模板方法模式（day-69）
- 工厂模式 + 反射（day-70）
- 门面模式（day-71）
- Java 接口与多态（day-04）

---

## 核心概念讲解

### 1. 定义和用法

**策略模式（Strategy Pattern）** 是一种行为型设计模式，它定义了一系列算法，并将每个算法封装起来，使它们可以互相替换。策略模式让算法的变化独立于使用算法的客户。

说人话：**做同一件事有多种做法，把每种做法做成一个独立的"策略"类，运行时根据需要切换。**

#### 经典结构

```
Context（上下文）      → 持有 Strategy 引用，调用其方法
    │
    ▼
Strategy（策略接口）   → 定义算法接口
    │
    ├── StrategyA      → 具体算法 A
    └── StrategyB      → 具体算法 B
```

#### 与状态模式的区别

| 模式 | 关注点 | 切换时机 | 典型场景 |
|------|--------|----------|----------|
| 状态模式 | **对象内部状态**决定行为 | 状态自动流转（事件触发） | 语音交互状态机 |
| 策略模式 | **外部选择**决定算法 | 运行时由客户端指定 | 排序算法切换、支付方式选择 |

状态模式是"对象自己决定用什么行为"，策略模式是"别人告诉对象用什么行为"。

#### 生活例子

去机场有多种策略：
- `TaxiStrategy`：打车，快但贵
- `SubwayStrategy`：地铁，便宜但慢
- `BusStrategy`：机场大巴，中等

`TripPlanner`（上下文）根据用户的预算和时间要求，选择不同的策略。

---

### 2. Swift / JS 对比

#### 对比 1：策略模式的实现

| 特性 | Java（接口 + 实现类） | Swift（协议 + 结构体/类） | JavaScript（对象/函数） |
|------|---------------------|------------------------|----------------------|
| 策略定义 | `interface Strategy { void execute(); }` | `protocol Strategy { func execute() }` | `{ execute: () => {} }` |
| 具体策略 | `class StrategyA implements Strategy { ... }` | `struct StrategyA: Strategy { ... }` | `const strategyA = { execute() {...} }` |
| 上下文切换 | `context.setStrategy(new StrategyA());` | `context.strategy = StrategyA()` | `context.strategy = strategyA` |
| 类型安全 | 编译期检查 | 编译期检查 | 运行期检查 |

**关键差异**：
- Java/Swift 都需要显式定义接口/协议，实现类必须遵守契约。
- JS 的策略可以是任意对象或函数，灵活性最高但最容易出错。
- Swift 的协议扩展可以给策略提供默认实现，Java 8+ 接口也可以有 `default` 方法。

#### 对比 2：运行时切换策略

```java
// Java：通过 setter 注入策略
TripPlanner planner = new TripPlanner();
planner.setStrategy(new TaxiStrategy());
int cost = planner.calculateCost(distance);  // 按打车计算

planner.setStrategy(new SubwayStrategy());
cost = planner.calculateCost(distance);      // 按地铁计算
```

```swift
// Swift：直接赋值
var planner = TripPlanner()
planner.strategy = TaxiStrategy()
let cost1 = planner.calculateCost(distance)

planner.strategy = SubwayStrategy()
let cost2 = planner.calculateCost(distance)
```

```javascript
// JavaScript：直接替换函数
const planner = {
    strategy: taxiStrategy,
    calculateCost(distance) {
        return this.strategy(distance);
    }
};
planner.strategy = subwayStrategy;
```

---

### 3. 设计意图与原理

**意图**：把一组可互换的算法封装起来，消除大量的条件判断（`if-else` 或 `switch`）。

**什么时候用**：
- 一个类定义了多种行为，且这些行为在这个类的操作中以多个条件语句的形式出现。
- 需要动态地在几种算法中选择一种。
- 算法需要独立于使用它的客户而变化。

**好处**：
1. **消除条件分支**：不用写 `if (type == A) { ... } else if (type == B) { ... }`。
2. **易于扩展**：新增策略只需新增类，不改现有代码。
3. **可复用**：策略类可以在不同的上下文中复用。

**代价**：
- 客户端必须知道有哪些策略可供选择（虽然不需要知道怎么实现）。
- 策略增多时类数量增加。

---

### 4. 项目中的应用：aiuiassistant2.0 的 DialogMode 策略

aiuiassistant2.0 中，语音交互结果展示有两种模式：
- **DIALOGMODE（对话模式）**：展示对话气泡，支持多轮交互。
- **OUTMODE（输出模式）**：直接执行指令，不展示对话 UI。

这两种模式对同一条识别结果的处理方式完全不同，因此使用策略模式封装：

```java
// 源码位置: speechbusiness/src/main/java/.../strategy/DialogStrategy.java
public interface DialogStrategy {
    void displayResult(SpeechContext ctx, Result result);
    boolean supportSecondaryInteraction();
}

// 对话模式策略
public class DialogModeStrategy implements DialogStrategy {
    @Override
    public void displayResult(SpeechContext ctx, Result result) {
        // 1. 展示对话气泡
        ctx.getHmiSdkBridge().showDialogBubble(result.getText());
        // 2. 如果有追问，进入 SpeechContinueState
        if (result.needConfirm()) {
            ctx.setState(new SpeechContinueState());
        }
    }

    @Override
    public boolean supportSecondaryInteraction() {
        return true;  // 支持二次交互
    }
}

// 输出模式策略
public class OutModeStrategy implements DialogStrategy {
    @Override
    public void displayResult(SpeechContext ctx, Result result) {
        // 直接执行，不展示对话 UI
        ctx.getHmiSdkBridge().executeCommand(result.getCommand());
    }

    @Override
    public boolean supportSecondaryInteraction() {
        return false;  // 不支持二次交互
    }
}
```

**上下文中的使用**：

```java
// 源码位置: speechbusiness/src/main/java/.../handle/ResultHandler.java
public abstract class ResultHandler {
    protected DialogStrategy dialogStrategy;

    public ResultHandler(DialogStrategy strategy) {
        this.dialogStrategy = strategy;
    }

    public final void handle(Result result) {
        onInit();
        boolean legal = onFilterResult(result);
        if (legal) {
            onHandleFilterResultLegal(result);
            // 使用策略展示结果
            dialogStrategy.displayResult(getContext(), result);
        }
        onFinally();
    }
}
```

> 这里同时使用了**模板方法模式**（`handle()` 定义流程）和**策略模式**（`DialogStrategy` 封装展示逻辑），是设计模式组合应用的典型例子。

---

## 完整代码示例

下面是一个命令行可运行的"语音结果展示框架"，综合使用了本周学过的所有 5 种设计模式。

### 文件结构

```
examples/
├── CombinedPatternApp.java           # 主程序入口
├── state/
│   ├── SpeechState.java              # 状态接口
│   ├── IdleState.java                # 空闲态
│   └── RecordingState.java           # 录音态
├── strategy/
│   ├── DisplayStrategy.java          # 策略接口
│   ├── DialogModeStrategy.java       # 对话模式
│   └── OutModeStrategy.java          # 输出模式
├── facade/
│   └── VoiceSdkFacade.java           # 门面：封装 SDK 调用
└── README.md
```

### 1. `state/SpeechState.java`

```java
package state;

/**
 * 状态接口（状态模式）。
 */
public interface SpeechState {
    void onEvent(String event, VoiceContext ctx);
    String getName();
}
```

### 2. `state/IdleState.java`

```java
package state;

/**
 * 空闲态。
 */
public class IdleState implements SpeechState {
    @Override
    public void onEvent(String event, VoiceContext ctx) {
        if ("START".equals(event)) {
            System.out.println("[IdleState] 开始录音");
            ctx.changeState(new RecordingState());
        } else {
            System.out.println("[IdleState] 忽略事件: " + event);
        }
    }

    @Override
    public String getName() {
        return "IDLE";
    }
}
```

### 3. `state/RecordingState.java`

```java
package state;

/**
 * 录音态。
 */
public class RecordingState implements SpeechState {
    @Override
    public void onEvent(String event, VoiceContext ctx) {
        if ("STOP".equals(event)) {
            System.out.println("[RecordingState] 停止录音，进入处理");
            ctx.processResult();
            ctx.changeState(new IdleState());
        } else {
            System.out.println("[RecordingState] 忽略事件: " + event);
        }
    }

    @Override
    public String getName() {
        return "RECORDING";
    }
}
```

### 4. `strategy/DisplayStrategy.java`

```java
package strategy;

/**
 * 展示策略接口（策略模式）。
 */
public interface DisplayStrategy {
    void display(String text);
    String getModeName();
}
```

### 5. `strategy/DialogModeStrategy.java`

```java
package strategy;

/**
 * 对话模式：展示对话气泡。
 */
public class DialogModeStrategy implements DisplayStrategy {
    @Override
    public void display(String text) {
        System.out.println("[DialogMode] 展示对话气泡: 「" + text + "」");
        System.out.println("[DialogMode] 显示"确认"和"取消"按钮");
    }

    @Override
    public String getModeName() {
        return "DIALOGMODE";
    }
}
```

### 6. `strategy/OutModeStrategy.java`

```java
package strategy;

/**
 * 输出模式：直接执行，不展示 UI。
 */
public class OutModeStrategy implements DisplayStrategy {
    @Override
    public void display(String text) {
        System.out.println("[OutMode] 直接执行指令: " + text);
    }

    @Override
    public String getModeName() {
        return "OUTMODE";
    }
}
```

### 7. `facade/VoiceSdkFacade.java`

```java
package facade;

import strategy.DisplayStrategy;

/**
 * 语音 SDK 门面（门面模式）：封装展示策略和其他 SDK 调用。
 * 对应 aiuiassistant2.0 中的 HmiSdkBridge。
 */
public class VoiceSdkFacade {
    private DisplayStrategy displayStrategy;

    public void setDisplayStrategy(DisplayStrategy strategy) {
        this.displayStrategy = strategy;
    }

    public void showResult(String text) {
        if (displayStrategy == null) {
            throw new IllegalStateException("未设置展示策略");
        }
        System.out.println("[Facade] 使用策略: " + displayStrategy.getModeName());
        displayStrategy.display(text);
    }

    public void logEvent(String event) {
        System.out.println("[Facade] 记录事件: " + event);
    }
}
```

### 8. `VoiceContext.java`

```java
import facade.VoiceSdkFacade;
import state.SpeechState;
import state.IdleState;

/**
 * 语音上下文：持有当前状态、门面、策略等，协调各模式工作。
 */
public class VoiceContext {
    private SpeechState currentState;
    private final VoiceSdkFacade facade;
    private String lastResult;

    public VoiceContext(VoiceSdkFacade facade) {
        this.facade = facade;
        this.currentState = new IdleState();
    }

    public void changeState(SpeechState state) {
        System.out.println("[Context] 状态切换: " + currentState.getName() + " → " + state.getName());
        this.currentState = state;
    }

    public void sendEvent(String event) {
        currentState.onEvent(event, this);
    }

    public void setLastResult(String result) {
        this.lastResult = result;
    }

    public void processResult() {
        if (lastResult != null) {
            facade.showResult(lastResult);
        }
    }

    public VoiceSdkFacade getFacade() {
        return facade;
    }
}
```

### 9. `CombinedPatternApp.java`

```java
import facade.VoiceSdkFacade;
import strategy.DialogModeStrategy;
import strategy.OutModeStrategy;

/**
 * 主程序：综合演示状态模式 + 策略模式 + 门面模式的组合应用。
 *
 * 编译与运行：
 *   javac -d . CombinedPatternApp.java state/*.java strategy/*.java facade/*.java
 *   java CombinedPatternApp
 */
public class CombinedPatternApp {

    public static void main(String[] args) {
        // 场景 1：对话模式
        System.out.println("========== 场景 1：对话模式 ==========");
        VoiceSdkFacade facade1 = new VoiceSdkFacade();
        facade1.setDisplayStrategy(new DialogModeStrategy());

        VoiceContext ctx1 = new VoiceContext(facade1);
        ctx1.setLastResult("今天天气怎么样？");
        ctx1.sendEvent("START");   // IDLE → RECORDING
        ctx1.sendEvent("STOP");    // RECORDING → 处理 → IDLE

        System.out.println();

        // 场景 2：输出模式
        System.out.println("========== 场景 2：输出模式 ==========");
        VoiceSdkFacade facade2 = new VoiceSdkFacade();
        facade2.setDisplayStrategy(new OutModeStrategy());

        VoiceContext ctx2 = new VoiceContext(facade2);
        ctx2.setLastResult("导航到天安门");
        ctx2.sendEvent("START");
        ctx2.sendEvent("STOP");

        System.out.println();

        // 场景 3：运行时切换策略
        System.out.println("========== 场景 3：运行时切换策略 ==========");
        VoiceSdkFacade facade3 = new VoiceSdkFacade();
        facade3.setDisplayStrategy(new DialogModeStrategy());

        VoiceContext ctx3 = new VoiceContext(facade3);
        ctx3.setLastResult("播放音乐");
        ctx3.sendEvent("START");
        ctx3.sendEvent("STOP");

        // 切换为输出模式，再次交互
        System.out.println("\n--- 切换为输出模式 ---");
        facade3.setDisplayStrategy(new OutModeStrategy());
        ctx3.setLastResult("调高音量");
        ctx3.sendEvent("START");
        ctx3.sendEvent("STOP");
    }
}
```

### 编译与运行

```bash
cd examples
javac -d . CombinedPatternApp.java state/*.java strategy/*.java facade/*.java
java CombinedPatternApp
```

**预期输出**：

```
========== 场景 1：对话模式 ==========
[Context] 状态切换: IDLE → RECORDING
[RecordingState] 停止录音，进入处理
[Facade] 使用策略: DIALOGMODE
[DialogMode] 展示对话气泡: 「今天天气怎么样？」
[DialogMode] 显示"确认"和"取消"按钮
[Context] 状态切换: RECORDING → IDLE

========== 场景 2：输出模式 ==========
[Context] 状态切换: IDLE → RECORDING
[RecordingState] 停止录音，进入处理
[Facade] 使用策略: OUTMODE
[OutMode] 直接执行指令: 导航到天安门
[Context] 状态切换: RECORDING → IDLE

========== 场景 3：运行时切换策略 ==========
...
```

---

## 常见错误

### 错误 1：策略模式和状态模式混用，导致职责不清

```java
// ❌ 错误：状态类内部又持有策略，两者互相切换
public class RecordingState implements SpeechState {
    private DisplayStrategy strategy;  // 状态类里不应该直接持有策略

    public void onEvent(String event, VoiceContext ctx) {
        if ("STOP".equals(event)) {
            strategy = new OutModeStrategy();  // 状态决定策略？混乱！
        }
    }
}
```

**原因**：状态模式管理"生命周期状态"（空闲/录音/处理），策略模式管理"业务算法选择"（对话/输出）。两者关注点不同，应该由不同的上下文管理。

**解决**：策略由更高层的 `ResultHandler` 或配置决定，状态类只负责状态流转。

### 错误 2：策略接口设计过于宽泛，导致实现类被迫实现不需要的方法

```java
// ❌ 错误：一个接口里塞了太多不相关的方法
public interface VoiceStrategy {
    void display(String text);       // 展示相关
    void saveHistory(String text);   // 存储相关
    void sendToServer(String text);  // 网络相关
}
```

**原因**：违反接口隔离原则。如果某个策略只需要展示，不需要存储，它也要实现空方法。

**解决**：拆分成多个小接口（`DisplayStrategy`、`StorageStrategy`、`NetworkStrategy`），按需组合。

### 错误 3：忘记给上下文设置策略，导致 NullPointerException

```java
// ❌ 错误：创建门面后没有设置策略
VoiceSdkFacade facade = new VoiceSdkFacade();
// facade.setDisplayStrategy(...);  // 忘了这行！
facade.showResult("test");  // NullPointerException!
```

**原因**：策略通常通过 setter 注入，容易遗漏。

**解决**：在构造方法中要求传入策略，或提供合理的默认策略。

---

## 今日作业

请完成 [exercises.md](exercises.md) 中的练习题。
