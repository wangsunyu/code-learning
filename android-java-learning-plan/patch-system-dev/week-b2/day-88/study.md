# day-88：Filter 工厂 + 模板方法 —— 配置驱动新增业务

## 学习目标

1. 理解 `RecognizeFilterFactory` 和 `ResultHandlerFactory` 的工厂 + 反射机制，能说明"新增业务不改工厂代码"的原理。
2. 能在项目中找到 Filter/Handler 的配置文件，理解 key 与类名的映射规则。
3. 能独立编写一个新的 Filter + Handler，通过配置文件注册到系统中。

## 前置知识

- day-69 模板方法模式：理解 `ResultHandler` 的 `handle()` 骨架（Week A3）
- day-70 工厂模式 + 反射：理解 `Class.forName()` + `newInstance()` 的配置驱动对象创建（Week A3）
- day-86 业务处理阶段：理解 Filter 匹配 + Handler 执行的协作流程（Week B2）

## 项目文档导读

| 文档路径 | 内容摘要 |
|---------|---------|
| `analysis-docs/20-callchains/22-state-and-handle-chain.md` | Filter/Handler 链的配置驱动机制：工厂类如何读取 `.properties` 文件，用反射创建实例 |
| `analysis-docs/24-handleblackboard-and-data-flow.md` | HandleBlackboard 在 Filter/Handler 之间的数据传递 |

> 如果上述文档路径在项目中不存在，请以实际项目目录为准。核心知识点已在本文中完整呈现。

## 核心概念讲解

### 1. 为什么需要配置驱动

aiuiassistant2.0 支持几十个业务 domain（导航、音乐、天气、电话、空调、车窗控制...）。如果每个业务都在代码里硬编码创建 Filter 和 Handler，会带来两个问题：

1. **代码膨胀**：工厂类里有一大堆 `if-else` 或 `switch-case`。
2. **修改风险**：新增一个业务需要修改工厂类的源码，可能引入回归 bug。

**配置驱动的核心思想**：

```
新增业务 = 编写新类 + 修改配置文件
           ↓
       不需要改工厂代码！
```

---

### 2. Filter 工厂：RecognizeFilterFactory

#### 2.1 配置文件

```properties
# 源码位置: speechbusiness/src/main/assets/subsystem/recognize_filters.properties
navigation=com.iflytek.aiui.filter.NavigationFilter
music=com.iflytek.aiui.filter.MusicFilter
weather=com.iflytek.aiui.filter.WeatherFilter
phone=com.iflytek.aiui.filter.PhoneFilter
aircontrol=com.iflytek.aiui.filter.AirControlFilter
```

**规则**：
- `key` = domain 名称（与 NLP 返回的 `domain` 字段对应）。
- `value` = Filter 实现类的完整限定名。

#### 2.2 工厂实现

```java
// 源码位置: speechbusiness/src/main/java/.../factory/RecognizeFilterFactory.java
public class RecognizeFilterFactory {

    private static final Map<String, RecognizeFilter> filterCache = new HashMap<>();

    /**
     * 从 assets 加载配置文件，用反射创建 Filter 实例。
     * 通常在 Application.onCreate() 或 SDK 初始化时调用一次。
     */
    public static void loadFilters(Context context) {
        try {
            Properties props = new Properties();
            InputStream is = context.getAssets().open("subsystem/recognize_filters.properties");
            props.load(is);

            for (String key : props.stringPropertyNames()) {
                String className = props.getProperty(key);
                Class<?> clazz = Class.forName(className);

                // 校验：必须实现 RecognizeFilter 接口
                if (!RecognizeFilter.class.isAssignableFrom(clazz)) {
                    throw new IllegalArgumentException(className + " 未实现 RecognizeFilter");
                }

                RecognizeFilter filter = (RecognizeFilter) clazz.getDeclaredConstructor().newInstance();
                filterCache.put(key, filter);
                Log.d("FilterFactory", "注册 Filter: " + key + " -> " + className);
            }
        } catch (Exception e) {
            Log.e("FilterFactory", "加载 Filter 失败", e);
        }
    }

    public static RecognizeFilter getFilter(String domain) {
        return filterCache.get(domain);
    }

    public static List<RecognizeFilter> getAllFilters() {
        return new ArrayList<>(filterCache.values());
    }
}
```

