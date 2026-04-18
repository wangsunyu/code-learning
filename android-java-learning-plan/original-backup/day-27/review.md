# 第二十七天 作业批改标准

## 评分标准

| 维度 | 权重 | 说明 |
|------|------|------|
| Worker 实现 | 25% | 约束条件正确、退避策略配置无误、输入数据传递正确、唯一任务防止重复。 |
| Doze 适配 | 20% | 三种场景方案选择合理、Doze 行为差异解释准确。 |
| 前台服务合规 | 25% | Manifest 声明完整、`startForeground` 时机正确、权限请求逻辑完整、后台启动策略合法。 |
| 源码分析 | 15% | 准确描述 `enqueueUniqueWork` 流程、`doWork` 线程、SystemJobScheduler 的 JobInfo 映射。 |
| 架构设计 | 10% | API 选择恰当、调度图清晰、任务保留/取消原因解释正确。 |
| 场景思考 | 5% | 排查原因全面、ADB 命令正确、优化建议可行。 |

## 逐题讲解

### 练习 1：SyncWorker 实现

#### 参考答案
```kotlin
class SyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val userId = inputData.getString("user_id") ?: return Result.failure()
        return try {
            // 执行同步逻辑
            syncNewsForUser(userId)
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    private suspend fun syncNewsForUser(userId: String) {
        // 网络请求 + 数据库写入
    }

    companion object {
        fun enqueue(context: Context, userId: String) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.UNMETERED)
                .setRequiresBatteryNotLow(true)
                .build()

            val request = PeriodicWorkRequestBuilder<SyncWorker>(6, TimeUnit.HOURS)
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.MINUTES)
                .setInputData(workDataOf("user_id" to userId))
                .build()

            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(
                    "sync_news_$userId",
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
                )
        }
    }
}
```

#### 核心思路
- `NetworkType.UNMETERED` 确保仅在 Wi-Fi 下执行，避免消耗用户移动流量。
- `setRequiresBatteryNotLow(true)` 防止在低电量时执行耗电同步。
- `ExistingPeriodicWorkPolicy.KEEP` 保证同一用户 ID 的任务不会重复入队。
- `CoroutineWorker` 允许在 `doWork()` 中使用挂起函数，适合现代 Kotlin 协程架构。

#### 常见错误
- 使用 `OneTimeWorkRequest` 而不是 `PeriodicWorkRequest`，导致任务只执行一次。
- 退避间隔设置小于 10 秒，WorkManager 会强制提升到最小值，但代码可读性差。
- 唯一任务名不包含 `userId`，导致多用户场景下任务冲突。

---

### 练习 2：Doze 模式适配方案

#### 参考答案
1. **普通新闻推送（非紧急）**
   - **方案**：WorkManager 的 `PeriodicWorkRequest` 或 FCM 普通优先级消息。
   - **Doze 行为**：WorkManager 任务被推迟到维护窗口执行；FCM 普通优先级消息也会被延迟送达。
   - **理由**：新闻推送不需要立即唤醒用户，允许延迟。

2. **紧急安全警报**
   - **方案**：FCM 高优先级消息（`priority=high`）。
   - **Doze 行为**：高优先级 FCM 可以短暂唤醒设备，立即将消息投递到应用。
   - **理由**：安全警报需要立即引起用户注意，FCM 高优先级是 Doze 模式下唯一可靠的高时效方案。

3. **每日早间闹钟提醒**
   - **方案**：`AlarmManager.setExactAndAllowWhileIdle()` 或 `setAlarmClock()`。
   - **Doze 行为**：`setAndAllowWhileIdle` 可以在 Doze 维护窗口之外触发，但受频率限制（每 15 分钟一次）。
   - **理由**：闹钟类应用需要精确时间触发，AlarmManager 提供了 Doze 豁免机制。

#### 常见错误
- 对紧急警报使用 WorkManager，导致用户可能在几小时后才收到通知。
- 对普通推送使用 FCM 高优先级，浪费系统配额，且可能被 Google Play 政策限制。

---

### 练习 3：前台服务合规实现

#### 参考答案
AndroidManifest.xml：
```xml
<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
<uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE_LOCATION" />

<service
    android:name=".TrackingService"
    android:foregroundServiceType="location"
    android:exported="false" />
```

Service 启动逻辑：
```kotlin
class TrackingService : Service() {
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification = buildNotification()
        startForeground(1, notification)
        // 开始 GPS 定位
        return START_STICKY
    }

    private fun buildNotification(): Notification {
        // 构建前台服务通知
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("运动追踪中")
            .setSmallIcon(R.drawable.ic_tracking)
            .build()
    }
}
```

运行时权限请求：
```kotlin
if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
    != PackageManager.PERMISSION_GRANTED) {
    ActivityCompat.requestPermissions(
        this,
        arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.FOREGROUND_SERVICE_LOCATION
        ),
        REQUEST_CODE
    )
}
```

后台启动策略：
- Android 12+ 限制后台启动前台服务。如果用户将应用切到后台超过 10 秒，直接 `startForegroundService()` 会抛出异常。
- **合法方案**：在用户与应用交互时（如点击按钮）启动服务；或者使用 WorkManager 的 `setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)` 将定位任务改为 expedited work，在前台服务配额不足时自动降级为普通任务。

#### 常见错误
- 忘记声明 `FOREGROUND_SERVICE_LOCATION` 权限，导致在 Android 14+ 上启动服务时崩溃。
- `startForeground()` 调用超过 5 秒，触发 `ForegroundServiceStartNotAllowedException`。
- 未处理后台启动限制，认为 `startForegroundService()` 在所有场景下都可用。

