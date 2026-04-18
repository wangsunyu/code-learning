# 第三十四天：电量优化 — JobScheduler、WorkManager、网络请求合并与定位策略

## 学习目标

- 深入理解 Android 系统级电量优化的底层原理，包括 Doze 模式、App Standby、后台限制。
- 掌握 JobScheduler 与 WorkManager 的设计哲学、适用场景和实现细节。
- 学会设计低功耗的网络请求合并策略，减少无线电（Radio）唤醒次数。
- 掌握 Fused Location Provider 的定位批量与地理围栏策略，能够根据业务场景选择最优方案。
- 理解 WakeLock、AlarmManager、Foreground Service 在电量模型中的影响，避免常见耗电陷阱。

## 核心概念

### 1. 后台任务调度器全景对比

Android 提供了多种后台任务调度机制，每种机制的精度、功耗和适用场景各不相同：

| 调度器 | 适用场景 | 精度 | 功耗 | 系统限制 |
|--------|----------|------|------|----------|
| AlarmManager | 精确闹钟、定时提醒、药物提醒 | 高（毫秒级） | 高 | Android 12+ 需要 `SCHEDULE_EXACT_ALARM` 权限 |
| JobScheduler | 可延迟任务，如数据同步、日志上报 | 中（窗口期执行） | 低 | API 21+，Doze 期间延迟执行 |
| WorkManager | 需要保证执行的可延迟任务 | 中 | 低 | 自动兼容 JobScheduler / AlarmManager / BroadcastReceiver |
| FCM | 服务端触发的即时通知或数据拉取 | 即时 | 低 | 需要服务端集成 Firebase |
| BroadcastReceiver | 系统事件监听（开机、网络变化） | 即时 | 中 | API 26+ 大量限制隐式广播 |

JobScheduler 的核心设计思想是**批处理（Batching）**：系统会将多个应用的 Job 收集到同一个时间窗口内执行，从而共享无线电唤醒和 CPU 唤醒周期，降低整体功耗。WorkManager 是 Jetpack 对 JobScheduler 的封装，增加了链式任务、约束条件、重试策略等高级功能。

### 2. 网络请求合并与无线电状态机

移动设备的蜂窝网络模块有一个高功耗的“唤醒”状态。每次发起网络请求，无线电需要从 Idle → Standby → Full Power 状态转换，这个过程耗时数百毫秒且非常耗电。如果应用频繁发起零散请求，会导致无线电无法进入低功耗状态。

优化策略：
- **请求聚合**：使用 WorkManager 或 JobScheduler 将日志上报、埋点数据、配置拉取等任务聚合到同一窗口执行。例如，每 15 分钟或累积 100 条日志后批量上传。
- **避免轮询**：不要用 `Handler.postDelayed` 或 `Timer` 做周期性网络请求。改用 FCM 推送触发拉取，或设置合理的 JobScheduler 周期。
- **连接池复用**：OkHttp 默认维护 5 个空闲连接、5 分钟保活时间。合理配置 `ConnectionPool` 可以减少 TCP 握手开销。
- **预加载与缓存**：对于非即时性数据（如图片、配置），使用 aggressive 缓存策略，减少重复请求。

### 3. 定位策略与 Fused Location Provider

GPS 是移动设备中最耗电的传感器之一。Android 提供了 `FusedLocationProviderClient`，它会在 GPS、Wi-Fi、基站、蓝牙信标之间自动选择功耗与精度的最佳组合。

定位优化策略：
- **精度按需选择**：
  - `PRIORITY_HIGH_ACCURACY`：导航、运动追踪（GPS + 网络）。
  - `PRIORITY_BALANCED_POWER_ACCURACY`：LBS 社交、附近商家推荐（Wi-Fi + 基站，约 40 米精度）。
  - `PRIORITY_LOW_POWER`：城市级天气、粗略位置（仅基站）。
  - `PRIORITY_NO_POWER`：被动接收其他应用触发的高精度位置。
