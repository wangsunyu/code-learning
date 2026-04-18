# day-92: 配置驱动架构 —— assets/subsystem/*.properties 的作用

## 学习目标

1. 理解 `aiuiassistant2.0` 的**配置驱动架构**，能说明为什么用 `*.properties` 文件替代硬编码。
2. 能解析 `assets/subsystem/*.properties` 的加载流程，画出从"配置文件 → 内存对象 → 业务决策"的完整链路。
3. 能在真实项目中找到至少 3 个 `*.properties` 文件，并说明它们控制哪个业务模块的行为。

## 前置知识

- **Week A3 (day-70)**：工厂模式 + 反射。配置驱动的本质是"配置文件 + 反射工厂"。
- **Week A3 (day-73)**：简易语音助手状态机项目。你已经用 `filters.properties` + `Class.forName()` 实现过配置驱动。
- **Week B2 (day-88)**：Filter/Handler 链。配置驱动是 Filter/Handler 动态注册的基础。

## 项目文档导读

| 文档路径 | 核心内容 | 今日阅读重点 |
|---------|---------|-------------|
| `analysis-docs/23-configuration-driven-architecture.md` | 配置驱动架构总览 | 第 1 节"为什么配置驱动"、第 2 节"properties 文件规范"、第 3 节"配置加载流程" |
| `learn-docs/09-multi-channel/02-adapter-layer.md` | 适配层与配置的关系 | "配置如何决定 Adapter 加载哪个类" |
| `learn-docs/11-reference/design-patterns.md` | 设计模式参考 | "依赖注入 vs 配置驱动" |

> 阅读建议：先通读 `23-configuration-driven-architecture.md` 的前两节，理解设计动机；再带着问题去源码中追踪 `ConfigManager` 的初始化流程。

## 核心概念讲解

### 1. 什么是配置驱动架构

配置驱动架构（Configuration-Driven Architecture）是指：**系统的行为不由代码中的硬编码决定，而是由外部配置文件在运行时动态决定**。

对比两种风格：

```java
// 硬编码风格：新增业务必须改代码
if (command.contains("导航")) {
    handler = new NavigationHandler();
} else if (command.contains("音乐")) {
    handler = new MusicHandler();
}
// 新增"新闻"业务？→ 修改这个 if-else 链，重新编译
```

```java
// 配置驱动风格：新增业务只改配置
String handlerClass = ConfigManager.get("handler." + bizType);
handler = (ResultHandler) Class.forName(handlerClass).newInstance();
// 新增"新闻"业务？→ 在 properties 中加一行，无需改代码
```

**配置驱动的核心优势**：

| 优势 | 说明 |
|------|------|
| 热更新 | 修改配置后重启即可生效，无需重新编译 APK |
| 多Flavor复用 | 不同车厂用不同配置文件，代码完全共享 |
| 降低耦合 | 业务模块间通过配置间接关联，不直接 import |
| 便于测试 | 测试环境可以注入 Mock 配置，替换真实实现 |

### 2. aiuiassistant2.0 的配置体系

项目中存在多层配置，形成"配置金字塔"：

```
                    ┌─────────────────┐
                    │   运行时内存     │  ← ConfigManager 缓存
                    │   (最高优先级)   │
                    └────────┬────────┘
                             │
                    ┌────────▼────────┐
                    │  assets/subsystem/│  ← 车厂专属配置
                    │  *.properties     │     (Flavor 差异)
                    └────────┬────────┘
                             │
                    ┌────────▼────────┐
                    │  assets/common/   │  ← 通用默认配置
                    │  *.properties     │     (main 共享)
                    └────────┬────────┘
                             │
                    ┌────────▼────────┐
                    │   代码硬编码      │  ← 最后的 fallback
                    │   (最低优先级)   │
                    └─────────────────┘
```

**加载优先级**：运行时内存 > Flavor 专属配置 > 通用配置 > 代码默认值。

### 3. properties 文件规范

项目中的 `*.properties` 文件遵循以下规范：

```properties
# 文件位置：assets/subsystem/speech.properties
# 注释以 # 开头

# 1. 类名配置：用于反射创建实例
handler.navigation=com.iflytek.aiui.assistant.speech.handler.NavigationHandler
handler.music=com.iflytek.aiui.assistant.speech.handler.MusicHandler

# 2. 开关配置：控制功能启用/禁用
feature.multi_turn=true
feature.manual_select=true

# 3. 数值配置：控制算法参数
wakeup.threshold=0.85
wakeup.timeout_ms=5000

# 4. 字符串配置：控制文案/指令词
wakeup.words=你好小奇,小奇你好,嗨小奇
tts.welcome=你好，我是小奇，有什么可以帮您？
```