**关键点**：
- `loadFilters()` 只调用一次（启动时），后续从 `filterCache` 直接获取。
- Filter 通常是无状态的，可以安全地缓存复用。
- 如果配置文件中的类名写错，`Class.forName()` 会抛出 `ClassNotFoundException`。

---

### 3. Handler 工厂：ResultHandlerFactory

#### 3.1 配置文件

```properties
# 源码位置: speechbusiness/src/main/assets/subsystem/result_handlers.properties
navigation=com.iflytek.aiui.handler.NavigationResultHandler
music=com.iflytek.aiui.handler.MusicResultHandler
weather=com.iflytek.aiui.handler.WeatherResultHandler
phone=com.iflytek.aiui.handler.PhoneResultHandler
aircontrol=com.iflytek.aiui.handler.AirControlResultHandler
```

**注意**：Handler 的配置 key 通常与 Filter 的 key 一致（都是 domain 名称），这样 `SpeechProcessingState` 才能根据 Filter 的 key 找到对应的 Handler。

#### 3.2 工厂实现

```java
// 源码位置: speechbusiness/src/main/java/.../factory/ResultHandlerFactory.java
public class ResultHandlerFactory {

    private static final Map<String, ResultHandler> handlerCache = new HashMap<>();

    public static void loadHandlers(Context context) {
        try {
            Properties props = new Properties();
            InputStream is = context.getAssets().open("subsystem/result_handlers.properties");
            props.load(is);

            for (String key : props.stringPropertyNames()) {
                String className = props.getProperty(key);
                Class<?> clazz = Class.forName(className);

                if (!ResultHandler.class.isAssignableFrom(clazz)) {
                    throw new IllegalArgumentException(className + " 未实现 ResultHandler");
                }

                ResultHandler handler = (ResultHandler) clazz.getDeclaredConstructor().newInstance();
                handlerCache.put(key, handler);
                Log.d("HandlerFactory", "注册 Handler: " + key + " -> " + className);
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

---

### 4. Filter + Handler 的协作流程

```java
// 源码位置: speechbusiness/src/main/java/.../state/SpeechProcessingState.java
public class SpeechProcessingState implements ISpeechState {

    @Override
    public void onEnter(SpeechContext ctx) {
        String domain = HandleBlackboard.getString("domain");

        // 1. 用工厂获取 Filter
        RecognizeFilter filter = RecognizeFilterFactory.getFilter(domain);
        if (filter == null) {
            Log.w("SpeechProcessingState", "未找到 domain 对应的 Filter: " + domain);
            ctx.setState(new SpeechErrorState());
            return;
        }

        // 2. 执行过滤
        boolean matched = filter.filter(ctx.getHandleBlackboard());
        if (!matched) {
            Log.w("SpeechProcessingState", "Filter 不匹配: " + domain);
            ctx.setState(new SpeechErrorState());
            return;
        }

        // 3. 用工厂获取 Handler
        ResultHandler handler = ResultHandlerFactory.getHandler(domain);
        if (handler == null) {
            Log.e("SpeechProcessingState", "未找到 domain 对应的 Handler: " + domain);
            ctx.setState(new SpeechErrorState());
            return;
        }

        // 4. 执行 Handler（模板方法模式）
        handler.handle(ctx.getHandleBlackboard());

        // 5. 判断是否需要多轮对话
        if (ctx.getHandleBlackboard().getBoolean("need_confirm", false)) {
            ctx.setState(new SpeechContinueState());
        } else {
            ctx.setState(new SpeechResultDisplayState());
        }
    }
}
```

---

### 5. 新增业务的完整流程

假设要新增一个"车窗控制"业务（domain = `window_control`）：

#### 步骤 1：编写 Filter

```java
// 源码位置: speechbusiness/src/main/java/com/iflytek/aiui/filter/WindowControlFilter.java
package com.iflytek.aiui.filter;

public class WindowControlFilter implements RecognizeFilter {

    @Override
    public boolean filter(HandleBlackboard blackboard) {
        String domain = blackboard.getString("domain");
        return "window_control".equals(domain);
    }
}
```

#### 步骤 2：编写 Handler

```java
// 源码位置: speechbusiness/src/main/java/com/iflytek/aiui/handler/WindowControlResultHandler.java
package com.iflytek.aiui.handler;

public class WindowControlResultHandler extends ResultHandler {

    @Override
    protected void onInit(HandleBlackboard blackboard) {
        Log.d("WindowHandler", "初始化车窗控制服务");
    }

