# 第二十七天：WorkManager 后台任务调度、Doze/Standby 模式适配、前台服务合规

## 学习目标
1. 深入掌握 WorkManager 的任务调度机制、约束条件、重试策略以及多任务链式编排。
2. 理解 Doze 模式和 App Standby 对后台任务的影响，能够针对不同场景选择合适的后台执行方案。
3. 掌握 Android 12+ 前台服务的合规要求，包括 `foregroundServiceType` 声明、运行时权限和启动限制。
4. 阅读 WorkManager 关键源码，理解 `GreedyScheduler` 与 `SystemJobScheduler` 的协作机制。
5. 学会设计幂等、可观测、容错的后台任务体系。

## 核心概念

### 一、WorkManager 架构全景
WorkManager 是 Android 官方推荐的可延迟后台任务调度方案，它保证任务即使在应用退出或设备重启后也会执行。核心组件包括：
- **Worker**：任务逻辑单元。`doWork()` 方法在后台线程执行，返回 `Result.success()`、`Result.failure()` 或 `Result.retry()`。
- **WorkRequest**：定义任务的约束（Constraints）、重试策略（BackoffPolicy）、输入输出数据（Data）、唯一性策略（ExistingWorkPolicy）。
- **WorkManager**：任务调度中心，负责任务的入队、状态跟踪、结果回调。
- **WorkInfo**：任务的状态信息，通过 `LiveData` 或 `Flow` 暴露给 UI 层。

WorkManager 的优势在于它会根据 API 级别自动选择底层实现：
- API 23+：使用 `JobScheduler`（通过 `SystemJobScheduler` 封装）。
- API 14-22：使用 `AlarmManager` + `BroadcastReceiver`（通过 `GreedyScheduler` 和 `SystemAlarmScheduler`）。

### 二、约束条件与重试策略
`Constraints` 允许开发者指定任务执行的前提条件：
- `setRequiredNetworkType(NetworkType.CONNECTED/UNMETERED/NOT_ROAMING)`：网络类型。
- `setRequiresBatteryNotLow(true)`：电量不低。
- `setRequiresCharging(true)`：正在充电。
- `setRequiresStorageNotLow(true)`：存储空间充足。

重试策略通过 `setBackoffCriteria()` 配置：
- `BackoffPolicy.EXPONENTIAL`：指数退避，适合大多数网络请求场景。
- `BackoffPolicy.LINEAR`：线性退避，适合对延迟敏感的任务。
- 最小退避间隔不能小于 10 秒（WorkManager 内部限制）。

### 三、Doze 模式与 App Standby
Android 6.0（API 23）引入了 Doze 模式，当设备长时间静止且未充电时，系统会进入低功耗状态，限制后台活动：
- 暂停网络访问。
- 忽略唤醒锁（Wake Lock）。
- 推迟 `AlarmManager` 和 `JobScheduler` 的触发。
- 限制 GPS 和 Wi-Fi 扫描。

系统会周期性地进入“维护窗口”（maintenance window），在窗口期内短暂解除限制，允许后台任务执行。WorkManager 的任务会在维护窗口内被调度执行。

App Standby 是另一项限制措施，针对长期未被用户使用的应用。被判定为“闲置”的应用，其后台任务也会被推迟到维护窗口。

**适配策略**：
- 对于非紧急任务，完全交给 WorkManager，接受维护窗口的延迟。
- 对于紧急通知，使用 FCM 高优先级消息（High Priority），可以唤醒设备并立即送达。
- 对于闹钟类应用，使用 `AlarmManager.setAndAllowWhileIdle()` 或 `setExactAndAllowWhileIdle()`，但受频率限制（每 15 分钟一次）。
- 对于必须立即执行的任务（如支付回调），使用 WorkManager 的 `setExpedited()`（Android 12+），并设置 `OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST` 作为降级策略。

### 四、前台服务合规（Android 12+）
Android 12（API 31）对前台服务进行了严格限制：
1. **必须声明 `android:foregroundServiceType`**：Manifest 中 `<service>` 标签必须包含该属性，常见类型包括 `dataSync`、`location`、`mediaPlayback`、`connectedDevice` 等。
2. **必须在 5 秒内调用 `startForeground()`**：服务启动后如果未及时显示通知，会抛出 `ForegroundServiceStartNotAllowedException`。
3. **部分类型需要运行时权限**：例如 `FOREGROUND_SERVICE_LOCATION` 需要定位权限，`FOREGROUND_SERVICE_CAMERA` 需要相机权限。
4. **后台启动限制**：应用在后台时（用户未交互），启动前台服务受到严格限制。推荐改用 `setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)` 替代前台服务。

