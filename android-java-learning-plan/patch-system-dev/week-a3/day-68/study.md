# day-68：状态模式（State Pattern）

## 学习目标

1. 能用接口 + 多个实现类的方式重构冗长的 `if-else` 状态判断代码。
2. 理解状态模式中"状态类持有上下文引用"的设计，能画出状态转换图。
3. 能在 aiuiassistant2.0 的 `ISpeechState` 体系中定位任意一个状态实现类。

## 前置知识

- Java 接口与实现类（day-03 ~ day-04）
- 多态与向上转型（day-04）
- `HashMap` 或枚举的基本使用（day-07）

---

## 核心概念讲解

### 1. 定义和用法

**状态模式（State Pattern）** 是一种行为型设计模式，它允许一个对象在其内部状态改变时改变它的行为，对象看起来好像修改了它的类。

说人话：**把"如果处于 A 状态就做 X，如果处于 B 状态就做 Y"这样的长串判断，拆成多个类，每个类只负责一种状态下的行为。**

#### 经典结构

```
Context（上下文）    → 持有当前 State 引用，对外暴露行为
    │
    ▼
State（状态接口）    → 定义所有状态下都要实现的方法
    │
    ├── ConcreteStateA → 状态 A 的具体行为
    └── ConcreteStateB → 状态 B 的具体行为
```

#### 生活例子

想象一台自动售货机：
- **有货状态**：投币 → 可以按按钮出货
- **无货状态**：投币 → 退币，提示"已售罄"
- **故障状态**：任何操作 → 提示"维修中"

不用状态模式，你会写：

```java
if (state == HAS_PRODUCT) {
    // 出货逻辑
} else if (state == SOLD_OUT) {
    // 退币逻辑
} else if (state == BROKEN) {
    // 维修提示
}
```

每新增一种状态，就要在所有方法里加 `if-else`。用状态模式后，每种状态是一个独立类，各自实现"投币""按按钮"等行为。

---

### 2. Swift / JS 对比

#### 对比 1：状态接口与实现

| 特性 | Java（状态模式） | Swift（协议 + 枚举关联值） | JavaScript（对象字面量） |
|------|----------------|------------------------|----------------------|
| 状态定义 | `interface State { void doAction(); }` | `protocol State { func doAction() }` | `{ doAction: function() {} }` |
| 具体状态 | `class IdleState implements State { ... }` | `struct IdleState: State { ... }` | `const idleState = { doAction() {...} }` |
| 上下文持有状态 | `private State currentState;` | `var currentState: State` | `let currentState = idleState` |
| 切换状态 | `context.setState(new OtherState());` | `context.currentState = OtherState()` | `context.currentState = otherState` |
| 类型安全 | 编译期检查 | 编译期检查 | 运行期检查（无编译期保障） |

**关键差异**：
- Java 用 `interface + class` 实现，Swift 用 `protocol + struct/class`，JS 直接用对象。
- Java/Swift 有编译期类型检查，拼错方法名直接报错；JS 要到运行时才可能发现。

#### 对比 2：状态转换的写法

```java
// Java：状态类内部触发转换
public class RecordingState implements SpeechState {
    @Override
    public void onStopRecording(Context ctx) {
        System.out.println("停止录音，进入处理状态");
        ctx.setState(new ProcessingState());  // 状态类决定下一个状态
    }
}
```

```swift
// Swift：状态值内部触发转换（使用 mutating）
struct RecordingState: SpeechState {
    mutating func onStopRecording(ctx: inout Context) {
        print("停止录音，进入处理状态")
        ctx.currentState = ProcessingState()
    }
}
```

```javascript
// JavaScript：直接在对象方法中修改
const recordingState = {
    onStopRecording(ctx) {
        console.log("停止录音，进入处理状态");
        ctx.currentState = processingState;
    }
};
```

> **注意**：Java 中状态类持有 `Context` 引用并调用 `setState()`，是最经典的实现方式。Swift 中如果 `State` 是 `struct`，需要用 `mutating` 和 `inout`。

---

### 3. 设计意图与原理

**意图**：消除冗长的条件分支，将状态相关的行为局部化到各自的状态类中。

