# 第十天 课后练习

## 1. Service 源码链路追踪

打开 AOSP 中的 `ActiveServices.java`，追踪 `startServiceLocked()` 在目标进程尚未运行时的完整调用链。请列出从客户端 `Context.startService()` 到服务端 `ActivityThread.handleCreateService()` 的精确方法调用序列（至少 8 个关键方法），并标出 `ServiceRecord` 是在哪一步被创建或获取的、目标进程是在哪一步被 fork 出来的。

## 2. AIDL 绑定服务与 IPC 观察

创建一个 AIDL 接口 `IRemoteFileService`，其中包含一个方法 `ParcelFileDescriptor openFile(String path)`。在独立进程的服务中实现该接口。编写客户端代码绑定该服务并调用 `openFile()`。使用 `adb shell dumpsys binder_calls` 或 `strace` 观察 Binder 事务。请解释：为什么 `ParcelFileDescriptor` 可以跨进程传递，而原始的 `FileDescriptor` 不能直接传递？Binder 驱动在背后做了什么？

## 3. 广播队列阻塞实验

注册一个 Manifest 静态接收者和一个动态注册接收者，两者监听同一个自定义 action。发送一个有序广播，在每个接收者的 `onReceive()` 中休眠 2 秒。使用 `adb shell dumpsys activity broadcasts` 查看 `BroadcastQueue` 的状态。请回答：哪个接收者阻塞了后续广播？在 Android 12+ 上，动态注册的接收者是否会受到 `BROADCAST_OPTION_DEFERRAL` 的影响？

## 4. ContentProvider 启动顺序验证

在你的应用中创建一个自定义 `ContentProvider`，并在以下三个位置打印日志时间戳：`ContentProvider.onCreate()`、`Application.onCreate()`、`Activity.onCreate()`。运行应用并观察日志顺序。请结合 `ActivityThread.handleBindApplication()` 的源码，解释为什么 ContentProvider 的初始化必须在 Application 之前完成，以及这种设计对应用冷启动有何影响。

## 5. Binder 死亡通知机制源码阅读

打开 AOSP 中的 `IBinder.java` 和 `Binder.java`，阅读 `linkToDeath()` 与 `DeathRecipient` 的实现。请用 300 字左右的篇幅，解释：当服务端进程死亡时，Binder 驱动是如何通知客户端进程的？客户端的 `RemoteException`（如 `DeadObjectException`）是在哪一层被抛出的？

## 6. 设计分析题：前台 Service 的启动策略

假设你正在开发一个音乐播放器应用，需要在后台持续播放音乐。请设计一个 Service 启动/停止策略，满足以下要求：
- 用户点击播放按钮时，Service 以前台模式启动，并显示播放控制通知；
- 用户点击暂停后，如果 5 分钟内没有恢复播放，Service 自动停止并移除通知；
- 应用进程被系统杀死后，用户从最近任务列表切回时，能够恢复之前的播放状态（而非从头开始）；
- 请画出 Service 状态转换图，并说明在哪些生命周期回调或广播中执行哪些操作。

## 7. 场景思考题：ContentProvider 的跨进程查询优化

你的应用提供了一个 ContentProvider，用于向第三方应用共享大量图片的元数据（如路径、尺寸、拍摄时间）。第三方应用使用 `ContentResolver.query()` 批量读取。近期你发现部分第三方应用在查询时频繁 ANR。请分析可能的原因，并给出至少三种优化方案，分别从查询端、提供端、协议设计三个角度进行优化。

## 8. 编码题：带重连机制的 AIDL 客户端

编写一个 AIDL 客户端封装类 `RebindableServiceClient`，要求：
- 封装 `bindService()` 和 `unbindService()` 逻辑；
- 当服务端进程意外死亡时，自动重新绑定（延迟 3 秒后重试，最多重试 5 次）；
- 提供 `setServiceCallback(IServiceCallback callback)` 方法，将回调注册到服务端；
- 在 `onDestroy()` 中正确清理 Binder DeathRecipient 和 Handler 延迟任务。
