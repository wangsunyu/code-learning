# day-57 作业：Android 进程模型与 Binder 概述

## 必做题

### 1. 进程观察实验（实践）

在 `aiuiassistant2.0` 或你自己创建的 Demo 工程中：

1. 创建一个 `RemoteService`，配置 `android:process=":remote"`。
2. 在 `Activity` 中绑定该 Service。
3. 打印并对比以下信息：
   - Activity 所在进程的 PID
   - RemoteService 所在进程的 PID
   - `IBinder` 对象的实际类名（`service.getClass().getName()`）

**验收标准**：
- [ ] Logcat 中明确显示两个不同的 PID。
- [ ] `IBinder` 类名包含 `BinderProxy` 字样。
- [ ] 截图或文字记录实验结果。

### 2. 概念辨析（简答）

回答以下问题：

1. 为什么 Android 不直接使用 Linux 的管道或 Socket 做 IPC，而要设计 Binder？列举至少 2 个 Binder 的优势。
2. `android:process=":remote"` 与 `android:process="com.example.remote"` 有什么区别？分别适用于什么场景？
3. 同一进程内调用 `service.doSomething(obj)` 与跨进程调用，在内存层面有什么本质区别？

**验收标准**：
- [ ] 每个问题回答不少于 50 字。
- [ ] 包含对 `aiuiassistant2.0` 中 SpeechService 独立进程设计的理解。

### 3. 架构图绘制（设计）

画出 `aiuiassistant2.0` 中以下组件的进程边界和通信关系：

- App UI 进程（Activity + ViewModel）
- SpeechService 进程（`:speech`）
- 系统 AMS（ActivityManagerService，系统进程）

用箭头标出 Binder 通信方向，并标注哪一方是 Client、哪一方是 Service。

**验收标准**：
- [ ] 图中至少包含 3 个进程。
- [ ] 明确标出 AIDL 接口所在位置（Client 的 Proxy、Service 的 Stub）。
- [ ] 文字说明如果 SpeechService 崩溃，App 进程如何感知（提示：DeathRecipient）。

## 选做题

### 4. Binder 驱动源码浅读（进阶）

阅读 Android 开源项目（AOSP）中 `drivers/android/binder.c` 的注释或相关文档：

1. Binder 使用 `mmap` 实现"一次拷贝"的原理是什么？
2. `binder_transaction` 结构体中如何携带发送方的 UID/PID？

**验收标准**：
- [ ] 用自己的话解释"一次拷贝"，不超过 200 字。
- [ ] 说明 Binder 的安全机制为什么比 Socket 更可靠。
