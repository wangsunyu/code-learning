# day-95（周末项目）：在真实项目中新增一个 Mock 业务

## 学习目标

1. 能在 `aiuiassistant2.0` 真实项目中完成新增业务的完整操作：创建 `demo.properties`、编写 `DemoFilter` + `DemoHandler`、注册到工厂、编译验证。
2. 能通过编译日志和运行时日志，验证新增业务是否被正确加载和调用。
3. 能总结"在项目中新增业务的标准操作流程"，形成可复用的操作手册。

## 前置知识

- **day-91**：sysAdapter / sysPlatform / sysDomain 三层架构。你需要知道新增的业务代码应该放在哪个模块。
- **day-92**：配置驱动架构。你需要知道 `assets/subsystem/*.properties` 的加载规则。
- **day-93**：新增业务的完整流程。你已经设计过 Mock 业务，今日是在真实项目中落地。
- **day-94**：多轮对话机制。如果 Mock 业务需要支持多轮，需要理解 ContinueState 的触发条件。

## 项目文档导读

| 文档路径 | 核心内容 | 今日阅读重点 |
|---------|---------|-------------|
| `analysis-docs/23-configuration-driven-architecture.md` | 配置驱动架构 | 第 4 节"新增业务的步骤清单" |
| `analysis-docs/20-callchains/22-state-and-handle-chain.md` | Filter/Handler 调用链 | 第 6 节"如何调试新增的业务" |
| `learn-docs/09-multi-channel/02-adapter-layer.md` | 适配层开发指南 | "新增业务时的模块选择" |

## 核心概念讲解

### 1. 今日任务总览

在 `aiuiassistant2.0` 的 `speechbusiness` 模块中，新增一个 `demo` 业务：

```
步骤 1: 创建配置文件
  └─ speechbusiness/src/main/assets/subsystem/demo.properties

步骤 2: 创建 Filter 类
  └─ speechbusiness/src/main/java/.../filter/DemoFilter.java

步骤 3: 创建 Handler 类
  └─ speechbusiness/src/main/java/.../handler/DemoHandler.java

步骤 4: 注册到主配置
  └─ 修改 speechbusiness/src/main/assets/subsystem/speech.properties
     添加 handler.demo=...DemoHandler

步骤 5: 注册 Filter（如果需要动态注册）
  └─ 修改 Filter 初始化代码，或在配置中注册

步骤 6: 编译验证
  └─ ./gradlew assembleChery_mega_e0yfl_8295Debug

步骤 7: 运行验证
  └─ 安装 APK，触发语音指令，观察 Logcat
```

### 2. 模块选择：代码放在哪里

根据 `aiuiassistant2.0` 的模块划分，新增业务代码的位置：

| 类型 | 放置位置 | 说明 |
|------|---------|------|
| Filter / Handler 接口 | `speechbusiness` (sysDomain) | 通用接口定义 |
| 默认实现 | `speechbusiness` (sysDomain) | 与车厂无关的默认实现 |
| 车厂特化实现 | `adapter_chery_e0yfl` (sysAdapter) | 仅当需要车厂差异时才放这里 |
| 配置文件 | `speechbusiness/src/main/assets/subsystem/` | 按 Flavor 分目录存放 |

**今日任务**：Mock 业务是通用的，Filter 和 Handler 都放在 `speechbusiness` 模块中。

### 3. 配置文件的目录结构

```
speechbusiness/src/main/assets/
├── common/
│   └── speech.properties          # 通用默认配置
└── subsystem/
    └── chery_mega_e0yfl_8295/
        └── speech.properties      # E0YFL 专属配置（覆盖通用配置）
```

**关键决策**：
- 如果 Mock 业务是所有车厂通用的，配置写在 `common/speech.properties`。
- 如果只在 E0YFL 上验证，配置写在 `subsystem/chery_mega_e0yfl_8295/speech.properties`。

### 4. 编译验证的要点

编译通过后，还需要验证运行时行为：

1. **ConfigManager 是否加载了配置**：搜索 Logcat 中 `"加载配置: subsystem/xxx.properties"`。
2. **HandlerFactory 是否创建了实例**：在 `DemoHandler` 的 `onInit()` 中添加日志，确认方法被调用。
3. **Filter 是否匹配成功**：在 `DemoFilter.onFilter()` 中添加日志，确认匹配逻辑正确。

