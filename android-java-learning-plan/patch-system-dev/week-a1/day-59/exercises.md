# day-59 作业：Service 绑定与跨进程调用

## 必做题

### 1. 生命周期管理实践（实践）

基于今天的完整代码示例，添加以下功能并验证：

1. 在 Activity 中增加一个"解绑"按钮，点击后正确解绑 Service。
2. 验证：点击解绑后，再次点击"开始识别"应该提示"未连接"。
3. 验证：重复点击"解绑"按钮不应崩溃（需要状态保护）。

**验收标准**：
- [ ] 解绑后 `speechService` 置空，`bound` 标记为 false。
- [ ] 重复解绑有保护逻辑，不抛 `IllegalArgumentException`。
- [ ] 提供 Logcat 或截图证明生命周期正确。

### 2. 跨 APK 绑定实验（实践）

在同一 Android Studio 工程中创建两个 Module：`client-app` 和 `service-app`。

1. `service-app`：定义 AIDL 接口 `IComputeService.aidl`，包含 `int add(int a, int b)`。
2. `service-app`：实现 Service，`android:exported="true"`，通过 `intent-filter` 暴露 Action。
3. `client-app`：通过隐式 Intent（`setPackage`）绑定 `service-app` 的 Service，调用 `add(3, 5)` 并显示结果。

**验收标准**：
- [ ] 两个 Module 能独立编译成 APK。
- [ ] Client 能成功绑定 Service 并获取正确结果（8）。
- [ ] 提供 Logcat 证明绑定发生在不同进程（PID 不同）。

### 3. 回调线程分析（分析）

在回调接口的 `onResult()` 方法中，添加以下日志：

```java
Log.d("Callback", "Thread=" + Thread.currentThread().getName());
```

回答：

1. 回调方法运行在哪个线程？线程名是什么？
2. 如果在这个线程中直接 `Toast.makeText(...).show()` 会发生什么？
3. `ServiceConnection.onServiceConnected()` 又运行在哪个线程？为什么两者不同？

**验收标准**：
- [ ] 明确写出线程名（通常是 `Binder:PID_XX` 格式）。
- [ ] 解释 `Toast` 崩溃的原因（`Looper` 未初始化）。
- [ ] 说明 `onServiceConnected()` 由 AMS 通过主线程 Handler 回调的设计原因。

## 选做题

### 4. DeathRecipient 实现（进阶）

实现 `IBinder.DeathRecipient`，让 Client 能在 Service 崩溃时自动重连：

1. 在 `onServiceConnected()` 中为 `IBinder` 注册 `DeathRecipient`。
2. 在 `binderDied()` 中打印日志，并延迟 3 秒后尝试重新绑定。
3. 模拟 Service 崩溃（如在 Service 中抛出一个未捕获异常），观察 Client 是否能收到死亡通知。

**验收标准**：
- [ ] 提供 `DeathRecipient` 注册和回调的代码。
- [ ] 提供模拟崩溃和重连的 Logcat。
- [ ] 说明 `linkToDeath()` 和 `unlinkToDeath()` 的调用时机。

### 5. 多客户端并发测试（进阶）

使用 `RemoteCallbackList` 管理多个客户端回调：

1. 修改 Service，在 `startListening()` 被调用时，向**所有**注册的客户端发送"识别开始"通知。
2. 安装两个 Client APK（或同一 APK 启动两个实例），同时绑定 Service。
3. 点击其中一个 Client 的"开始识别"，验证两个 Client 都收到了通知。

**验收标准**：
- [ ] `RemoteCallbackList` 正确管理多个回调。
- [ ] 两个客户端都能收到回调。
- [ ] 一个客户端解绑后，另一个客户端的回调不受影响。
