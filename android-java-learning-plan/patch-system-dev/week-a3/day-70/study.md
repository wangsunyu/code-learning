# day-70：工厂模式 + 反射（Factory Pattern + Reflection）

## 学习目标

1. 理解工厂模式的核心思想：把对象创建逻辑从使用逻辑中分离。
2. 掌握通过 `Class.forName()` + `newInstance()`（或 `getDeclaredConstructor().newInstance()`）从字符串动态创建对象。
3. 能在 aiuiassistant2.0 的 `RecognizeFilterFactory` 和 `ResultHandlerFactory` 中看懂配置驱动的对象创建机制。

## 前置知识

- Java 接口与实现类（day-03 ~ day-04）
- `HashMap` 的使用（day-07）
- Java 异常处理 try-catch（day-06）
- 类加载器基础概念（day-56 反射初探）

---

## 核心概念讲解

### 1. 定义和用法

#### 1.1 工厂模式（Factory Pattern）

**工厂模式**是一种创建型设计模式，它提供了一种创建对象的最佳方式。在工厂模式中，创建对象时不会对客户端暴露创建逻辑，而是通过一个共同的接口来指向新创建的对象。

说人话：**不要直接 `new` 对象，而是让工厂帮你 `new`。你要什么，告诉工厂，工厂给你什么。**

为什么不要直接 `new`？

```java
// ❌ 直接 new：使用方强依赖具体类
SpeechState state = new RecordingState();

// ✅ 通过工厂：使用方只依赖接口
SpeechState state = StateFactory.createState("RECORDING");
```

直接 `new` 的问题：
- 如果 `RecordingState` 的构造函数变了，所有 `new RecordingState()` 的地方都要改。
- 如果以后要换成 `RecordingStateV2`，所有地方都要改。
- 使用方必须知道有哪些具体类存在。

工厂模式的好处：
- 创建逻辑集中在一处，修改只改工厂。
- 使用方只依赖接口，符合"依赖倒置原则"。

#### 1.2 反射（Reflection）

**反射**是 Java 的一种机制，允许程序在运行时检查和操作类的结构（构造方法、字段、方法等）。

工厂 + 反射 = **配置驱动**：对象的类名写在配置文件里，程序启动时读配置、用反射创建对象。新增业务不用改代码，改配置即可。

```java
// 从配置文件读取类名
String className = properties.getProperty("navigation.handler");

// 反射创建实例
Class<?> clazz = Class.forName(className);
Object instance = clazz.getDeclaredConstructor().newInstance();
```

---

### 2. Swift / JS 对比

#### 对比 1：工厂模式的实现

| 特性 | Java（工厂 + 反射） | Swift（元类型 + 协议） | JavaScript（函数/类工厂） |
|------|------------------|---------------------|------------------------|
| 工厂定义 | `class StateFactory { static State create(String name) {} }` | `class StateFactory { static func create(_ name: String) -> State {} }` | `function createState(name) { ... }` |
| 反射创建 | `Class.forName(name).getDeclaredConstructor().newInstance()` | `NSClassFromString(name) as? State.Type` | `new (require(name))()` |
| 类型安全 | 编译期接口约束 + 运行期反射检查 | 编译期协议约束 + 运行期类型转换 | 无编译期检查，全靠运行期 |
| 配置驱动 | `.properties` / `.xml` / JSON | `.plist` / JSON | JSON / JS 模块 |

**关键差异**：
- Java 的 `Class.forName()` 是最经典的配置驱动方式，Android 项目中大量使用 `.properties` 文件。
- Swift 没有直接等价于 `Class.forName()` 的机制，`NSClassFromString` 只适用于 Objective-C 运行时，纯 Swift 类需要注册表模式。
- JS 的 `require()` 或 `import()` 动态加载模块，本质也是运行期解析，但类型安全最弱。

#### 对比 2：配置文件的写法