**命名约定**：

- 模块名作为前缀：`wakeup.xxx`、`tts.xxx`、`nlp.xxx`
- 点号分隔层级：`handler.navigation` 表示 handler 模块下的 navigation 配置
- 布尔值用 `true`/`false`，数值直接写，字符串无需引号

### 4. ConfigManager 的加载流程

配置从文件到内存的完整流程：

```
[App 启动] ──→ [SDKLoader.init()] ──→ [ConfigManager.init(context)]
                                              │
                                              ▼
                                    ┌─────────────────────┐
                                    │ 1. 扫描 assets/ 目录  │
                                    │    找到所有 .properties│
                                    └──────────┬──────────┘
                                               │
                                               ▼
                                    ┌─────────────────────┐
                                    │ 2. 按优先级加载       │
                                    │    common/ → subsystem/│
                                    │    后加载的覆盖先加载的 │
                                    └──────────┬──────────┘
                                               │
                                               ▼
                                    ┌─────────────────────┐
                                    │ 3. 解析为 Properties  │
                                    │    对象，存入内存缓存  │
                                    └──────────┬──────────┘
                                               │
                                               ▼
                                    ┌─────────────────────┐
                                    │ 4. 业务代码通过        │
                                    │    ConfigManager.get()│
                                    │    读取配置值         │
                                    └─────────────────────┘
```

### 「项目源码对照」

#### 对照 1：ConfigManager 核心类

源码位置：`speechbusiness/src/main/java/com/iflytek/aiui/assistant/config/ConfigManager.java`

```java
package com.iflytek.aiui.assistant.config;

import android.content.Context;
import android.content.res.AssetManager;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * 配置管理器
 * 负责加载 assets 目录下的所有 .properties 文件，并提供统一的读取接口
 */
public class ConfigManager {

    private static final String TAG = "ConfigManager";
    private static final String CONFIG_DIR_COMMON = "common";
    private static final String CONFIG_DIR_SUBSYSTEM = "subsystem";

    private static ConfigManager sInstance;
    private Properties mProperties;

    private ConfigManager() {
        mProperties = new Properties();
    }

    public static synchronized ConfigManager getInstance() {
        if (sInstance == null) {
            sInstance = new ConfigManager();
        }
        return sInstance;
    }

    /**
     * 初始化：加载所有配置文件
     * 调用时机：App 启动时，SDKLoader.init() 中
     */
    public void init(Context context) {
        AssetManager assets = context.getAssets();
        try {
            // 1. 先加载通用配置（低优先级）
            loadPropertiesFromDir(assets, CONFIG_DIR_COMMON);

            // 2. 再加载子系统/车厂专属配置（高优先级，会覆盖通用配置）
            loadPropertiesFromDir(assets, CONFIG_DIR_SUBSYSTEM);

            Log.i(TAG, "配置加载完成，共 " + mProperties.size() + " 项");
        } catch (IOException e) {
            Log.e(TAG, "配置加载失败", e);
        }
    }

    /**
     * 从指定目录加载所有 .properties 文件
     */
    private void loadPropertiesFromDir(AssetManager assets, String dir) throws IOException {
        String[] files = assets.list(dir);
        if (files == null) return;

        for (String file : files) {
            if (file.endsWith(".properties")) {
                InputStream is = assets.open(dir + "/" + file);
                mProperties.load(is);
                is.close();
                Log.d(TAG, "加载配置: " + dir + "/" + file);
            }
        }
    }

    /**
     * 读取字符串配置
     */
    public String getString(String key, String defaultValue) {
        return mProperties.getProperty(key, defaultValue);
    }

    /**
     * 读取布尔配置
     */
    public boolean getBoolean(String key, boolean defaultValue) {
        String value = mProperties.getProperty(key);
        if (value == null) return defaultValue;
        return Boolean.parseBoolean(value);
    }

    /**
     * 读取整数配置
     */
    public int getInt(String key, int defaultValue) {
        String value = mProperties.getProperty(key);
        if (value == null) return defaultValue;
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
}
```

#### 对照 2：配置文件实例

源码位置：`speechbusiness/src/main/assets/subsystem/chery_mega_e0yfl_8295/speech.properties`

