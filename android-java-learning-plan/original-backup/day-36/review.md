# 第三十六天 作业批改标准

## 评分维度

| 维度 | 权重 | 说明 |
|------|------|------|
| AIDL 源码理解 | 20% | 对 `Stub`、`Proxy`、`onTransact` 的分析是否准确 |
| 手写 Binder 实现 | 20% | 是否能不借助 AIDL 完成跨进程通信，代码是否完整 |
| Binder 驱动原理 | 15% | 对 mmap、一次拷贝、缓冲区限制的解释是否到位 |
| Messenger vs AIDL 选型 | 15% | 选型理由是否充分，是否指出 Messenger 的边界 |
| 死亡通知与重连 | 15% | `DeathRecipient` 注册和重连逻辑是否正确 |
| 线程安全分析 | 15% | 并发问题分析是否深入，锁方案比较是否合理 |

## 参考答案

### 练习 1
1. `queryLocalInterface(DESCRIPTOR)` 返回非空意味着该 `IBinder` 是本地对象（同一进程）。如果 Client 和 Server 在同一进程，直接返回本地对象；如果跨进程，返回 `Proxy`。
2. `enforceInterface(DESCRIPTOR)` 用于校验 `Parcel` 中的接口描述符是否匹配。如果 AIDL 版本不一致（如新增方法但旧客户端未更新），通常不会在这里直接崩溃，因为 `DESCRIPTOR` 字符串不变。但如果修改了方法签名或参数顺序，`onTransact` 中读取 `Parcel` 时会因顺序不匹配导致数据解析错误，可能抛出 `BadParcelableException` 或产生逻辑错误。
3. `Proxy.addBook` 内部：
   - 创建 `_data` 和 `_reply` 两个 `Parcel`；
   - `_data.writeInterfaceToken(DESCRIPTOR)` 写入接口标识；
   - 调用 `book.writeToParcel(_data, 0)` 将 `Book` 对象序列化到 `_data`；
   - 调用 `mRemote.transact(Stub.TRANSACTION_addBook, _data, _reply, 0)` 发送到服务端；
   - 服务端 `onTransact` 从 `_data` 中反序列化出 `Book`，调用本地实现；
   - 服务端将结果（异常或成功）写回 `_reply`；
   - `transact` 返回后，客户端从 `_reply` 读取结果。

### 练习 2
手写简化版 Binder 核心在于：
- `IBookManager` 继承 `IInterface`，声明 `DESCRIPTOR`。
- `Stub` 继承 `Binder` 并实现 `IBookManager`：
  - `asInterface` 判断同进程/跨进程；
  - `onTransact` 根据 `code` 分发到 `addBook` 或 `getBookList`。
- `Proxy` 实现 `IBookManager`，每个方法内部构造 `Parcel`，调用 `transact`。

关键代码片段（Stub）：
```java
public abstract class Stub extends Binder implements IBookManager {
    public static IBookManager asInterface(IBinder obj) {
        if (obj == null) return null;
        IInterface iin = obj.queryLocalInterface(DESCRIPTOR);
        if (iin instanceof IBookManager) return (IBookManager) iin;
        return new Proxy(obj);
    }

    @Override
    public boolean onTransact(int code, Parcel data, Parcel reply, int flags) throws RemoteException {
        switch (code) {
            case TRANSACTION_addBook:
                data.enforceInterface(DESCRIPTOR);
                Book book = Book.CREATOR.createFromParcel(data);
                addBook(book);
                reply.writeNoException();
                return true;
            case TRANSACTION_getBookList:
                data.enforceInterface(DESCRIPTOR);
                List<Book> list = getBookList();
                reply.writeNoException();
                reply.writeTypedList(list);
                return true;
        }
        return super.onTransact(code, data, reply, flags);
    }
}
```

### 练习 3
1. Binder 驱动在内核空间维护了一块共享缓冲区。Client 通过 `ioctl` 将数据拷贝到内核缓冲区后，Server 进程通过 `mmap` 将该内核缓冲区映射到自己的用户空间，直接读取。因此数据只发生了一次从 Client 用户空间到内核空间的拷贝。
2. 共享缓冲区大小通常为 1MB（部分设备为 1MB - 8KB）。如果超过限制，会抛出 `TransactionTooLargeException`。
3. 5MB Bitmap 远超 Binder 缓冲区限制。替代方案：
   - 将 Bitmap 保存到文件，通过 IPC 传递文件路径；
   - 使用 `MemoryFile` / `Ashmem`（匿名共享内存）传递文件描述符；
   - 如果双方在同一设备，使用 `ContentProvider` 的 URI 共享。