```properties
# Java：properties 文件（aiuiassistant2.0 实际使用）
navigation.handler=com.iflytek.aiui.NavigationResultHandler
music.handler=com.iflytek.aiui.MusicResultHandler
weather.handler=com.iflytek.aiui.WeatherResultHandler
```

```swift
// Swift：通常用 JSON 或 plist
let config = [
    "navigation.handler": "NavigationResultHandler",
    "music.handler": "MusicResultHandler"
]
// 需要手动维护类名到类型的映射表
```

```javascript
// JavaScript：直接 require 模块路径
const handlers = {
    navigation: require('./handlers/NavigationHandler'),
    music: require('./handlers/MusicHandler')
};
```

---

### 3. 设计意图与原理

**意图**：将对象的创建与使用分离，降低耦合；通过配置文件实现"不改代码就能扩展"。

**什么时候用**：
- 创建对象需要复杂逻辑（不只是 `new`，还要设置参数、注册监听器等）。
- 具体类名在编译期不确定，需要从配置读取。
- 需要统一管理对象生命周期（如单例、池化）。

**工厂模式的三种形态**：

| 形态 | 说明 | 示例 |
|------|------|------|
| 简单工厂 | 一个工厂类，根据参数返回不同实例 | `StateFactory.create("IDLE")` |
| 工厂方法 | 抽象工厂 + 具体工厂，每个产品对应一个工厂 | `StateFactory` 接口，`IdleStateFactory`、`RecordingStateFactory` 实现 |
| 抽象工厂 | 创建一系列相关的产品族 | `UIFactory` 创建 Button + TextField + Dialog 的一套风格 |

> aiuiassistant2.0 使用的是**简单工厂 + 反射**的组合，不是严格的工厂方法或抽象工厂。简单工厂在项目中更实用。

**反射的注意事项**：
1. **性能**：反射比直接 `new` 慢，但对象创建通常不是性能瓶颈（创建一次，使用多次）。
2. **异常**：`Class.forName()` 可能抛出 `ClassNotFoundException`，`newInstance()` 可能抛出 `InstantiationException`、`IllegalAccessException`。
3. **无参构造**：反射创建通常要求类有无参构造方法。如果只有带参构造，需要用 `getConstructor(参数类型...).newInstance(参数值...)`。
4. **Android ProGuard**：混淆后类名会变，需要配置 `-keep` 规则保留反射使用的类。

---

### 4. 项目中的应用：aiuiassistant2.0 的 RecognizeFilterFactory 和 ResultHandlerFactory

aiuiassistant2.0 的配置驱动架构是其核心扩展机制。以 `ResultHandlerFactory` 为例：

```java
// 源码位置: speechbusiness/src/main/java/.../factory/ResultHandlerFactory.java
public class ResultHandlerFactory {
    private static final Map<String, ResultHandler> handlerCache = new HashMap<>();

    /**
     * 从配置文件加载所有 Handler，用反射创建实例。
     */
    public static void loadHandlers(Context context) {
        try {
            Properties props = new Properties();
            InputStream is = context.getAssets().open("subsystem/result_handlers.properties");
            props.load(is);

            for (String key : props.stringPropertyNames()) {
                String className = props.getProperty(key);
                // 反射创建实例
                Class<?> clazz = Class.forName(className);
                ResultHandler handler = (ResultHandler) clazz.getDeclaredConstructor().newInstance();
                handlerCache.put(key, handler);
            }
        } catch (Exception e) {
            Log.e("HandlerFactory", "加载 Handler 失败", e);
        }
    }

    public static ResultHandler getHandler(String domain) {
        return handlerCache.get(domain);
    }
}
```

**配置文件示例**：

```properties
# assets/subsystem/result_handlers.properties
navigation=com.iflytek.aiui.handler.NavigationResultHandler
music=com.iflytek.aiui.handler.MusicResultHandler
weather=com.iflytek.aiui.handler.WeatherResultHandler
phone=com.iflytek.aiui.handler.PhoneResultHandler
```