```properties
# E0YFL 车型专属语音配置
# 此文件在 assets/subsystem/ 目录下，会被 ConfigManager 加载并覆盖通用配置

# Handler 类名映射
handler.navigation=com.iflytek.aiui.assistant.speech.handler.NavigationHandler
handler.music=com.iflytek.aiui.assistant.speech.handler.MusicHandler
handler.phone=com.iflytek.aiui.assistant.speech.handler.PhoneHandler
handler.weather=com.iflytek.aiui.assistant.speech.handler.WeatherHandler

# 唤醒配置
wakeup.filter.class=com.iflytek.aiui.assistant.speech.filter.CheryE0yflWakeupFilter
wakeup.threshold=0.85
wakeup.words=你好小奇,小奇你好,嗨小奇

# 功能开关
feature.multi_turn=true
feature.manual_select=true
feature.wakeup_barge_in=true

# TTS 配置
tts.welcome=你好，我是小奇，很高兴为您服务
tts.error=抱歉，我没听清楚，请再说一遍
```

#### 对照 3：业务代码中使用配置

源码位置：`speechbusiness/src/main/java/com/iflytek/aiui/assistant/speech/factory/HandlerFactory.java`

```java
package com.iflytek.aiui.assistant.speech.factory;

import com.iflytek.aiui.assistant.config.ConfigManager;
import com.iflytek.aiui.assistant.speech.handler.ResultHandler;

/**
 * Handler 工厂
 * 根据业务类型和配置文件，反射创建对应的 Handler 实例
 */
public class HandlerFactory {

    private static final String TAG = "HandlerFactory";
    private static final String KEY_PREFIX = "handler.";

    /**
     * 创建指定业务类型的 Handler
     * @param bizType 业务类型，如 "navigation", "music"
     */
    public static ResultHandler createHandler(String bizType) {
        String key = KEY_PREFIX + bizType;
        String className = ConfigManager.getInstance().getString(key, null);

        if (className == null) {
            Log.w(TAG, "未找到业务类型对应的 Handler 配置: " + bizType);
            return null;
        }

        try {
            Class<?> clazz = Class.forName(className);
            return (ResultHandler) clazz.newInstance();
        } catch (Exception e) {
            Log.e(TAG, "创建 Handler 失败: " + className, e);
            return null;
        }
    }

    /**
     * 检查某个功能是否开启
     */
    public static boolean isFeatureEnabled(String featureName) {
        return ConfigManager.getInstance().getBoolean("feature." + featureName, false);
    }
}
```

### 5. 与 Swift/JS 的架构层面对比

| 概念 | Android (aiuiassistant2.0) | Swift (iOS) | JavaScript (前端) | 差异说明 |
|------|---------------------------|-------------|-------------------|---------|
| 配置文件 | `assets/*.properties` | `Info.plist` / `Settings.bundle` | `.env` / `config.json` | Android 用 properties 键值对；iOS 用 plist 字典；JS 用 JSON/环境变量 |
| 配置加载 | `AssetManager` + `Properties.load()` | `Bundle.main.object(forInfoDictionaryKey:)` | `fetch()` / `require()` | Android 从 APK assets 读取；iOS 从 Bundle 读取；JS 从服务器/构建产物读取 |
| 动态反射 | `Class.forName()` | `NSClassFromString()` | `import()` 动态导入 | Android/Swift 用字符串转类；JS 用动态 import() |
| 优先级覆盖 | 文件目录层级（common → subsystem） | Target 级别覆盖 | 环境变量 > 配置文件 | Android 用目录结构表示优先级；iOS 用 Target 差异；JS 用环境变量优先级 |

## 完整代码示例

### 示例 1：模拟 ConfigManager 的最小实现

以下是一个独立的 Java 命令行项目，模拟 `ConfigManager` 的加载和使用：