---

### 练习 4：WorkManager 源码分析

#### 参考答案
1. **`enqueueUniqueWork()` 流程**：
   - 调用 `mWorkTaskExecutor.submitOnBackgroundThread()` 切换到后台线程。
   - 查询 `WorkDatabase.workSpecDao().getWorkSpec(uniqueWorkName)`，检查是否已有同名任务。
   - 根据 `ExistingWorkPolicy` 处理冲突：`KEEP` 直接返回；`REPLACE` 调用 `cancelInternalWork()` 取消旧任务；`APPEND` 构建 `WorkContinuation`。
   - 将新任务写入数据库，并通知 `Scheduler`（如 `GreedyScheduler`）进行系统调度。

2. **`doWork()` 线程**：`doWork()` 在 `WorkerThread`（WorkManager 内部的后台线程池）中执行。如果需要在 `doWork()` 中更新 UI，应通过 `LiveData`、`BroadcastReceiver` 或 `Data` 输出将结果传递出去，而不是直接操作主线程。如果确实需要主线程，可以使用 `Handler(Looper.getMainLooper()).post { ... }`。

3. **`SystemJobScheduler` 的 JobInfo 映射**：
   - `JobInfo.Builder.setRequiredNetworkType()` ← `WorkSpec.constraints.requiredNetworkType`
   - `JobInfo.Builder.setRequiresCharging()` ← `WorkSpec.constraints.requiresCharging`
   - `JobInfo.Builder.setRequiresBatteryNotLow()` ← `WorkSpec.constraints.requiresBatteryNotLow`
   - `JobInfo.Builder.setMinimumLatency()` / `setOverrideDeadline()` ← `WorkSpec.initialDelay` / `WorkSpec.calculateNextRunTime()`

#### 常见错误
- 误以为 `enqueueUniqueWork()` 在主线程执行数据库操作，实际上 WorkManager 会自动切换到后台线程。
- 对 `JobInfo` 的映射只提到网络类型，忽略了充电、电量等其他约束映射。

---

### 练习 5：后台任务架构设计

#### 参考答案
1. **API 选择**：
   - 每日清理缓存：`PeriodicWorkRequest`，周期 24 小时，约束为 `requiresStorageNotLow=false`（清理时不需要存储充足），设置 `initialDelay` 到凌晨 2 点。
   - 图片压缩并上传：`OneTimeWorkRequest` 链，`CompressWorker` → `UploadWorker`。压缩任务无约束，上传任务需要 `NetworkType.CONNECTED`。
   - 自动同步收藏列表：`PeriodicWorkRequest`，周期 15 分钟，约束 `NetworkType.CONNECTED`。

2. **调度图**（文字描述）：
   - `CompressWorker`（OneTime）→ `UploadWorker`（OneTime，需网络）
   - `CleanupWorker`（Periodic，每天 2 点）
   - `SyncFavoritesWorker`（Periodic，每 15 分钟，需网络）

3. **用户手动杀死应用后的行为**：
   - WorkManager 的任务会被系统保留，因为 WorkManager 使用 `JobScheduler`（API 23+），任务信息存储在系统服务中，不依赖应用进程存活。
   - 但如果用户强制停止（Force Stop）应用，所有 `JobScheduler` 任务会被清除，WorkManager 任务也不会再执行，直到用户再次打开应用。
   - 前台服务会在应用被杀死后立即停止（除非服务设置了 `START_STICKY` 且系统资源充足，但现代 Android 对此限制很严）。

#### 常见错误
- 认为用户 swipe away 后所有 WorkManager 任务都会取消。实际上普通滑动关闭不会取消 JobScheduler 任务。
- 将图片压缩和上传合并为一个 Worker，导致压缩失败时上传任务没有机会执行，且无法针对上传单独设置网络约束。

---

### 练习 6：WorkManager 调试与排查

#### 参考答案
1. **可能的系统级原因**：
   - **Doze 模式**：设备长时间未使用且未充电，进入低功耗状态，推迟后台任务。
   - **应用待机（App Standby）**：应用长期未被用户打开，系统判定为闲置，限制后台活动。
   - **省电模式/电池优化**：用户或 OEM 厂商（如小米、华为、OPPO）开启了激进的电池优化，导致 WorkManager 任务被冻结。
   - **前台服务配额耗尽**（Android 12+）：如果同步任务使用了 expedited work，配额用完后会被降级为普通任务，延迟显著增加。

2. **验证命令**：
   - `adb shell dumpsys deviceidle`：查看设备是否处于 Doze 状态。
   - `adb shell am set-inactive <package> true/false`：手动设置应用待机状态，观察任务行为。
   - `adb shell dumpsys jobscheduler`：查看 `JobScheduler` 中是否有对应的 WorkManager 任务 pending。
   - `adb shell appops set <package> RUN_IN_BACKGROUND allow`：检查或修改后台运行权限（部分 OEM 系统）。

3. **优化建议**：
   - **技术方案**：引导用户将应用加入电池优化白名单（通过 `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` Intent）。
   - **产品方案**：对于高优先级同步（如用户手动触发），提供“立即同步”按钮，使用 `setExpedited()` 或前台服务确保即时执行。
   - **监控方案**：在 `doWork()` 中记录执行日志并上报，建立任务执行成功率监控，及时发现 OEM 兼容性问题。

#### 常见错误
- 只提到 Doze，忽略了 OEM 厂商电池优化这一在国内市场非常常见的原因。
- 建议用户关闭省电模式，这在实际产品中几乎不可行，更好的方案是引导用户加入白名单。
