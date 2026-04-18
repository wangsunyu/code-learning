# 第三十四天 课后练习

## 练习 1：编码题 — 日志上报系统
你正在开发一个社交 App，用户在浏览 Feed 时会产生大量行为埋点（点赞、评论、滑动）。如果每次埋点都立即上报，会导致蜂窝网络无线电频繁唤醒，严重影响电量。请设计并实现一个日志上报系统，要求：
1. 埋点数据先写入本地 SQLite 或文件缓存；
2. 每 15 分钟或累积 100 条时批量上传；
3. 仅在 Wi-Fi 连接时上传，若当前无 Wi-Fi 则继续累积；
4. 上传成功后删除已上传的本地缓存；
5. 上传失败时自动重试，采用指数退避策略。
请使用 WorkManager 实现，并提供完整的 Worker 类和调度代码。

## 练习 2：设计分析题 — 骑行记录 App 定位策略
你负责一款骑行记录 App 的定位模块。该 App 需要在前台记录精确的骑行轨迹，但在用户将 App 切换到后台或锁屏后，仍需持续记录轨迹点。请设计一套完整的定位策略，要求：
1. 前台运行时：使用高精度 GPS，每秒更新一次；
2. 后台运行时：降低频率至每 30 秒一次，使用低功耗模式；
3. 屏幕关闭时：使用 `FusedLocationProvider` 的批量定位功能，将多次定位请求合并为一次硬件唤醒，最大等待时间 5 分钟；
4. 用户结束骑行后，必须立即停止所有定位更新，避免后台耗电。
请用 Kotlin 代码展示定位请求的构建和生命周期管理，并解释每个参数的选择理由。

## 练习 3：源码阅读题 — JobScheduler 批处理机制
阅读 AOSP `frameworks/base/services/core/java/com/android/server/job/JobSchedulerService.java`（或官方文档），回答以下问题：
1. `JobInfo.Builder.setPeriodic(long intervalMillis)` 的最小周期是多少？为什么 Android 要设置这个限制？
2. 系统在什么情况下会将多个应用的 Job 合并到同一个时间窗口执行？这种批处理对电量有什么具体好处？
3. `setRequiredNetworkType()` 的 `METERED` 与 `UNMETERED` 有何区别？在什么场景下应该选择 `METERED`？

## 练习 4：场景思考题 — 电量异常排查
你收到用户反馈：“安装你们 App 后，手机电量下降明显，即使不打开 App 也很耗电。”请列出你的系统化排查步骤，包括：
1. 需要收集哪些信息（设备型号、系统版本、使用时长等）；
2. 需要使用哪些工具（Android Profiler、Battery Historian、adb 命令等）；
3. 需要重点审查代码中的哪些类或 API（AlarmManager、WakeLock、LocationManager、JobScheduler 等）；
4. 如何验证修复后的效果。
请按优先级排序，并说明每一步的预期输出。

## 练习 5：编码题 — WakeLock 安全封装
你的项目中有多处代码需要获取 `PowerManager.WakeLock` 来保持 CPU 运行（例如后台音频处理、文件下载）。但历史上曾多次出现 WakeLock 未释放导致电量耗尽的问题。请设计一个 Kotlin 扩展函数或工具类，确保 WakeLock 的 `acquire()` 和 `release()` 严格成对调用，并支持超时自动释放。请提供完整代码，并展示如何在 `try/finally` 或协程 `use` 模式中使用。

## 练习 6：源码阅读题 — Doze 模式与 JobScheduler
阅读 Android 官方文档或 AOSP 源码中关于 Doze 模式的实现，回答：
1. Doze 模式下，AlarmManager、JobScheduler、网络访问分别受到哪些限制？
2. 什么是“维护窗口（Maintenance Window）”？应用应该如何设计后台任务以适应维护窗口？
3. `setRequiresDeviceIdle(false)` 与 `setRequiresDeviceIdle(true)` 在 Doze 状态下的行为差异是什么？

## 练习 7：场景思考题 — 后台轮询改造
你的项目中有一个旧模块使用 `Handler.postDelayed(runnable, 60000)` 每分钟轮询一次服务器，检查是否有新消息。这个设计在 Android 8.0+ 上不仅耗电，还经常被系统杀死。请将其改造为低功耗方案，要求：
1. 不再使用 `Handler.postDelayed` 轮询；
2. 优先使用 FCM 推送触发拉取；
3. 在 FCM 不可用的场景下（如国内设备），使用 WorkManager 作为降级方案；
4. 说明新方案相比旧方案在电量和可靠性上的提升。