- **批量定位（Batching）**：使用 `LocationRequest.setMaxWaitTime()`，将多次定位请求合并为一次硬件唤醒。例如，设置 `setInterval(30s)` 和 `setMaxWaitTime(5min)`，系统会在 5 分钟内收集所有位置更新，然后一次性回调。
- **地理围栏（Geofencing）**：比持续定位更省电。由系统统一监控多个应用的地理围栏，当设备跨越边界时才唤醒应用。

### 4. WakeLock 与 Doze 模式

`PowerManager.WakeLock` 用于保持 CPU 运行（即使屏幕关闭）。常见类型：
- `PARTIAL_WAKE_LOCK`：保持 CPU 运行，屏幕和键盘背光可关闭。最容易滥用。
- `SCREEN_DIM_WAKE_LOCK` / `SCREEN_BRIGHT_WAKE_LOCK`：保持屏幕亮起。
- `PROXIMITY_SCREEN_OFF_WAKE_LOCK`：接近传感器触发时关闭屏幕（通话场景）。

Doze 模式（API 23+）限制后台应用的行为：
- 推迟 AlarmManager 和 JobScheduler 的执行。
- 限制网络访问。
- 忽略大部分 WakeLock 请求。
- 在“维护窗口”期间短暂放开限制。

App Standby 则将长时间未使用的应用标记为空闲状态，进一步限制其后台活动。

### 5. WorkManager 的约束与重试机制

WorkManager 的任务约束包括：
- `NetworkType`：无网络、任意网络、按流量计费的网络、不计费的网络。
- `RequiresCharging`：仅在充电时执行。
- `RequiresBatteryNotLow`：电量不低时执行。
- `RequiresStorageNotLow`：存储空间充足时执行。

重试策略：
- `BackoffPolicy.EXPONENTIAL`：指数退避，默认 10 秒起。
- `BackoffPolicy.LINEAR`：线性退避。
- 通过 `setBackoffCriteria` 自定义退避时间和策略。

## 源码分析

### `JobSchedulerService.java` 的任务批处理

在 AOSP 中，`JobSchedulerService` 负责管理系统中所有应用的 Job。其核心调度逻辑会尝试将多个 Job 对齐到同一个时间窗口，以最大化批处理效果：

```java
// 简化自 JobSchedulerService 的调度逻辑
void maybeQueueReadyJobsForExecutionLockedH() {
    final long now = sElapsedRealtimeClock.millis();
    for (int i = 0; i < mPendingJobs.size(); i++) {
        JobStatus job = mPendingJobs.get(i);
        if (job.isConstraintsSatisfied(now)) {
            // 将满足约束的 Job 加入执行队列
            mReadyJobs.add(job);
        }
    }
    // 按时间窗口排序，尝试将相近时间的 Job 合并到同一批次
    if (mReadyJobs.size() > 0) {
        assignJobsToContextsLocked();
    }
}
```
- 逐行解读：
  - 第 1 行：获取当前系统时间。
  - 第 2–7 行：遍历所有待执行的 Job，检查其约束条件（网络、电量、延迟等）是否满足。
  - 第 8 行：如果存在满足条件的 Job，调用 `assignJobsToContextsLocked` 将它们分配给执行上下文（通常是 `JobService` 的 binder 线程池）。
  - 系统的批处理机制使得多个应用的 Job 可以在同一无线电唤醒周期内执行，从而显著降低功耗。

### `FusedLocationProvider` 的传感器融合

`FusedLocationProviderApi` 内部维护了一个传感器融合引擎：
- 当应用请求高精度定位时，引擎同时开启 GPS 和网络定位，通过卡尔曼滤波（Kalman Filter）融合两种数据源，输出平滑的位置轨迹。
- 当应用请求低功耗时，引擎优先使用 Wi-Fi 和基站定位，仅在精度不足时短暂唤醒 GPS。
- `setMaxWaitTime` 的实现原理是将多个 `LocationRequest` 合并为一个底层请求，系统 HAL 层在达到最大等待时间或缓冲区满时才向上层回调。

