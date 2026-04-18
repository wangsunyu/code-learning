# day-83：HMI-SDK 通信机制

## 学习目标

1. 能够说明 `HmiSdkBridge`（SDK → HMI）和 `HmiMsgHandler`（HMI → SDK）的职责差异。
2. 能够解释消息码 `generateMessageCode()` 的生成与匹配机制。
3. 能够描述 `HmiMsgHandler.handleMsgFromHmi()` 的三级分发优先级。

## 前置知识

- Stage A 中学习的 Handler 消息机制、AIDL/IPC 跨进程通信。
- day-81~82 中了解的 `SpeechSdk` 消息监听器注册。
- 门面模式（Facade）和观察者模式基础。

## 项目文档导读

| 文档路径 | 核心内容 |
|---------|---------|
| `analysis-docs/22-android-basics-hmi-sdk-communication.md` | Handler、AIDL、Bridge/Facade 模式基础，App/SDK/HMI 三层通信架构 |
| `analysis-docs/20-callchains/26-hmisdkbridge-and-hmimsghandler.md` | HmiSdkBridge 与 HmiMsgHandler 完整源码分析，双向通信流程 |

建议阅读顺序：先读 `22-android-basics-hmi-sdk-communication.md` 的“三层通信架构”，再读 `26-hmisdkbridge-and-hmimsghandler.md` 的源码细节。

## 核心概念讲解

### 1. 双向通信架构

```
┌─────────────┐  sendMsgToHMI()   ┌───────────────┐  handleMessage()  ┌─────────────┐
│  SDK 业务层  │ ───────────────► │  HmiSdkBridge │ ───────────────►  │  HMI 界面层  │
│ Business    │                  │ (单例)         │                   │  (UI)       │
│ Processor   │                  │                │                   │             │
└─────────────┘                  └───────────────┘                   └─────────────┘

┌─────────────┐  sendMsgToSdk()   ┌───────────────┐  handleMsgFromHmi()  ┌─────────────┐
│  HMI 界面层  │ ◄─────────────── │  HmiMsgHandler │ ◄────────────────  │  SDK 业务层  │
│  (UI)       │                  │ (单例)         │                      │ Business    │
│             │                  │                │                      │ Processor   │
└─────────────┘                  └───────────────┘                      └─────────────┘
```

- **HmiSdkBridge**：负责 **SDK → HMI** 方向的消息发送（门面模式）。
- **HmiMsgHandler**：负责 **HMI → SDK** 方向的消息接收与分发（策略模式）。

### 2. HmiSdkBridge：SDK → HMI

**文件**：`speechbusiness/src/main/java/.../sdk/sdkbridge/control/HmiSdkBridge.java`

```java
public class HmiSdkBridge implements IActionToHmi, IActionFromHmi {
    private volatile static HmiSdkBridge hmiSdkBridge;  // DCL 单例
    private final HandlerThread mHandlerThread;           // 独立工作线程
    private Handler mHandler;
    int currentRequestCount = 10000;                      // 消息码计数器

    private IHmiMessageListener mHmiMessageListener;      // 消息回调
    private IHmiActionListener mHmiListener;              // 动作回调
}
```

**核心方法**：

| 方法 | 方向 | 说明 |
|------|------|------|
| `sendMsgToHMI(List<BaseJsonModel>)` | SDK → HMI | 批量消息发送 |
| `sendNotice(ContentTip)` | SDK → HMI | 提示文字（Toast） |
| `sendSpeechVoice(ContentTip)` | SDK → HMI | 实时转写结果（打字机效果） |
| `showCustomToast(String)` | SDK → HMI | 自定义 Toast |
| `sendMsgToSdk(List<BaseJsonModel>)` | HMI → SDK | 批量消息接收（转给 HmiMsgHandler） |
| `generateMessageCode()` | - | 生成请求码（10001~99999 自增） |

**单例初始化**：