**新增业务的流程**：
1. 编写新的 `DemoResultHandler extends ResultHandler`。
2. 在 `result_handlers.properties` 中添加一行：`demo=com.iflytek.aiui.handler.DemoResultHandler`。
3. 重新编译打包，无需修改 `ResultHandlerFactory.java` 的任何代码。

> 这就是配置驱动的威力：扩展系统不需要改框架代码，只需要新增实现类 + 改配置。

---

## 完整代码示例

下面是一个命令行可运行的"配置驱动状态工厂"示例，模拟 aiuiassistant2.0 中工厂 + 反射的工作方式。

### 文件结构

```
examples/
├── FactoryApp.java                   # 主程序入口
├── config/
│   └── states.properties             # 配置文件：类名映射
├── factory/
│   └── StateFactory.java             # 工厂类
├── state/
│   ├── SpeechState.java              # 状态接口
│   ├── IdleState.java                # 空闲态
│   ├── RecordingState.java           # 录音态
│   └── ProcessingState.java          # 处理态
└── README.md
```

### 1. `config/states.properties`

```properties
# 状态类配置：key=状态名称, value=完整类名
IDLE=state.IdleState
RECORDING=state.RecordingState
PROCESSING=state.ProcessingState
```

### 2. `state/SpeechState.java`

```java
package state;

public interface SpeechState {
    void onStart();
    void onStop();
    String getStateName();
}
```

### 3. `state/IdleState.java`

```java
package state;

public class IdleState implements SpeechState {
    @Override
    public void onStart() {
        System.out.println("[IdleState] 开始唤醒");
    }

    @Override
    public void onStop() {
        System.out.println("[IdleState] 忽略停止事件");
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

public class RecordingState implements SpeechState {
    @Override
    public void onStart() {
        System.out.println("[RecordingState] 已经在录音中");
    }

    @Override
    public void onStop() {
        System.out.println("[RecordingState] 停止录音");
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

public class ProcessingState implements SpeechState {
    @Override
    public void onStart() {
        System.out.println("[ProcessingState] 处理中，忽略开始");
    }

    @Override
    public void onStop() {
        System.out.println("[ProcessingState] 取消处理");
    }

    @Override
    public String getStateName() {
        return "PROCESSING";
    }
}
```

### 6. `factory/StateFactory.java`

```java
package factory;

import state.SpeechState;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/**
 * 状态工厂：从配置文件加载状态类，通过反射创建实例。
 * 对应 aiuiassistant2.0 中的 RecognizeFilterFactory / ResultHandlerFactory。
 */
public class StateFactory {
    private static final Map<String, Class<? extends SpeechState>> registry = new HashMap<>();

    /**
     * 从 classpath 加载配置文件，注册所有状态类。
     */
    public static void loadConfig(String resourcePath) {
        try (InputStream is = StateFactory.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (is == null) {
                throw new RuntimeException("找不到配置文件: " + resourcePath);
            }
            Properties props = new Properties();
            props.load(is);

            for (String key : props.stringPropertyNames()) {
                String className = props.getProperty(key).trim();
                Class<?> clazz = Class.forName(className);
                if (!SpeechState.class.isAssignableFrom(clazz)) {
                    throw new IllegalArgumentException("类 " + className + " 未实现 SpeechState 接口");
                }
                @SuppressWarnings("unchecked")
                Class<? extends SpeechState> stateClass = (Class<? extends SpeechState>) clazz;
                registry.put(key, stateClass);
                System.out.println("[Factory] 注册状态: " + key + " -> " + className);
            }
        } catch (Exception e) {
            throw new RuntimeException("加载工厂配置失败", e);
        }
    }

    /**
     * 根据名称创建状态实例。
     */
    public static SpeechState createState(String name) {
        Class<? extends SpeechState> clazz = registry.get(name);
        if (clazz == null) {
            throw new IllegalArgumentException("未知状态: " + name);
        }
        try {
            return clazz.getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("创建状态实例失败: " + name, e);
        }
    }

    public static boolean hasState(String name) {
        return registry.containsKey(name);
    }
}
```

