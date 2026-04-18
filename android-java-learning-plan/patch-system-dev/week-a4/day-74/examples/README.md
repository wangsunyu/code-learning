# Day 74 示例代码说明

## 文件列表

| 文件 | 说明 |
|------|------|
| `HandlerThreadLifecycleDemo.java` | 命令行可运行的 HandlerThread 生命周期演示 |
| `HandlerThreadCounterActivity.java` | Android App：后台计数器，演示 start/stop 完整生命周期 |
| `res/layout/activity_handler_thread_counter.xml` | 计数器界面布局 |

## 如何运行

### 命令行示例（HandlerThreadLifecycleDemo）

1. 在 Android Studio 中创建一个新的 Java Library 模块。
2. 将 `HandlerThreadLifecycleDemo.java` 复制到模块源码目录。
3. 右键 → Run 'HandlerThreadLifecycleDemo.main()'。

> 注意：该类依赖 Android SDK（`android.os.*`），需要在 Android 环境或 Robolectric 单元测试环境中运行。

### Android App 示例（HandlerThreadCounterActivity）

1. 在 Android Studio 中创建一个新项目（Empty Views Activity）。
2. 将 `HandlerThreadCounterActivity.java` 复制到 `app/src/main/java/com/example/day74/`。
3. 将布局 XML 复制到 `app/src/main/res/layout/`。
4. 在 `AndroidManifest.xml` 中将主 Activity 改为 `HandlerThreadCounterActivity`。
5. Build → Run。

## 观察重点

- 点击"开始计数"后，`adb logcat` 中观察线程名是否为 `CounterThread`。
- 点击"停止"后，观察线程是否正确退出（可配合 Android Studio Profiler 查看线程列表）。
- 旋转屏幕（配置变更）后，观察旧 Activity 的 HandlerThread 是否被正确清理。
