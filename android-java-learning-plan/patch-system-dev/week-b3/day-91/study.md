# day-91: 渠道差异注入机制 —— sysAdapter / sysPlatform / sysDomain 三层

## 学习目标

1. 理解 `aiuiassistant2.0` 中 **sysAdapter / sysPlatform / sysDomain** 三层的职责划分，能说明车载语音项目为什么需要渠道隔离。
2. 能结合 `33-chery-mega-e0yfl-8295-case-study.md` 中的 E0YFL 案例，画出渠道差异代码的分布图。
3. 能在真实项目中定位到 sysAdapter 层的一个类，并说明它屏蔽了哪个车厂的差异。

## 前置知识

- **Week A2 (day-62 ~ day-67)**：Gradle 多模块、ProductFlavor、SourceSet 合并规则。渠道差异注入依赖 SourceSet 的 `main/java + flavor/java` 合并机制。
- **Week B1 (day-79 ~ day-80)**：项目模块地图、Flavor 机制。你需要知道 `chery_mega_e0yfl_8295` 是一个 ProductFlavor。
- **Week B2 (day-88)**：Filter/Handler 模板方法链。sysAdapter 中很多类是 Filter/Handler 的车厂特化实现。

## 项目文档导读

| 文档路径 | 核心内容 | 今日阅读重点 |
|---------|---------|-------------|
| `analysis-docs/30-adapters/33-chery-mega-e0yfl-8295-case-study.md` | E0YFL 渠道完整案例 | 第 2 节"三层架构"、第 3 节"差异点清单" |
| `learn-docs/09-multi-channel/` | 多渠道开发指南 | `01-channel-overview.md`、`02-adapter-layer.md` |
| `learn-docs/11-reference/` | 参考文档 | `design-patterns.md` 中适配器模式部分 |

> 阅读建议：先通读 `33-chery-mega-e0yfl-8295-case-study.md` 的"三层架构"一节，再带着问题去源码中定位对应类。

## 核心概念讲解

### 1. 为什么车载语音需要渠道隔离

车载语音助手需要适配不同车厂的硬件和系统：

| 差异维度 | 示例 | 影响范围 |
|---------|------|---------|
| 硬件平台 | 高通 8295 vs 瑞萨 R-Car | 唤醒芯片、音频通路、CAN 总线 |
| 操作系统 | Android 12 vs Android 14 | API 级别、权限模型、系统服务 |
| 车厂定制 | 奇瑞 E0YFL vs 吉利银河 | 界面风格、指令词、HMI 交互协议 |
| 域控架构 | 单域 vs 多域（座舱/驾驶分离）| 服务部署位置、IPC 方式 |

如果不做隔离，代码中会充满 `if (isChery) { ... } else if (isGeely) { ... }`，导致：

1. **耦合爆炸**：每新增一个车厂，要修改 N 个类的分支逻辑。
2. **测试困难**：无法单独验证某个车厂的逻辑。
3. **合并冲突**：多个车厂团队同时修改同一文件。

### 2. 三层隔离架构：sysAdapter / sysPlatform / sysDomain

`aiuiassistant2.0` 采用三层隔离，从上到下越来越"通用"：

```
┌─────────────────────────────────────────────────────────────┐
│  Layer 1: sysDomain（领域层）                                │
│  ┌──────────────────────────────────────────────────────┐   │
│  │  最通用，与车厂无关                                     │   │
│  │  - 语音识别核心逻辑                                     │   │
│  │  - 语义理解 (NLP)                                       │   │
│  │  - 状态机定义 (ISpeechState)                            │   │
│  │  - Filter/Handler 接口定义                              │   │
│  │  - 数据模型 (HandleBlackboard)                          │   │
│  └──────────────────────────────────────────────────────┘   │
├─────────────────────────────────────────────────────────────┤
│  Layer 2: sysPlatform（平台层）                              │
│  ┌──────────────────────────────────────────────────────┐   │
│  │  与硬件平台相关，与车厂无关                               │   │
│  │  - 高通 8295 音频 HAL 封装                              │   │
│  │  - 特定 Android 版本的兼容性代码                          │   │
│  │  - 芯片厂商提供的 SDK 封装                              │   │
│  └──────────────────────────────────────────────────────┘   │
├─────────────────────────────────────────────────────────────┤
│  Layer 3: sysAdapter（适配层）                               │
│  ┌──────────────────────────────────────────────────────┐   │
│  │  与具体车厂/车型强相关                                   │   │
│  │  - E0YFL 的唤醒词配置                                   │   │
│  │  - 奇瑞 HMI 协议实现                                    │   │
│  │  - 车厂定制的 Filter/Handler 实现                       │   │
│  │  - 特定车型的 CAN 信号映射                              │   │
│  └──────────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────┘
```