**什么时候用**：
- 一个对象的行为取决于它的状态，且它必须在运行时刻根据状态改变行为。
- 一个操作中含有庞大的多分支条件语句，且这些分支依赖于该对象的状态。

**好处**：
1. **开闭原则**：新增状态只需新增类，不修改现有代码。
2. **单一职责**：每个状态类只负责一种状态下的行为。
3. **消除重复**：不用在多个方法里重复写 `if (state == X)`。

**代价**：
- 类数量增加（N 个状态 = N 个类 + 1 个接口 + 1 个上下文）。
- 状态转换逻辑分散在各个状态类中，整体流程需要通读多个类才能把握。

---

### 4. 项目中的应用：aiuiassistant2.0 的 ISpeechState

aiuiassistant2.0 的语音交互核心是一个**七态状态机**，接口为 `ISpeechState`，实现类包括：

| 状态类 | 职责 |
|--------|------|
| `SpeechIdleState` | 空闲态，等待唤醒或点击 |
| `SpeechRecordingInitState` | 录音初始化中 |
| `SpeechRecordingState` | 正在录音 |
| `SpeechContinueState` | 持续交互态（多轮对话）|
| `SpeechBackgroundState` | 后台运行态 |
| `SpeechErrorState` | 错误态 |
| `SpeechCancelState` | 取消态 |

**上下文类**：`SpeechStateMachine`（或类似的 StateMachine 管理类）持有 `ISpeechState currentState`，并在语音事件（唤醒、开始录音、停止录音、识别结果返回、错误发生）发生时调用当前状态的方法。

**简化示意**：

```java
// 源码位置: speechbusiness/src/main/java/.../state/ISpeechState.java
public interface ISpeechState {
    void onWakeup(SpeechContext ctx);
    void onStartRecording(SpeechContext ctx);
    void onStopRecording(SpeechContext ctx);
    void onResult(SpeechContext ctx, String result);
    void onError(SpeechContext ctx, int errorCode);
}

// 源码位置: speechbusiness/src/main/java/.../state/SpeechIdleState.java
public class SpeechIdleState implements ISpeechState {
    @Override
    public void onWakeup(SpeechContext ctx) {
        // 空闲态被唤醒 → 进入录音初始化
        ctx.setState(new SpeechRecordingInitState());
    }

    @Override
    public void onStartRecording(SpeechContext ctx) {
        // 空闲态点击麦克风 → 直接进入录音
        ctx.setState(new SpeechRecordingState());
    }

    @Override
    public void onStopRecording(SpeechContext ctx) {
        // 空闲态不可能收到停止录音，忽略或报错
        Log.w("SpeechIdleState", "Unexpected onStopRecording in idle state");
    }

    // ... 其他方法同理
}
```

> 实际项目中，`SpeechContext` 还会持有 `HandleBlackboard`（内存数据黑板）、`HmiSdkBridge`（HMI 通信门面）等引用，供状态类在转换时调用。

---

## 完整代码示例

下面是一个**命令行可运行**的简化版语音助手状态机，模拟 `Idle → Recording → Processing → Idle` 的核心流转。

### 文件结构

```
examples/
├── VoiceAssistantStateMachine.java   # 主程序入口
├── state/
│   ├── SpeechState.java              # 状态接口
│   ├── IdleState.java                # 空闲态
│   ├── RecordingState.java           # 录音态
│   └── ProcessingState.java          # 处理态
└── README.md
```

### 1. `state/SpeechState.java`

```java
package state;

/**
 * 语音状态接口：定义所有状态下对事件的响应。
 * 对应 aiuiassistant2.0 中的 ISpeechState。
 */
public interface SpeechState {
    /** 用户点击麦克风或语音唤醒 */
    void onStart(SpeechContext ctx);

    /** 用户停止说话 / 点击停止 */
    void onStop(SpeechContext ctx);

    /** 识别/处理完成 */
    void onComplete(SpeechContext ctx, String result);

    /** 发生错误 */
    void onError(SpeechContext ctx, String errorMsg);

    /** 返回当前状态名称，用于日志打印 */
    String getStateName();
}
```

### 2. `SpeechContext.java`

