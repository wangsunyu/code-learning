# Day 75 示例代码说明

## 文件列表

| 文件 | 说明 |
|------|------|
| `ThreadPoolComparison.java` | 命令行演示 4 种线程池的差异 |
| `ImageDownloadActivity.java` | Android App：限制并发数的图片下载器 |
| `res/layout/activity_image_download.xml` | 下载器界面布局 |

## 如何运行

### 命令行示例（ThreadPoolComparison）

1. 在 Android Studio 中创建一个新的 Java Library 模块。
2. 将 `ThreadPoolComparison.java` 复制到模块源码目录。
3. 右键 → Run 'ThreadPoolComparison.main()'。

> 注意：本示例仅使用标准 Java 并发库，可在纯 Java 环境运行。

### Android App 示例（ImageDownloadActivity）

1. 在 Android Studio 中创建一个新项目（Empty Views Activity）。
2. 将 `ImageDownloadActivity.java` 复制到 `app/src/main/java/com/example/day75/`。
3. 将布局 XML 复制到 `app/src/main/res/layout/`。
4. 在 `AndroidManifest.xml` 中将主 Activity 改为 `ImageDownloadActivity`。
5. Build → Run。

## 观察重点

- 点击"下载"后，观察 `adb logcat` 中线程名是否以 `ImageDownload-` 开头。
- 通过 Android Studio Profiler 观察线程数是否被限制在 4 个以内。
- 观察队列大小变化：当 8 个任务同时提交时，前几个进入活跃执行，后面的进入队列等待。
