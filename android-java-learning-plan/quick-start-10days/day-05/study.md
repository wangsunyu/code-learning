# 第五天：Android 四大组件概述与 Activity 生命周期

## 学习目标
1. 理解 Android 四大组件的职责边界和协作方式。
2. 深入掌握 Activity 的生命周期回调和状态转换，理解系统回收资源的机制。
3. 学会使用 Intent 在不同组件间传递数据和跳转页面。

## 核心概念

### 1. Android 四大组件
Android 应用的基本构建块，每一个都是系统可调度的独立单元：

- **Activity**：用户界面的载体，负责视觉呈现和用户交互。一个应用通常由多个 Activity 组成。
- **Service**：在后台执行长时间运行操作（如播放音乐、下载文件），不提供用户界面。
- **BroadcastReceiver**：接收系统或应用发送的广播消息（如电量低、网络变化、开机完成）。
- **ContentProvider**：跨应用共享结构化数据的标准接口（如联系人、媒体库），底层基于 SQLite。

### 2. Activity 生命周期
Activity 的生命周期由 Android 系统严格管理，开发者通过重写回调方法响应状态变化：

```
onCreate() → onStart() → onResume() → [Running] → onPause() → onStop() → onDestroy()
```

各回调的典型职责：
- **onCreate()**：初始化 UI（`setContentView()`）、恢复状态（`savedInstanceState`）、初始化 ViewModel。
- **onStart()**：Activity 对用户可见但尚未获得焦点。
- **onResume()**：Activity 获得焦点，进入交互状态。这是传感器注册、动画启动的合适时机。
- **onPause()**：Activity 失去焦点（如弹出对话框、跳转到新 Activity）。应在此处保存关键数据、停止动画、释放独占资源（如相机）。
- **onStop()**：Activity 完全不可见。适合停止长时间运行的后台任务（如视频播放暂停）。
- **onDestroy()**：Activity 被销毁。应在此释放所有资源，取消未完成的网络请求，注销监听器。
- **onRestart()**：从 stopped 状态回到前台时调用，介于 `onStop()` 和 `onStart()` 之间。

### 3. 配置变更与状态保存
屏幕旋转、语言切换、深色模式切换等配置变更会导致 Activity 被系统销毁并重建。此时：
- `onSaveInstanceState(Bundle outState)`：在 Activity 可能被销毁前调用，保存 UI 状态（如 EditText 内容、滚动位置）。
- `onRestoreInstanceState(Bundle savedInstanceState)` 或 `onCreate(Bundle savedInstanceState)`：重建时恢复状态。

对于大量数据或业务状态，应使用 `ViewModel` + `SavedStateHandle`，而非直接塞入 Bundle。

### 4. Intent 与页面跳转
Intent 是 Android 组件间的通信媒介：
- **显式 Intent**：明确指定目标组件类名，用于应用内部跳转。
- **隐式 Intent**：通过 Action 和 Category 描述意图，由系统匹配合适的组件（如打开浏览器、分享图片）。

传值方式：
- `putExtra(String name, String value)` 传递基本类型数据。
- `startActivityForResult()`（已弃用）被 `Activity Result API`（`registerForActivityResult`）取代。

## 源码分析重点
1. `ActivityThread.java`：`handleLaunchActivity()` 和 `handleResumeActivity()`，理解 AMS 如何调度 Activity 的创建和恢复。
2. `Activity.java`：`performCreate()` 中调用 `onCreate()`，以及 `mInstrumentation` 在生命周期中的监控作用。

## 最佳实践
1. `onCreate()` 中只做轻量级初始化，耗时操作（如数据库查询、网络请求）应延迟到 `onResume()` 或异步执行。
2. `onPause()` 中不要执行耗时操作，否则会阻塞新 Activity 的显示，影响用户体验。
3. 配置变更时若不想重建 Activity，可在 `AndroidManifest.xml` 中声明 `android:configChanges="orientation|screenSize"`，但这不是推荐做法（会跳过系统对资源的自动重载）。
4. 使用 `ViewModel` 管理配置变更后的数据持久化，避免在 `onSaveInstanceState` 中塞入过多数据。
5. 启动新 Activity 时，使用 `Intent.FLAG_ACTIVITY_CLEAR_TOP` 等 Flag 管理返回栈行为。

## 常见坑点
1. `onDestroy()` 不保证一定被调用（如系统资源紧张时直接杀进程），不能依赖它做关键持久化。
2. 在 `onResume()` 中注册广播，在 `onPause()` 中注销，而不是 `onCreate()/onDestroy()`，避免后台时仍接收广播导致内存泄漏。
3. `Bundle` 传对象时，对象必须实现 `Serializable` 或 `Parcelable`，且大小不能超过 1MB（Binder 事务缓冲区限制）。
4. `singleTask` 和 `singleInstance` 启动模式会让系统重新创建任务栈，返回行为与 `standard` 不同，容易让人困惑。
5. 在 `onSaveInstanceState()` 之后执行 `FragmentTransaction.commit()` 会抛出 `IllegalStateException`，应使用 `commitAllowingStateLoss()`（仅在特定场景下）。
