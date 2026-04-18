# day-81 复习与自测

## 评分标准

| 项目 | 分值 | 说明 |
|------|------|------|
| 启动链路追踪 | 30 分 | 能完整描述 AutoFlyApp → SpeechSdk → SDKLoader 的调用链 |
| HandlerThread 机制 | 25 分 | 能解释 HandlerThread + Handler + Looper 的协作关系 |
| 权限回调分析 | 25 分 | 能区分 isGranted=true/false 时的操作差异 |
| 免唤醒配置 | 20 分 | 能说明标准模式和免唤醒模式的参数差异 |
| **总分** | **100 分** | 80 分为合格线 |

## 参考答案

### 作业 1

启动链路方法调用表：

| 层级 | 文件 | 方法 | 说明 |
|------|------|------|------|
| 1 | AutoFlyApp.java | onCreate() | Application 入口 |
| 2 | SpeechSdk.java | setAppContext(app) | 注入 Context |
| 3 | SpeechSdk.java | initSdk() | SDK 初始化总入口 |
| 4 | SpeechSdk.java | TipManager.getInstance().init() | 提示词初始化 |
| 5 | SDKLoader.java | initSDK() | 创建后台线程 |
| 6 | SDKLoader.java | initWorkThread() | 创建 "app_init" HandlerThread |
| 7 | SDKLoader.java | initDelayedTask() | 投递 33 步初始化任务 |
| 8~22 | SDKLoader.java | 前 15 步 | GPS、Custom、SR、SE、Res、Setting、SpeechSdkInit、权限、TTS、多意图、埋点、引导语、OTA、解锁广播 |

> 项目源码位置：`SpeechHMI/.../AutoFlyApp.java`、`speechbusiness/.../SpeechSdk.java`、`speechbusiness/.../SDKLoader.java`

### 作业 2

- **为什么用 HandlerThread**：HandlerThread 内部自带 Looper 和 MessageQueue，可以通过 Handler 重复投递任务，实现线程复用和消息队列管理。普通 Thread 执行完就结束，无法方便地投递多个任务。
- **延迟 0ms 的意义**：`postDelayed(..., 0)` 不是立即执行，而是将 Runnable 放入 MessageQueue 队尾，让当前正在执行的代码（如 `initSDK()` 方法本身）先完成，再执行初始化任务。这是一种“让出当前线程”的技巧。
- **去掉 HandlerThread 的后果**：33 步初始化在主线程执行，导致 `AutoFlyApp.onCreate()` 阻塞，系统可能弹出 ANR 对话框（Application Not Responding）。

### 作业 3

权限回调分支分析：

| isGranted | 操作 |
|-----------|------|
| true | `tryResumeRecord()`（恢复录音）、`GPS.getInstance().initLocation()`（初始化定位）、`GuideManager.getInstance().refreshGuide()`（刷新引导语）、`notifyAssistantStateChanged()`（通知状态变更） |
| false | `InnerCoreFunctionFacade.I.releaseRecorder()`（释放录音器）、`InteractManager.getInstance().finishInteract()`（退出交互）、`GPS.getInstance().releaseLocation()`（释放定位）、`GuideManager.getInstance().refreshGuide()`（刷新引导语）、`notifyAssistantStateChanged()`（通知状态变更） |

- **为什么重新初始化 GPS 和录音器**：车载语音助手是隐私敏感应用，麦克风权限和定位权限直接影响核心功能。权限被授予后才能启动录音和定位；权限被撤销后必须立即释放资源，避免违规采集。

### 作业 4

- 免唤醒开关默认值通常在 `BaseSettingConstant.SETTING_IFLY_NO_WAKE_ENABLE` 对应的配置项中，默认值一般为 `false`（标准模式）。
- 修改后，`BusinessTimer.setDefaultRecordingDuration()` 的值会从 10000ms 变为用户配置的免唤醒时间（如 15000ms）。

## 常见错误

1. **认为 `postDelayed(..., 0)` 是多余的**：实际上它确保 Runnable 在当前方法返回后才执行，避免栈深度过深和阻塞。
2. **混淆 `initSDK()` 和 `initDelayedTask()` 的执行线程**：`initSDK()` 在主线程执行（创建 HandlerThread），`initDelayedTask()` 的 Runnable 在 `app_init` 后台线程执行。
3. **忽略 `InnerCoreFunctionFacade.I.setmApp()` 的重要性**：这一步将 Application Context 注入到 SDK 核心 Facade，后续所有 SDK 能力都依赖它。如果遗漏，SDK 初始化会失败。
