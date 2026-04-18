# 第九天 课后练习

## 1. 源码走读：从 AMS 到 ActivityThread 的冷启动链路

打开 AOSP 中的 `ActivityTaskManagerService.java` 和 `ActivityThread.java`，完整追踪一次 `startActivity()` 的冷启动调用链。请绘制一张时序图，展示从客户端 `Context.startActivity()` 到 `Activity.onCreate()` 的前 10 个关键方法调用。图中必须标出至少一处 Binder IPC 边界（即客户端进程与 system_server 进程的跨越点），并注明 `ActivityStarter.executeRequest()` 和 `ActivityStarter.startActivityUnchecked()` 在决策链中的作用。

## 2. 启动模式矩阵实验

创建一个示例应用，包含四个 Activity，分别使用 `standard`、`singleTop`、`singleTask`、`singleInstance` 四种启动模式。设计一组排列组合实验：对每个 Activity，分别用以下方式启动它——（a）普通 `startActivity()`；（b）带 `FLAG_ACTIVITY_NEW_TASK`；（c）带 `FLAG_ACTIVITY_CLEAR_TOP`；（d）同时带 `FLAG_ACTIVITY_CLEAR_TOP | FLAG_ACTIVITY_SINGLE_TOP`。在 `onCreate()` 和 `onNewIntent()` 中打印当前任务 ID（`getTaskId()`）和实例哈希码。汇总成一张表格，清晰说明哪些组合会创建新实例，哪些会复用已有实例。

## 3. 配置变更下的生命周期对比

在一个 Activity 上声明 `android:configChanges="orientation|screenSize"`，在另一个 Activity 上不声明。旋转设备屏幕，同时用日志记录所有生命周期回调。请解释：
- 第一个 Activity 为什么在旋转时只调用 `onConfigurationChanged()`，而不会走 `onPause() → onStop() → onDestroy() → onCreate()`？
- 第二个 Activity 的完整销毁重建流程是如何触发的？请结合 `ActivityThread.handleRelaunchActivity()` 的源码进行分析。

## 4. Intent Flag 深度源码分析

阅读 AOSP `ActivityStarter.java` 中处理 `FLAG_ACTIVITY_CLEAR_TOP` 的相关逻辑。假设任务栈中存在 A → B → C → D，此时用 `FLAG_ACTIVITY_CLEAR_TOP` 启动 B。请用 300 字左右的篇幅，详细解释框架是如何调用 `finishActivity()` 来移除 B 上方的 C 和 D 的；并说明如果同时设置了 `FLAG_ACTIVITY_SINGLE_TOP`，B 的复用行为有何不同。

## 5. 进程死亡模拟与状态恢复

开启开发者选项中的"不保留活动"（Don't keep activities），并通过 `adb shell am kill <package>` 模拟进程被系统杀死。验证以下现象：
- `onSaveInstanceState()` 中保存的数据在 `onCreate(Bundle)` 中能够恢复；
- 普通 `ViewModel` 中的数据在进程死亡后会丢失，除非使用 `SavedStateHandle`；
- 请解释框架在进程重建后，是通过什么机制将之前保存的 Bundle 传递给新 Activity 实例的。

## 6. 设计分析题：Deep Link 与任务栈清理

假设你正在开发一个电商应用，用户可能从推送通知、短信链接、浏览器等多种渠道通过 Deep Link 打开商品详情页。为了避免用户按返回键时进入空白的启动页或混乱的任务栈，你决定在 Deep Link 的 Intent 中设置 `FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TASK`。请分析：
- 这种设计对用户按返回键退出应用时的行为有何影响？
- 如果用户原本已经在应用内浏览了其他页面，Deep Link 是否会破坏他之前的浏览状态？
- 给出一种更优雅的任务栈管理方案，兼顾 Deep Link 的独立性和用户历史状态的保留。

## 7. 场景思考题：多窗口模式下的生命周期

在 Android 平板的分屏模式下，用户将应用 A 和应用 B 并排显示。当用户点击应用 B 的窗口时，应用 A 的 Activity 会经历哪些生命周期回调？如果应用 A 的 Activity 正在播放视频，你应该在哪个生命周期回调中暂停播放、在哪个回调中恢复播放？请结合 `onMultiWindowModeChanged()` 和 `onPause()` / `onStop()` 的语义差异进行分析。

## 8. 编码题：防重复启动的 SplashActivity

编写一个 `SplashActivity`，要求：
- 它在 `singleTask` 模式下运行；
- 如果用户从桌面图标启动应用，正常显示 2 秒后跳转到主页；
- 如果用户从最近任务列表切回应用（即 SplashActivity 已经存在但不在前台），直接跳过闪屏并恢复之前的前台页面，不重新执行初始化逻辑；
- 正确处理 `onNewIntent()` 中的不同启动来源。
