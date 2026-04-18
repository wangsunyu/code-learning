# day-83 作业：HMI-SDK 通信机制

## 作业 1：HmiSdkBridge 源码阅读（必做）

在 `speechbusiness/src/main/java/.../sdk/sdkbridge/control/HmiSdkBridge.java` 中完成：

1. 找到 DCL 单例实现，记录 `synchronized` 块的位置和 `volatile` 修饰的变量名。
2. 找到 `HandlerThread` 的线程名。
3. 列出 `sendMsgToHMI()`、`sendNotice()`、`sendSpeechVoice()`、`showCustomToast()` 四个方法的参数类型和返回值类型。
4. 找到 `generateMessageCode()`，说明消息码的范围和生成规则。

**验收标准**：提交 HmiSdkBridge 方法分析表。

## 作业 2：HmiMsgHandler 三级分发验证（必做）

在 `speechbusiness/src/main/java/.../sdk/sdkbridge/control/HmiMsgHandler.java` 中完成：

1. 找到 `handleMsgFromHmi()` 方法，用伪代码画出三级分发逻辑。
2. 找到 `businessMessageTypeTable` 的初始化代码，列出所有 11 个业务消息类型。
3. 找到 `registMessageListener()` 和 `setCurrentBusinessMessageListener()`，说明两者的区别。
4. 说明为什么 `MSG_OTA_ACCESSCMD` 需要特殊处理（不走通用表也不走业务表）。

**验收标准**：提交三级分发流程图及业务消息类型清单。

## 作业 3：消息码匹配实战（必做）

在 `speechbusiness/src/main/java/.../InteractManager.java` 中完成：

1. 找到 `prepareInteract()` 方法，记录 `messageCode` 的生成方式和赋值对象。
2. 找到 `handleResponse()` 方法，记录消息码匹配的条件表达式。
3. 说明如果 HMI 返回的响应中没有 `messageCode`，`InteractManager` 会如何处理。
4. 尝试在本地修改 `generateMessageCode()` 的初始值（如从 10000 改为 50000），观察是否影响交互。

**验收标准**：提交消息码匹配分析报告及修改验证结果。

## 作业 4：通信流程追踪（选做）

选择一条完整通信链路进行追踪（如“用户点击麦克风 → 启动交互 → HMI 显示界面 → SDK 收到响应”）：

1. 在 `HmiSdkBridge`、`HmiMsgHandler`、`InteractManager`、`BusinessProcessor` 中分别找到对应的代码位置。
2. 记录每个类的方法调用顺序。
3. 用箭头画出完整的方法调用链。

**验收标准**：提交完整通信链路追踪图。
