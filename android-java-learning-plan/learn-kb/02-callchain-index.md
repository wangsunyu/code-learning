# 调用链索引

> 三大核心调用链的类-方法层级索引，用于快速追踪代码路径

---

## 链路 1：App 启动链路

**起点**：`Application.onCreate()`
**终点**：`SDKLoader.initDelayedTask()` 完成，所有 Manager 初始化完毕

### 关键类与方法

```
AutoFlyApp.onCreate()
├── SpeechSdk.getInstance().setAppContext(this)
│   └── InnerCoreFunctionFacade.I.setmApp(app)      ← SDK Facade 注入
│
└── SpeechSdk.getInstance().initSdk()                ← SDK 初始化总入口
    ├── 免唤醒参数配置
    │   ├── SettingsStoreManager.I.getBooleanSetting()
    │   ├── SpeechStatus.setNoWakeTime()
    │   └── BusinessTimer.set*Duration()
    │
    ├── SDKLoader.load(this)                         ← HandlerThread 后台加载
    │   └── SDKLoader.startInit()
    │       └── new HandlerThread("app_init")          ← HandlerThread + Looper
    │           ├── mInitHandler.postDelayed()         ← 延迟执行 initDelayedTask()
    │           ├── initDelayedTask() — 共 33 步初始化  ← 详见教材 day-82
    │           │   ├── PlatformContactManager
    │           │   ├── NavigationManager
    │           │   ├── MusicManager
    │           │   ├── TipManager.init()
    │           │   ├── PartitionManager.getInstance()
    │           │   └── ...
    │           └── initDelayedTask() 完成
    │
    └── HmiSdkBridge.getInstance().init()            ← HMI-SDK 通信桥接初始化
```

### 核心源码位置

| 类 | 文件路径 |
|----|----------|
| `AutoFlyApp` | `SpeechHMI/.../hmi/AutoFlyApp.java` |
| `SpeechSdk` | `speechbusiness/.../sdk/SpeechSdk.java` |
| `SDKLoader` | `speechbusiness/.../sdk/SDKLoader.java` |
| `InnerCoreFunctionFacade` | `aiuiassistant2.0-speechsdk/.../InnerCoreFunctionFacade.java` |

---

## 链路 2：语音主交互流程

**起点**：底层 MVW 检测到唤醒词，`IvwStatusListener.onWakeup()`
**终点**：TTS 播报完成，状态机回到 `SpeechIdleState`

### 关键参与类

| 类 | 路径 | 职责 |
|----|------|------|
| `MvwBusinessManager` | `speechbusiness/.../sdk/mvwmanager/` | 唤醒事件处理中枢 |
| `BusinessProcessor` | `speechbusiness/.../sdk/business/` | 语音链路状态机（单例）|
| `InteractManager` | `speechbusiness/.../sdk/interact/` | 交互状态管理（6 状态枚举）|
| `SrBusinessManager` | `speechbusiness/.../sdk/business/sr/` | 语音识别业务管理 |
| `ResultHandlerFactory` | `speechbusiness/.../sdk/business/handle/` | Handler 工厂（反射创建）|
| `ResultHandler` | `speechbusiness/.../sdk/business/handle/` | 结果处理基类（模板方法）|
| `RecognizeFilterFactory` | `speechbusiness/.../sdk/business/factory/` | Filter 工厂（反射创建）|
| `LauncherManager` | `speechbusiness/.../sdk/business/factory/` | 配置表加载 + focus 路由 |
| `HmiSdkBridge` | `speechbusiness/.../sdk/sdkbridge/control/` | SDK → HMI 消息桥接 |
| `TtsBusinessManager` | `speechbusiness/.../sdk/core/tts/` | TTS 播报管理 |

### 调用阶段