## 完整代码示例

### 示例 1：DemoFilter.java

```java
// 文件路径: speechbusiness/src/main/java/com/iflytek/aiui/assistant/speech/filter/DemoFilter.java
package com.iflytek.aiui.assistant.speech.filter;

import android.util.Log;
import com.iflytek.aiui.assistant.nlp.NlpResult;

/**
 * Demo 业务过滤器
 * 用于演示如何在项目中新增一个业务
 * 匹配包含 "demo"、"示例"、"测试" 的语音指令
 */
public class DemoFilter implements RecognizeFilter {

    private static final String TAG = "DemoFilter";

    @Override
    public boolean onFilter(NlpResult nlpResult) {
        String text = nlpResult.getRawText();
        boolean match = text != null && (
            text.contains("demo") ||
            text.contains("示例") ||
            text.contains("测试")
        );
        Log.d(TAG, "onFilter: text=" + text + ", match=" + match);
        return match;
    }

    @Override
    public String getBizType() {
        return "demo";
    }

    @Override
    public int getPriority() {
        // 优先级设为 90，比通用业务低，比默认兜底高
        return 90;
    }
}
```

### 示例 2：DemoHandler.java

```java
// 文件路径: speechbusiness/src/main/java/com/iflytek/aiui/assistant/speech/handler/DemoHandler.java
package com.iflytek.aiui.assistant.speech.handler;

import android.util.Log;
import com.iflytek.aiui.assistant.nlp.NlpResult;
import com.iflytek.aiui.assistant.speech.HandleBlackboard;

/**
 * Demo 业务处理器
 * 用于演示 Handler 的模板方法实现
 */
public class DemoHandler extends ResultHandler {

    private static final String TAG = "DemoHandler";

    @Override
    protected void onInit(NlpResult result, HandleBlackboard board) {
        Log.d(TAG, "onInit: 初始化 Demo 业务处理");
    }

    @Override
    protected boolean onFilterResult(NlpResult result) {
        // 二次确认：指令中包含 demo 相关词
        String text = result.getRawText();
        boolean match = text != null && (
            text.contains("demo") ||
            text.contains("示例") ||
            text.contains("测试")
        );
        Log.d(TAG, "onFilterResult: match=" + match);
        return match;
    }

    @Override
    protected void onHandleFilterResultLegal(NlpResult result, HandleBlackboard board) {
        Log.i(TAG, "onHandleFilterResultLegal: 处理 Demo 业务");

        // 构造回复内容
        String response = "这是 Demo 业务的响应。您说的是：" + result.getRawText();

        // 写入 blackboard，供 TTS 和 UI 使用
        board.putString("tts_text", response);
        board.putString("display_text", response);
        board.putString("biz_type", "demo");

        Log.i(TAG, "response: " + response);
    }

    @Override
    protected void onFinally(NlpResult result, HandleBlackboard board) {
        Log.d(TAG, "onFinally: Demo 业务处理完成");
    }
}
```

### 示例 3：demo.properties

```properties
# 文件路径: speechbusiness/src/main/assets/subsystem/demo.properties
# Demo 业务的专属配置

# Handler 类名注册
handler.demo=com.iflytek.aiui.assistant.speech.handler.DemoHandler

# 功能开关
feature.demo_enabled=true

# 业务参数
demo.response_prefix=这是 Demo 业务的响应
demo.max_retry=3
```

### 示例 4：修改 speech.properties 注册 Handler

```properties
# 文件路径: speechbusiness/src/main/assets/subsystem/chery_mega_e0yfl_8295/speech.properties
# （或 common/speech.properties，取决于你的验证 Flavor）

# 已有配置...
handler.navigation=com.iflytek.aiui.assistant.speech.handler.NavigationHandler
handler.music=com.iflytek.aiui.assistant.speech.handler.MusicHandler

# 新增 Demo 业务注册
handler.demo=com.iflytek.aiui.assistant.speech.handler.DemoHandler
```

### 示例 5：注册 Filter（如果需要）

如果项目中的 Filter 是通过代码动态注册的（而非配置驱动），需要修改 Filter 初始化类：

