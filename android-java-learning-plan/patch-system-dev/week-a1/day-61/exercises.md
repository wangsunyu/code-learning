# day-61 作业：项目 - 跨进程计数器应用

## 必做题

### 1. 完成双 APK 项目（实践）

按照 `study.md` 中的完整代码，搭建并运行跨进程计数器项目。

**验收标准**：
- [ ] `counter-api`、`service-app`、`client-app` 三个 Module 能独立编译通过。
- [ ] Service APK 和 Client APK 都能成功安装到设备/模拟器。
- [ ] Client 能绑定 Service，点击 "+1" / "-1" / "重置" 后计数正确更新。
- [ ] Logcat 中显示 Client 和 Service 的 PID 不同，证明是跨进程通信。

### 2. 功能扩展：多客户端支持（实践）

修改项目，支持多个 Client APK 实例同时绑定 Service：

1. 使用 `adb shell am start` 启动第二个 Client 实例（或修改 Client 支持多实例）。
2. 验证：Client A 点击 "+1"，Client B 的计数也同步更新。
3. 验证：Client A 解绑后，Client B 仍然能正常操作。

**验收标准**：
- [ ] 两个 Client 实例同时在线。
- [ ] 任意 Client 修改计数，所有 Client 同步更新。
- [ ] 一个 Client 解绑不影响其他 Client。
- [ ] 提供 Logcat 证明 `RemoteCallbackList` 管理了多个回调。

### 3. 功能扩展：持久化计数（实践）

修改 Service，使计数在 Service 重启后仍然保持：

1. Service `onDestroy()` 时将当前计数写入 `SharedPreferences`。
2. Service `onCreate()` 时从 `SharedPreferences` 读取上次计数。
3. 验证：强制停止 Service 后重新绑定，计数从上次值继续。

**验收标准**：
- [ ] Service 重启后计数不丢失。
- [ ] 使用 `SharedPreferences` 或 `DataStore` 实现持久化。
- [ ] 提供 Logcat 或截图证明持久化生效。

### 4. 代码审查（分析）

审查今天的 `CounterService` 和 `MainActivity` 代码，回答：

1. 为什么 `count` 使用 `AtomicInteger` 而不是普通 `int`？
2. `notifyCountChanged()` 为什么提交到 `workerHandler` 而不是直接在 Binder 线程执行？
3. `mainHandler.removeCallbacksAndMessages(null)` 在 `onDestroy()` 中的作用是什么？如果不调用会有什么风险？

**验收标准**：
- [ ] 每个问题回答不少于 100 字。
- [ ] 包含对线程安全和内存泄漏的分析。

## 选做题

### 5. 自定义 Parcelable 扩展（进阶）

为计数器添加历史记录功能：

1. 定义 `CountEvent` Parcelable，包含 `oldValue`、`newValue`、`timestamp`、`action`（"increment"/"decrement"/"reset"）。
2. Service 维护 `List<CountEvent>` 历史。
3. AIDL 接口新增 `List<CountEvent> getHistory(int limit)`。
4. Client 新增"查看历史"按钮，显示最近 10 条记录。

**验收标准**：
- [ ] `CountEvent` 自定义 Parcelable 实现正确。
- [ ] 历史记录跨进程传递成功。
- [ ] Client 能正确显示历史列表。

### 6. 性能测试（进阶）

编写测试代码，连续调用 `increment()` 1000 次，测量：

1. 总耗时。
2. 单次调用平均耗时。
3. 对比：同一进程内直接方法调用 1000 次的耗时。

**验收标准**：
- [ ] 提供测试代码和 Logcat 结果。
- [ ] 分析 Binder IPC 与本地调用的性能差距（通常跨进程慢 10~100 倍）。
- [ ] 说明在实际项目中（如 `aiuiassistant2.0`）如何减少高频 IPC 调用（如批量传输、本地缓存）。
