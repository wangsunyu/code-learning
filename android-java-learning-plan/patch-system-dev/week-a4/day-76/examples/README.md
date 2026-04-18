# Day 76 示例代码说明

## 文件列表

| 文件 | 说明 |
|------|------|
| `CommunicationComparisonActivity.java` | Android App：对比 Handler 直接通信 vs 回调接口通信 |
| `res/layout/activity_communication_comparison.xml` | 对比演示界面布局 |

## 如何运行

### Android App 示例（CommunicationComparisonActivity）

1. 在 Android Studio 中创建一个新项目（Empty Views Activity）。
2. 将 `CommunicationComparisonActivity.java` 复制到 `app/src/main/java/com/example/day76/`。
3. 将布局 XML 复制到 `app/src/main/res/layout/`。
4. 在 `AndroidManifest.xml` 中将主 Activity 改为 `CommunicationComparisonActivity`。
5. Build → Run。

## 观察重点

- 点击"Handler 方式"和"回调接口方式"，观察两种方式的代码差异。
- 通过 `adb logcat` 观察后台任务和回调的线程名。
- 旋转屏幕后，观察旧 Activity 的 Handler 消息是否被正确丢弃（SafeHandler 的 WeakReference 机制）。
