# day-57 示例运行说明

## 示例列表

1. **ProcessInfoActivity** — 查看当前进程 PID/UID/TID
2. **RemoteService** — 运行在 `:remote` 进程的 Service
3. **BindActivity** — 绑定 RemoteService 并观察 IBinder 类型

## 如何导入

1. 在 Android Studio 中创建新项目（Empty Views Activity）。
2. 将 `ProcessInfoActivity.java`、`RemoteService.java`、`BindActivity.java` 复制到 `app/src/main/java/com/example/binderdemo/`。
3. 将 `AndroidManifest.xml` 内容合并到项目的 Manifest 中。
4. 同步 Gradle，点击 Run。

## 如何运行

1. 运行后首先看到 `ProcessInfoActivity`，记录 PID。
2. 点击按钮绑定 `RemoteService`。
3. 查看 Logcat，确认 `RemoteService` 的 PID 与 Activity 不同。
4. 观察 `IBinder` 类名为 `android.os.BinderProxy`。

## 预期输出

```
D/MainActivity: Activity PID=12345
D/RemoteService: RemoteService PID=12389
D/MainActivity: 收到 IBinder: android.os.BinderProxy
```