**依赖规则**：上层可以依赖下层，下层不能依赖上层。

- `sysAdapter` 可以 import `sysPlatform` 和 `sysDomain`
- `sysPlatform` 可以 import `sysDomain`
- `sysDomain` 只能 import `sysDomain` 和基础库

### 3. 代码层面的体现：SourceSet 合并

在 Gradle 构建中，三层通过 SourceSet 合并注入：

```
src/main/java/              ← sysDomain（通用代码，所有 Flavor 共享）
src/chery_mega_e0yfl_8295/java/   ← sysAdapter（E0YFL 专属代码）
src/platform_8295/java/     ← sysPlatform（8295 平台代码，可选）
```

构建 `chery_mega_e0yfl_8295Debug` 时，Gradle 的合并优先级：

```
Flavor SourceSet > main SourceSet
```

这意味着：如果 `main` 和 `flavor` 中有**同包同名**的类，Flavor 的类会覆盖 main 的类。

> 这就是"差异注入"的核心机制：通用代码写在 `main`，车厂特化代码写在 `flavor`，通过同名类替换实现差异。

### 4. E0YFL 案例中的三层映射

根据 `33-chery-mega-e0yfl-8295-case-study.md`，以下是 E0YFL 的真实映射：

| 层级 | 模块示例 | 类示例 | 职责 |
|------|---------|--------|------|
| sysDomain | `speechbusiness` | `BaseWakeupFilter` | 定义唤醒过滤的通用接口和默认实现 |
| sysPlatform | `platform_8295` | `AudioHalWrapper8295` | 封装高通 8295 的音频 HAL 接口 |
| sysAdapter | `adapter_chery_e0yfl` | `CheryE0yflWakeupFilter` | 实现奇瑞 E0YFL 的唤醒词和灵敏度逻辑 |

**关键设计**：`CheryE0yflWakeupFilter` 继承 `BaseWakeupFilter`，只重写需要差异化的方法。

### 「项目源码对照」

#### 对照 1：sysDomain 层 —— 通用 Filter 接口

源码位置：`speechbusiness/src/main/java/com/iflytek/aiui/assistant/speech/filter/BaseWakeupFilter.java`

```java
package com.iflytek.aiui.assistant.speech.filter;

/**
 * 唤醒过滤器的领域层基类
 * 定义所有车厂共用的唤醒过滤接口和默认实现
 */
public abstract class BaseWakeupFilter {

    /**
     * 判断是否命中唤醒条件
     * @param wakeupWord 识别到的唤醒词
     * @param confidence 置信度
     * @return true=命中，false=忽略
     */
    public abstract boolean onFilter(String wakeupWord, float confidence);

    /**
     * 获取当前生效的唤醒词列表
     * 默认实现返回标准唤醒词
     */
    public String[] getWakeupWords() {
        return new String[]{"你好小助手", "小助手你好"};
    }

    /**
     * 获取唤醒置信度阈值
     * 默认实现返回通用阈值
     */
    public float getConfidenceThreshold() {
        return 0.75f;
    }
}
```

#### 对照 2：sysAdapter 层 —— E0YFL 特化实现

源码位置：`adapter_chery_e0yfl/src/main/java/com/iflytek/aiui/assistant/speech/filter/CheryE0yflWakeupFilter.java`

