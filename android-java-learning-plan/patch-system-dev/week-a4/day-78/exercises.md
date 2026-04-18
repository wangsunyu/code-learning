# Day 78 周末项目练习：后台初始化 + 主线程回调 App

## 练习 1：必做 — 完成基础项目（60 分）

### 需求

按照 `study.md` 中的项目需求，完成 `SdkInitDemo` App 的开发。

1. 创建完整的 Android Studio 项目，包含所有代码文件。
2. `SdkInitManager` 必须满足：
   - HandlerThread 串行执行 5 个步骤。
   - 每个步骤通过回调接口通知主线程更新 UI。
   - 支持 `cancel()` 中断。
   - `release()` 安全释放资源，无内存泄漏。
3. `MainActivity` 必须满足：
   - 显示进度条、步骤名称、状态文本。
   - 提供"开始初始化"、"取消"、"进入应用"三个状态的按钮。
   - 旋转屏幕后不崩溃。

### 提示

- 参考 day-74 ~ day-77 的知识点，特别是 HandlerThread 的生命周期管理和 WeakReference 回调。
- 使用 `SystemClock.sleep()` 模拟耗时，不要真的做网络请求或数据库操作。
- 步骤耗时建议：800ms、600ms、1000ms、1500ms、500ms，总时长约 4.4 秒。

### 验收标准

- [ ] 项目能在 Android Studio + JDK 17 下编译运行。
- [ ] 点击"开始初始化"后，5 个步骤按顺序执行，进度条正确更新。
- [ ] 点击"取消"后，流程中断，UI 回到初始状态。
- [ ] 初始化完成后，显示"进入应用"按钮。
- [ ] 旋转屏幕后，旧后台线程被正确停止，新 Activity 可重新开始初始化。
- [ ] 使用 Profiler 或 `adb shell ps -T` 验证 Activity 销毁后 `SdkInitThread` 不存在。

---

## 练习 2：必做 — 扩展功能（40 分）

### 需求

在基础项目之上，增加以下功能：

1. **错误模拟**：在 `InitStep` 中增加 20% 的概率抛出异常（`RuntimeException("模拟错误")`）。
   - 发生错误时，`SdkInitManager` 通过 `onError` 回调通知主线程。
   - 主线程显示错误信息，并提供"重试"按钮。
2. **步骤耗时统计**：使用 `AtomicLong` 记录每个步骤的实际耗时，初始化完成后在日志中输出统计报告。
3. **线程池替换**：将 `HandlerThread` 替换为 `ExecutorService`（SingleThreadExecutor），对比两种方案的代码差异和适用场景。
   - 要求：提供两个版本的 `SdkInitManager`（`HandlerThreadSdkInitManager` 和 `ExecutorSdkInitManager`），通过工厂方法切换。

### 提示

- 错误概率可用 `Math.random() < 0.2` 判断。
- 耗时统计在每个步骤开始和结束时记录 `System.currentTimeMillis()`。
- `Executors.newSingleThreadExecutor()` 的行为与 HandlerThread 类似，都是串行执行，但没有 Looper/Message 机制。

### 验收标准

- [ ] 约 20% 的初始化会触发错误，主线程正确显示错误信息和"重试"按钮。
- [ ] 点击"重试"后，从步骤 1 重新开始。
- [ ] Logcat 中输出每个步骤的耗时统计（如 "步骤 1: 802ms"）。
- [ ] 通过工厂方法可切换 HandlerThread 版本和 ExecutorService 版本，两者功能一致。
- [ ] 在代码注释中说明两种方案的区别（至少 3 条）。