### 练习 4
| 需求 | 推荐方案 | 理由 |
|------|----------|------|
| 播放控制 | Messenger | 单向指令，无需返回值，简单可靠 |
| 进度同步 | Messenger / Broadcast | Service 向 Activity 发消息，单向通知 |
| 歌曲信息查询 | AIDL | 需要同步返回值（歌曲对象），Messenger 无法直接返回复杂对象 |
| 歌词下载 | Messenger | 异步任务，下载完成后通过 Messenger 回传结果 |

不适合 Messenger 的场景：需要同步返回值、高并发调用、复杂对象传递。因为 Messenger 基于消息队列，调用是异步的，且底层只有一个 Handler 线程处理消息。

### 练习 5
```java
private final IBinder.DeathRecipient deathRecipient = new IBinder.DeathRecipient() {
    @Override
    public void binderDied() {
        calculator = null;
        attemptReconnect(3);
    }
};

private void attemptReconnect(int retriesLeft) {
    if (retriesLeft <= 0) {
        runOnUiThread(() -> Toast.makeText(this, "服务连接失败", Toast.LENGTH_LONG).show());
        return;
    }
    new Handler(Looper.getMainLooper()).postDelayed(() -> {
        Intent intent = new Intent(this, CalculatorService.class);
        if (!bindService(intent, connection, Context.BIND_AUTO_CREATE)) {
            attemptReconnect(retriesLeft - 1);
        }
    }, 2000);
}
```

### 练习 6
1. 并发问题示例：
   - 时刻 T1：线程 A 读取 `from` 余额为 100；
   - 时刻 T2：线程 B 读取 `from` 余额为 100；
   - 时刻 T3：线程 A 扣减 50，写入 50；
   - 时刻 T4：线程 B 扣减 60，写入 40；
   - 结果：`from` 余额为 40，但两次转账共扣了 110，实际余额应为 -10（或第二次转账应失败）。这就是典型的“检查再执行（Check-Then-Act）”竞态条件。

2. 线程安全方案比较：
   - `synchronized` 块：实现简单，但粒度粗，所有读写操作串行，并发性能低。
   - `ReentrantReadWriteLock`：读操作并发，写操作独占。适合读多写少的场景，但实现复杂，容易死锁。
   - `ConcurrentHashMap`：内部使用分段锁/CAS，读写并发性能高。但单个 `put` 操作本身原子，无法保证“读取-计算-写入”整个转账流程的原子性。需要配合 `compute` 方法或额外的锁。

推荐方案：如果转账逻辑复杂（涉及多个账户的余额校验和更新），使用 `ReentrantReadWriteLock` 或数据库事务；如果只是简单的余额增减，`ConcurrentHashMap.compute` 足够。

### 练习 7
1. `Parcel` 是一个扁平化的二进制数据容器，内部维护一个可增长的缓冲区。它适合 Binder IPC 是因为：
   - 数据格式紧凑，序列化/反序列化速度快；
   - 支持跨进程传递文件描述符（FD）；
   - 可以直接映射到 Binder 驱动的内核缓冲区。
2. 如果 `writeToParcel` 和 `createFromParcel` 的字段顺序不一致，会导致反序列化时读取到错误的数据。例如先写 `name` 后写 `age`，但读取时先读 `age`，会导致类型错乱或 `BadParcelableException`。
3. `Parcelable` 相比 `Serializable` 的优势：
   - `Serializable` 使用 Java 反射进行序列化，产生大量临时对象，速度较慢；
   - `Parcelable` 由开发者手动实现读写逻辑，避免了反射开销，序列化和反序列化速度通常快 10 倍以上；
   - `Parcelable` 生成的字节流更紧凑，减少 Binder 传输的数据量。

## 常见错误提醒

1. **混淆 AIDL 生成的类**：ProGuard 将 `IBookManager` 或 `Book` 类名混淆后，跨进程反序列化时找不到类，抛出 `ClassNotFoundException`。
2. **忘记在 `Service` 中声明 `android:process`**：如果 Client 和 Server 在同一进程，`Binder` 不会走 IPC 流程，无法验证跨进程代码的正确性。
3. **在 `onTransact` 中直接操作 UI**：`onTransact` 运行在线程池中，直接更新 UI 会抛出 `CalledFromWrongThreadException`。
4. **`Messenger` 的 `Handler` 使用默认构造**：默认 `Handler` 绑定创建它的线程的 `Looper`。如果在子线程创建 `Messenger`，`handleMessage` 会在子线程执行。
5. **Binder 事务中传递大对象**：在 AIDL 方法中直接传递 `Bitmap` 或超大 `List`，导致 `TransactionTooLargeException` 崩溃。
