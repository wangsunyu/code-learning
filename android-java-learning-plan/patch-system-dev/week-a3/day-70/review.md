# day-70 习题参考答案与评分标准

## 评分维度表

| 维度 | 权重 | 说明 |
|------|------|------|
| ErrorState 正确实现 | 20% | 实现 SpeechState，有无参构造，配置正确 |
| 配置驱动验证 | 20% | 不修改 StateFactory.java，新增状态可用 |
| HandlerFactory 实现 | 25% | 完整实现工厂 + 反射 + 配置文件加载 |
| 代码复用与结构 | 15% | HandlerFactory 与 StateFactory 结构清晰，无重复代码 |
| 缓存实现（选做） | 10% | 单例缓存正确，clearCache 可用 |
| 设计思考 | 10% | 能解释何时缓存、何时新建 |

---

## 参考答案：练习 1

### `state/ErrorState.java`

```java
package state;

public class ErrorState implements SpeechState {
    @Override
    public void onStart() {
        System.out.println("[ErrorState] 错误恢复中...");
    }

    @Override
    public void onStop() {
        System.out.println("[ErrorState] 忽略停止");
    }

    @Override
    public String getStateName() {
        return "ERROR";
    }
}
```

### `config/states.properties`

```properties
IDLE=state.IdleState
RECORDING=state.RecordingState
PROCESSING=state.ProcessingState
ERROR=state.ErrorState
```

### `FactoryApp.java` 验证片段

```java
SpeechState error = StateFactory.createState("ERROR");
System.out.println("创建成功: " + error.getStateName());
error.onStart();
```

---

## 参考答案：练习 2

### `handler/ResultHandler.java`

```java
package handler;

public interface ResultHandler {
    void handle(String result);
    String getHandlerName();
}
```

### `handler/NavigationHandler.java`

```java
package handler;

public class NavigationHandler implements ResultHandler {
    @Override
    public void handle(String result) {
        System.out.println("[Nav] 导航到: " + result);
    }

    @Override
    public String getHandlerName() {
        return "NavigationHandler";
    }
}
```

### `handler/MusicHandler.java`

```java
package handler;

public class MusicHandler implements ResultHandler {
    @Override
    public void handle(String result) {
        System.out.println("[Music] 播放歌曲: " + result);
    }

    @Override
    public String getHandlerName() {
        return "MusicHandler";
    }
}
```

### `factory/HandlerFactory.java`

```java
package factory;

import handler.ResultHandler;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

public class HandlerFactory {
    private static final Map<String, Class<? extends ResultHandler>> registry = new HashMap<>();

    public static void loadConfig(String resourcePath) {
        try (InputStream is = HandlerFactory.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (is == null) {
                throw new RuntimeException("找不到配置文件: " + resourcePath);
            }
            Properties props = new Properties();
            props.load(is);

            for (String key : props.stringPropertyNames()) {
                String className = props.getProperty(key).trim();
                Class<?> clazz = Class.forName(className);
                if (!ResultHandler.class.isAssignableFrom(clazz)) {
                    throw new IllegalArgumentException("类 " + className + " 未实现 ResultHandler 接口");
                }
                @SuppressWarnings("unchecked")
                Class<? extends ResultHandler> handlerClass = (Class<? extends ResultHandler>) clazz;
                registry.put(key, handlerClass);
                System.out.println("[Factory] 注册 Handler: " + key + " -> " + className);
            }
        } catch (Exception e) {
            throw new RuntimeException("加载 Handler 配置失败", e);
        }
    }

    public static ResultHandler createHandler(String name) {
        Class<? extends ResultHandler> clazz = registry.get(name);
        if (clazz == null) {
            throw new IllegalArgumentException("未知 Handler: " + name);
        }
        try {
            return clazz.getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("创建 Handler 实例失败: " + name, e);
        }
    }
}
```

### `config/handlers.properties`

```properties
navigation=handler.NavigationHandler
music=handler.MusicHandler
```

---

## 参考答案：练习 3（选做）

### 带缓存的 `StateFactory`

```java
package factory;

import state.SpeechState;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

public class StateFactory {
    private static final Map<String, Class<? extends SpeechState>> registry = new HashMap<>();
    private static final Map<String, SpeechState> instanceCache = new HashMap<>();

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

    public static SpeechState createState(String name) {
        SpeechState cached = instanceCache.get(name);
        if (cached != null) {
            System.out.println("[Factory] 从缓存获取状态: " + name);
            return cached;
        }

        Class<? extends SpeechState> clazz = registry.get(name);
        if (clazz == null) {
            throw new IllegalArgumentException("未知状态: " + name);
        }
        try {
            SpeechState instance = clazz.getDeclaredConstructor().newInstance();
            instanceCache.put(name, instance);
            return instance;
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("创建状态实例失败: " + name, e);
        }
    }

    public static void clearCache() {
        System.out.println("[Factory] 清空状态缓存");
        instanceCache.clear();
    }

    public static boolean hasState(String name) {
        return registry.containsKey(name);
    }
}
```

### 何时缓存 vs 何时新建

| 场景 | 建议 | 原因 |
|------|------|------|
| Handler / Filter（无状态） | **缓存（单例）** | 无成员变量，复用安全，节省内存 |
| State（有状态） | **每次新建** | 状态对象内部可能持有当前上下文数据，复用会导致状态污染 |
| 数据库连接 / 线程池 | **缓存（池化）** | 创建成本高，需要复用 |
| 临时计算对象 | **每次新建** | 生命周期短，缓存反而增加内存压力 |

---

## 常见错误提醒

1. **配置文件编码问题**
   - properties 文件如果有中文，建议保存为 UTF-8。Java 默认用 ISO-8859-1 读取 `.properties`，中文会乱码。实际 Android 项目中通常用 XML 或 JSON 配置规避此问题。

2. **类名拼写错误导致 ClassNotFoundException**
   - 如 `state.IdleState` 写成 `state.IdelState`（拼写错误），或包名层级写错。检查 properties 文件和实际包路径是否一致。

3. **接口和实现类的导入混淆**
   - 工厂返回的应该是接口类型（`SpeechState`），但反射注册时检查的是实现类（`IdleState implements SpeechState`）。不要试图把接口本身注册到工厂中。

4. **缓存导致状态污染**
   - 如果状态类内部有 `private int volume` 这样的成员变量，缓存后多个调用方共享同一个实例，修改会互相影响。无状态对象才适合缓存。

5. **getResourceAsStream 返回 null 没有处理**
   - 如果配置文件没放在 classpath 正确位置，`getResourceAsStream` 返回 null，直接传给 `Properties.load()` 会抛 NullPointerException。应该先判空。