    @Override
    protected boolean onFilterResult(HandleBlackboard blackboard) {
        // 二次过滤：确认 slots 中包含 window 和 action
        NlpResult result = blackboard.getObject("nlp_result");
        return result != null
                && result.getSlots().containsKey("window")
                && result.getSlots().containsKey("action");
    }

    @Override
    protected void onHandleFilterResultLegal(HandleBlackboard blackboard) {
        NlpResult result = blackboard.getObject("nlp_result");
        String window = result.getSlots().get("window");
        String action = result.getSlots().get("action");

        // 调用车窗控制 SDK
        WindowSdk.control(window, action);

        // 写回结果
        blackboard.putString("tts_text", "已为您" + action + window);
        blackboard.putString("ui_page", "window_control");
    }

    @Override
    protected void onFinally(HandleBlackboard blackboard) {
        Log.d("WindowHandler", "车窗控制处理完成");
    }
}
```

#### 步骤 3：修改配置文件

```properties
# recognize_filters.properties
window_control=com.iflytek.aiui.filter.WindowControlFilter

# result_handlers.properties
window_control=com.iflytek.aiui.handler.WindowControlResultHandler
```

#### 步骤 4：重新编译

```bash
./gradlew assembleChery_mega_e0yfl_8295Debug
```

**不需要修改任何 Java 工厂代码！**

---

### 6. 与 iOS / 前端架构的对比

| 维度 | Android (aiuiassistant2.0) | iOS (SiriKit) | Web (插件系统) |
|------|---------------------------|---------------|---------------|
| 业务扩展方式 | 配置文件 + 反射工厂 | Intent Definition + Intent Handler | 动态加载 JS 模块 |
| 新增业务成本 | 新增 2 个类 + 2 行配置 | 新增 Intent 定义 + Handler | 新增 JS 文件 + 注册 |
| 运行时灵活性 | 配置在 assets，需重新打包 | Intent 定义在编译期确定 | 可动态加载（热更新） |
| 类型安全 | 反射创建，运行期检查 | 编译期类型检查（Swift）| 弱类型，运行期检查 |
| 工厂模式 | 简单工厂 + 反射 | 无显式工厂，系统分发 | 模块加载器（require/import）|

**关键差异**：
- Android 的反射工厂在启动时加载所有配置，运行时直接从缓存获取，性能高但灵活性低（需重新打包）。
- iOS SiriKit 的 Intent 定义是编译期的，类型安全最好，但扩展性受系统限制。
- Web 的插件系统可以动态加载，灵活性最高，但类型安全最差。

---

## 完整代码示例

下面是一个**命令行可运行**的简化版 Filter/Handler 工厂 + 配置驱动示例。

### 文件结构

```
examples/
├── ConfigDrivenApp.java          # 主程序入口
├── config/
│   ├── filters.properties        # Filter 配置
│   └── handlers.properties       # Handler 配置
├── filter/
│   ├── RecognizeFilter.java      # Filter 接口
│   ├── NavigationFilter.java     # 导航 Filter
│   └── MusicFilter.java          # 音乐 Filter
├── handler/
│   ├── ResultHandler.java        # Handler 抽象类（模板方法）
│   ├── NavigationResultHandler.java  # 导航 Handler
│   └── MusicResultHandler.java   # 音乐 Handler
├── factory/
│   ├── FilterFactory.java        # Filter 工厂
│   └── HandlerFactory.java       # Handler 工厂
└── README.md
```

### 1. `config/filters.properties`

```properties
navigation=filter.NavigationFilter
music=filter.MusicFilter
```

### 2. `config/handlers.properties`

```properties
navigation=handler.NavigationResultHandler
music=handler.MusicResultHandler
```

### 3. `filter/RecognizeFilter.java`

```java
package filter;

/**
 * Filter 接口，对应 aiuiassistant2.0 中的 RecognizeFilter。
 */
public interface RecognizeFilter {
    boolean filter(String domain);
}
```

### 4. `filter/NavigationFilter.java`

```java
package filter;

public class NavigationFilter implements RecognizeFilter {
    @Override
    public boolean filter(String domain) {
        return "navigation".equals(domain);
    }
}
```

### 5. `filter/MusicFilter.java`

```java
package filter;

public class MusicFilter implements RecognizeFilter {
    @Override
    public boolean filter(String domain) {
        return "music".equals(domain);
    }
}
```

### 6. `handler/ResultHandler.java`

```java
package handler;

