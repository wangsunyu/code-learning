# Day 74 课后练习：HandlerThread 与 Looper 深入

## 练习 1：必做 — 安全停止 HandlerThread（60 分）

### 需求

实现一个 `SafeHandlerThreadManager` 类，封装 HandlerThread 的创建、任务提交和安全释放逻辑。

1. 提供 `start()` 方法：创建并启动一个名为 `"BackgroundWorker"` 的 HandlerThread，并创建绑定到其 Looper 的 Handler。
2. 提供 `execute(Runnable task)` 方法：将任务提交到工作线程执行。
3. 提供 `executeDelayed(Runnable task, long delayMillis)` 方法：延迟提交任务。
4. 提供 `shutdown()` 方法：安全停止 HandlerThread，要求：
   - 移除 Handler 上所有未执行的回调和消息。
   - 调用 `quitSafely()` 退出 Looper。
   - 不阻塞主线程（不调用 `join()`）。
   - 释放 Handler 和 HandlerThread 的引用。
5. 提供 `isRunning()` 方法：返回 HandlerThread 是否存活。

### 提示

- 使用 `removeCallbacksAndMessages(null)` 移除所有消息。
- `quitSafely()` 与 `quit()` 的区别是什么？本练习为什么选 `quitSafely()`？
- 注意线程安全：`shutdown()` 可能在任意线程被调用。

### 验收标准

- [ ] `start()` 后 `isRunning()` 返回 `true`。
- [ ] `execute()` 提交的任务确实在工作线程中执行（打印线程名验证）。
- [ ] `executeDelayed()` 的延迟任务在延迟后执行。
- [ ] `shutdown()` 后 `isRunning()` 在合理时间内返回 `false`（可通过轮询或日志验证）。
- [ ] 连续调用 `start()` → `shutdown()` → `start()` 不会崩溃。

---

## 练习 2：必做 — 模拟 SDK 初始化流水线（40 分）

### 需求

基于练习 1 的 `SafeHandlerThreadManager`，模拟 aiuiassistant2.0 的 SDK 初始化流程：

1. 定义一个 `InitStep` 接口，包含 `String getName()` 和 `void execute()` 方法。
2. 创建 5 个实现类（如 `Step1_ConfigLoad`、`Step2_NetworkCheck`、`Step3_DatabaseInit`、`Step4_SpeechSdkInit`、`Step5_UiReady`），每个 `execute()` 方法模拟耗时 200ms（`Thread.sleep(200)`）并打印日志。
3. 在 `start()` 中按顺序将 5 个步骤提交到 HandlerThread，要求**串行执行**（前一个完成后才执行下一个）。
4. 所有步骤执行完毕后，通过 `Handler(Looper.getMainLooper())` 向主线程发送一条 "SDK 初始化完成" 的消息。
5. 提供 `getProgress()` 方法，返回当前已完成的步骤数（0~5）。

### 提示

- 串行执行的关键：不要一次性 post 5 个 Runnable，而是前一个 Runnable 执行完后再 post 下一个。
- 或者使用 `Handler` 的 `Message` 机制，在 `handleMessage` 中根据 `what` 值执行对应步骤，步骤结束后再发下一个 `what`。
- 主线程回调使用 `new Handler(Looper.getMainLooper()).post(...)`。

### 验收标准

- [ ] 5 个步骤按顺序执行，日志中线程名一致（都在 HandlerThread 中）。
- [ ] `getProgress()` 在每一步执行后正确更新。
- [ ] 所有步骤完成后，主线程收到 "SDK 初始化完成" 回调（日志打印在主线程名中）。
- [ ] 在步骤执行过程中调用 `shutdown()`，当前步骤执行完后不再继续后续步骤。
