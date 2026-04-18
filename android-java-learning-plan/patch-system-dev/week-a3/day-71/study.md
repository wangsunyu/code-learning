# day-71：门面模式（Facade Pattern）

## 学习目标

1. 理解门面模式的核心思想：为复杂的子系统提供一个统一的简化接口。
2. 能在代码中识别"门面"——即那些把多个底层调用封装成一个高层方法的工具类。
3. 能在 aiuiassistant2.0 的 `HmiSdkBridge` 中看懂门面如何封装 HMI-SDK 通信的复杂性。

## 前置知识

- Java 类与对象（day-03）
- 方法封装与调用（day-03）
- 接口的基本使用（day-04）

---

## 核心概念讲解

### 1. 定义和用法

**门面模式（Facade Pattern）** 是一种结构型设计模式，它为子系统中的一组接口提供一个统一的高层接口，使得子系统更容易使用。

说人话：**家里有很多电器（空调、电视、音响、灯光），每个都有自己的遥控器。门面模式就是做一个"场景遥控器"，按一下"观影模式"，自动关窗帘、调暗灯光、打开电视和音响。**

#### 经典结构

```
Client（客户端）
    │
    ▼
Facade（门面）        ← 客户端只认识它
    ├── SubSystemA    ← 复杂子系统 A
    ├── SubSystemB    ← 复杂子系统 B
    └── SubSystemC    ← 复杂子系统 C
```

**关键点**：
- 门面本身通常不实现业务逻辑，它只是"转发"和"编排"。
- 门面让客户端与子系统解耦：客户端不需要知道子系统内部有哪些类、怎么调用。
- 子系统仍然可以独立使用，门面不是强制入口。

#### 与代理模式的区别

| 模式 | 目的 | 典型场景 |
|------|------|----------|
| 门面 | **简化**复杂接口 | 把 10 个调用封装成 1 个 |
| 代理 | **控制**对对象的访问 | 权限检查、懒加载、远程调用 |

---

### 2. Swift / JS 对比

#### 对比 1：门面的实现方式

| 特性 | Java（门面类） | Swift（扩展/封装类） | JavaScript（模块导出函数） |
|------|--------------|-------------------|------------------------|
| 门面定义 | `class HmiSdkBridge { void sendCommand() { a.call(); b.call(); } }` | `class HmiSdkBridge { func sendCommand() { a.call(); b.call() } }` | `function sendCommand() { a.call(); b.call(); }` |
| 子系统隐藏 | 子系统包级私有，门面公开 | 子系统 internal，门面 public | 子系统不导出，门面导出 |
| 多子系统协调 | 门面类持有多个子系统引用 | 门面类持有多个子系统引用 | 闭包或模块聚合多个引用 |

**关键差异**：
- Java 用包访问权限（`package-private`）控制子系统可见性，门面放在同一包中访问子系统，客户端在别的包中只能看到门面。
- Swift 用 `internal` / `public` 控制模块内可见性，原理类似。
- JS 没有访问控制，全靠模块系统（`export` / 不 `export`）约定。

#### 对比 2：调用示例

```java
// Java：客户端只调门面
HmiSdkBridge bridge = new HmiSdkBridge();
bridge.showVoiceResult("今天天气晴朗");
// 门面内部做了：1) 构造 JSON  2) 调用 SDK 发送  3) 更新 UI 状态
```

```swift
// Swift：类似
let bridge = HmiSdkBridge()
bridge.showVoiceResult("今天天气晴朗")
```

```javascript
// JavaScript：模块聚合
import { showVoiceResult } from './hmi-bridge.js';
showVoiceResult("今天天气晴朗");
```

---

### 3. 设计意图与原理

**意图**：降低系统的使用复杂度，减少客户端与子系统之间的耦合。

**什么时候用**：
- 子系统非常复杂，客户端需要调用多个类才能完成一个任务。
- 需要为遗留系统提供一个新的简化接口。
- 想把子系统的实现细节与客户端隔离，方便后续重构。

**好处**：
1. **简化接口**：客户端只需要知道门面的几个方法。
2. **解耦**：子系统内部重构不影响客户端（只要门面接口不变）。
3. **分层**：清晰划分"高层接口"和"底层实现"。

**代价**：
- 门面类可能成为"上帝类"，什么都管。如果门面逻辑过于复杂，说明可能需要进一步拆分。
- 过度封装可能导致灵活性下降（客户端想直接调子系统的某个特殊方法时，门面不支持）。

**解决**：门面提供"常用操作"的快捷方式，同时保留子系统的直接访问通道（如提供 `getSubSystem()` 方法）。

---

### 4. 项目中的应用：aiuiassistant2.0 的 HmiSdkBridge

aiuiassistant2.0 中，HMI（人机交互界面）与语音 SDK 的通信涉及多个子系统：
- `HmiMsgSender`：底层消息发送器
- `ViewStateManager`：管理界面状态（显示/隐藏/加载中）
- `AudioFocusController`：音频焦点申请与释放
- `BlackboardWriter`：向内存黑板写入数据

`HmiSdkBridge` 作为门面，把这些复杂的调用封装成几个简单的方法：

