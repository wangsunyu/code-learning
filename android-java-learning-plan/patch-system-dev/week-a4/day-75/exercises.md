# Day 75 课后练习：线程池与 Executors

## 练习 1：必做 — 自定义线程池配置（50 分）

### 需求

实现一个 `ImageLoader` 类，用于管理图片下载任务的线程池。

1. 使用 `ThreadPoolExecutor` 手动创建线程池，要求：
   - 核心线程数：根据设备 CPU 核心数动态计算（`Runtime.getRuntime().availableProcessors()`）。
   - 最大线程数：核心线程数的 2 倍。
   - 队列：有界队列，容量 20。
   - 线程工厂：自定义线程名前缀 `ImageLoader-`，并设置为后台线程优先级。
   - 拒绝策略：`CallerRunsPolicy`。
2. 提供 `download(String url, DownloadCallback callback)` 方法：
   - 在线程池中执行下载（用 `SystemClock.sleep(300)` 模拟）。
   - 下载完成后通过 `Handler(Looper.getMainLooper())` 回调到主线程。
3. 提供 `shutdown()` 方法：安全关闭线程池。
4. 提供 `getQueueSize()` 方法：返回当前等待队列中的任务数。

### 提示

- `Runtime.getRuntime().availableProcessors()` 可获取 CPU 核心数。
- 回调接口定义：
  ```java
  public interface DownloadCallback {
      void onSuccess(String url, long durationMs);
      void onFailure(String url, Exception e);
  }
  ```
- 下载完成后记录耗时（`System.currentTimeMillis()` 相减）。

### 验收标准

- [ ] 线程池参数符合要求，可通过日志或断点验证。
- [ ] 同时提交 30 个下载任务，活跃线程数不超过最大线程数，队列大小不超过 20。
- [ ] 下载完成后主线程收到回调，UI 正确更新。
- [ ] `shutdown()` 后线程池不再接受新任务，已有任务完成或中断。

---

## 练习 2：必做 — 定时任务管理器（50 分）

### 需求

实现一个 `TaskScheduler` 类，基于 `ScheduledThreadPoolExecutor` 管理应用中的定时任务。

1. 创建单线程的 `ScheduledThreadPoolExecutor`（为什么用单线程？因为定时任务通常需要串行执行避免竞态）。
2. 提供 `scheduleOnce(Runnable task, long delayMs)` 方法：延迟执行一次。
3. 提供 `scheduleInterval(Runnable task, long intervalMs)` 方法：按固定间隔周期性执行。
4. 提供 `cancel(String taskId)` 方法：根据任务 ID 取消对应的定时任务。
5. 提供 `shutdown()` 方法：取消所有任务并关闭线程池。
6. 任务管理：内部使用 `Map<String, ScheduledFuture<?>>` 保存任务 ID 与 `ScheduledFuture` 的映射。

### 提示

- `ScheduledFuture` 是 `Future` 的子接口，支持 `cancel()`。
- 周期性任务的 `cancel(false)` 参数含义：是否中断正在执行的任务。通常传 `false`，让当前周期执行完不再继续。
- 注意线程安全：`Map` 的读写需要同步（可用 `ConcurrentHashMap`）。

### 验收标准

- [ ] `scheduleOnce` 的任务在指定延迟后执行一次。
- [ ] `scheduleInterval` 的任务按固定间隔重复执行。
- [ ] `cancel(taskId)` 后对应任务不再执行。
- [ ] `shutdown()` 后所有任务停止，线程池关闭。
- [ ] 同一 taskId 重复调度时，自动取消旧任务（避免重复注册）。