### `BatteryStatsImpl` 耗电统计指标

`BatteryStatsImpl` 是 Android 内核耗电统计的核心类。它为每个 UID 维护以下指标：
- `mUidWifiRunning`：Wi-Fi 活跃时长。
- `mUidWakelockStats`：每个 WakeLock 的持有次数和总时长。
- `mUidSensorStats`：GPS、加速度计等传感器的使用时长。
- `mUidJobStats`：JobScheduler 任务的执行次数和耗时。

Android Vitals 中的 "Excessive wakeups" 和 "Excessive WiFi scans" 正是基于这些指标计算得出的。

## 最佳实践

1. 非必要不唤醒：使用 `setRequiredNetworkType(NetworkType.UNMETERED)` 让系统在 Wi-Fi 可用时自动触发任务，避免蜂窝网络耗电。
2. 定位精度按需选择：`PRIORITY_BALANCED_POWER_ACCURACY` 适用于 80% 的 LBS 场景，不要盲目使用 GPS。
3. 使用 `JobIntentService` 或 WorkManager 替代传统的 `IntentService`（API 26 已限制后台启动）。
4. 确保 WakeLock `acquire()` 与 `release()` 严格成对，优先使用 `acquire(long timeout)` 防止泄漏。
5. 监控 Android Vitals 中的耗电指标，定期使用 Battery Historian 分析后台行为。
6. 将周期性后台同步改为基于事件的同步（如 FCM 推送触发），减少无意义的轮询。
7. 在 Doze 和 App Standby 场景下测试后台任务，验证 Job 是否正确延迟并在维护窗口恢复。
8. 对于需要精确时间的场景（如闹钟），使用 `AlarmManager.setExactAndAllowWhileIdle`，并确保用户授予 `SCHEDULE_EXACT_ALARM` 权限。

## 常见坑点

1. 频繁使用 `AlarmManager.setRepeating()` 导致设备无法进入 Doze，电量快速耗尽。
2. 未释放 `WakeLock` 或 `WakeLock` 被异常路径跳过 `release()`，导致 CPU 持续运行。
3. 后台服务中持有 GPS 定位，但在 `onDestroy` 中忘记调用 `removeLocationUpdates()`。
4. 使用 `WorkManager` 的 `setRequiresCharging(true)` 但用户在低电量时急需同步数据，导致任务无限延迟且没有反馈。
5. 在 Job 中执行耗时同步网络请求，阻塞了 `JobService` 的主线程，导致 ANR 或 Job 被系统强制终止。
6. 错误地认为 `setInterval(15, TimeUnit.MINUTES)` 会精确每 15 分钟执行一次；实际上系统会根据 Doze 状态和设备负载进行批处理延迟。
7. 多个模块各自维护自己的后台轮询逻辑，导致同一应用内产生大量重复的网络唤醒。

## 知识延伸

- **Battery Historian 深度分析**：学习如何解析 `bugreport.zip`，识别 "wakeup_alarms"、"job_deferred"、"wifi_scan" 等关键指标，建立耗电问题的根因分析能力。
- **Android 12+ 精确闹钟限制**：从 Android 12 开始，`SCHEDULE_EXACT_ALARM` 成为特殊权限，用户可以在系统设置中撤销。需要设计降级方案（如使用不精确闹钟 + FCM）。
- **省电模式与自适应电池**：Android 9+ 引入了 Adaptive Battery，通过机器学习预测用户将使用的应用，进一步限制不常用应用的后台活动。
- **绿色应用（Green App）认证**：Google Play 的 "Green App" 计划要求应用满足严格的耗电和后台行为标准，了解其测试规范有助于提升应用质量评分。