```java
// 源码位置: speechbusiness/src/main/java/.../bridge/HmiSdkBridge.java
public class HmiSdkBridge {
    private final HmiMsgSender msgSender;
    private final ViewStateManager viewManager;
    private final AudioFocusController audioFocus;
    private final BlackboardWriter blackboard;

    public HmiSdkBridge(HmiMsgSender sender, ViewStateManager vm,
                        AudioFocusController audio, BlackboardWriter bw) {
        this.msgSender = sender;
        this.viewManager = vm;
        this.audioFocus = audio;
        this.blackboard = bw;
    }

    /**
     * 门面方法：展示语音交互结果。
     * 客户端只需要调这一个方法，内部完成 4 个子系统的协调。
     */
    public void showVoiceResult(String text, String domain) {
        // 1. 申请音频焦点
        audioFocus.requestFocus();

        // 2. 更新界面状态为"显示结果"
        viewManager.switchTo(ViewState.RESULT);

        // 3. 构造消息并发送给 HMI
        HmiMessage msg = new HmiMessage.Builder()
                .setType(MessageType.VOICE_RESULT)
                .setText(text)
                .setDomain(domain)
                .build();
        msgSender.send(msg);

        // 4. 写入黑板，供其他模块读取
        blackboard.write("last_voice_result", text);
    }

    /**
     * 门面方法：开始录音时调用。
     */
    public void onRecordingStart() {
        viewManager.switchTo(ViewState.LISTENING);
        msgSender.send(new HmiMessage.Builder()
                .setType(MessageType.RECORDING_START)
                .build());
    }

    /**
     * 门面方法：发生错误时调用。
     */
    public void onError(int errorCode, String errorMsg) {
        viewManager.switchTo(ViewState.ERROR);
        msgSender.send(new HmiMessage.Builder()
                .setType(MessageType.ERROR)
                .setErrorCode(errorCode)
                .setText(errorMsg)
                .build());
        audioFocus.abandonFocus();
    }
}
```

**使用方代码**：

```java
// 源码位置: speechbusiness/src/main/java/.../state/SpeechRecordingState.java
public class SpeechRecordingState implements ISpeechState {
    private final HmiSdkBridge bridge;

    public SpeechRecordingState(HmiSdkBridge bridge) {
        this.bridge = bridge;
    }

    @Override
    public void onStart(SpeechContext ctx) {
        // 状态类不需要知道 HmiMsgSender、ViewStateManager 等细节
        // 只需要调门面的一个方法
        bridge.onRecordingStart();
    }
}
```

> 如果没有 `HmiSdkBridge`，每个状态类都要自己写 `msgSender.send(...)`、`viewManager.switchTo(...)`、`audioFocus.requestFocus()`，代码重复且容易遗漏步骤。

---

## 完整代码示例

下面是一个命令行可运行的"智能家居门面"示例，模拟 `HmiSdkBridge` 的工作方式。

### 文件结构

```
examples/
├── FacadeApp.java                # 主程序入口
├── facade/
│   └── SmartHomeFacade.java      # 门面类
├── subsystem/
│   ├── LightController.java      # 子系统：灯光
│   ├── AirConditioner.java       # 子系统：空调
│   ├── Television.java           # 子系统：电视
│   └── Curtain.java              # 子系统：窗帘
└── README.md
```

### 1. `subsystem/LightController.java`

```java
package subsystem;

/**
 * 子系统：灯光控制器。
 */
public class LightController {
    public void turnOn() {
        System.out.println("[Light] 灯光已打开");
    }

    public void turnOff() {
        System.out.println("[Light] 灯光已关闭");
    }

    public void dim(int level) {
        System.out.println("[Light] 灯光调至 " + level + "% 亮度");
    }
}
```

### 2. `subsystem/AirConditioner.java`

```java
package subsystem;

/**
 * 子系统：空调。
 */
public class AirConditioner {
    public void turnOn() {
        System.out.println("[AC] 空调已打开");
    }

    public void setTemperature(int temp) {
        System.out.println("[AC] 温度设定为 " + temp + "°C");
    }

    public void turnOff() {
        System.out.println("[AC] 空调已关闭");
    }
}
```

### 3. `subsystem/Television.java`

```java
package subsystem;

/**
 * 子系统：电视。
 */
public class Television {
    public void turnOn() {
        System.out.println("[TV] 电视已打开");
    }

    public void setChannel(String channel) {
        System.out.println("[TV] 切换频道: " + channel);
    }

    public void turnOff() {
        System.out.println("[TV] 电视已关闭");
    }
}
```

### 4. `subsystem/Curtain.java`

```java
package subsystem;

/**
 * 子系统：窗帘。
 */
public class Curtain {
    public void open() {
        System.out.println("[Curtain] 窗帘已打开");
    }

    public void close() {
        System.out.println("[Curtain] 窗帘已关闭");
    }
}
```

### 5. `facade/SmartHomeFacade.java`

