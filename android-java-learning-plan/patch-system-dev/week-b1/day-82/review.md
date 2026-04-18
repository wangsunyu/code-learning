# day-82 复习与自测

## 评分标准

| 项目 | 分值 | 说明 |
|------|------|------|
| 后 18 步分类 | 25 分 | 能正确将 16~33 步按功能分类 |
| 唤醒机制分析 | 25 分 | 能区分主唤醒、免唤醒 1024、免唤醒 32768 的差异 |
| 消息监听器注册 | 25 分 | 能列出 10 个监听器及其对应消息类型 |
| 启动链路时序 | 25 分 | 能区分主线程和后台线程的关键节点 |
| **总分** | **100 分** | 80 分为合格线 |

## 参考答案

### 作业 1

| 分类 | 包含步骤 | 说明 |
|------|---------|------|
| 语义/AI/输入法 | 16 语义订阅、17 语音输入法、18 CheryAI | 语义理解和 AI 能力初始化 |
| 唤醒/录音/VAD | 21 唤醒识别工具、22 流式 SR、23 MVW Business、26 initMvwNew、27 setMicNumber | 唤醒和语音识别核心能力 |
| TTS/设置 | 24 TTS 参数、28 SettingHelper | 语音合成和设置管理 |
| 平台/网络/隐私 | 19 DMS、20 ConnectionManager、29 Spark、30 全屏应用、31 语义兜底、32 隐私协议、33 小奇畅聊 | 平台特性、网络监听、隐私合规 |

> 项目源码位置：`speechbusiness/.../SDKLoader.java`

### 作业 2

- **场景 1024**：低频免唤醒词。回调直接调用 `dispatchMveScene(keyword)`，无额外状态检查。
- **场景 32768**：另一个免唤醒场景。回调多了状态检查：
  ```java
  if (!(currentState instanceof SpeechIdleState)
      && !(currentState instanceof SpeechBackgroundState)) {
      return; // 识别态不响应
  }
  ```
- **`dispatchMveScene()`**：根据当前业务状态（如来电中、小奇畅聊等）决定是否分发免唤醒事件，避免在不适合的场景下触发语音交互。

> 项目源码位置：`speechbusiness/.../SDKLoader.java`

### 作业 3

消息监听器注册表（以源码为准）：

| 消息类型 | Handler 类 | 说明 |
|----------|-----------|------|
| MSG_INTERACT | MicMsgSdkHandler | 麦克风点击 |
| MSG_SPEECH_VIEW | InteractManager | 语音界面 |
| MSG_FLOATVIEW_SELECT | SelectTipHandler | 浮窗选择 |
| MSG_FLOATVIEW_CONFIRM | ConfirmTipHandler | 浮窗确认 |
| MSG_STATUS | StatusMsgSdkHandler | 状态消息 |
| MSG_OTA_ACCESSCMD | OTASdkHandler | OTA 命令 |
| MSG_OTA_DIALOGCONFIRM | OTASdkHandler | OTA 确认 |
| MSG_OTA_STATE | OTASdkHandler | OTA 状态 |
| MSG_TEXTTOPICTURERESET | TextToPictureSdkHandler | 图文重置 |
| MSG_STREAMTEXTTOPICTURE | TextToPictureSdkHandler | 流式图文 |

- `InteractManager` 实现了 `ISdkMessageListener` 接口。
- `handleRequest()` 处理的 `UIAction` 包括：`ACTION_STOP`、`ACTION_VIEW_BACK`、`ACTION_VIEW_CLOSE`、`ACTION_VIEW_EXIT` 等。

> 项目源码位置：`speechbusiness/.../SpeechSdk.java`、`speechbusiness/.../InteractManager.java`

### 作业 4

时序图关键节点：

```
主线程: AutoFlyApp.onCreate()
  -> SpeechSdk.setAppContext() [主线程]
  -> SpeechSdk.initSdk() [主线程]
       -> TipManager.init() [主线程]
       -> SDKLoader.initSDK() [主线程]
            -> initWorkThread() [主线程] -> 创建 "app_init" HandlerThread
            -> initDelayedTask() [主线程] -> mInitHandler.postDelayed(...)
后台线程: [app_init 线程执行 33 步]
       -> GPS.getInstance()
       -> ...（前 15 步）
       -> MvwBusinessManager.getInstance().init() [关键：主唤醒]
       -> initMvwNew() [关键：免唤醒 1024 + 32768]
       -> ...（后续步骤）
主线程: SpeechSdk 构造方法 [注册 10 个消息监听器]
```

## 常见错误

1. **认为 1024 和 32768 是同一个场景**：实际上它们对应不同的免唤醒词集合，32768 多了识别态拦截逻辑。
2. **忽略 `dispatchMveScene()` 的作用**：它不是直接启动交互，而是根据当前状态做分发决策，避免在来电等场景误触发。
3. **混淆 `handleRequest()` 和 `handleResponse()`**：`handleRequest()` 处理 HMI 发来的请求（如用户点击），`handleResponse()` 处理 HMI 返回的响应（如界面已显示）。
