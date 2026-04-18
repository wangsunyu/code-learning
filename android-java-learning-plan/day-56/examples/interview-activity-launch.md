# 面试题示例：Activity 的启动流程

## 问题
Activity 的启动流程是怎样的？AMS 和 ActivityThread 如何协作？

## 答案

### 原理
Activity 的启动涉及应用进程、系统服务和 Framework 的三方协作。用户调用 `startActivity()` 后，请求经过 Instrumentation 传递到 AMS，AMS 负责权限检查、任务栈管理和进程创建，最终通过 Binder 回调到应用进程的 ActivityThread，由 ActivityThread 完成 Activity 对象的创建和生命周期回调的分发。

### 源码
- `Activity.startActivity()` -> `Instrumentation.execStartActivity()` -> `AMS.startActivity()`。
- AMS 通过 `ActivityStarter` 和 `ActivityStack` 计算启动模式、任务栈和过渡动画。
- 若目标进程不存在，AMS 调用 `ZygoteProcess.start()` fork 新进程。
- 新进程的 `ActivityThread.main()` 中创建 Looper，然后通过 `ApplicationThread` 这个 Binder stub 接收 AMS 的调度指令。
- `ActivityThread.handleLaunchActivity()` 中通过反射创建 Activity 实例，依次调用 `attach()`、`onCreate()`、`onStart()`、`onResume()`。

### 最佳实践/个人经验
在 Day 50~55 的新闻客户端项目中，我们采用单 Activity + Jetpack Navigation 的架构。理解 Activity 启动流程后，我特别注意了 SplashActivity 到 MainActivity 的过渡优化：通过设置 `windowBackground` 主题减少白屏时间，并将非关键初始化延迟到 MainActivity 的首帧渲染之后，实测冷启动时间从 2.1s 降到了 1.3s。