```java
// 文件路径: speechbusiness/src/main/java/com/iflytek/aiui/assistant/speech/filter/FilterChain.java
// （或类似的 Filter 管理类，具体路径以项目实际为准）

public class FilterChain {
    private List<RecognizeFilter> filters = new ArrayList<>();

    public void init() {
        // 已有 Filter
        filters.add(new NavigationFilter());
        filters.add(new MusicFilter());

        // 新增 Demo Filter
        filters.add(new DemoFilter());

        // 按优先级排序
        Collections.sort(filters, (a, b) -> a.getPriority() - b.getPriority());
    }
}
```

> **注意**：如果 Filter 也是配置驱动的（通过 `filter.xxx=类名` 配置），则无需修改代码，只需在 `speech.properties` 中添加配置即可。

## 编译与验证步骤

### 步骤 1：编译

```bash
# 在项目根目录执行
./gradlew :speechbusiness:assembleDebug

# 或者编译完整 APK
./gradlew assembleChery_mega_e0yfl_8295Debug
```

### 步骤 2：检查编译日志

确保没有编译错误。常见错误：

- `类找不到`：检查包名和类名是否与配置文件中一致。
- `无法解析符号`：检查是否 import 了正确的类。

### 步骤 3：安装并运行

```bash
# 安装 APK
adb install -r app/build/outputs/apk/chery_mega_e0yfl_8295/debug/app-chery_mega_e0yfl_8295-debug.apk

# 清除日志
adb logcat -c

# 查看日志
adb logcat -s DemoFilter DemoHandler ConfigManager
```

### 步骤 4：触发语音指令

1. 启动应用，确保语音服务初始化完成。
2. 说唤醒词（如"你好小奇"）。
3. 说测试指令："来个 demo"、"测试一下"、"示例"。
4. 观察 Logcat 输出，确认：
   - `DemoFilter` 的 `onFilter` 被调用，且返回 `true`。
   - `DemoHandler` 的 `onInit`、`onHandleFilterResultLegal` 被顺序调用。
   - TTS 播报的内容与预期一致。

### 预期 Logcat 输出

```
D/DemoFilter: onFilter: text=来个demo, match=true
D/DemoHandler: onInit: 初始化 Demo 业务处理
D/DemoHandler: onFilterResult: match=true
I/DemoHandler: onHandleFilterResultLegal: 处理 Demo 业务
I/DemoHandler: response: 这是 Demo 业务的响应。您说的是：来个demo
D/DemoHandler: onFinally: Demo 业务处理完成
```

## 常见错误

### 错误 1：配置文件放错目录，导致 ConfigManager 加载不到

```
WRONG: speechbusiness/src/main/res/raw/demo.properties
CORRECT: speechbusiness/src/main/assets/subsystem/demo.properties
```

**原因**：`ConfigManager` 使用 `AssetManager.list("subsystem")` 扫描，只能识别 `assets/` 目录下的文件。

**修正**：将所有 `.properties` 文件放在 `assets/subsystem/` 或 `assets/common/` 下。

### 错误 2：Handler 类名写错，导致反射创建失败

```properties
# WRONG: 包名错误
handler.demo=com.iflytek.aiui.assistant.handler.DemoHandler
# 实际包名是 com.iflytek.aiui.assistant.speech.handler
```

**现象**：运行时 `HandlerFactory.create("demo")` 返回 `null`，业务无响应。

**修正**：使用 IDE 的 "Copy Reference" 功能复制完整类名，粘贴到配置文件中。

### 错误 3：Filter 没有注册到 FilterChain，导致匹配不到

```java
// WRONG: 写了 DemoFilter 类，但 FilterChain.init() 中没有添加
public void init() {
    filters.add(new NavigationFilter());
    filters.add(new MusicFilter());
    // 忘记添加 DemoFilter！
}
```

**现象**：语音指令"来个 demo"无法触发 DemoHandler。

**修正**：检查 Filter 的注册位置（代码注册或配置注册），确保新增的业务 Filter 被正确加入匹配链。

### 错误 4：优先级设置不当，导致 Filter 被其他 Filter 抢先匹配

```java
// DemoFilter 优先级设为 10，但 NavigationFilter 优先级设为 5
// 用户说"demo 导航"，NavigationFilter 先匹配，DemoFilter 没有机会
```

**修正**：根据业务特性调整优先级。通用兜底业务的优先级应该较低（数字较大），特定业务的优先级应该较高（数字较小）。

## 今日作业

请完成 [exercises.md](./exercises.md) 中的题目。