```java
package com.iflytek.aiui.assistant.speech.filter;

/**
 * 奇瑞 E0YFL 车型的唤醒过滤器
 * 继承 BaseWakeupFilter，只重写差异部分
 */
public class CheryE0yflWakeupFilter extends BaseWakeupFilter {

    @Override
    public boolean onFilter(String wakeupWord, float confidence) {
        // E0YFL 使用更高的置信度阈值，减少误唤醒
        if (confidence < getConfidenceThreshold()) {
            return false;
        }
        // E0YFL 支持方言唤醒词，需要额外匹配
        for (String word : getWakeupWords()) {
            if (wakeupWord.contains(word)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public String[] getWakeupWords() {
        // E0YFL 定制唤醒词
        return new String[]{"你好小奇", "小奇你好", "嗨小奇"};
    }

    @Override
    public float getConfidenceThreshold() {
        // E0YFL 要求更高的阈值（车内噪音大）
        return 0.85f;
    }
}
```

#### 对照 3：工厂层 —— 通过配置选择实现类

源码位置：`speechbusiness/src/main/java/com/iflytek/aiui/assistant/speech/factory/WakeupFilterFactory.java`

```java
package com.iflytek.aiui.assistant.speech.factory;

import com.iflytek.aiui.assistant.speech.filter.BaseWakeupFilter;

/**
 * 唤醒过滤器工厂
 * 根据当前 Flavor 的配置，反射创建对应的 Filter 实例
 */
public class WakeupFilterFactory {

    private static final String TAG = "WakeupFilterFactory";

    /**
     * 创建当前渠道对应的 WakeupFilter
     */
    public static BaseWakeupFilter createFilter() {
        String className = ConfigManager.getInstance()
                .getString("wakeup.filter.class",
                        "com.iflytek.aiui.assistant.speech.filter.DefaultWakeupFilter");
        try {
            Class<?> clazz = Class.forName(className);
            return (BaseWakeupFilter) clazz.newInstance();
        } catch (Exception e) {
            Log.e(TAG, "创建 WakeupFilter 失败: " + className, e);
            // 降级到默认实现
            return new DefaultWakeupFilter();
        }
    }
}
```

对应的配置文件（E0YFL）：

```properties
# assets/subsystem/chery_mega_e0yfl_8295/wakeup.properties
wakeup.filter.class=com.iflytek.aiui.assistant.speech.filter.CheryE0yflWakeupFilter
wakeup.sensitivity=high
wakeup.custom_words=你好小奇,小奇你好,嗨小奇
```

### 5. 与 Swift/JS 的架构层面对比

| 概念 | Android (aiuiassistant2.0) | Swift (iOS 车载) | JavaScript (前端微前端) | 差异说明 |
|------|---------------------------|-----------------|------------------------|---------|
| 渠道隔离 | SourceSet 同名类覆盖 | Target + 条件编译 (`#if`) | 构建时注入 `process.env` | Android 用类替换实现差异；Swift 用编译期条件；JS 用环境变量 + 动态 import |
| 层级划分 | sysDomain / sysPlatform / sysAdapter | Core / Platform / Brand | core / platform / brand | 三层思想通用，但 iOS 通常用 Framework 分层，JS 用 Monorepo + 包分层 |
| 差异注入 | Gradle SourceSet 合并 | CocoaPods/SPM 多 Target | Webpack/Vite 多入口 | Android 的 SourceSet 合并是编译期自动完成；iOS 需显式配置 Target 依赖 |
| 配置驱动 | `assets/*.properties` | `Info.plist` + `Bundle` | `config.json` + 环境变量 | Android 用 properties 文件；iOS 用 plist；JS 用 JSON/环境变量 |

## 完整代码示例

### 示例 1：模拟三层架构的最小 Demo

以下是一个独立的 Java 命令行项目，模拟 `sysAdapter / sysPlatform / sysDomain` 三层：