/**
 * Handler 抽象类：模板方法模式。
 * 对应 aiuiassistant2.0 中的 ResultHandler。
 */
public abstract class ResultHandler {

    public final void handle(String domain) {
        onInit();
        boolean legal = onFilterResult(domain);
        if (legal) {
            onHandleFilterResultLegal(domain);
        }
        onFinally();
    }

    protected abstract void onInit();
    protected abstract boolean onFilterResult(String domain);
    protected abstract void onHandleFilterResultLegal(String domain);
    protected void onFinally() {}
}
```

### 7. `handler/NavigationResultHandler.java`

```java
package handler;

public class NavigationResultHandler extends ResultHandler {

    @Override
    protected void onInit() {
        System.out.println("[NavHandler] 初始化导航服务");
    }

    @Override
    protected boolean onFilterResult(String domain) {
        return "navigation".equals(domain);
    }

    @Override
    protected void onHandleFilterResultLegal(String domain) {
        System.out.println("[NavHandler] 执行导航业务逻辑");
    }

    @Override
    protected void onFinally() {
        System.out.println("[NavHandler] 导航处理完成");
    }
}
```

### 8. `handler/MusicResultHandler.java`

```java
package handler;

public class MusicResultHandler extends ResultHandler {

    @Override
    protected void onInit() {
        System.out.println("[MusicHandler] 初始化音乐服务");
    }

    @Override
    protected boolean onFilterResult(String domain) {
        return "music".equals(domain);
    }

    @Override
    protected void onHandleFilterResultLegal(String domain) {
        System.out.println("[MusicHandler] 执行音乐业务逻辑");
    }

    @Override
    protected void onFinally() {
        System.out.println("[MusicHandler] 音乐处理完成");
    }
}
```

### 9. `factory/FilterFactory.java`

```java
package factory;

import filter.RecognizeFilter;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Filter 工厂：配置驱动创建 Filter 实例。
 * 对应 aiuiassistant2.0 中的 RecognizeFilterFactory。
 */
public class FilterFactory {
    private static final Map<String, RecognizeFilter> cache = new HashMap<>();

    public static void loadConfig(String resourcePath) {
        try (InputStream is = FilterFactory.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (is == null) {
                throw new RuntimeException("找不到配置文件: " + resourcePath);
            }
            Properties props = new Properties();
            props.load(is);

            for (String key : props.stringPropertyNames()) {
                String className = props.getProperty(key).trim();
                Class<?> clazz = Class.forName(className);
                if (!RecognizeFilter.class.isAssignableFrom(clazz)) {
                    throw new IllegalArgumentException(className + " 未实现 RecognizeFilter");
                }
                RecognizeFilter filter = (RecognizeFilter) clazz.getDeclaredConstructor().newInstance();
                cache.put(key, filter);
                System.out.println("[FilterFactory] 注册 Filter: " + key + " -> " + className);
            }
        } catch (Exception e) {
            throw new RuntimeException("加载 Filter 配置失败", e);
        }
    }

    public static RecognizeFilter getFilter(String key) {
        return cache.get(key);
    }
}
```

### 10. `factory/HandlerFactory.java`

```java
package factory;

import handler.ResultHandler;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Handler 工厂：配置驱动创建 Handler 实例。
 * 对应 aiuiassistant2.0 中的 ResultHandlerFactory。
 */
public class HandlerFactory {
    private static final Map<String, ResultHandler> cache = new HashMap<>();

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
                    throw new IllegalArgumentException(className + " 未实现 ResultHandler");
                }
                ResultHandler handler = (ResultHandler) clazz.getDeclaredConstructor().newInstance();
                cache.put(key, handler);
                System.out.println("[HandlerFactory] 注册 Handler: " + key + " -> " + className);
            }
        } catch (Exception e) {
            throw new RuntimeException("加载 Handler 配置失败", e);
        }
    }

    public static ResultHandler getHandler(String key) {
        return cache.get(key);
    }
}
```

### 11. `ConfigDrivenApp.java`

```java
import factory.FilterFactory;
import factory.HandlerFactory;
import filter.RecognizeFilter;
import handler.ResultHandler;

/**
 * 主程序：演示配置驱动的 Filter + Handler 工厂。
 *
 * 编译与运行：
 *   javac -d . ConfigDrivenApp.java factory/*.java filter/*.java handler/*.java
 *   java ConfigDrivenApp
 *
 * 注意：运行时 config/ 目录必须在 classpath 中。
 */
