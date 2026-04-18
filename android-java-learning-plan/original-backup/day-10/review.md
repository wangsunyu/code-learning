# 第十天作业批改与参考答案

## 评分维度（满分 100）

| 维度 | 权重 | 评分标准 |
|------|------|----------|
| Service 源码链路 | 15% | 方法序列完整（≥8 个），正确标出 `ServiceRecord` 创建点和进程 fork 点。 |
| AIDL IPC 实验 | 15% | `ParcelFileDescriptor` 的跨进程原理解释准确，Binder `dup` 机制描述清晰。 |
| 广播队列分析 | 15% | 能指出有序广播的串行阻塞特性；对 Android 12+ 的 deferral 机制有正确理解。 |
| Provider 启动顺序 | 15% | 实验现象描述准确，结合 `handleBindApplication` 源码解释设计原因。 |
| Binder 死亡通知 | 15% | 对 `BR_DEAD_BINDER`、Binder 线程回调、`RemoteException` 抛出层级的解释正确。 |
| 设计与场景题 | 25% | 前台 Service 策略图清晰合理；ContentProvider 优化方案切实可行；重连客户端代码健壮。 |

---

## 逐题讲解

### 第 1 题：Service 源码链路追踪

**参考答案核心链路：**

1. `ContextImpl.startService(Intent)`
2. `ActivityManagerService.startService()` —— Binder 进入 system_server
3. `ActiveServices.startServiceLocked()` —— **创建或获取 `ServiceRecord`**
4. `ActiveServices.startServiceInnerLocked()`
5. `ActiveServices.bringUpServiceLocked()` —— 判断进程是否存在
6. `ActivityManagerService.startProcessLocked()` —— **目标进程不存在时 fork 新进程**
7. 新进程 attach 后，`ActivityThread.handleBindApplication()`
8. `ActivityThread.handleCreateService()` —— 反射创建 Service，调用 `onCreate()`
9. `ActivityThread.handleServiceArgs()` —— 调用 `onStartCommand()`

**核心思路分析：**
- `ServiceRecord` 在 `startServiceLocked()` 中被创建（如果不存在）或从已有记录中获取。它是 AMS 中 Service 状态的核心数据结构。
- 如果目标进程不存在，`bringUpServiceLocked()` 会调用 `AMS.startProcessLocked()` 触发 Zygote fork。Service 的启动会被暂存到 `mPendingServices` 列表中，等待进程 attach 后继续。

**常见错误：**
- 遗漏 `startServiceInnerLocked()` 这一层，直接从 `startServiceLocked` 跳到 `bringUpServiceLocked`。
- 混淆 `ServiceRecord` 与 `ProcessRecord` 的作用，前者描述 Service 本身，后者描述运行 Service 的进程。

---

### 第 2 题：AIDL 绑定服务与 IPC 观察

**参考答案：**

`ParcelFileDescriptor` 实现了 `Parcelable` 接口，其跨进程传递的核心在于 `Parcel.writeFileDescriptor()` 和 `Parcel.readFileDescriptor()`。当 `ParcelFileDescriptor` 被写入 Parcel 时，Binder 驱动会在内核层调用 `dup()` 复制文件描述符，使得接收方进程获得一个指向同一文件的新文件描述符。而原始的 `FileDescriptor` 没有实现 `Parcelable`，Binder 驱动不知道如何对其进行序列化和复制，因此无法直接跨进程传递。

Binder 驱动的关键操作是：在发送端将文件描述符的底层 inode 信息打包到 Binder 事务中；在接收端根据该信息创建新的 fd，并将其映射到接收进程的 fd 表中。

**核心思路分析：**
- 文件描述符是进程局部的资源，跨进程传递必须经过内核的 `dup` 或类似机制。
- `ParcelFileDescriptor` 封装了与 Binder 驱动交互的细节，是 Android 官方推荐的跨进程文件共享方式。

**常见错误：**
- 认为 `ParcelFileDescriptor` 传递的是文件内容，实际上传递的是文件描述符的引用。
- 混淆 `FileDescriptor` 与 `ParcelFileDescriptor` 的继承关系，认为前者也能被 Parcel 自动处理。

---

### 第 3 题：广播队列阻塞实验

**参考答案：**

有序广播在 `BroadcastQueue` 中是串行处理的。如果第一个接收者（无论是静态还是动态）在 `onReceive()` 中休眠 2 秒，后续接收者必须等待它处理完成后才能收到广播。因此，**处理缓慢的接收者会阻塞整个有序广播队列**。

