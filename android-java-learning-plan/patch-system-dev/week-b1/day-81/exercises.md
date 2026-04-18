# day-81 作业：App 启动链路（上）

## 作业 1：启动链路源码追踪（必做）

在项目中依次打开以下文件，完成追踪：

1. `SpeechHMI/src/main/java/.../AutoFlyApp.java`
   - 记录 `onCreate()` 中调用的 2 个核心方法。
   - 记录 `sharedUserId` 的值。

2. `speechbusiness/src/main/java/.../SpeechSdk.java`
   - 找到 `initSdk()` 方法，记录免唤醒参数配置的两个分支条件。
   - 记录标准模式下的录音超时时间和主唤醒录音时间。
   - 记录免唤醒模式下的默认超时时间。

3. `speechbusiness/src/main/java/.../SDKLoader.java`
   - 找到 `initSDK()` 方法，记录它调用的 2 个子方法。
   - 找到 `initWorkThread()`，记录 `HandlerThread` 的线程名。
   - 找到 `initDelayedTask()`，记录前 15 个初始化步骤的名称。

**验收标准**：提交一份启动链路方法调用表（从 AutoFlyApp 到 SDKLoader 前 15 步）。

## 作业 2：HandlerThread 机制分析（必做）

1. 在 `SDKLoader.java` 中，找到 `mInitThread` 和 `mInitHandler` 的定义。
2. 说明为什么使用 `HandlerThread` 而不是普通 `Thread`。
3. 说明 `mInitHandler.postDelayed(() -> { ... }, 0)` 中延迟 0ms 的意义。
4. 如果去掉 `HandlerThread`，直接在 `AutoFlyApp.onCreate()` 中执行 33 步初始化，会发生什么？

**验收标准**：提交 HandlerThread 机制分析报告（不少于 100 字）。

## 作业 3：权限监听回调分析（必做）

在 `SDKLoader.initDelayedTask()` 第 10 步中，找到 `registerPrivacyChangedListener` 的回调实现：

1. 当 `isGranted = true` 时，依次执行了哪些操作？
2. 当 `isGranted = false` 时，依次执行了哪些操作？
3. 为什么权限变化需要重新初始化 GPS 和录音器？

**验收标准**：提交权限回调分支分析表（true/false 各一列）。

## 作业 4：免唤醒配置验证（选做）

1. 在 `SpeechSdk.initSdk()` 中，找到 `SettingsStoreManager.I.getBooleanSetting(...)` 的调用。
2. 在设置界面（如有源码）或配置文件中，找到免唤醒开关的默认值。
3. 修改默认值（如从 false 改为 true），重新编译并验证 `BusinessTimer` 的值是否变化。

**验收标准**：提交修改前后的配置对比及验证结果。