```java
package state;

/**
 * 上下文类：持有当前状态，并对外暴露触发事件的方法。
 * 对应 aiuiassistant2.0 中的 SpeechStateMachine / SpeechContext。
 */
public class SpeechContext {
    private SpeechState currentState;

    public SpeechContext() {
        // 初始状态：空闲
        this.currentState = new IdleState();
        System.out.println("[Context] 初始化完成，当前状态: " + currentState.getStateName());
    }

    public void setState(SpeechState state) {
        System.out.println("[Context] 状态切换: " + this.currentState.getStateName()
                + " → " + state.getStateName());
        this.currentState = state;
    }

    public SpeechState getCurrentState() {
        return currentState;
    }

    // --- 对外暴露的事件触发方法 ---

    public void start() {
        currentState.onStart(this);
    }

    public void stop() {
        currentState.onStop(this);
    }

    public void complete(String result) {
        currentState.onComplete(this, result);
    }

    public void error(String errorMsg) {
        currentState.onError(this, errorMsg);
    }
}
```

### 3. `state/IdleState.java`

```java
package state;

/**
 * 空闲态：等待用户触发。
 * 对应 aiuiassistant2.0 中的 SpeechIdleState。
 */
public class IdleState implements SpeechState {

    @Override
    public void onStart(SpeechContext ctx) {
        System.out.println("[IdleState] 收到开始事件，进入录音状态");
        ctx.setState(new RecordingState());
    }

    @Override
    public void onStop(SpeechContext ctx) {
        System.out.println("[IdleState] 警告：空闲态收到停止事件，忽略");
    }

    @Override
    public void onComplete(SpeechContext ctx, String result) {
        System.out.println("[IdleState] 警告：空闲态收到完成事件，忽略");
    }

    @Override
    public void onError(SpeechContext ctx, String errorMsg) {
        System.out.println("[IdleState] 警告：空闲态收到错误事件，忽略");
    }

    @Override
    public String getStateName() {
        return "IDLE";
    }
}
```

### 4. `state/RecordingState.java`

```java
package state;

/**
 * 录音态：正在采集用户语音。
 * 对应 aiuiassistant2.0 中的 SpeechRecordingState。
 */
public class RecordingState implements SpeechState {

    @Override
    public void onStart(SpeechContext ctx) {
        System.out.println("[RecordingState] 已经在录音中，忽略重复开始");
    }

    @Override
    public void onStop(SpeechContext ctx) {
        System.out.println("[RecordingState] 收到停止事件，进入处理状态");
        ctx.setState(new ProcessingState());
    }

    @Override
    public void onComplete(SpeechContext ctx, String result) {
        System.out.println("[RecordingState] 警告：录音中收到完成事件，忽略");
    }

    @Override
    public void onError(SpeechContext ctx, String errorMsg) {
        System.out.println("[RecordingState] 录音出错: " + errorMsg + "，进入空闲态");
        ctx.setState(new IdleState());
    }

    @Override
    public String getStateName() {
        return "RECORDING";
    }
}
```

### 5. `state/ProcessingState.java`

```java
package state;

/**
 * 处理态：正在识别语义、查询结果。
 * 对应 aiuiassistant2.0 中的语义处理阶段（虽无同名类，但逻辑存在于结果回调中）。
 */
public class ProcessingState implements SpeechState {

    @Override
    public void onStart(SpeechContext ctx) {
        System.out.println("[ProcessingState] 处理中收到开始事件，进入新录音");
        ctx.setState(new RecordingState());
    }

    @Override
    public void onStop(SpeechContext ctx) {
        System.out.println("[ProcessingState] 处理中收到停止事件，取消处理并回到空闲");
        ctx.setState(new IdleState());
    }

    @Override
    public void onComplete(SpeechContext ctx, String result) {
        System.out.println("[ProcessingState] 处理完成，结果: " + result + "，回到空闲态");
        ctx.setState(new IdleState());
    }

    @Override
    public void onError(SpeechContext ctx, String errorMsg) {
        System.out.println("[ProcessingState] 处理出错: " + errorMsg + "，回到空闲态");
        ctx.setState(new IdleState());
    }

    @Override
    public String getStateName() {
        return "PROCESSING";
    }
}
```