```java
private HmiSdkBridge() {
    mHandlerThread = new HandlerThread("HandleMsgFromHmiThread");
    mHandlerThread.start();
    mHandler = new Handler(mHandlerThread.getLooper()) {
        @Override
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case MSG_COUNTDOWN:
                    HmiMsgHandler.getInstance().onCountDown((String) msg.obj);
                    break;
                case MSG_VIEW_BUSINESS_CLICK_BACK:
                    HmiMsgHandler.getInstance().onClickBusinessBack();
                    break;
                // ... 其他消息类型
            }
        }
    };
}
```

**设计要点**：
- 使用 **DCL（Double-Checked Locking）** 实现线程安全的延迟初始化单例。
- 内部维护 `HandlerThread`（`HandleMsgFromHmiThread`），用于处理来自 HMI 的回调。

### 3. HmiMsgHandler：HMI → SDK

**文件**：`speechbusiness/src/main/java/.../sdk/sdkbridge/control/HmiMsgHandler.java`

```java
public class HmiMsgHandler implements ISdkActionListener {
    private static volatile HmiMsgHandler sdkMsgHandler;

    // 通用消息类型表：String(消息类型) → ISdkMessageListener
    private Map<String, ISdkMessageListener> commonMessageTable = new HashMap<>();

    // 业务类相关消息类型集合
    private Set<String> businessMessageTypeTable = new HashSet<>();
    private ISdkMessageListener currentBusinessMessageListener = null;
}
```

**三级分发优先级**（`handleMsgFromHmi()`）：

```java
public synchronized void handleMsgFromHmi(List<BaseJsonModel> msg) {
    for (BaseJsonModel jsonModel : msg) {
        String type = jsonModel.getTag();

        // 1. 先查通用消息表
        ISdkMessageListener listener = commonMessageTable.get(type);
        if (listener != null) {
            listener.dispatchMessage(type, jsonModel);
        }
        // 2. 再查业务消息类型表
        else if (businessMessageTypeTable.contains(type) && currentBusinessMessageListener != null) {
            currentBusinessMessageListener.dispatchMessage(type, jsonModel);
        }
        // 3. OTA 特殊处理
        else if (UIType.MSG_OTA_ACCESSCMD.equals(type)) {
            setCurrentBusinessMessageListener(OTASdkHandler.getInstance());
            OTASdkHandler.getInstance().dispatchMessage(type, jsonModel);
        }
    }
}
```

**分发优先级**：
1. **通用消息表**优先（`commonMessageTable`）—— 如 `MSG_INTERACT`（"micClicked"）由 `InteractManager` 处理。
2. **业务消息类型表**次之 —— `currentBusinessMessageListener` 处理当前前台业务。
3. **OTA 特殊通道** —— `MSG_OTA_ACCESSCMD` 直接切换到 `OTASdkHandler`。

### 4. 消息码机制

**文件**：`HmiSdkBridge.java`

```java
public synchronized String generateMessageCode() {
    if (currentRequestCount >= 99999) {
        currentRequestCount = 10000;  // 循环重置
    }
    currentRequestCount = currentRequestCount + 1;
    return String.valueOf(currentRequestCount);
}
```

- 生成 **10001~99999** 的数字字符串作为请求码（**不是 UUID**）。
- 用于 request-response 匹配场景：
  1. SDK 发请求给 HMI，附上 `messageCode`。
  2. HMI 处理后返回响应，携带相同的 `messageCode`。
  3. SDK 根据 `messageCode` 找到对应请求上下文并触发回调。

### 5. 完整通信流程示例

#### 流程 A：用户点击麦克风 → 启动语音交互

```
[用户点击麦克风图标]
         │
         ▼
[HMI 层] sendMsgToSdk(List<BaseJsonModel>)
         │  tag = "micClicked"
         ▼
[HmiSdkBridge.sendMsgToSdk()]
         │
         │ Dispatch.postDelayed(Runnable, 0)
         ▼
[HmiMsgHandler.handleMsgFromHmi()]
         │
         │ commonMessageTable.get("micClicked")
         ▼
[InteractManager.dispatchMessage("micClicked", jsonModel)]
         │
         │ handleRequest()
         ▼
[BusinessProcessor.startInteraction()]
```