```
Phase 1: 唤醒触发
├── IvwStatusListener.onWakeup()
└── MvwBusinessManager.onWakeup()
    ├── 拦截检查（来电中、小奇畅聊、免唤醒场景）
    └── wakeupHandle(wakeUpInfo)
        └── BusinessProcessor.getInstance().setWakeup(true)

Phase 2: 交互准备
├── InteractManager.prepareInteract(launchMode)
│   ├── HandleBlackboard.setManualHandlerAction("")
│   ├── HandleBlackboard.setLaunchMode(launchMode)
│   └── LauncherManager.cancelBusinessSearch()
│
└── InteractManager.startInteract()
    └── 构建界面请求消息 → HmiSdkBridge

Phase 3: 录音与识别
├── BusinessProcessor 状态机切换
│   SpeechIdleState → SpeechRecordingInitState → SpeechRecordingState
│   → SpeechRecognizingState → SpeechDispatchingState → SpeechProcessingState
│   → SpeechContinueState / SpeechBackgroundState / SpeechErrorState
│   （注：教材 day-87 扩展了 Recognizing/Dispatching/Processing 三个中间状态）
│
├── SrBusinessManager 管理识别过程
│   └── 语音识别结果 → BusinessProcessor.onResult()
│
└── 识别结果进入 ResultHandler.handle()

Phase 4: 结果处理（状态机 + Handler/Filter）
├── ResultHandlerFactory.createHandler()      ← 反射创建 Handler
├── ResultHandler.handle()                    ← 模板方法
│   ├── preHandle()
│   ├── RecognizeFilterFactory.createFilter() ← 反射创建 Filter
│   ├── filter.filter()                       ← 过滤/校验
│   └── postHandle()
│
└── 最终调用 ISpeechState.handleResult()      ← 具体状态处理业务

Phase 5: TTS 播报
├── TtsBusinessManager 播报结果
└── 播报完成后 → 状态机回到 SpeechIdleState
```

---

## 链路 3：状态机与 Handler/Filter 模式

### 第一层：语音链路状态机（ISpeechState）

**接口位置**：`speechbusiness/.../business/state/interfaces/ISpeechState.java`（16 个方法）

| 实现类 | 含义 | 触发条件 |
|--------|------|----------|
| `SpeechIdleState` | 空闲，等待唤醒 | App 启动默认状态，交互结束后回到此状态 |
| `SpeechRecordingInitState` | 录音初始化 | `startInteraction()` 被调用，且当前处于 idle |
| `SpeechRecordingState` | 录音中 | 录音初始化完成，进入 VAD 检测说话 |
| `SpeechContinueState` | 继续交互（多轮对话）| 播报完成后需要继续新一轮录音 |
| `SpeechBackgroundState` | 后台状态 | App 进入后台（息屏）或后台执行指令 |
| `SpeechErrorState` | 异常状态 | SR 识别失败、TTS 异常、引擎未初始化 |
| `SpeechCancelState` | 取消状态 | 用户主动取消或打断当前交互 |

> **教材扩展**：day-87 为教学目的额外构造了 3 个中间过渡状态：`SpeechRecognizingState`（识别中）、`SpeechDispatchingState`（语义分发中）、`SpeechProcessingState`（业务处理中），用于更细粒度地讲解调用链。源码中实际只有上面 7 个实现类。

**状态机管理者**：`BusinessProcessor`（单例，双重检查锁定）

```java
// BusinessProcessor 构造方法中实例化 7 个状态
private BusinessProcessor() {
    mSpeechIdleState = new SpeechIdleState(mContext);
    mSpeechRecordingInitState = new SpeechRecordingInitState(mContext);
    mSpeechRecordingState = new SpeechRecordingState(mContext);
    mSpeechErrorState = new SpeechErrorState(mContext);
    mSpeechContinueState = new SpeechContinueState(mContext);
    mSpeechBackgroundState = new SpeechBackgroundState(mContext);
    mSpeechCancelState = new SpeechCancelState(mContext);
    // ...
}
```

### 第二层：Handler/Filter 结果处理

**Handler 体系**（模板方法模式）：
```
ResultHandler（抽象基类）
├── handle()          ← 模板方法：preHandle → filter → postHandle
├── preHandle()       ← 子类可重写
└── postHandle()      ← 子类可重写

具体 Handler（如 NavigationHandler、MusicHandler 等）
```

**Filter 体系**（配置驱动 + 反射工厂）：
```
RecognizeFilterFactory.createFilter(filterName)
├── 从 assets/subsystem/*.properties 读取配置
├── 通过反射实例化 Filter 类
└── 返回 RecognizeFilter 实例

RecognizeFilter（抽象基类）
└── filter()          ← 子类实现具体过滤逻辑
```

