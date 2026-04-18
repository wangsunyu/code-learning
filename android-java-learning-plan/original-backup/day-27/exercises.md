# 第二十七天 课后练习

## 编码题

### 练习 1：SyncWorker 实现（60 分钟）
为新闻客户端实现一个 `SyncWorker`，要求每 6 小时自动同步一次新闻数据。业务约束如下：
- 仅在连接 Wi-Fi 且电量不低于低电量阈值时执行。
- 任务失败时采用指数退避重试，最小退避间隔为 10 分钟。
- 使用 `setInputData()` 传入当前用户 ID，供 `doWork()` 内部使用。
- 确保任务幂等：如果同一用户 ID 的同步任务已经入队，不要重复添加。
要求：写出完整的 `SyncWorker` 类、任务调度代码，以及 `AndroidManifest.xml` 中必要的声明。

### 练习 2：Doze 模式适配方案（45 分钟）
场景：你的新闻客户端需要在以下三种场景下确保消息或任务送达：
1. 普通新闻推送（非紧急，可延迟）。
2. 紧急安全警报（必须立即唤醒用户）。
3. 用户设置的每日早间闹钟提醒。
要求：针对每种场景，分别说明应使用 WorkManager、FCM 高优先级消息、还是 AlarmManager，并解释选择的理由。同时说明在 Doze 模式下，每种方案的行为差异。

### 练习 3：前台服务合规实现（60 分钟）
场景：你正在开发一款运动追踪应用，需要在用户跑步时持续记录 GPS 轨迹。目标平台为 Android 12+。
要求：
1. 编写 `AndroidManifest.xml` 中服务声明，包含正确的 `foregroundServiceType` 和所需权限。
2. 编写服务启动逻辑，展示如何在 5 秒内调用 `startForeground()` 并显示通知。
3. 编写运行时权限请求逻辑（包含定位权限和前台服务权限）。
4. 说明如果用户将应用切到后台超过 10 秒后，如何合法地继续启动该服务。

## 源码阅读题

### 练习 4：WorkManager 源码分析（45 分钟）
阅读 `androidx.work.impl.WorkManagerImpl` 和 `androidx.work.impl.background.systemjob.SystemJobScheduler` 源码，回答以下问题：
1. `enqueueUniqueWork()` 如何处理同名任务的冲突？请按顺序描述从数据库查询到最终调度的关键步骤。
2. `Worker` 的 `doWork()` 在哪个线程执行？如果 `doWork()` 内部需要访问 UI 线程（如发送广播更新 UI），应如何安全切换？
3. `SystemJobScheduler` 是如何将 `WorkSpec` 转换为 `JobInfo` 并提交给系统 `JobScheduler` 的？请指出 `JobInfo.Builder` 中至少三个与 `WorkSpec` 对应的属性映射。

## 设计分析题

### 练习 5：后台任务架构设计（60 分钟）
场景：你的应用需要处理以下后台任务：
- 每日凌晨 2 点清理 7 天前的缓存文件。
- 用户发布文章后，立即压缩图片并上传到服务器。
- 用户开启"自动同步"后，每 15 分钟同步一次收藏列表。
要求：
1. 为每个任务选择合适的 WorkManager API（`OneTimeWorkRequest`、`PeriodicWorkRequest`、`ExpeditedWorkRequest` 等）。
2. 画出任务调度图，标明约束条件、重试策略和链式关系（如果有）。
3. 说明如果用户手动杀死应用（swipe away），哪些任务会被系统保留、哪些会取消，以及原因。

## 场景思考题

### 练习 6：WorkManager 调试与排查（30 分钟）
场景：你收到用户反馈，称"自动同步功能经常几天都不生效"。你检查了代码，发现 `PeriodicWorkRequest` 已经正确入队，但日志中很少看到 `doWork()` 的执行记录。
要求：
1. 列出至少 3 个可能导致此问题的系统级原因（如 Doze、省电模式、应用待机）。
2. 说明你可以通过哪些 ADB 命令或系统日志快速验证这些假设。
3. 如果确认是系统限制导致，你会向产品经理提出什么优化建议（技术方案或产品方案均可）？
