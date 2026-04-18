# Day 47：WorkManager 后台任务

## 学习目标

1. 理解 WorkManager 的作用和适用场景。
2. 掌握 OneTimeWorkRequest 和 PeriodicWorkRequest 的用法。
3. 了解 WorkManager 的约束条件（Constraints）和输入输出数据传递。

## 前置知识

- Day 19：Service 基础
- Day 43-46：ViewModel、LiveData、Room、Repository

---

## 1. 什么是 WorkManager

WorkManager 是 Jetpack 提供的后台任务调度库，它的特点是：
- **保证任务执行**：即使应用退出或设备重启，任务仍会被执行
- **支持约束条件**：只在满足特定条件时执行（如网络可用、电量充足）
- **兼容性强**：自动适配不同 Android 版本（API 14+）

### 适用场景

- 同步数据到服务器（如笔记同步、图片上传）
- 定期清理缓存
- 下载更新包

### 不适用场景

- 需要立即执行的任务（用 Thread/Handler）
- 需要在精确时间执行的任务（用 AlarmManager）
- 长时间运行的前台任务（用 Foreground Service）

### 与 iOS / 前端的对比

| 特性 | Android WorkManager | iOS | 前端/JS |
|------|---------------------|-----|---------|
| 后台任务调度 | WorkManager | BackgroundTasks.framework | Web Workers / Service Workers |
| 保证执行 | 是（系统级） | 是（系统级） | 否（浏览器限制） |
| 约束条件 | 网络、电量、存储 | 网络、电量、充电状态 | 无 |
| 周期性 | PeriodicWorkRequest | BGTaskScheduler | setInterval（不可靠） |

iOS 的 `BGProcessingTaskRequest` 和 WorkManager 的 `PeriodicWorkRequest` 类似，都是系统根据资源情况择机执行，不保证精确时间。

---

## 2. 添加依赖

```gradle
dependencies {
    implementation 'androidx.work:work-runtime:2.9.0'
}
```

---

## 3. 基本用法

### 3.1 定义 Worker

Worker 是执行实际任务的类，继承 `Worker` 并重写 `doWork()` 方法：

```java
// SyncWorker.java
import android.content.Context;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

public class SyncWorker extends Worker {

    public SyncWorker(Context context, WorkerParameters params) {
        super(context, params);
    }

    @Override
    public Result doWork() {
        // 在这里执行后台任务
        // 例如：同步笔记到服务器
        
        Context context = getApplicationContext();
        
        // 模拟同步操作
        try {
            Thread.sleep(3000); // 模拟网络请求
            
            // 任务成功
            return Result.success();
        } catch (Exception e) {
            // 任务失败，系统会根据重试策略重试
            return Result.retry();
        }
    }
}
```

**关键点**：
- `doWork()` 在后台线程执行，无需手动切换线程
- 返回 `Result.success()` 表示任务成功
- 返回 `Result.failure()` 表示任务失败，不再重试
- 返回 `Result.retry()` 表示任务失败，按重试策略重试

### 3.2 触发一次性任务

```java
// 创建一次性任务请求
OneTimeWorkRequest syncWorkRequest = 
    new OneTimeWorkRequest.Builder(SyncWorker.class)
        .build();

// 将任务加入队列
WorkManager.getInstance(context).enqueue(syncWorkRequest);
```

### 3.3 触发周期性任务

```java
// 每 15 分钟执行一次（最小间隔为 15 分钟）
PeriodicWorkRequest syncPeriodicWork =
    new PeriodicWorkRequest.Builder(SyncWorker.class, 15, TimeUnit.MINUTES)
        .build();

WorkManager.getInstance(context).enqueue(syncPeriodicWork);
```

### 3.4 添加约束条件

```java
Constraints constraints = new Constraints.Builder()
    .setRequiredNetworkType(NetworkType.CONNECTED)  // 需要网络连接
    .setRequiresBatteryNotLow(true)                  // 电量不能过低
    .setRequiresStorageNotLow(true)                  // 存储空间不能过低
    .build();

OneTimeWorkRequest syncWorkRequest =
    new OneTimeWorkRequest.Builder(SyncWorker.class)
        .setConstraints(constraints)
        .build();
```

### 3.5 传递输入数据

```java
// 创建输入数据
Data inputData = new Data.Builder()
    .putString("user_id", "12345")
    .putInt("sync_type", 1)
    .build();

OneTimeWorkRequest syncWorkRequest =
    new OneTimeWorkRequest.Builder(SyncWorker.class)
        .setInputData(inputData)
        .build();
```

在 Worker 中获取输入数据：

```java
@Override
public Result doWork() {
    String userId = getInputData().getString("user_id");
    int syncType = getInputData().getInt("sync_type", 0);
    
    // 使用输入数据执行任务...
    
    // 返回输出数据
    Data outputData = new Data.Builder()
        .putInt("synced_count", 10)
        .build();
    
    return Result.success(outputData);
}
```

---

## 4. 观察任务状态

WorkManager 支持通过 LiveData 观察任务执行状态：

```java
WorkManager workManager = WorkManager.getInstance(context);

// 观察特定任务的状态
workManager.getWorkInfoByIdLiveData(syncWorkRequest.getId())
    .observe(this, workInfo -> {
        if (workInfo != null) {
            WorkInfo.State state = workInfo.getState();
            
            switch (state) {
                case ENQUEUED:
                    // 任务已入队，等待执行
                    break;
                case RUNNING:
                    // 任务正在执行
                    break;
                case SUCCEEDED:
                    // 任务成功完成
                    int syncedCount = workInfo.getOutputData().getInt("synced_count", 0);
                    break;
                case FAILED:
                    // 任务失败
                    break;
            }
        }
    });
```

---

## 5. 完整示例：定时同步笔记

结合 Day 46 的待办事项应用，添加定时同步功能：

```java
// NoteSyncWorker.java
public class NoteSyncWorker extends Worker {
    
    public NoteSyncWorker(Context context, WorkerParameters params) {
        super(context, params);
    }

    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        AppDatabase db = AppDatabase.getInstance(context);
        
        // 获取所有未同步的待办事项
        List<Todo> unsyncedTodos = db.todoDao().getUnsyncedTodos();
        
        // 模拟同步到服务器
        for (Todo todo : unsyncedTodos) {
            try {
                // 模拟网络请求
                Thread.sleep(500);
                todo.synced = true;
                db.todoDao().update(todo);
            } catch (Exception e) {
                return Result.retry();
            }
        }
        
        return Result.success();
    }
}
```

在 Application 中启动周期性同步：

```java
public class MyApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        
        Constraints constraints = new Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build();
        
        PeriodicWorkRequest syncWork =
            new PeriodicWorkRequest.Builder(NoteSyncWorker.class, 1, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build();
        
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "note_sync",
            ExistingPeriodicWorkPolicy.KEEP,
            syncWork
        );
    }
}
```

---

## 6. 常见坑点

1. **PeriodicWorkRequest 的最小间隔是 15 分钟**：系统限制，无法设置更短的间隔。
2. **doWork() 中不能执行超过 10 分钟的耗时操作**：WorkManager 有执行时间限制，超时会强制停止。
3. **返回 Result.retry() 但没有设置重试策略**：默认使用指数退避策略，可通过 `setBackoffCriteria()` 自定义。
4. **在 doWork() 中直接操作 UI**：Worker 在后台线程执行，不能更新 UI。
5. **以为 WorkManager 会在精确时间执行**：WorkManager 是择机执行，不保证精确时间，尤其设备处于 Doze 模式时。

---

## 今日作业

见 `exercises.md`。
