# day-83 复习与自测

## 评分标准

| 项目 | 分值 | 说明 |
|------|------|------|
| HmiSdkBridge 理解 | 25 分 | 能说明 DCL 单例、HandlerThread、核心方法职责 |
| 三级分发机制 | 25 分 | 能画出通用表 → 业务表 → OTA 特殊通道的流程 |
| 消息码匹配 | 25 分 | 能解释 generateMessageCode 和 handleResponse 的匹配逻辑 |
| 通信流程追踪 | 25 分 | 能追踪一条完整的 SDK ↔ HMI 通信链路 |
| **总分** | **100 分** | 80 分为合格线 |

## 参考答案

### 作业 1

- **DCL 单例**：`private volatile static HmiSdkBridge hmiSdkBridge;`，`synchronized` 块在 `getInstance()` 方法中。
- **HandlerThread 线程名**：`"HandleMsgFromHmiThread"`。
- **核心方法**：

| 方法 | 参数 | 返回值 |
|------|------|--------|
| sendMsgToHMI | List<BaseJsonModel> | void |
| sendNotice | ContentTip | void |
| sendSpeechVoice | ContentTip | void |
| showCustomToast | String | void |

- **消息码**：范围 10001~99999，自增计数器，达到 99999 后循环重置到 10000。

> 项目源码位置：`speechbusiness/.../sdk/sdkbridge/control/HmiSdkBridge.java`

### 作业 2

**三级分发伪代码**：

```java
for (msg in msgList) {
    type = msg.getTag();
    // 第一级：通用消息表
    if (commonMessageTable.containsKey(type)) {
        commonMessageTable.get(type).dispatchMessage(type, msg);
        continue;
    }
    // 第二级：业务消息类型表
    if (businessMessageTypeTable.contains(type) && currentBusinessMessageListener != null) {
        currentBusinessMessageListener.dispatchMessage(type, msg);
        continue;
    }
    // 第三级：OTA 特殊通道
    if (MSG_OTA_ACCESSCMD.equals(type)) {
        setCurrentBusinessMessageListener(OTASdkHandler.getInstance());
        OTASdkHandler.getInstance().dispatchMessage(type, msg);
    }
}
```

**11 个业务消息类型**（以源码为准）：
`MSG_BUSINESS_VIEW`、`MSG_BUSINESS_ERROR`、`MSG_BUSINESS_PAGEBUTTON`、`MSG_BUSINESS_SELECT`、`MSG_BUSINESS_SELECT_PAGE`、`MSG_BUSINESS_PLAYSTATE`、`MSG_BUSINESS_PREVNEXT`、`MSG_BUSINESS_INFOMATIONCMD`、`MSG_BUSINESS_CLICK`、`MSG_TEXTTOPICTURERESET`、`MSG_STREAMTEXTTOPICTURE`

- **通用 vs 业务 listener 区别**：`registMessageListener()` 按消息类型注册固定 listener（如 InteractManager）；`setCurrentBusinessMessageListener()` 设置当前前台业务的动态 listener（如 MusicHandler、MapHandler）。
- **OTA 特殊处理**：OTA 是跨业务的全局功能，不归属于任何常规业务，因此需要特殊通道直接切换到 OTASdkHandler。

> 项目源码位置：`speechbusiness/.../sdk/sdkbridge/control/HmiMsgHandler.java`

### 作业 3

- **prepareInteract()**：`viewModel.setMessageCode(HmiSdkBridge.getInstance().generateMessageCode())`，赋值给 `currentRequestCode` 成员变量。
- **handleResponse() 匹配条件**：`speechModel.getMessageCode() != null && speechModel.getMessageCode().equals(currentRequestCode)`
- **无 messageCode 的处理**：如果响应中没有 messageCode，匹配条件不成立，`handleResponse()` 不会执行后续逻辑，相当于忽略该响应。
- **修改初始值验证**：将 `currentRequestCount` 初始值从 10000 改为 50000 后，消息码从 50001 开始生成，不影响功能，只是改变了编号范围。

> 项目源码位置：`speechbusiness/.../InteractManager.java`

### 作业 4

完整通信链路示例（用户点击麦克风）：

```
[用户点击麦克风图标]
    │
    ▼
[HMI 层] Activity.onClick() → HmiSdkBridge.getInstance().sendMsgToSdk(msgs)
    │
    ▼
[HmiSdkBridge] Dispatch.postDelayed(() -> dispatchAllMsgFromHmi(msgs), 0)
    │
    ▼
[HmiMsgHandler] handleMsgFromHmi(msgs)
    │ commonMessageTable.get("micClicked")
    ▼
[InteractManager] dispatchMessage("micClicked", msg) → handleRequest()
    │
    ▼
[BusinessProcessor] startInteraction()
    │
    ▼
[SDK 内部] 启动录音 → 语音识别 → 语义理解 → TTS 播报
    │
    ▼
[HmiSdkBridge] sendSpeechVoice(tip) / sendNotice(tip)
    │
    ▼
[HMI 层] 显示识别文字 / 播放提示音
```

## 常见错误

1. **认为 `generateMessageCode()` 是 UUID**：实际是简单自增整数，旧文档中描述为 UUID 是错误的。
2. **混淆 `sendMsgToHMI` 和 `sendMsgToSdk` 的方向**：`sendMsgToHMI` 是 SDK → HMI，`sendMsgToSdk` 是 HMI → SDK（由 HmiSdkBridge 接收后转给 HmiMsgHandler）。
3. **忽略 `currentBusinessMessageListener` 的动态性**：业务处理器会随着当前前台业务变化，不是固定不变的。
4. **认为所有消息都走 `commonMessageTable`**：业务消息（如 `MSG_BUSINESS_VIEW`）走 `currentBusinessMessageListener`，OTA 走特殊通道。
