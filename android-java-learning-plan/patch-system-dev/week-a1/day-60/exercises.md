# day-60 作业：AIDL 数据类型与定向标签、自定义 Parcelable

## 必做题

### 1. 定向标签实验（实践）

基于今天的 `IDirectTest` 示例，完成以下实验并记录结果：

1. 分别调用 `testIn`、`testOut`、`testInOut` 三次，每次传入 `Bundle` 并设置 `key="original"`。
2. 记录调用前后 `Bundle` 中 `key` 的值。
3. 回答：`out` 参数传入时，Service 收到的 `key` 值是什么？为什么？

**验收标准**：
- [ ] 提供三次调用的前后对比表格。
- [ ] 明确解释 `out` 参数忽略传入值的机制。
- [ ] 说明在什么场景下应该选择 `in`、`out`、`inout`（各举一个 `aiuiassistant2.0` 中的例子）。

### 2. 自定义 Parcelable 实现（实践）

为 `aiuiassistant2.0` 设计一个 `WakeupInfo` 对象，包含以下字段：

- `wakeupWord` (String): 唤醒词，如"你好小奇"
- `angle` (int): 声源角度，0~360
- `score` (float): 唤醒置信度，0.0~1.0
- `timestamp` (long): 唤醒时间戳

要求：

1. 实现 `Parcelable` 接口。
2. 创建 `WakeupInfo.aidl` 声明文件。
3. 在 AIDL 接口 `IWakeupService.aidl` 中定义 `WakeupInfo getLastWakeup()` 方法。
4. 编写 Service 实现，返回一个模拟的 `WakeupInfo`。
5. Client 绑定后调用并显示结果。

**验收标准**：
- [ ] `WakeupInfo.java` 实现完整，包含 `CREATOR`。
- [ ] 读写顺序一致，无 `BadParcelableException`。
- [ ] Client 能正确显示 `WakeupInfo` 的所有字段。
- [ ] 提供 Logcat 或截图。

### 3. List<Parcelable> 传递（实践）

在 `IWakeupService` 中新增方法：

```aidl
List<WakeupInfo> getWakeupHistory(int limit);
```

Service 端维护一个 `List<WakeupInfo>` 历史记录，Client 可以获取最近 N 条唤醒记录。

**验收标准**：
- [ ] AIDL 接口编译通过。
- [ ] Service 返回 `List<WakeupInfo>`，Client 正确接收并遍历显示。
- [ ] 说明返回的 List 实际类型是什么（提示：`ArrayList`）。

## 选做题

### 4. Bundle vs 自定义 Parcelable（分析）

`aiuiassistant2.0` 中，有些接口使用 `Bundle` 传递配置，有些使用自定义 Parcelable。比较两者的优劣：

1. `Bundle` 的优势和劣势（类型安全、可读性、版本兼容）。
2. 自定义 `Parcelable` 的优势和劣势。
3. 在什么情况下应该选择 `Bundle`？什么情况下应该自定义 Parcelable？

**验收标准**：
- [ ] 对比分析不少于 300 字。
- [ ] 结合 `aiuiassistant2.0` 的配置驱动架构（`assets/subsystem/*.properties`）说明设计选择。

### 5. 嵌套 Parcelable（进阶）

设计一个 `SessionContext` 对象，包含：

- `sessionId` (String)
- `config` (SessionConfig，另一个自定义 Parcelable)
- `results` (List<RecognizeResult>)

实现 `SessionContext` 的 `Parcelable`，确保嵌套对象和列表都能正确跨进程传递。

**验收标准**：
- [ ] 嵌套 Parcelable 正确序列化/反序列化。
- [ ] List 中的 Parcelable 对象完整传递，无字段丢失。
- [ ] 提供单元测试或手动测试验证。