### 7. `FactoryApp.java`

```java
import factory.StateFactory;
import state.SpeechState;

/**
 * 主程序：演示工厂模式 + 反射的配置驱动对象创建。
 *
 * 编译与运行：
 *   javac -d . FactoryApp.java factory/*.java state/*.java
 *   java FactoryApp
 *
 * 注意：运行时 config/states.properties 必须在 classpath 中（即当前目录下要有 config 文件夹）。
 */
public class FactoryApp {

    public static void main(String[] args) {
        // 步骤 1：加载配置
        StateFactory.loadConfig("config/states.properties");

        // 步骤 2：通过工厂创建状态（使用方完全不需要知道具体类名）
        System.out.println("\n=== 创建并使用状态 ===");
        SpeechState idle = StateFactory.createState("IDLE");
        System.out.println("创建成功: " + idle.getStateName());
        idle.onStart();

        SpeechState recording = StateFactory.createState("RECORDING");
        System.out.println("创建成功: " + recording.getStateName());
        recording.onStop();

        // 步骤 3：演示"新增状态不需要改工厂代码"
        System.out.println("\n=== 动态扩展演示 ===");
        System.out.println("当前注册的状态: " + java.util.Arrays.toString(
                new String[]{"IDLE", "RECORDING", "PROCESSING"}));
        System.out.println("如需新增状态，只需: 1) 编写新类 2) 在 .properties 中添加一行");
    }
}
```

### 编译与运行

```bash
cd examples
javac -d . FactoryApp.java factory/*.java state/*.java
java FactoryApp
```

**预期输出**：

```
[Factory] 注册状态: IDLE -> state.IdleState
[Factory] 注册状态: RECORDING -> state.RecordingState
[Factory] 注册状态: PROCESSING -> state.ProcessingState

=== 创建并使用状态 ===
创建成功: IDLE
[IdleState] 开始唤醒
创建成功: RECORDING
[RecordingState] 停止录音

=== 动态扩展演示 ===
当前注册的状态: [IDLE, RECORDING, PROCESSING]
如需新增状态，只需: 1) 编写新类 2) 在 .properties 中添加一行
```

---

## 常见错误

### 错误 1：`Class.forName()` 时忘记包名，导致 `ClassNotFoundException`

```java
// ❌ 错误：只写了类名，没写包名
Class.forName("IdleState");  // ClassNotFoundException!

// ✅ 正确：完整类名（含包名）
Class.forName("state.IdleState");
```

**原因**：`Class.forName()` 需要完整限定名（Fully Qualified Name），包括包路径。如果类在默认包中（没有 `package` 声明），才可以只写类名。

### 错误 2：反射创建的类没有无参构造方法

```java
// ❌ 错误：类只有带参构造
public class RecordingState implements SpeechState {
    public RecordingState(String deviceId) {  // 没有无参构造！
        ...
    }
}

// 反射调用时
Class.forName("state.RecordingState").getDeclaredConstructor().newInstance();
// 抛出 NoSuchMethodException！
```

**原因**：`getDeclaredConstructor()` 不传参数时，查找的是无参构造。如果类显式定义了带参构造且没写无参构造，Java 不会自动生成无参构造。

**解决**：要么给类加无参构造，要么用 `getDeclaredConstructor(String.class).newInstance("device_01")`。

### 错误 3：配置文件路径错误，导致 `getResourceAsStream` 返回 null

```java
// ❌ 错误：路径写错
StateFactory.class.getClassLoader().getResourceAsStream("states.properties");
// 如果文件实际在 config/states.properties，这里会返回 null

// ✅ 正确：完整相对路径
StateFactory.class.getClassLoader().getResourceAsStream("config/states.properties");
```

**原因**：`getResourceAsStream` 从 classpath 根目录开始查找。如果文件在 `config/` 子目录下，路径必须包含 `config/`。

---

## 今日作业

请完成 [exercises.md](exercises.md) 中的练习题。
