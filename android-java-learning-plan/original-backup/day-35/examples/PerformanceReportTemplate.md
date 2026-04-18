# 性能优化报告模板（Day 35 周末项目）

## 1. 启动优化
- 优化前：冷启动 ____ms（Application ____ms + Activity ____ms）
- 优化后：冷启动 ____ms（Application ____ms + Activity ____ms）
- 分析工具：Systrace / Perfetto / Macrobenchmark
- 优化手段：
  - 使用 TaskDispatcher 将 SDK 初始化并行化；
  - 将非必要 SDK 延迟到首屏渲染后执行；
  - 接入 SplashScreen API。
- 关键代码片段：
  ```kotlin
  // TaskDispatcher 调度示例
  TaskDispatcher()
      .addTask(InitAnalyticsTask(priority = 0))
      .addTask(InitPushTask(priority = 0))
      .addTask(InitMapTask(priority = 1)) // 依赖网络配置
      .start()
  ```

## 2. 内存优化
- 泄漏点 1：____________________
  - 修复：____________________
- 泄漏点 2：____________________
  - 修复：____________________
- 优化前：Heap Dump 峰值 ____MB
- 优化后：Heap Dump 峰值 ____MB
- 分析工具：LeakCanary / Android Profiler Heap Dump

## 3. UI 渲染优化
- 优化前：滑动平均帧率 ____fps，`onBindViewHolder` 平均 ____ms，Overdraw 3x+ 占比 ____%
- 优化后：滑动平均帧率 ____fps，`onBindViewHolder` 平均 ____ms，Overdraw 1x 占比 ____%
- 优化手段：
  - 将复杂嵌套布局替换为 ConstraintLayout；
  - 移除重复背景绘制；
  - 预创建格式化对象，避免在 onBind 中重复构造。

## 4. 包体积优化
- 优化前：Release APK ____MB（resources ____MB + native libs ____MB + DEX ____MB）
- 优化后：Release APK ____MB（resources ____MB + native libs ____MB + DEX ____MB）
- 优化手段：
  - PNG 转 WebP 节省 ____MB；
  - 开启 R8 和 shrinkResources 节省 ____MB；
  - ABI 过滤节省 ____MB；
  - 移除未使用资源节省 ____MB。

## 5. 电量优化
- 优化前：后台每小时 GPS 唤醒 ____次，WakeLock 持有总时长 ____秒/小时
- 优化后：后台每小时 GPS 唤醒 ____次，WakeLock 持有总时长 ____秒/小时
- 优化手段：
  - 退出页面后移除定位更新；
  - WakeLock 使用超时版本并确保 finally 释放；
  - 后台轮询改为 WorkManager 批量任务。

## 6. 后续监控建议
- CI 集成 APK Analyzer，设置体积阈值告警；
- 每周运行 LeakCanary 自动化测试；
- 使用 Firebase Performance Monitoring 持续追踪启动时间和帧率。
