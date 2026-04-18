# day-82 作业：App 启动链路（下）

## 作业 1：后 18 步初始化分类（必做）

在 `SDKLoader.initDelayedTask()` 中，将第 16~33 步按功能分类，完成下表：

| 分类 | 包含步骤 | 说明 |
|------|---------|------|
| 语义/AI/输入法 | | |
| 唤醒/录音/VAD | | |
| TTS/设置 | | |
| 平台/网络/隐私 | | |

**验收标准**：提交分类表，每类至少包含 2 个步骤。

## 作业 2：唤醒机制源码分析（必做）

1. 打开 `SDKLoader.java`，找到 `initMvwNew()` 方法。
2. 记录两个 `startSceneIvw()` 调用的场景 ID（1024 和 32768）。
3. 对比两个 `IWakeupCallback.onWakeupResult()` 的实现差异：
   - 场景 1024 的回调做了什么？
   - 场景 32768 的回调比 1024 多了什么判断？
4. 找到 `dispatchMveScene()` 的调用位置，说明它的作用。

**验收标准**：提交唤醒机制对比分析报告。

## 作业 3：消息监听器注册验证（必做）

1. 打开 `SpeechSdk.java`，找到构造方法。
2. 列出所有 10 个 `registMessageListener()` 调用，记录：消息类型常量值、注册的 Handler 类名。
3. 找到 `InteractManager.java`，查看它实现了哪个接口（`ISdkMessageListener` 或 `ISdkActionListener`）。
4. 找到 `InteractManager.handleRequest()`，记录它处理的 `UIAction` 类型。

**验收标准**：提交消息监听器注册表及 InteractManager 接口分析。

## 作业 4：启动链路完整时序图（选做）

结合 day-81 和 day-82 的内容，绘制一份从 `AutoFlyApp.onCreate()` 到 `initDelayedTask()` 33 步全部完成的时序图：

- 区分主线程和 `app_init` 后台线程。
- 标出关键节点：`SpeechSdk.initSdk()`、`SDKLoader.initSDK()`、`MvwBusinessManager.init()`、`initMvwNew()`。
- 标出消息监听器注册的位置。

**验收标准**：提交时序图（手绘、Markdown 或 PlantUML 均可）。
