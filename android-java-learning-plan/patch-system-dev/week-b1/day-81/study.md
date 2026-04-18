# day-81：App 启动链路（上）

## 学习目标

1. 能够完整描述从 `AutoFlyApp.onCreate()` 到 `SDKLoader.initSDK()` 的调用链。
2. 能够解释 `SpeechSdk.initSdk()` 中免唤醒参数配置的逻辑分支。
3. 能够说明 `SDKLoader` 中 `HandlerThread` + `Handler` 的工作机制。

## 前置知识

- Android `Application` 生命周期（`onCreate` 在应用进程创建时由系统调用）。
- `HandlerThread`、`Handler`、`Looper`、`MessageQueue` 基础（Stage A Threading 周）。
- 单例模式（DCL、静态内部类）。

## 项目文档导读

| 文档路径 | 核心内容 |
|---------|---------|
| `analysis-docs/20-callchains/20-app-startup-chain.md` | 33 步完整启动链路，含所有关键源代码 |

建议阅读顺序：按文档中的 Step 1 ~ Step 5 顺序阅读，重点关注 `SpeechSdk.initSdk()` 和 `SDKLoader.initDelayedTask()`。

## 核心概念讲解

### 1. 启动链路总览

```
系统进程创建
  -> AutoFlyApp.onCreate()        [主线程]
       -> SpeechSdk.setAppContext(app)
       -> SpeechSdk.initSdk()     [主线程]
            ├── 免唤醒参数配置   [主线程]
            ├── TipManager.init()  [主线程]
            ├── SDKLoader.initSDK()  [主线程]
            │    ├── VpaManager.setLogAdapter()
            │    ├── initWorkThread() → 创建 "app_init" HandlerThread
            │    └── initDelayedTask() → mInitHandler.postDelayed(Runnable, 0)
            │         [app_init 后台线程, 33 个初始化步骤]
            ├── 流式对话页面初始化（可选）[主线程]
            └── PartitionManager.getInstance() [主线程]
```

**关键点**：
- `AutoFlyApp.onCreate()` 在主线程执行，必须快速完成，不能阻塞 UI。
- 重初始化工作（33 步）被投递到名为 `app_init` 的 `HandlerThread` 中异步执行。

### 2. Step 1：Application 创建

**文件**：`SpeechHMI/src/main/java/com/iflytek/cutefly/speechclient/hmi/AutoFlyApp.java`

```java
public class AutoFlyApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        // 1. 注入 Application Context 到 SDK 单例
        SpeechSdk.getInstance().setAppContext(this);
        // 2. 执行 SDK 完整初始化（最核心）
        SpeechSdk.getInstance().initSdk();
    }
}
```

- `AutoFlyApp` 在 manifest 中注册 `android:name`。
- 使用 `sharedUserId=android.uid.system`，运行在系统进程。

### 3. Step 2~3：SpeechSdk 初始化

**文件**：`speechbusiness/src/main/java/.../SpeechSdk.java`

```java
public void setAppContext(Application app) {
    mApplication = app;
    InnerCoreFunctionFacade.I.setmApp(mApplication);
}

public void initSdk() {
    // ===== 1. 免唤醒参数配置 =====
    if (SettingsStoreManager.I.getBooleanSetting(
            BaseSettingConstant.SETTING_IFLY_NO_WAKE_ENABLE)) {
        // 免唤醒模式：用户配置时间（默认 15 秒）
        int noWakeTime = ...;
        SpeechStatus.setNoWakeTime(noWakeTime);
        BusinessTimer.setDefaultContinueRecordingDuration(noWakeTime);
        // 开启连续识别模型
        InnerCoreFunctionFacade.I.setMsParam(..., ISS_SR_PARAM_VALUE_ON);
    } else {
        // 标准模式：默认 3 秒录音超时
        SpeechStatus.setNoWakeTime(3 * 1000);
        BusinessTimer.setDefaultRecordingDuration(10 * 1000);
        // 关闭连续识别模型
        InnerCoreFunctionFacade.I.setMsParam(..., ISS_SR_PARAM_VALUE_OFF);
    }

    // ===== 2. 提示词管理初始化 =====
    TipManager.getInstance().init(mApplication);

    // ===== 3. SDK 核心初始化（最关键）=====
    SDKLoader.getInstance(mApplication).initSDK();

    // ===== 4. 流式对话页面初始化（可选）=====
    if (...) { ... }

    // ===== 5. 座舱分区播放服务 =====
    PartitionManager.getInstance();
}
```

**免唤醒时间配置对照表**：

| 模式 | 录音超时 | 交互超时 |
|------|----------|----------|
| 标准模式 | 10 秒 | 10 秒 |
| 免唤醒模式 | 用户配置（默认 15 秒）| 用户配置 |

### 4. Step 4：SDKLoader.initSDK()

**文件**：`speechbusiness/src/main/java/.../SDKLoader.java`

```java
protected void initSDK() {
    VpaManager.setLogAdapter(new DefaultLogAdapter() { ... });
    initWorkThread();      // 创建 "app_init" HandlerThread
    initDelayedTask();     // 投递 33 步初始化任务
}

private void initWorkThread() {
    if (null == mInitThread) {
        mInitThread = new HandlerThread("app_init");
        mInitThread.start();
        mInitHandler = new Handler(mInitThread.getLooper());
    }
}
```

