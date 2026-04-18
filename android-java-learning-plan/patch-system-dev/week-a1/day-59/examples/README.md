# day-59 示例运行说明

## 示例列表

1. **bind-callback-demo** — 完整的双向通信 Demo，Service 运行在 `:speech` 进程，Client 注册回调接收异步结果

## 如何导入

1. 在 Android Studio 中创建新项目。
2. 创建 AIDL 目录结构：
   - `src/main/aidl/com/example/callbackdemo/ISpeechCallback.aidl`
   - `src/main/aidl/com/example/callbackdemo/ISpeechService.aidl`
3. 将 Java 文件放入对应包目录。
4. 合并 `AndroidManifest.xml` 中的 Service 声明。
5. 同步并 Rebuild。

## 如何运行

1. 点击 Run 运行项目。
2. 点击"绑定 Service"，等待连接成功。
3. 点击"开始识别"，3 秒后观察回调结果更新到 UI。
4. 查看 Logcat，确认回调线程名不是主线程。

## 关键验证点

- `SpeechService` 运行在 `:speech` 进程（PID 不同）。
- `onResult()` 回调中必须切到主线程才能更新 UI。
- `onDestroy()` 中先 `unregisterCallback()` 再 `unbindService()`。
