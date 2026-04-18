# day-58 作业：AIDL 语法与接口定义

## 必做题

### 1. AIDL 接口设计（设计）

为 `aiuiassistant2.0` 的语音服务设计一个 AIDL 接口 `ISpeechCommand.aidl`，要求包含以下方法：

1. `startListening()` — 开始录音识别，无返回值。
2. `stopListening()` — 停止录音，无返回值。
3. `getState()` — 获取当前识别状态，返回 `int`（0=空闲, 1=录音中, 2=识别中）。
4. `setLanguage(String language)` — 设置识别语言，如 `"zh_cn"`、`"en_us"`。
5. `onResult(String result)` 设为 `oneway` — 服务端向客户端推送识别结果（注意：这是回调接口的方法，day-59 讲解回调）。

**验收标准**：
- [ ] 文件路径正确：`src/main/aidl/.../ISpeechCommand.aidl`
- [ ] 包名与路径一致。
- [ ] 语法正确，能在 Android Studio 中编译通过（可以先不实现 Service）。
- [ ] 在代码注释中说明每个方法的用途。

### 2. 生成代码阅读（分析）

编译上述 AIDL 文件后，打开生成的 `ISpeechCommand.java`：

1. 找到 `Stub.asInterface(IBinder)` 方法，用自己的话解释：如果 Client 和 Service 在同一进程，返回什么对象？如果跨进程，返回什么对象？
2. 找到任意一个 `Proxy` 中的方法实现，画出该方法从调用到返回的完整流程（至少包含：Parcel 创建、写入参数、transact、读取返回值）。
3. 找到 `Stub.onTransact()` 方法，说明如果 Client 调用了不存在的方法 code，会发生什么？

**验收标准**：
- [ ] 文字回答不少于 200 字。
- [ ] 包含对 `queryLocalInterface()` 的理解。
- [ ] 包含对 `Parcel.recycle()` 作用的说明。

### 3. oneway 对比实验（实践）

创建一个包含同步方法和 `oneway` 方法的 AIDL 接口：

```aidl
interface ITestService {
    void syncMethod();
    oneway void asyncMethod();
}
```

在 Service 的实现中，两个方法都打印日志并 `Thread.sleep(2000)`。在 Client 中分别调用两个方法，观察 UI 是否卡顿。

**验收标准**：
- [ ] 提供 Logcat 截图或文字记录。
- [ ] 明确说明：调用 `syncMethod` 时 UI 是否响应？调用 `asyncMethod` 时 UI 是否响应？
- [ ] 解释原因（主线程阻塞 vs 异步返回）。

## 选做题

### 4. AIDL 版本兼容设计（进阶）

假设 `aiuiassistant2.0` 需要升级 AIDL 接口，新增一个方法 `setVadTimeout(int ms)`。如何设计才能保证：

1. 旧版 Client（没有该方法）连接新版 Service 时不会崩溃？
2. 新版 Client 连接旧版 Service 时，如何优雅降级？

提示：查看生成的 Java 代码中 `onTransact` 的 `default` 分支，以及 `RemoteException` 的处理。

**验收标准**：
- [ ] 提供代码片段或伪代码说明版本兼容策略。
- [ ] 说明 `TRANSACTION_` 常量的作用。