public class ConfigDrivenApp {

    public static void main(String[] args) {
        // 步骤 1：加载配置
        FilterFactory.loadConfig("config/filters.properties");
        HandlerFactory.loadConfig("config/handlers.properties");

        System.out.println();

        // 步骤 2：模拟业务处理
        processDomain("navigation");
        System.out.println();
        processDomain("music");
        System.out.println();

        // 步骤 3：演示新增业务不需要改工厂代码
        System.out.println("=== 配置驱动优势 ===");
        System.out.println("如需新增业务，只需:");
        System.out.println("  1) 编写新的 Filter + Handler 类");
        System.out.println("  2) 在 .properties 文件中添加两行配置");
        System.out.println("  3) 重新编译");
        System.out.println("不需要修改 FilterFactory.java 或 HandlerFactory.java 的任何代码！");
    }

    private static void processDomain(String domain) {
        System.out.println("=== 处理 domain: " + domain + " ===");

        // 获取 Filter 并执行匹配
        RecognizeFilter filter = FilterFactory.getFilter(domain);
        if (filter == null) {
            System.out.println("未找到 Filter: " + domain);
            return;
        }
        boolean matched = filter.filter(domain);
        System.out.println("Filter 匹配结果: " + matched);

        if (!matched) return;

        // 获取 Handler 并执行
        ResultHandler handler = HandlerFactory.getHandler(domain);
        if (handler == null) {
            System.out.println("未找到 Handler: " + domain);
            return;
        }
        handler.handle(domain);
    }
}
```

### 编译与运行

```bash
cd examples
javac -d . ConfigDrivenApp.java factory/*.java filter/*.java handler/*.java
java ConfigDrivenApp
```

**预期输出**：

```
[FilterFactory] 注册 Filter: navigation -> filter.NavigationFilter
[FilterFactory] 注册 Filter: music -> filter.MusicFilter
[HandlerFactory] 注册 Handler: navigation -> handler.NavigationResultHandler
[HandlerFactory] 注册 Handler: music -> handler.MusicResultHandler

=== 处理 domain: navigation ===
Filter 匹配结果: true
[NavHandler] 初始化导航服务
[NavHandler] 执行导航业务逻辑
[NavHandler] 导航处理完成

=== 处理 domain: music ===
Filter 匹配结果: true
[MusicHandler] 初始化音乐服务
[MusicHandler] 执行音乐业务逻辑
[MusicHandler] 音乐处理完成

=== 配置驱动优势 ===
如需新增业务，只需:
  1) 编写新的 Filter + Handler 类
  2) 在 .properties 文件中添加两行配置
  3) 重新编译
不需要修改 FilterFactory.java 或 HandlerFactory.java 的任何代码！
```

---

## 常见错误

### 错误 1：Filter 和 Handler 的配置 key 不一致

```properties
# filters.properties
window_control=com.example.WindowControlFilter

# handlers.properties
window= com.example.WindowControlHandler  # key 不一致！
```

**原因**：`SpeechProcessingState` 用同一个 `domain` 值去查 Filter 和 Handler。如果 key 不一致，`HandlerFactory.getHandler(domain)` 会返回 null。

**修正**：确保两个配置文件中的 key 完全一致。

### 错误 2：反射创建的类没有无参构造方法

```java
public class WindowControlFilter implements RecognizeFilter {
    public WindowControlFilter(Context context) {  // 只有带参构造！
    }
}
```

**原因**：`clazz.getDeclaredConstructor().newInstance()` 查找的是无参构造。如果类只有带参构造，会抛出 `NoSuchMethodException`。

**修正**：为反射创建的类提供无参构造方法，或使用带参构造的反射方式。

### 错误 3：在 Handler 中直接修改工厂缓存

```java
// 错误：Handler 中试图修改工厂缓存
public class BadHandler extends ResultHandler {
    @Override
    protected void onInit() {
        FilterFactory.getFilter("navigation").someMutableState = true;  // 危险！
    }
}
```

**原因**：工厂缓存的 Filter/Handler 实例是单例复用的。如果某个 Handler 修改了共享状态，会影响后续所有交互。

**修正**：Filter 和 Handler 应该是无状态的。如果需要状态，应该通过 `HandleBlackboard` 传递，而不是修改实例变量。

---

## 今日作业

请完成 [exercises.md](./exercises.md) 中的练习题。
