# Day 47 课后练习

## 练习 1：定时数据同步 Worker（必做）

为 Day 46 的待办事项应用添加定时同步功能。

### 需求

1. 创建 `TodoSyncWorker`，继承 `Worker`：
   - 在 `doWork()` 中执行同步操作（模拟即可，如打印日志或 Toast）
   - 返回 `Result.success()`
2. 创建约束条件：只在有网络连接时执行
3. 使用 `PeriodicWorkRequest` 每 15 分钟执行一次同步
4. 使用 `enqueueUniquePeriodicWork` 确保只有一个同步任务在运行
5. 在 MainActivity 中观察任务状态，显示当前同步状态（等待中/运行中/已完成）

### 提示

- `PeriodicWorkRequest` 的最小间隔是 15 分钟
- 使用 `WorkManager.getInstance(context).getWorkInfoByIdLiveData()` 观察状态
- 约束条件用 `Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED)`

### 验收标准

- [ ] 应用启动后自动注册定时同步任务
- [ ] 状态显示正确（观察 LiveData 更新）
- [ ] 网络不可用时任务不执行，网络恢复后继续执行
- [ ] 任务只注册一次，不会重复

---

## 练习 2：带输入输出数据的 Worker（选做）

创建一个 `DownloadWorker`：
1. 接收输入参数（URL 和文件名）
2. 模拟下载过程（Thread.sleep + 进度更新）
3. 返回下载结果（成功/失败）和文件路径
4. Activity 中观察进度和结果

---

## 提交方式

截图运行效果（状态显示变化）+ Worker 代码 + Activity 注册代码发送给我。