### 6. `VoiceAssistantStateMachine.java`

```java
import state.SpeechContext;

/**
 * 主程序：模拟一次完整的语音交互流程。
 *
 * 编译与运行：
 *   javac -d . VoiceAssistantStateMachine.java state/*.java
 *   java VoiceAssistantStateMachine
 */
public class VoiceAssistantStateMachine {

    public static void main(String[] args) {
        SpeechContext context = new SpeechContext();

        // 场景 1：正常流程 Idle → Recording → Processing → Idle
        System.out.println("\n=== 场景 1：正常交互 ===");
        context.start();                          // IDLE → RECORDING
        context.stop();                           // RECORDING → PROCESSING
        context.complete("今天天气晴朗");           // PROCESSING → IDLE

        // 场景 2：录音中出错
        System.out.println("\n=== 场景 2：录音出错 ===");
        context.start();                          // IDLE → RECORDING
        context.error("麦克风权限被拒绝");           // RECORDING → IDLE

        // 场景 3：处理中被打断
        System.out.println("\n=== 场景 3：处理中打断 ===");
        context.start();                          // IDLE → RECORDING
        context.stop();                           // RECORDING → PROCESSING
        context.start();                          // PROCESSING → RECORDING（打断后重新开始）
        context.stop();                           // RECORDING → PROCESSING
        context.complete("已为您导航回家");          // PROCESSING → IDLE

        System.out.println("\n=== 最终状态: " + context.getCurrentState().getStateName() + " ===");
    }
}
```

### 编译与运行

```bash
cd examples
javac -d . VoiceAssistantStateMachine.java state/*.java
java VoiceAssistantStateMachine
```

**预期输出**：

```
[Context] 初始化完成，当前状态: IDLE

=== 场景 1：正常交互 ===
[IdleState] 收到开始事件，进入录音状态
[Context] 状态切换: IDLE → RECORDING
[RecordingState] 收到停止事件，进入处理状态
[Context] 状态切换: RECORDING → PROCESSING
[ProcessingState] 处理完成，结果: 今天天气晴朗，回到空闲态
[Context] 状态切换: PROCESSING → IDLE

=== 场景 2：录音出错 ===
[IdleState] 收到开始事件，进入录音状态
[Context] 状态切换: IDLE → RECORDING
[RecordingState] 录音出错: 麦克风权限被拒绝，进入空闲态
[Context] 状态切换: RECORDING → IDLE

=== 场景 3：处理中打断 ===
...
```

---

## 常见错误

### 错误 1：在状态类中直接 `new` 上下文，而不是由外部传入

```java
// ❌ 错误：状态类自己创建 Context
public class IdleState implements SpeechState {
    public void onStart() {
        SpeechContext ctx = new SpeechContext();  // 错了！
        ctx.setState(new RecordingState());
    }
}
```

**原因**：状态模式要求状态类通过方法参数获得上下文引用，否则无法共享同一个上下文对象，状态切换会丢失数据。

### 错误 2：忘记在 `setState` 时更新引用，导致"状态没变"

```java
// ❌ 错误：局部变量赋值，没有修改真正的当前状态
public void onStop(SpeechContext ctx) {
    SpeechState next = new ProcessingState();  // 只是新建了对象
    // 忘记调用 ctx.setState(next);
}
```

**原因**：状态必须由上下文统一管理。状态类只负责"决定下一个状态是什么"，真正的切换动作要交给 `Context.setState()`。

### 错误 3：把所有状态转换逻辑都写在 Context 里，状态类变成"空壳"

```java
// ❌ 错误：Context 里还是有一大堆 if-else
public class SpeechContext {
    public void start() {
        if (currentState instanceof IdleState) {
            setState(new RecordingState());
        } else if (currentState instanceof RecordingState) {
            // ...
        }
    }
}
```

**原因**：这就退化成"用类包装枚举"，没有发挥状态模式的优势。正确的做法是让每个状态类自己决定"在这个状态下，收到事件 X 应该切换到哪个状态"。

---

## 今日作业

请完成 [exercises.md](exercises.md) 中的练习题。