在 Android 12+ 上，动态注册接收者可能会受到 `BROADCAST_OPTION_DEFERRAL` 的影响。系统为了优化后台电池性能，可能会将某些广播（尤其是发送给大量接收者的普通广播）延迟或批量处理。但有序广播由于其串行语义，通常不会被 deferral 机制延迟，仍然按照优先级顺序逐个传递。

**核心思路分析：**
- 普通广播走 `mParallelBroadcasts` 队列，可以并行分发；有序广播走 `mOrderedBroadcasts` 队列，必须串行等待。
- Android 12 的广播延迟机制主要针对后台应用的大量并行广播接收场景。

**常见错误：**
- 认为动态注册接收者一定比静态注册快，实际上在有序广播中两者都会阻塞队列。
- 混淆 `BROADCAST_OPTION_DEFERRAL` 与有序广播的关系，错误地认为有序广播也会被延迟。

---

### 第 4 题：ContentProvider 启动顺序验证

**参考答案：**

日志顺序必然是：`ContentProvider.onCreate()` → `Application.onCreate()` → `Activity.onCreate()`。

在 `ActivityThread.handleBindApplication()` 中：

```java
installContentProviders(app, data.providers); // 先安装 Provider
mInstrumentation.callApplicationOnCreate(app); // 再调用 Application.onCreate
```

这种设计的架构原因是：ContentProvider 是跨进程数据共享的入口，外部应用可能在应用进程刚刚启动时就发起查询请求。如果 Provider 等到 `Application.onCreate()` 之后才初始化，那么在此期间到达的跨进程查询将无法得到响应，甚至可能导致调用方 ANR。因此，框架将 Provider 的初始化提前到最前面，确保应用进程一旦被发布到 AMS，就能立即对外提供服务。

**对冷启动的影响：**
- ContentProvider 的 `onCreate()` 直接阻塞了 `Application.onCreate()` 和首个 Activity 的启动。
- 如果 Provider 初始化耗时（如执行数据库升级、加载大量数据），会显著拖慢应用的冷启动时间。

**常见错误：**
- 认为 `Application.onCreate()` 是最先执行的，忽略了 Provider 的提前初始化。
- 没有解释清楚"外部进程可能立即查询"这一架构原因。

---

### 第 5 题：Binder 死亡通知机制

**参考答案：**

当客户端调用 `IBinder.linkToDeath(DeathRecipient recipient, int flags)` 时，Binder 驱动会记录该客户端对服务端 Binder 引用的死亡监听请求（`BC_REQUEST_DEATH_NOTIFICATION`）。当服务端进程崩溃或被杀死时，Binder 驱动检测到该进程的所有 Binder 对象失效，于是向所有注册了死亡通知的客户端发送 `BR_DEAD_BINDER` 事件。

客户端的 Binder 线程池中的某个线程读取到 `BR_DEAD_BINDER` 后，会调用 `DeathRecipient.binderDied()`。此后，如果客户端再次尝试通过该 Binder 代理调用远程方法，Binder 驱动会发现底层引用已失效，在 `BinderProxy.transact()` 中返回错误码，最终在 Java 层被包装为 `DeadObjectException`（`RemoteException` 的子类）抛出。

**核心思路分析：**
- 死亡通知是 Binder 驱动提供的内核级能力，不依赖于服务端的主动通知。
- `DeadObjectException` 是在 JNI 层的 `android_os_BinderProxy_transact()` 中根据驱动返回的错误码生成的。

**常见错误：**
- 认为 `binderDied()` 是由服务端主动发送的，实际上完全由 Binder 驱动在服务端死亡后通知。
- 混淆 `RemoteException` 与 `DeadObjectException` 的抛出时机，认为所有 `RemoteException` 都意味着进程死亡。

---

### 第 6 题：前台 Service 的启动策略

**参考答案设计：**

**Service 状态转换：**
- `IDLE` → `PLAYING`：用户点击播放，调用 `startForegroundService()` → `onCreate()` → `startForeground(notification)` → `onStartCommand()` 开始播放。
- `PLAYING` → `PAUSED`：用户点击暂停，暂停播放，启动一个 5 分钟的 `Handler` 延迟任务。
- `PAUSED` → `IDLE`：5 分钟内未恢复，延迟任务触发 `stopSelf()`，Service 停止，通知移除。
- `PAUSED` → `PLAYING`：5 分钟内用户恢复播放，取消延迟任务，继续播放。
- 进程死亡 → 恢复：在 `onDestroy()` 或系统回收前，将当前播放进度、播放列表、播放状态持久化到 `DataStore` 或 `MMKV`。用户切回应用时，`MainActivity.onCreate()` 读取持久化状态，如果之前是播放中，重新启动 Service 并恢复进度。