#### 流程 B：语音识别结果 → 显示在 HMI 界面上

```
[BusinessProcessor] 语音识别完成
         │
         │ ResultHandler.handle()
         │
         │ sendSpeechVoice(ContentTip)  →  打字机效果
         │ sendNotice(ContentTip)      →  提示播报
         ▼
[HmiSdkBridge.sendMsgToHMI(List<BaseJsonModel>)]
         │
         │ mHmiMessageListener.handleMessage(msgs)
         ▼
[HMI 层] 接收并显示
```

## 项目源码对照

请打开项目源码，定位以下关键文件：

1. **HmiSdkBridge**：`speechbusiness/src/main/java/.../sdk/sdkbridge/control/HmiSdkBridge.java`
   - 找到 `sendMsgToHMI()`、`sendNotice()`、`generateMessageCode()`。
   - 观察 DCL 单例实现和 `HandlerThread` 初始化。

2. **HmiMsgHandler**：`speechbusiness/src/main/java/.../sdk/sdkbridge/control/HmiMsgHandler.java`
   - 找到 `handleMsgFromHmi()`，确认三级分发逻辑。
   - 找到 `registMessageListener()` 和 `setCurrentBusinessMessageListener()`。

3. **消息类型常量**：`speechbusiness/src/main/java/.../sdk/core/constant/UIType.java`
   - 查看 100+ 消息类型常量，重点关注 `MSG_INTERACT`、`MSG_SPEECH_VIEW`、`MSG_BUSINESS_VIEW`。

4. **接口定义**：`speechbusiness/src/main/java/.../sdk/sdkbridge/ISdkMessageListener.java`
   - 查看 `dispatchMessage()`、`handleRequest()`、`handleResponse()` 方法签名。

## 代码示例

### 消息码匹配

```java
// InteractManager.prepareInteract() — 发送请求
SpeechUIModel viewModel = new SpeechUIModel();
viewModel.setAction(UIAction.ACTION_VIEW_INTERACT);
viewModel.setMessageCode(HmiSdkBridge.getInstance().generateMessageCode());
currentRequestCode = viewModel.getMessageCode();
HmiSdkBridge.getInstance().sendMsgToHMI(msgList);

// InteractManager.handleResponse() — 接收响应
public void handleResponse(String type, BaseJsonModel msg) {
    SpeechUIModel speechModel = (SpeechUIModel) msg;
    if (speechModel.getMessageCode() != null
            && speechModel.getMessageCode().equals(currentRequestCode)) {
        // 消息码匹配，处理响应
        switch (speechModel.getAction()) {
            case UIAction.ACTION_VIEW_INTERACT:
                // HMI 已显示界面 → 开始交互
                break;
        }
    }
}
```

### 三级分发简化示意

```java
public void dispatch(String type, BaseJsonModel msg) {
    // 第一级：通用消息
    if (commonMessageTable.containsKey(type)) {
        commonMessageTable.get(type).dispatchMessage(type, msg);
        return;
    }
    // 第二级：业务消息
    if (businessMessageTypeTable.contains(type) && currentBusinessMessageListener != null) {
        currentBusinessMessageListener.dispatchMessage(type, msg);
        return;
    }
    // 第三级：OTA 特殊通道
    if (UIType.MSG_OTA_ACCESSCMD.equals(type)) {
        OTASdkHandler.getInstance().dispatchMessage(type, msg);
    }
}
```

## 常见错误

1. **认为 `generateMessageCode()` 返回 UUID**：实际是 10001~99999 的自增数字字符串，循环使用。
2. **混淆 `sendMsgToHMI()` 和 `sendMsgToSdk()`**：前者是 SDK 发消息给 HMI，后者是 HMI 发消息给 SDK（由 HmiSdkBridge 接收后转给 HmiMsgHandler）。
3. **忽略 `currentBusinessMessageListener` 的动态切换**：业务消息处理器不是固定的，会随着当前前台业务变化（如从音乐切换到导航）。

## 今日作业

→ 见 `exercises.md`