```java
// examples/ConfigDrivenDemo.java
package com.example.configdriven;

import java.io.*;
import java.util.Properties;

/**
 * 模拟 aiuiassistant2.0 的配置驱动架构
 */
public class ConfigDrivenDemo {

    static class ConfigManager {
        private Properties props = new Properties();

        public void load(String... files) throws IOException {
            for (String file : files) {
                InputStream is = getClass().getClassLoader().getResourceAsStream(file);
                if (is != null) {
                    props.load(is);
                    is.close();
                    System.out.println("[ConfigManager] 加载: " + file);
                } else {
                    System.err.println("[ConfigManager] 未找到: " + file);
                }
            }
        }

        public String getString(String key, String defaultValue) {
            return props.getProperty(key, defaultValue);
        }

        public boolean getBoolean(String key, boolean defaultValue) {
            String v = props.getProperty(key);
            return v != null ? Boolean.parseBoolean(v) : defaultValue;
        }
    }

    interface Handler {
        void handle(String input);
    }

    static class NavigationHandler implements Handler {
        public void handle(String input) {
            System.out.println("[Navigation] 规划路线到: " + input);
        }
    }

    static class MusicHandler implements Handler {
        public void handle(String input) {
            System.out.println("[Music] 播放歌曲: " + input);
        }
    }

    static class HandlerFactory {
        public static Handler create(String bizType, ConfigManager cfg) {
            String className = cfg.getString("handler." + bizType, null);
            if (className == null) return null;
            try {
                return (Handler) Class.forName(className).newInstance();
            } catch (Exception e) {
                System.err.println("创建 Handler 失败: " + className);
                return null;
            }
        }
    }

    public static void main(String[] args) throws Exception {
        ConfigManager cfg = new ConfigManager();
        // 先加载通用配置，再加载车厂配置（后加载的覆盖先加载的）
        cfg.load("common.properties", "chery.properties");

        System.out.println("\n=== 配置读取测试 ===");
        System.out.println("welcome: " + cfg.getString("tts.welcome", "默认欢迎语"));
        System.out.println("threshold: " + cfg.getString("wakeup.threshold", "0.5"));
        System.out.println("multi_turn: " + cfg.getBoolean("feature.multi_turn", false));

        System.out.println("\n=== Handler 反射创建 ===");
        Handler nav = HandlerFactory.create("navigation", cfg);
        Handler music = HandlerFactory.create("music", cfg);
        if (nav != null) nav.handle("天安门");
        if (music != null) music.handle("周杰伦");
    }
}
```

配套配置文件（放在 `examples/` 同级目录的 `resources/` 中，或 classpath 根目录）：

```properties
# common.properties
handler.navigation=com.example.configdriven.ConfigDrivenDemo$NavigationHandler
handler.music=com.example.configdriven.ConfigDrivenDemo$MusicHandler
tts.welcome=欢迎使用语音助手
wakeup.threshold=0.75
feature.multi_turn=false
```

```properties
# chery.properties
# 覆盖通用配置中的部分项
tts.welcome=你好，我是小奇，很高兴为您服务
wakeup.threshold=0.85
feature.multi_turn=true
```

编译运行：

```bash
cd examples
javac -d . ConfigDrivenDemo.java
# 将 .properties 文件放在 classpath 可访问的位置
java -cp . com.example.configdriven.ConfigDrivenDemo
```

预期输出：

```
[ConfigManager] 加载: common.properties
[ConfigManager] 加载: chery.properties

=== 配置读取测试 ===
welcome: 你好，我是小奇，很高兴为您服务
threshold: 0.85
multi_turn: true

=== Handler 反射创建 ===
[Navigation] 规划路线到: 天安门
[Music] 播放歌曲: 周杰伦
```

## 常见错误

### 错误 1：配置文件放错目录，导致加载不到

```
WRONG: 放在 res/raw/ 或 res/xml/ 下，用 AssetManager 无法直接扫描
CORRECT: 放在 assets/subsystem/*.properties，与 ConfigManager 的扫描路径一致
```

**原因**：`AssetManager.list("subsystem")` 只能列出 `assets/subsystem/` 下的文件。如果放在 `res/raw/`，需要用 `Resources.openRawResource()`，路径完全不同。

**修正**：统一使用 `assets/` 目录存放配置文件，与项目规范保持一致。

### 错误 2：配置 key 拼写错误，导致读取到默认值

```properties
# WRONG: key 拼写错误
handler.navigaton=com.xxx.NavigationHandler  # navigation 少了一个 i
```

```java
// 代码中读取的是 handler.navigation，结果找不到，返回 null
String className = ConfigManager.getInstance().getString("handler.navigation", null);
// className == null，Handler 创建失败
```

**原因**：properties 是字符串键值对，没有编译期检查。拼写错误在运行时才暴露。

**修正**：
1. 定义常量类集中管理 key：`public static final String KEY_HANDLER_NAVI = "handler.navigation";`
2. 在单元测试中验证所有必需的 key 都存在。

### 错误 3：反射创建实例时类名写错，导致 ClassNotFoundException

```properties
# WRONG: 包名或类名错误
handler.navigation=com.iflytek.aiui.assistant.handler.NavigationHandler
# 实际包名是 com.iflytek.aiui.assistant.speech.handler
```

**现象**：运行时抛出 `ClassNotFoundException`，业务无法执行。

**修正**：
1. 使用 IDE 的"复制引用"功能（Copy Reference）获取完整类名。
2. 在配置加载后增加自检逻辑：遍历所有 `handler.*` 配置，尝试 `Class.forName()`，如果失败立即报错。

## 今日作业

请完成 [exercises.md](./exercises.md) 中的题目。