```java
package facade;

import subsystem.AirConditioner;
import subsystem.Curtain;
import subsystem.LightController;
import subsystem.Television;

/**
 * 智能家居门面：把多个子系统的操作封装成场景化方法。
 * 对应 aiuiassistant2.0 中的 HmiSdkBridge。
 */
public class SmartHomeFacade {
    private final LightController light;
    private final AirConditioner ac;
    private final Television tv;
    private final Curtain curtain;

    public SmartHomeFacade() {
        this.light = new LightController();
        this.ac = new AirConditioner();
        this.tv = new Television();
        this.curtain = new Curtain();
    }

    /**
     * 观影模式：关窗帘、调暗灯光、打开电视、设定空调温度。
     * 客户端只需要调这一个方法。
     */
    public void movieMode() {
        System.out.println("\n=== 启动观影模式 ===");
        curtain.close();
        light.dim(20);
        tv.turnOn();
        tv.setChannel("Netflix");
        ac.turnOn();
        ac.setTemperature(24);
    }

    /**
     * 睡眠模式：关电视、关灯、关窗帘、空调设为睡眠温度。
     */
    public void sleepMode() {
        System.out.println("\n=== 启动睡眠模式 ===");
        tv.turnOff();
        light.turnOff();
        curtain.close();
        ac.turnOn();
        ac.setTemperature(26);
    }

    /**
     * 离家模式：关闭所有电器。
     */
    public void awayMode() {
        System.out.println("\n=== 启动离家模式 ===");
        tv.turnOff();
        light.turnOff();
        ac.turnOff();
        curtain.open(); // 离家时打开窗帘，让阳光进来
    }

    // 提供直接访问子系统的方法（保留灵活性）
    public LightController getLightController() {
        return light;
    }

    public AirConditioner getAirConditioner() {
        return ac;
    }
}
```

### 6. `FacadeApp.java`

```java
import facade.SmartHomeFacade;

/**
 * 主程序：演示门面模式。
 *
 * 编译与运行：
 *   javac -d . FacadeApp.java facade/*.java subsystem/*.java
 *   java FacadeApp
 */
public class FacadeApp {

    public static void main(String[] args) {
        SmartHomeFacade home = new SmartHomeFacade();

        // 场景 1：观影
        home.movieMode();

        // 场景 2：睡觉
        home.sleepMode();

        // 场景 3：离家
        home.awayMode();

        // 场景 4：直接操作子系统（门面不限制灵活性）
        System.out.println("\n=== 手动调节灯光 ===");
        home.getLightController().turnOn();
        home.getLightController().dim(80);
    }
}
```

### 编译与运行

```bash
cd examples
javac -d . FacadeApp.java facade/*.java subsystem/*.java
java FacadeApp
```

**预期输出**：

```
=== 启动观影模式 ===
[Curtain] 窗帘已关闭
[Light] 灯光调至 20% 亮度
[TV] 电视已打开
[TV] 切换频道: Netflix
[AC] 空调已打开
[AC] 温度设定为 24°C

=== 启动睡眠模式 ===
[TV] 电视已关闭
[Light] 灯光已关闭
[Curtain] 窗帘已关闭
[AC] 空调已打开
[AC] 温度设定为 26°C

=== 启动离家模式 ===
[TV] 电视已关闭
[Light] 灯光已关闭
[AC] 空调已关闭
[Curtain] 窗帘已打开

=== 手动调节灯光 ===
[Light] 灯光已打开
[Light] 灯光调至 80% 亮度
```

---

## 常见错误

### 错误 1：门面类里写了太多业务逻辑，变成"上帝类"

```java
// ❌ 错误：门面里塞了业务判断
public class HmiSdkBridge {
    public void showVoiceResult(String text) {
        if (text.contains("导航")) {
            // 这里不应该有业务逻辑！
            navSdk.planRoute(...);
        }
        msgSender.send(...);
    }
}
```

**原因**：门面的职责是"协调子系统"，不是"执行业务"。业务逻辑应该放在 Handler 或 State 中。

**解决**：门面只做"调用子系统方法"的编排，业务判断由调用方（State / Handler）负责。

### 错误 2：门面持有子系统的单例引用，导致测试困难

```java
// ❌ 错误：直接在门面里 new 子系统，或调用单例
public class HmiSdkBridge {
    private HmiMsgSender sender = HmiMsgSender.getInstance();  // 强耦合
}
```

**原因**：测试时无法替换为 Mock 对象。

**解决**：通过构造方法注入子系统依赖（如示例代码所示），测试时可以传入 Mock。

### 错误 3：为了"统一"而统一，把不相关的操作硬塞进一个门面

```java
// ❌ 错误：一个门面管了完全不相关的两件事
public class SuperFacade {
    public void sendHmiMessage() { ... }     // HMI 通信
    public void saveToDatabase() { ... }     // 数据库操作
    public void downloadFile() { ... }       // 文件下载
}
```

**原因**：门面应该围绕一个"子系统领域"封装。如果领域差异太大，应该拆成多个门面（如 `HmiSdkBridge`、`DataPersistenceFacade`、`NetworkFacade`）。

---

## 今日作业

请完成 [exercises.md](exercises.md) 中的练习题。
