# day-82：App 启动链路（下）

## 学习目标

1. 能够说明 `initDelayedTask()` 后 18 步（16~33）的初始化内容及其分类。
2. 能够解释 `MvwBusinessManager.init()` 和 `initMvwNew()` 在唤醒机制中的作用。
3. 能够描述 `SpeechSdk` 构造方法中 10 个消息监听器的注册逻辑。

## 前置知识

- day-81 中学习的启动链路上半部分（前 15 步）。
- Android 广播接收器（BroadcastReceiver）基础。
- 观察者模式（消息监听器注册）。

## 项目文档导读

| 文档路径 | 核心内容 |
|---------|---------|
| `analysis-docs/20-callchains/20-app-startup-chain.md` | 33 步完整启动链路，含 `initMvwNew()` 和消息监听器注册 |

建议阅读顺序：重点阅读文档中 `initDelayedTask()` 第 16~33 步、`initMvwNew()` 源码、`SpeechSdk` 构造方法中的监听器注册。

## 核心概念讲解

### 1. initDelayedTask() 后 18 步（16~33）

```java
mInitHandler.postDelayed(() -> {
    // ... 前 15 步见 day-81

    // ===== 16. 语义订阅初始化 =====
    SemanticSubscriberInitOpreate.getInstance().init(mContext);

    // ===== 17. 语音输入法初始化 =====
    VoiceInputMethodInitOperate.getInstance().init(mContext);

    // ===== 18. CheryAI 初始化 =====
    CheryAIInitOperate.getInstance().init(mContext);

    // ===== 19. DMS（注视唤醒）初始化 =====
    DmsInitOpreate.getInstance().init(mContext);

    // ===== 20. 网络状态广播监听 =====
    ConnectionManager.getInstance().init();

    // ===== 21. 唤醒识别工具配置初始化 =====
    MvwAndSrSemanticTestInitOpreate.getInstance().init(mContext);

    // ===== 22. 流式语音识别初始化 =====
    StreamSrInit.getInstance().initStreamSr();

    // ===== 23. 唤醒（MVW）业务管理器初始化 ★ 关键 =====
    MvwBusinessManager.getInstance().init();

    // ===== 24. TTS 参数设置 =====
    TtsBusinessManager.getInstance().setPvcParam();

    // ===== 25. 教育蛋蛋唤醒注册（已注释）=====
    // initDDMvw();

    // ===== 26. 免唤醒场景初始化（1024 + 32768）=====
    initMvwNew();

    // ===== 27. MIC 数量配置 =====
    setMicNumber();

    // ===== 28. 设置管理器初始化 =====
    SettingHelper.init();

    // ===== 29. Spark 相关初始化 =====
    if (SysAdapterManager.getInstance().getSparkAutoAdapter().isSA40Version()) {
        SparkAutoManager.getInstance().init(mContext);
    } else {
        SparkUtil.initSpark(mContext);
    }

    // ===== 30. 全屏应用列表设置 =====
    FullScreenAppLoader.getInstance().setFullScreenAppName(...);

    // ===== 31. 语义兜底回调设置 =====
    InnerCoreFunctionFacade.I.getSemanticDispatchManager()
        .setFallbackCallback(() -> { ... });

    // ===== 32. 隐私协议版本检查 =====
    SysAdapterManager.getInstance().getPermissionAdapter()
        .checkPrivacyVersion(PrivacyUpdateEnum.Power);

    // ===== 33. 小奇畅聊 ContentObserver 注册（仅 E0YFL）=====
    setLioncarmind();

}, 0);
```

**后 18 步分类**：
1. 语义/输入法/AI 初始化（3 步：语义订阅、语音输入法、CheryAI）
2. DMS / 网络 / 测试工具（3 步：DMS、ConnectionManager、MvwAndSrSemanticTest）
3. 唤醒/录音/VAD 初始化（4 步：StreamSr、MvwBusinessManager、initMvwNew、setMicNumber）
4. TTS / 设置（2 步：TtsBusinessManager、SettingHelper）
5. 平台相关（6 步：Spark、ThemeApp、隐私协议、小奇畅聊）

### 2. 唤醒机制：MvwBusinessManager.init()

`MvwBusinessManager.getInstance().init()` 是启动链路中**最关键**的步骤之一，负责注册主唤醒监听。

- `MvwBusinessManager` 来自 `aiuiassistant2.0-speechsdk/lib_mvw_custom`。
- 初始化后会创建唤醒会话，监听用户说出的唤醒词（如“你好，小奇”）。
- 唤醒触发后，通过 `BusinessProcessor` 进入语音交互状态机。

### 3. 免唤醒场景：initMvwNew()

**文件**：`SDKLoader.java`

```java
private void initMvwNew() {
    MvwServiceAgent mvwSession = MvwServiceAgent.getInstance();
    mvwSession.initSession(mContext, "com.iflytek.cutefly.speechclient.hmi",
        new IInitMvwCallback() {
            @Override
            public void initServiceCallback(boolean b, int i) {
                // 注册场景 1024（低频免唤醒词）
                mvwSession.startSceneIvw(new IWakeupCallback() {
                    @Override
                    public void onWakeupResult(String keyword) {
                        dispatchMveScene(keyword);
                    }
                    @Override
                    public void onWakeup(String s) { }
                }, 1024);

                // 注册场景 32768（另一个免唤醒场景）
                mvwSession.startSceneIvw(new IWakeupCallback() {
                    @Override
                    public void onWakeupResult(String keyword) {
                        if (!(BusinessProcessor.getInstance().getCurrentSpeechState()
                                instanceof SpeechIdleState)
                            && !(BusinessProcessor.getInstance().getCurrentSpeechState()
                                instanceof SpeechBackgroundState)) {
                            // 识别态不响应免唤醒词
                            return;
                        }
                        dispatchMveScene(keyword);
                    }
                    @Override
                    public void onWakeup(String result) { }
                }, 32768);
            }
            @Override
            public void initMvwCallback(boolean b, int i) { }
        });
}
```

