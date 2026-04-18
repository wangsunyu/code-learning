# AOSP 源码阅读计划

## 1. ActivityThread.java
- **阅读目标**：理解 Activity 启动流程中应用进程侧的完整调用链，回答 "从 AMS 回调到 Activity.onCreate() 经历了哪些方法"。
- **重点方法**：
  - `main()`
  - `attach()`
  - `Looper.prepareMainLooper()`
  - `handleBindApplication()`
  - `handleLaunchActivity()`
  - `performLaunchActivity()`
- **预计时长**：2 周
- **输出物**：一篇博客《ActivityThread 启动 Activity 的完整流程》，包含一张时序图

## 2. ViewRootImpl.java
- **阅读目标**：理解 View 绘制流程的触发机制，回答 "invalidate() 是如何最终触发 performTraversals() 的"。
- **重点方法**：
  - `setView()`
  - `requestLayout()`
  - `scheduleTraversals()`
  - `doTraversal()`
  - `performTraversals()`
  - `performMeasure()`
  - `performLayout()`
  - `performDraw()`
- **预计时长**：2 周
- **输出物**：一篇博客《从 invalidate 到屏幕像素：ViewRootImpl 的绘制之旅》

## 3. Binder.java
- **阅读目标**：理解 Binder 的 Java 层封装和 native 层调用，回答 "Binder 驱动是如何通过 mmap 实现高效跨进程通信的"。
- **重点方法**：
  - `Binder()` 构造方法
  - `transact()`
  - `onTransact()`
  - `native_setup()`
  - `IPCThreadState.transact()`
- **预计时长**：3 周
- **输出物**：一篇博客《Binder 通信原理：从 Java 到 Native 的完整链路》