### 配置驱动核心

- **配置位置**：`SpeechHMI/src/main/assets/subsystem/*.properties`
- **加载器**：`LauncherManager`
- **作用**：将语义 focus 映射到具体的 Handler 和 Filter 类名

---

## 链路 4：HMI-SDK 双向通信

**桥接类**：`HmiSdkBridge`（SDK → HMI）+ `HmiMsgHandler`（HMI → SDK）

### SDK → HMI 方向

| 方法 | 作用 | 触发场景 |
|------|------|----------|
| `sendMessage(Message msg)` | 发送消息到 HMI | 识别结果、状态变更、错误通知 |
| `showCustomToast(String text)` | 显示自定义提示 | 唤醒拦截（如小奇畅聊）|
| `updateSpeechText(String text)` | 更新语音识别文本 | 实时识别结果（打字机效果）|
| `updateSpeechStatus(int status)` | 更新语音状态 | 状态机切换时 |
| `showLoading(boolean show)` | 显示/隐藏加载动画 | 网络请求时 |

### HMI → SDK 方向

`HmiMsgHandler` 处理的完整消息列表：

| msg.what | 消息名 | 作用 | 触发场景 |
|----------|--------|------|----------|
| `MSG_START_INTERACTION` | 开始交互 | 启动新一轮语音交互 | 用户点击麦克风/唤醒词触发 |
| `MSG_STOP_RECO` | 停止录音 | 停止当前录音 | 用户点击停止/超时 |
| `MSG_CANCEL_INTERACTION` | 取消交互 | 取消当前交互 | 用户点击取消 |
| `MSG_ON_RESULT` | 识别结果 | 传递语音识别结果 | 底层 SR 引擎返回结果 |
| `MSG_ON_ERROR` | 错误回调 | 传递识别错误 | SR/TTS/引擎错误 |
| `MSG_ON_BEGINNING_OF_SPEECH` | 开始说话 | 检测到用户开始说话 | VAD 检测到语音 |
| `MSG_ON_END_OF_SPEECH` | 结束说话 | 检测到用户停止说话 | VAD 检测静音段 |
| `MSG_ON_VOLUME_CHANGED` | 音量变化 | 传递实时音量 | 录音过程中的音量反馈 |
| `MSG_SET_PARAMS` | 设置参数 | 动态修改配置 | HMI 修改语音参数 |
| `MSG_START_TTS` | 开始TTS | 请求播报指定文本 | HMI 主动请求播报 |
| `MSG_STOP_TTS` | 停止TTS | 停止当前播报 | 用户打断播报 |
| `MSG_UPDATE_WAKEUP_WORD` | 更新唤醒词 | 切换唤醒词配置 | 设置中修改唤醒词 |

### 通信机制

```
┌──────────┐     Message (Handler)      ┌─────────────┐
│   HMI    │ ◄──────────────────────────► │ HmiMsgHandler│
│  (UI层)   │                              │  (SDK层)     │
└──────────┘                              └─────────────┘
       ▲                                          │
       │           HmiSdkBridge.sendMessage()     │
       └──────────────────────────────────────────┘
```

**注意**：
- HMI → SDK 使用 Handler 消息（同进程内通信）
- SDK 内部 → 底层引擎使用 AIDL/Binder（跨进程通信）
- 所有消息在主线程 Handler 中处理，避免耗时操作阻塞 UI


---

## 快速查询

| 问题 | 关键入口类 | 调用链 |
|------|------------|--------|
| "App 怎么启动的？" | `AutoFlyApp` | 链路 1 |
| "唤醒后发生了什么？" | `MvwBusinessManager` | 链路 2 Phase 1-2 |
| "识别结果怎么处理？" | `BusinessProcessor` + `ResultHandler` | 链路 2 Phase 4 + 链路 3 |
| "状态有哪些？怎么切换？" | `ISpeechState` + `BusinessProcessor` | 链路 3 |
| "HMI 和 SDK 怎么通信？" | `HmiSdkBridge` + `HmiMsgHandler` | 链路 4 |
| "新增业务需要改哪里？" | `LauncherManager` + `RecognizeFilterFactory` + `ResultHandlerFactory` | 链路 3（配置驱动）|