**关键点**：
- 两个免唤醒场景 `1024` 和 `32768` 分别对应不同的唤醒词集合。
- 场景 `32768` 会检查当前语音状态：如果处于识别态（非 Idle/Background），则忽略免唤醒词，避免干扰正常交互。
- `dispatchMveScene()` 根据当前状态（来电中/E0YFL小奇畅聊等）决定是否拦截。

### 4. SpeechSdk 构造方法：消息监听器注册

**文件**：`speechbusiness/src/main/java/.../SpeechSdk.java`

```java
private SpeechSdk() {
    HmiMsgHandler hmiMsgHandler = HmiMsgHandler.getInstance();

    // 交互消息 → MicMsgSdkHandler
    hmiMsgHandler.registMessageListener(UIType.MSG_INTERACT, new MicMsgSdkHandler());

    // 语音界面消息 → InteractManager（★ 关键 ★）
    hmiMsgHandler.registMessageListener(UIType.MSG_SPEECH_VIEW, InteractManager.getInstance());

    // 浮窗选择 → SelectTipHandler
    hmiMsgHandler.registMessageListener(UIType.MSG_FLOATVIEW_SELECT, SelectTipHandler.getInstance());

    // 浮窗确认 → ConfirmTipHandler
    hmiMsgHandler.registMessageListener(UIType.MSG_FLOATVIEW_CONFIRM, ConfirmTipHandler.getInstance());

    // 状态消息 → StatusMsgSdkHandler
    hmiMsgHandler.registMessageListener(UIType.MSG_STATUS, new StatusMsgSdkHandler());

    // OTA 相关 → OTASdkHandler
    hmiMsgHandler.registMessageListener(UIType.MSG_OTA_ACCESSCMD, OTASdkHandler.getInstance());
    hmiMsgHandler.registMessageListener(UIType.MSG_OTA_DIALOGCONFIRM, OTASdkHandler.getInstance());
    hmiMsgHandler.registMessageListener(UIType.MSG_OTA_STATE, OTASdkHandler.getInstance());

    // 图文重置 → TextToPictureSdkHandler
    hmiMsgHandler.registMessageListener(UIType.MSG_TEXTTOPICTURERESET, new TextToPictureSdkHandler());

    // 流式图文 → TextToPictureSdkHandler
    hmiMsgHandler.registMessageListener(UIType.MSG_STREAMTEXTTOPICTURE, new TextToPictureSdkHandler());
}
```

**关键点**：
- `InteractManager.getInstance()` 直接注册到 `HmiMsgHandler`，当 HMI 层发送 `MSG_SPEECH_VIEW` 消息时，`InteractManager.handleRequest/handleResponse()` 会被调用。
- 这 10 个监听器构成了 SDK 与 HMI 通信的“接收端”，与 `HmiSdkBridge` 的“发送端”形成双向通道。

## 项目源码对照

请打开项目源码，定位以下关键文件：

1. **SDKLoader 后半部分**：`speechbusiness/src/main/java/.../SDKLoader.java`
   - 找到 `initDelayedTask()` 第 16~33 步。
   - 找到 `initMvwNew()` 方法，观察两个 `startSceneIvw()` 调用。

2. **MvwBusinessManager**：在 `aiuiassistant2.0-speechsdk/lib_mvw_custom` 或 `speechbusiness` 中搜索 `MvwBusinessManager.java`
   - 找到 `init()` 方法，观察唤醒监听注册逻辑。

3. **SpeechSdk 构造方法**：`speechbusiness/src/main/java/.../SpeechSdk.java`
   - 找到构造方法，列出所有注册的监听器及其对应的消息类型。

4. **InteractManager**：`speechbusiness/src/main/java/.../InteractManager.java`
   - 找到 `handleRequest()` 和 `handleResponse()` 方法。

## 代码示例

### 免唤醒场景注册

```java
// 场景 1024：低频免唤醒词
mvwSession.startSceneIvw(new IWakeupCallback() {
    @Override
    public void onWakeupResult(String keyword) {
        dispatchMveScene(keyword);
    }
}, 1024);

// 场景 32768：带状态检查的免唤醒词
mvwSession.startSceneIvw(new IWakeupCallback() {
    @Override
    public void onWakeupResult(String keyword) {
        // 识别态不响应
        if (isInRecognitionState()) return;
        dispatchMveScene(keyword);
    }
}, 32768);
```

### 消息监听器注册

```java
// 门面模式：HmiMsgHandler 作为消息分发中枢
HmiMsgHandler.getInstance().registMessageListener(
    UIType.MSG_INTERACT, new MicMsgSdkHandler());

// 当 HMI 发送 "micClicked" 消息时：
// HmiMsgHandler.dispatchMessage() -> MicMsgSdkHandler.onMessage()
// -> BusinessProcessor.startInteraction()
```

## 常见错误

1. **忽略 `initMvwNew()` 中的状态检查**：场景 `32768` 会判断当前是否处于识别态，如果忽略这个检查，可能导致免唤醒词在正常交互中误触发。
2. **混淆主唤醒和免唤醒**：`MvwBusinessManager.init()` 注册的是主唤醒（需说唤醒词），`initMvwNew()` 注册的是免唤醒（特定场景下无需唤醒词）。
3. **认为所有消息都由 `InteractManager` 处理**：实际上 `HmiMsgHandler` 根据消息类型路由到不同处理器（`MicMsgSdkHandler`、`OTASdkHandler` 等）。

## 今日作业

→ 见 `exercises.md`