**关键操作位置：**
- `onStartCommand()`：解析 Intent action，处理播放/暂停/停止指令。
- `onDestroy()`：保存状态、释放 MediaPlayer、移除通知。
- `Activity.onCreate()` / `Application.onCreate()`：检查并恢复之前的播放状态。

**常见错误：**
- 在暂停后没有启动延迟停止机制，导致 Service 永久挂在前台浪费资源。
- 进程死亡后没有持久化状态，用户切回时播放进度丢失。
- 错误地在 `onPause()` 中停止前台 Service，导致用户切换应用时音乐中断。

---

### 第 7 题：ContentProvider 的跨进程查询优化

**参考答案优化方案：**

**查询端优化：**
- 第三方应用应避免在主线程直接调用 `query()`，改用 `CursorLoader` 或协程/线程池异步查询。
- 减少查询的列数，只请求实际需要的字段，避免 `SELECT *`。

**提供端优化：**
- 在 Provider 内部使用分页查询（`LIMIT` / `OFFSET`），或要求调用方在 URI 中传入分页参数。
- 对高频查询的字段建立索引（如拍摄时间、文件路径），避免全表扫描。
- 使用 `CursorWindow` 的批量返回机制，避免一次性加载过多数据到内存。

**协议设计优化：**
- 对于大量图片元数据，考虑提供批量查询接口（如通过自定义 URI path segment 支持一次性返回 JSON 或 ParcelFileDescriptor 指向的序列化文件）。
- 引入内容观察者（`ContentObserver`）机制，让第三方应用订阅数据变化，而不是频繁轮询查询。

**常见错误：**
- 只从单一角度优化（如只建索引），忽略了查询端在主线程调用的问题。
- 建议通过 Binder 直接传递大量 Bitmap 数据，忽略了 `TransactionTooLargeException` 风险。

---

### 第 8 题：带重连机制的 AIDL 客户端

**参考答案代码骨架：**

```java
public class RebindableServiceClient {
    private static final int MAX_RETRY = 5;
    private static final long RETRY_DELAY_MS = 3000;

    private final Context context;
    private final Intent serviceIntent;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private IBinder serviceBinder;
    private IRemoteService service;
    private IServiceCallback callback;
    private int retryCount = 0;

    private final ServiceConnection connection = new ServiceConnection() {
        @Override public void onServiceConnected(ComponentName name, IBinder binder) {
            serviceBinder = binder;
            retryCount = 0;
            try {
                service = IRemoteService.Stub.asInterface(binder);
                if (callback != null) service.setCallback(callback);
                binder.linkToDeath(deathRecipient, 0);
            } catch (RemoteException e) {
                e.printStackTrace();
            }
        }
        @Override public void onServiceDisconnected(ComponentName name) {
            service = null;
            serviceBinder = null;
        }
    };

    private final IBinder.DeathRecipient deathRecipient = () -> {
        serviceBinder = null;
        service = null;
        scheduleReconnect();
    };

    public void bind() {
        context.bindService(serviceIntent, connection, Context.BIND_AUTO_CREATE);
    }

    public void unbind() {
        handler.removeCallbacksAndMessages(null);
        if (serviceBinder != null) {
            try {
                serviceBinder.unlinkToDeath(deathRecipient, 0);
            } catch (RemoteException ignored) {}
        }
        context.unbindService(connection);
        serviceBinder = null;
        service = null;
    }

    public void setServiceCallback(IServiceCallback cb) {
        this.callback = cb;
        if (service != null) {
            try { service.setCallback(cb); } catch (RemoteException e) { e.printStackTrace(); }
        }
    }

    private void scheduleReconnect() {
        if (retryCount >= MAX_RETRY) return;
        retryCount++;
        handler.postDelayed(this::bind, RETRY_DELAY_MS);
    }
}
```

**核心思路分析：**
- `linkToDeath()` 监听服务端进程死亡，`binderDied()` 在 Binder 线程回调，需通过 Handler 切到主线程执行重连。
- `unbind()` 时必须同时清理 `DeathRecipient`、移除 Handler 延迟任务、解绑 ServiceConnection，防止内存泄漏。

**常见错误：**
- 在 `binderDied()` 中直接调用 `bindService()`，而没有通过 Handler 延迟，可能导致立即重连时服务端尚未完全清理。
- 忘记在 `unbind()` 中调用 `unlinkToDeath()`，导致 `DeathRecipient` 泄漏。
- 重试次数没有上限，导致无限重连循环。
