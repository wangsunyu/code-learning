# 第三十六天 课后练习

## 练习 1：源码阅读题 — AIDL 自动生成源码解析
假设你定义了以下 AIDL 接口：
```aidl
package com.example.day36;
interface IBookManager {
    void addBook(in Book book);
    List<Book> getBookList();
}
```
编译后会生成 `IBookManager.java`。请阅读该自动生成文件，回答以下问题：
1. `Stub.asInterface(IBinder obj)` 中，`queryLocalInterface(DESCRIPTOR)` 返回非空意味着什么？什么情况下会返回 `Proxy`，什么情况下会直接返回本地对象？
2. `Stub.onTransact` 方法中的 `data.enforceInterface(DESCRIPTOR)` 起什么作用？如果客户端和服务端的 AIDL 版本不一致（如某一方新增了方法），这里会发生什么？
3. `Proxy.addBook(Book book)` 方法内部是如何将 `Book` 对象序列化并发送到服务端的？请描述 `Parcel` 的写入、`_data` 和 `_reply` 的流转过程。

## 练习 2：编码题 — 手写简化版 Binder 通信
不借助 AIDL 编译器，纯手写一个跨进程通信的 Demo。要求：
1. 定义一个 `IBookManager` 接口（继承 `IInterface`），包含 `addBook` 和 `getBookList` 方法；
2. 手写 `Stub` 类（继承 `Binder`）和 `Proxy` 类；
3. 在 `Service` 中返回 `Stub` 的实例，在 `Activity` 中绑定服务并通过 `Proxy` 调用方法；
4. 验证跨进程通信是否正常工作（Service 配置 `android:process=":remote"`）。
请提供完整的 Java 或 Kotlin 代码。

## 练习 3：源码阅读题 — Binder 驱动与内存拷贝
阅读 Android 官方文档或 AOSP `drivers/android/binder.c` 中的 `binder_transaction` 函数（或相关博客/书籍），回答：
1. Binder IPC 为什么只需要一次数据拷贝？请描述 `mmap` 在 Client 和 Server 进程中的作用。
2. Binder 驱动的共享缓冲区大小通常是多少？如果一次 `transact` 传递的数据量超过该限制，会发生什么异常？
3. 为什么传递大图片（如 5MB Bitmap）通过 Binder 容易导致崩溃？请给出更安全的替代方案。

## 练习 4：设计分析题 — Messenger vs AIDL 选型
你正在设计一个音乐播放器 App，需要实现以下跨进程通信需求：
1. **播放控制**：Activity 向 Service 发送播放/暂停/下一首指令；
2. **进度同步**：Service 每秒钟向 Activity 广播当前播放进度；
3. **歌曲信息查询**：Activity 需要获取 Service 中当前播放歌曲的标题、歌手、专辑封面；
4. **歌词下载**：Service 需要异步下载歌词，下载完成后通知 Activity 更新 UI。
请为以上 4 个需求分别选择 Messenger 或 AIDL（或两者结合），并说明选型理由。同时指出哪些需求不适合用 Messenger，为什么？

## 练习 5：编码题 — Binder 死亡通知与重连
在练习 2 的基础上，为客户端增加以下功能：
1. 注册 `IBinder.DeathRecipient`，当服务端进程意外被杀时，客户端收到通知并打印日志；
2. 收到死亡通知后，客户端自动尝试重新绑定服务（最多重试 3 次，每次间隔 2 秒）；
3. 如果 3 次重试均失败，向用户显示 Toast 提示“服务连接失败”。
请提供客户端 `Activity` 的关键代码片段。

## 练习 6：场景思考题 — Binder 线程安全
你的 AIDL 服务端暴露了一个方法 `void transferMoney(String from, String to, double amount)`，该方法内部会修改一个共享的 `HashMap<String, Double>` 余额表。由于 Binder 服务端使用线程池处理并发请求，可能会同时收到多个转账请求。请分析：
1. 如果不加锁，会出现什么并发问题？请举一个具体的时序例子；
2. 在服务端应该如何保证线程安全？是使用 `synchronized` 块、`ReentrantReadWriteLock`，还是将 `HashMap` 替换为 `ConcurrentHashMap`？请比较三种方案的优缺点。

## 练习 7：源码阅读题 — `Parcel` 与 `Parcelable`
阅读 `android.os.Parcel` 和 `android.os.Parcelable` 的源码或文档，回答：
1. `Parcel` 的数据结构是怎样的？为什么它适合作为 Binder 跨进程通信的数据容器？
2. `Parcelable` 的 `writeToParcel` 和 `createFromParcel` 必须保持字段读写顺序一致，如果顺序写反了会发生什么？
3. 与 Java 的 `Serializable` 相比，`Parcelable` 在 Android 中的性能优势来自哪里？