### 五、任务链式编排与唯一性
WorkManager 支持通过 `WorkContinuation` 构建复杂的任务 DAG（有向无环图）：
- `beginWith(workA).then(workB).then(workC).enqueue()`：顺序执行。
- `beginWith(listOf(workA, workB)).then(workC).enqueue()`：workA 和 workB 并行执行，完成后执行 workC。
- `enqueueUniqueWork("sync", ExistingWorkPolicy.KEEP, workRequest)`：确保同一标签的任务不会重复入队。

`ExistingWorkPolicy` 的取值：
- `KEEP`：如果已有同名任务正在执行或等待，保留旧任务，忽略新请求。
- `REPLACE`：取消旧任务，用新任务替换。
- `APPEND`：将新任务追加到旧任务的末尾，等旧任务完成后执行。
- `APPEND_OR_REPLACE`：与 `APPEND` 类似，但如果旧任务已失败，则替换它。

## 源码分析

### WorkManagerImpl.enqueueUniqueWork() 冲突处理
```java
@NonNull
@Override
public Operation enqueueUniqueWork(
        @NonNull String uniqueWorkName,
        @NonNull ExistingWorkPolicy existingWorkPolicy,
        @NonNull List<OneTimeWorkRequest> work) {
    return mWorkTaskExecutor.submitOnBackgroundThread(
        new Runnable() {
            @Override
            public void run() {
                // 1. 查询数据库中是否已有同名任务
                WorkSpec existingWorkSpec = mWorkDatabase.workSpecDao()
                    .getWorkSpec(uniqueWorkName);
                // 2. 根据 existingWorkPolicy 决定保留、替换或追加
                if (existingWorkSpec != null) {
                    switch (existingWorkPolicy) {
                        case KEEP:
                            // 忽略新请求
                            return;
                        case REPLACE:
                            // 取消旧任务并删除记录
                            cancelInternalWork(existingWorkSpec.id);
                            break;
                        case APPEND:
                        case APPEND_OR_REPLACE:
                            // 构建任务链
                            break;
                    }
                }
                // 3. 将新任务写入数据库并调度
                enqueue(work);
            }
        }
    );
}
```
- 第 1-3 行：方法接收唯一任务名、冲突策略和任务列表。
- 第 6-8 行：在后台线程中执行数据库查询，检查是否已有同名任务。
- 第 10-22 行：根据 `ExistingWorkPolicy` 决定行为。`KEEP` 直接返回；`REPLACE` 先取消旧任务；`APPEND` 构建任务链。
- 第 24 行：将新任务写入 `WorkDatabase`，然后由 `Scheduler` 负责实际的系统调度。

### GreedyScheduler 与 SystemJobScheduler 的协作
```java
public class GreedyScheduler implements Scheduler {
    @Override
    public void schedule(@NonNull WorkSpec... workSpecs) {
        for (WorkSpec workSpec : workSpecs) {
            if (workSpec.hasConstraints()) {
                // 有约束的任务交给 SystemJobScheduler（JobScheduler）
                mSystemJobScheduler.schedule(workSpec);
            } else {
                // 无约束的任务直接在当前进程内执行
                mRunnableScheduler.schedule(workSpec);
            }
        }
    }
}
```
- `GreedyScheduler` 是 WorkManager 的默认调度器之一，它的策略是“贪婪”地尽快执行任务。
- 如果任务没有约束条件（如不需要网络、不需要充电），它会直接在应用进程内通过线程池执行，减少系统调度开销。
- 如果任务有约束条件，它会委托给 `SystemJobScheduler`，后者将任务映射为系统的 `JobInfo` 并提交给 `JobScheduler`。

