# Day 47 习题讲解与评分标准

## 评分维度（练习 1：定时数据同步 Worker）

| 维度 | 权重 | 说明 |
|------|------|------|
| Worker 实现 | 30% | 是否正确继承 Worker，doWork() 返回值是否正确 |
| 约束条件配置 | 20% | Constraints 是否正确设置 |
| 周期性任务注册 | 20% | PeriodicWorkRequest + enqueueUniquePeriodicWork 是否正确 |
| 状态观察 | 20% | 是否使用 LiveData 观察 WorkInfo 状态 |
| 代码规范 | 10% | 命名、结构清晰 |

---

## TodoSyncWorker.java 参考答案

```java
public class TodoSyncWorker extends Worker {

    public TodoSyncWorker(Context context, WorkerParameters params) {
        super(context, params);
    }

    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        
        // 模拟同步操作
        try {
            Thread.sleep(2000);
            Log.d("TodoSyncWorker", "同步完成");
            return Result.success();
        } catch (Exception e) {
            Log.e("TodoSyncWorker", "同步失败", e);
            return Result.retry();
        }
    }
}
```

## MainActivity.java 中注册与观察代码

```java
public class MainActivity extends AppCompatActivity {
    private TextView tvSyncStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvSyncStatus = findViewById(R.id.tv_sync_status);

        // 创建约束条件
        Constraints constraints = new Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build();

        // 创建周期性任务（每15分钟）
        PeriodicWorkRequest syncWork =
            new PeriodicWorkRequest.Builder(TodoSyncWorker.class, 15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build();

        // 注册唯一周期性任务
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "todo_sync",
            ExistingPeriodicWorkPolicy.KEEP,
            syncWork
        );

        // 观察任务状态
        WorkManager.getInstance(this)
            .getWorkInfoByIdLiveData(syncWork.getId())
            .observe(this, workInfo -> {
                if (workInfo != null) {
                    WorkInfo.State state = workInfo.getState();
                    tvSyncStatus.setText("同步状态: " + state.name());
                }
            });
    }
}
```

---

## 常见错误提醒

1. **PeriodicWorkRequest 间隔小于 15 分钟**：系统限制最小间隔为 15 分钟，设置更小值会被自动调整为 15 分钟。
2. **没有使用 enqueueUniquePeriodicWork**：每次启动 Activity 都会创建新任务，导致多个同步任务同时运行。
3. **doWork() 中执行超过 10 分钟的耗时操作**：WorkManager 有执行时间限制，超时会强制停止 Worker。
4. **在主线程中调用 doWork() 的返回值**：doWork() 本身在后台线程执行，但返回 Result 后不要尝试更新 UI。
5. **没有配置约束条件**：任务在无网络时也会执行，可能导致同步失败。
6. **使用 WorkManager 做精确时间调度**：WorkManager 不保证精确时间，尤其设备处于 Doze 模式时会延迟执行。