**关键点**：
- `HandlerThread` 是自带 `Looper` 的工作线程。
- `mInitHandler` 将 33 个初始化步骤作为 `Runnable` 投递到 `app_init` 线程执行，避免阻塞主线程。

### 5. Step 5：initDelayedTask() 前 15 步

`initDelayedTask()` 共 33 步，今日学习前 15 步：

```java
protected void initDelayedTask() {
    // 1. 设置语音核心配置存储
    InnerCoreFunctionFacade.I.setVoiceCoreSetting(...);

    mInitHandler.postDelayed(() -> {
        // 2. GPS 定位初始化
        GPS.getInstance();
        // 3. 自定义管理器初始化
        CustomManager.getInstance();
        // 4. 语音识别（SR）业务管理器
        SrBusinessManager.getInstance();
        // 5. 语义理解（SE）业务管理器
        SeBusinessManager.getInstance();
        // 6. 资源初始化
        ResInitOperate.getInstance().init(mContext);
        // 7. 设置初始化
        SettingInitOpreate.getInstance().init(mContext);
        // 8. SDK 能力层接口初始化
        SpeechSdkInitOpreate.getInstance().init(mContext);
        // 9. 注册用户解锁广播监听
        registerReceiver(unlockReceiver, new IntentFilter(Intent.ACTION_USER_UNLOCKED));
        // 10. 麦克风/定位权限监听注册
        permissionAdapter.registerPrivacyChangedListener(...);
        // 11. TTS 初始化
        TtsInitOpreate.getInstance().init(mContext);
        // 12. 多意图初始化
        MultiIntentInitOpreate.getInstance().init(mContext);
        // 13. 数据埋点组件初始化
        SpeechSdk.getInstance().initDataUpload(...);
        // 14. 引导语管理器初始化
        GuideInitOpreate.getInstance().init(mContext);
        // 15. SW Filter OTA 初始化
        SwfilterOtaInitOpreate.getInstance().init(mContext);
        // ... 16~33 步见 day-82
    }, 0);
}
```

**前 15 步分类**：
1. 配置存储（1 步）
2. 基础 Manager 获取单例（3 步：GPS、Custom、SR、SE）
3. 资源/设置/能力层初始化（3 步：Res、Setting、SpeechSdkInit）
4. 权限管理（1 步，含 3 个监听器）
5. TTS/多意图/引导语（3 步）
6. 数据埋点 / OTA（2 步）
7. 用户解锁广播（1 步）

## 项目源码对照

请打开项目源码，定位以下关键文件：

1. **Application 入口**：`SpeechHMI/src/main/java/.../AutoFlyApp.java`
   - 确认 `onCreate()` 中的两行核心调用。

2. **SpeechSdk**：`speechbusiness/src/main/java/.../SpeechSdk.java`
   - 找到 `setAppContext()` 和 `initSdk()` 方法。
   - 观察免唤醒参数配置的两个分支。

3. **SDKLoader**：`speechbusiness/src/main/java/.../SDKLoader.java`
   - 找到 `initSDK()`、`initWorkThread()`、`initDelayedTask()`。
   - 观察 `mInitHandler.postDelayed()` 的用法。

4. **权限监听回调**：`SDKLoader.initDelayedTask()` 第 10 步
   - 观察 `isGranted` 为 true/false 时分别执行什么操作。

## 代码示例

### HandlerThread 创建与使用

```java
// SDKLoader 中的工作线程创建
HandlerThread thread = new HandlerThread("app_init");
thread.start();
Handler handler = new Handler(thread.getLooper());

// 投递任务到后台线程
handler.postDelayed(() -> {
    // 执行初始化任务
    doInitWork();
}, 0);
```

### 免唤醒配置分支

```java
if (SettingsStoreManager.I.getBooleanSetting(SETTING_IFLY_NO_WAKE_ENABLE)) {
    // 免唤醒模式：录音超时 = 用户配置（默认 15s）
    SpeechStatus.setNoWakeTime(15000);
    InnerCoreFunctionFacade.I.setMsParam(..., ISS_SR_PARAM_VALUE_ON);
} else {
    // 标准模式：主唤醒 10s，交互 3s
    SpeechStatus.setNoWakeTime(3000);
    BusinessTimer.setDefaultRecordingDuration(10000);
    InnerCoreFunctionFacade.I.setMsParam(..., ISS_SR_PARAM_VALUE_OFF);
}
```

## 常见错误

1. **在 `onCreate()` 中执行耗时操作**：`AutoFlyApp.onCreate()` 在主线程，如果直接做 33 步初始化会导致 ANR。正确做法是将耗时任务投递到 `HandlerThread`。
2. **混淆 `initSDK()` 和 `initDelayedTask()`**：前者在主线程创建线程并投递任务，后者在后台线程执行具体初始化。
3. **忽略权限回调**：即使 SDK 初始化完成，如果麦克风权限未授权，录音器不会真正启动，直到 `registerPrivacyChangedListener` 回调触发 `tryResumeRecord()`。

## 今日作业

→ 见 `exercises.md`