### ForegroundProcessor 对 expedited work 的处理
```java
void startForeground(WorkSpec workSpec, WorkerWrapper workerWrapper) {
    // Android 12+ 的 expedited work 可能因配额不足被降级为普通工作
    if (Build.VERSION.SDK_INT >= 31) {
        if (mJobScheduler.getPendingJob(jobId) == null) {
            // 配额已用完，降级为非加急任务
            workerWrapper.setRunInForeground(false);
            return;
        }
    }
    // 正常启动前台服务
    ContextCompat.startForegroundService(mContext, intent);
}
```
- Android 12+ 对每个应用的前台服务启动次数有配额限制（quota）。
- 如果 expedited work 的配额已用完，WorkManager 会将其降级为普通后台任务（`RUN_AS_NON_EXPEDITED_WORK_REQUEST`），而不是崩溃。
- 这解释了为什么 `setExpedited()` 必须配合 `OutOfQuotaPolicy` 使用。

## 最佳实践
1. **可延迟任务一律使用 WorkManager**：除非有明确的实时性要求（如音乐播放、导航定位），否则不要使用 `AlarmManager` 或前台服务。
2. **即时任务优先使用 `setExpedited()`**：Android 12+ 引入了 expedited work，适合需要在几分钟内完成的即时任务（如支付同步、消息发送），避免直接启动前台服务。
3. **记录任务执行日志到本地数据库**：WorkManager 的任务调度受系统状态影响，有时会出现“任务未执行”的投诉。在 `doWork()` 中记录开始时间、结束时间、结果状态，便于排查问题。
4. **在 `doWork()` 中处理幂等性**：由于网络波动或系统重启，WorkManager 可能会重试任务。确保同一任务多次执行不会产生副作用（如重复插入数据库记录）。
5. **使用 `WorkInfo` 观察任务状态**：UI 层可以通过 `WorkManager.getWorkInfoByIdLiveData()` 或 `getWorkInfosForUniqueWorkLiveData()` 观察任务进度，展示加载状态或结果提示。
6. **合理设置约束条件**：不要为了“保险”而添加过多约束（如同时要求充电、Wi-Fi、电量充足），这会大幅降低任务被执行的概率。
7. **避免在 Worker 中持有长生命周期对象**：`Worker` 的实例由 WorkManager 管理，不要在 `doWork()` 中启动新的线程池或持有 `Context` 的强引用，防止内存泄漏。

## 常见坑点
1. **WorkManager 不保证立即执行**：WorkManager 的设计目标是“保证任务最终执行”，而不是“立即执行”。如果业务场景要求秒级响应（如实时聊天消息发送），应考虑 FCM 或前台服务。
2. **未处理 `Result.retry()` 的退避策略**：如果 `doWork()` 返回 `retry()` 但没有配置 `setBackoffCriteria()`，WorkManager 会使用默认的 10 秒指数退避，可能导致重试过于频繁或过于稀疏。
3. **Android 12+ 未声明前台服务类型**：如果 Manifest 中缺少 `android:foregroundServiceType`，启动前台服务时会抛出 `ForegroundServiceStartNotAllowedException`。
4. **后台启动前台服务被系统拒绝**：Android 12+ 限制了应用在后台启动前台服务的能力。如果用户最近没有与应用交互，直接调用 `startForegroundService()` 会崩溃。应改用 expedited work。
5. **Doze 模式下误判任务丢失**：用户投诉“任务没有执行”时，首先要确认设备是否处于 Doze 模式或省电模式。可以通过 `adb shell dumpsys deviceidle` 查看设备状态。
6. **唯一任务名冲突导致新任务被忽略**：使用 `enqueueUniqueWork()` 时，如果 `ExistingWorkPolicy` 设置为 `KEEP`，后续的新请求会被静默忽略。如果业务需要更新任务参数，应使用 `REPLACE` 或 `APPEND`。

## 知识延伸
- **App Startup 库与 WorkManager 的初始化**：`androidx.startup` 库可以统一初始化 WorkManager 的自定义配置（如自定义线程池、日志级别）。通过实现 `Initializer<Configuration>`，可以避免在 `Application.onCreate()` 中手动初始化。
- **WorkManager 与 Hilt 集成**：`androidx.hilt:hilt-work` 提供了 `HiltWorkerFactory`，允许通过构造函数注入的方式创建 `Worker`，无需手动传递 `Context` 和 `WorkerParameters`。
- **长时任务（Long Running Worker）**：WorkManager 2.3+ 支持 `ListenableWorker.setForegroundAsync()`，允许 Worker 在执行过程中升级为前台服务。适用于需要长时间运行但不需要立即启动前台服务的场景（如大文件上传）。
