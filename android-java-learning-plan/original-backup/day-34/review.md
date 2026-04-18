# 第三十四天 作业批改标准

## 评分维度

| 维度 | 权重 | 说明 |
|------|------|------|
| 日志上报实现 | 20% | Worker 类是否完整，约束条件、重试策略是否正确 |
| 定位策略设计 | 20% | 前后台策略切换是否合理，批量定位参数是否正确 |
| JobScheduler 源码理解 | 15% | 对批处理机制、最小周期、网络类型的解释是否准确 |
| 电量排查思路 | 15% | 排查步骤是否系统化，工具使用和代码审查点是否到位 |
| WakeLock 封装 | 15% | 是否实现安全获取与超时释放，代码是否健壮 |
| 后台轮询改造 | 15% | 改造方案是否彻底，FCM + WorkManager 降级是否完整 |

## 参考答案

### 练习 1
```kotlin
class LogUploadWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val logDir = File(applicationContext.cacheDir, "logs")
        val files = logDir.listFiles()?.filter { it.extension == "log" }?.take(100) ?: return Result.success()
        val payload = files.joinToString("\n") { it.readText() }
        val success = uploadToServer(payload)
        return if (success) {
            files.forEach { it.delete() }
            Result.success()
        } else {
            Result.retry()
        }
    }

    private fun uploadToServer(payload: String): Boolean = payload.isNotEmpty()

    companion object {
        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.UNMETERED)
                .build()
            val request = PeriodicWorkRequestBuilder<LogUploadWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "log_upload",
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
```
关键点：使用 `PeriodicWorkRequest` 聚合执行窗口，`UNMETERED` 约束确保仅在 Wi-Fi 下上传，`Result.retry()` 触发指数退避重试。

### 练习 2
```kotlin
val request = LocationRequest.Builder(
    Priority.PRIORITY_BALANCED_POWER_ACCURACY,
    30000L
).apply {
    setMaxUpdateDelayMillis(300000L)
}.build()
```
- `PRIORITY_BALANCED_POWER_ACCURACY`：后台使用 Wi-Fi + 基站，降低 GPS 唤醒频率。
- `setInterval(30000L)`：每 30 秒请求一次更新。
- `setMaxUpdateDelayMillis(300000L)`：系统最多等待 5 分钟，将多次更新合并为一次回调，减少硬件唤醒次数。
- 生命周期管理：在 `Activity.onPause` 或用户点击“结束骑行”时调用 `removeLocationUpdates()`。

### 练习 3
1. `setPeriodic` 的最小周期为 15 分钟（900000ms）。Android 设置此限制是为了防止应用过于频繁地唤醒设备，破坏 Doze 模式的省电效果。
2. 当多个 Job 的约束条件（如网络可用、充电中）在同一时间窗口内同时满足时，系统会将它们合并到同一批次执行。好处是共享一次无线电唤醒和 CPU 唤醒周期，避免设备频繁从低功耗状态切换。
3. `METERED` 指按流量计费网络（如 4G/5G），`UNMETERED` 指不计费网络（如 Wi-Fi）。选择 `METERED` 的场景：任务必须在有网络时立即执行，且用户已明确同意使用移动数据（如紧急消息同步）。

### 练习 4
排查步骤（按优先级）：
1. **收集 bugreport**：使用 `adb bugreport` 获取完整的 Battery Historian 输入数据。
2. **分析 Battery Historian**：重点查看 "Top App Wakelocks"、"JobScheduler"、"WiFi Scan"、"GPS Use" 等指标，定位耗电大户。
3. **审查代码**：全局搜索 `WakeLock.acquire`、`AlarmManager.setRepeating`、`LocationManager.requestLocationUpdates`、`ForegroundService.startForeground` 等 API 的使用点，检查是否有未释放或过度调用的情况。
4. **Profiler 实时监测**：使用 Android Studio Energy Profiler 复现用户操作路径，观察 CPU、网络、定位的实时耗电曲线。
5. **验证修复**：在修复后的版本上重新抓取 bugreport，对比关键指标（如每小时唤醒次数、WakeLock 持有总时长）是否显著下降。

### 练习 5
```kotlin
inline fun <T> PowerManager.WakeLock.safeUse(timeoutMs: Long = 10_000, block: () -> T): T {
    acquire(timeoutMs)
    try {
        return block()
    } finally {
        if (isHeld) release()
    }
}
```
- `acquire(timeoutMs)`：即使发生异常，系统也会在超时后自动释放 WakeLock。
- `try/finally`：确保 `release()` 一定会被调用。
- 使用方式：`wakeLock.safeUse { /* 后台任务 */ }`。

### 练习 6
1. Doze 限制：
   - `AlarmManager`：非精确闹钟被推迟到维护窗口，精确闹钟（`setExactAndAllowWhileIdle`）允许有限次数。
   - `JobScheduler`：Job 被推迟到维护窗口执行。
   - 网络访问：后台应用的网络请求被暂停，直到维护窗口。
2. 维护窗口是 Doze 模式下系统短暂放开限制的时间片（通常每隔数小时一次），允许应用执行被延迟的 Job、同步数据和访问网络。应用应将所有可延迟任务交给 `JobScheduler`/`WorkManager`，避免在 Doze 期间依赖即时执行。
3. `setRequiresDeviceIdle(false)`：Job 在设备活跃和空闲时都可以执行；`setRequiresDeviceIdle(true)`：Job 仅在设备进入空闲状态（Doze）后才执行。后者适用于大文件压缩、数据库整理等不紧急的重型任务。

### 练习 7
改造方案：
1. 移除 `Handler.postDelayed` 轮询逻辑。
2. 服务端集成 Firebase Cloud Messaging（FCM），有新消息时推送 `data` 类型通知到设备。
3. 在 FCM `onMessageReceived` 中触发消息拉取。
4. 对于国内无法使用 FCM 的设备，使用 `WorkManager` 设置 `PeriodicWorkRequest`（最小 15 分钟）作为降级拉取方案。
5. 电量提升：旧方案每分钟唤醒一次 CPU 和网络；新方案在 FCM 场景下几乎零额外耗电，WorkManager 降级方案也仅每 15 分钟唤醒一次，且支持系统批处理。可靠性提升：FCM 即时到达，WorkManager 保证执行，避免后台 Service 被系统杀死。

## 常见错误提醒

1. **WorkManager 约束设置错误**：将 `NetworkType.CONNECTED` 误写为 `METERED`，导致 Wi-Fi 环境下不执行。
2. **定位更新未移除**：在 `Activity.onDestroy` 中忘记调用 `removeLocationUpdates()`，导致用户退出 App 后 GPS 仍在后台运行。
3. **WakeLock 超时设置过长**：使用 `acquire()` 无超时版本，一旦发生异常就永久持有，直至电量耗尽。
4. **JobScheduler 周期设置过短**：试图设置 5 分钟周期，系统会自动提升到 15 分钟，且频繁 Job 会被 Vitals 标记为异常。
5. **Doze 模式下依赖即时网络**：在 Doze 期间尝试发起即时 HTTP 请求，导致超时或失败，未设计维护窗口内的重试逻辑。