```java
// examples/ThreeLayerDemo.java
package com.example.threelayer;

/**
 * 模拟 aiuiassistant2.0 的三层架构
 */
public class ThreeLayerDemo {

    // ========== Layer 3: sysDomain（领域层）==========
    interface IWakeupFilter {
        boolean onFilter(String word);
    }

    static class BaseWakeupFilter implements IWakeupFilter {
        @Override
        public boolean onFilter(String word) {
            return "hello".equalsIgnoreCase(word);
        }
    }

    // ========== Layer 2: sysPlatform（平台层）==========
    static class PlatformAudioWrapper {
        public void playBeep() {
            System.out.println("[Platform] 播放通用提示音");
        }
    }

    // ========== Layer 1: sysAdapter（适配层）==========
    static class CheryWakeupFilter extends BaseWakeupFilter {
        @Override
        public boolean onFilter(String word) {
            // 奇瑞支持更多唤醒词
            return word != null && (word.contains("小奇") || word.contains("你好"));
        }
    }

    static class CheryAudioWrapper extends PlatformAudioWrapper {
        @Override
        public void playBeep() {
            System.out.println("[CheryAdapter] 播放奇瑞定制提示音");
        }
    }

    // ========== 工厂 ==========
    static class FilterFactory {
        public static IWakeupFilter createFilter(String brand) {
            if ("chery".equals(brand)) {
                return new CheryWakeupFilter();  // sysAdapter
            }
            return new BaseWakeupFilter();       // sysDomain
        }
    }

    // ========== 演示 ==========
    public static void main(String[] args) {
        System.out.println("=== 模拟三层架构 ===\n");

        // 场景 1：通用渠道
        System.out.println("[通用渠道]");
        IWakeupFilter defaultFilter = FilterFactory.createFilter("default");
        System.out.println("  'hello' -> " + defaultFilter.onFilter("hello"));
        System.out.println("  '小奇' -> " + defaultFilter.onFilter("小奇"));

        // 场景 2：奇瑞渠道
        System.out.println("\n[奇瑞渠道]");
        IWakeupFilter cheryFilter = FilterFactory.createFilter("chery");
        System.out.println("  'hello' -> " + cheryFilter.onFilter("hello"));
        System.out.println("  '你好小奇' -> " + cheryFilter.onFilter("你好小奇"));

        // 场景 3：平台层差异
        System.out.println("\n[平台层差异]");
        PlatformAudioWrapper genericAudio = new PlatformAudioWrapper();
        PlatformAudioWrapper cheryAudio = new CheryAudioWrapper();
        genericAudio.playBeep();
        cheryAudio.playBeep();
    }
}
```

编译运行：

```bash
cd examples
javac ThreeLayerDemo.java
java com.example.threelayer.ThreeLayerDemo
```

预期输出：

```
=== 模拟三层架构 ===

[通用渠道]
  'hello' -> true
  '小奇' -> false

[奇瑞渠道]
  'hello' -> false
  '你好小奇' -> true

[平台层差异]
[Platform] 播放通用提示音
[CheryAdapter] 播放奇瑞定制提示音
```

## 常见错误

### 错误 1：在 sysDomain 层引用 sysAdapter 的类

```java
// WRONG: sysDomain 层不能依赖 sysAdapter
// 文件: speechbusiness/src/main/java/.../SomeDomainClass.java
import com.iflytek.aiui.assistant.adapter.chery.CheryUtil;  // 编译错误！
```

**原因**：违反分层依赖规则。如果 sysDomain 依赖 sysAdapter，那么编译通用版本时（没有 Flavor 代码），会找不到类。

**修正**：通过接口 + 工厂解耦。sysDomain 定义接口，sysAdapter 实现接口，工厂根据配置创建实例。

### 错误 2：同名类忘记在 Flavor 中覆盖

```java
// main 中有一个 DefaultWakeupFilter
// 但 chery_mega_e0yfl_8295 中没有提供覆盖类
// 结果 E0YFL 版本使用了通用实现，导致唤醒词错误
```

**原因**：SourceSet 合并是自动的，如果 Flavor 中没有同名类，就使用 main 中的类。开发者容易忘记检查哪些类需要覆盖。

**修正**：维护一份 `adapter-diff.md` 文档，列出每个 Flavor 必须覆盖的类清单。在 Code Review 时检查。

### 错误 3：在 Flavor 代码中写死其他车厂的逻辑

```java
// WRONG: 在 E0YFL 的适配类中硬编码吉利逻辑
public class CheryE0yflWakeupFilter extends BaseWakeupFilter {
    @Override
    public String[] getWakeupWords() {
        if (BuildConfig.FLAVOR.equals("geely_galaxy")) {
            return new String[]{"你好银河"};
        }
        return new String[]{"你好小奇"};
    }
}
```

**原因**：Flavor 代码本身就应该只服务于一个车厂。如果里面出现其他车厂的分支，说明分层设计失败。

**修正**：将分支逻辑上提到工厂层，或拆分为两个独立的 Flavor 类。

## 今日作业

请完成 [exercises.md](./exercises.md) 中的题目。
