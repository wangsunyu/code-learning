# day-57 作业答案与评分标准

## 评分标准

| 题目 | 分值 | 评分要点 |
|------|------|----------|
| 1. 进程观察实验 | 40 分 | PID 对比正确 (15)、BinderProxy 识别 (15)、记录完整 (10) |
| 2. 概念辨析 | 35 分 | 每题逻辑清晰 (10)、结合项目场景 (5) |
| 3. 架构图绘制 | 25 分 | 进程边界正确 (10)、C/S 标注清晰 (10)、DeathRecipient 提及 (5) |
| **总分** | **100 分** | 80 分及格，95 分优秀 |

---

## 1. 进程观察实验（参考答案）

### 核心代码

```java
public class MainActivity extends Activity {
    private static final String TAG = "MainActivity";
    private TextView tvLog;

    private ServiceConnection conn = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            String log = "onServiceConnected\n"
                    + "客户端 PID=" + Process.myPid() + "\n"
                    + "IBinder 类名=" + service.getClass().getName();
            tvLog.setText(log);
            Log.d(TAG, log);
        }
        @Override
        public void onServiceDisconnected(ComponentName name) {
            tvLog.setText("Service 断开");
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // ... UI 初始化
        Log.d(TAG, "Activity PID=" + Process.myPid());
    }
}
```

```java
public class RemoteService extends Service {
    private static final String TAG = "RemoteService";
    @Override
    public void onCreate() {
        super.onCreate();
        Log.d(TAG, "RemoteService PID=" + Process.myPid());
    }
    @Override
    public IBinder onBind(Intent intent) {
        return new Binder(); // 空实现，仅用于观察
    }
}
```

### 预期 Logcat 输出

```
D/MainActivity: Activity PID=12345
D/RemoteService: RemoteService PID=12389
D/MainActivity: onServiceConnected
                客户端 PID=12345
                IBinder 类名=android.os.BinderProxy
```

**关键结论**：
- PID 不同 → 确实是两个独立进程。
- `BinderProxy` → 这是 Binder 驱动在客户端生成的代理对象，真正的实现（Stub）在 RemoteService 进程中。

---

## 2. 概念辨析（参考答案）

### 问题 1：Binder 的优势

1. **性能优势（一次拷贝）**：Binder 通过 `mmap` 将同一块物理内存映射到发送方和接收方的用户空间，数据只需从发送方用户空间拷贝一次到内核空间，接收方直接读取，避免了传统 Socket/管道的两次拷贝。
2. **面向对象的 IPC**：Binder 支持跨进程传递对象引用（`IBinder`），客户端可以像持有本地对象一样持有远程对象的"句柄"，后续继续调用其方法。Socket 只能传递无结构的字节流，需要上层自己定义协议。
3. **内置安全机制**：Binder 驱动自动在事务中附加发送方的 UID/PID，服务端无需额外鉴权即可确认调用者身份。Socket 需要应用层自行实现身份验证，容易遗漏。

### 问题 2：进程配置区别

| 写法 | 性质 | 适用场景 |
|------|------|----------|
| `:remote` | 私有进程，完整进程名为 `包名:remote` | 应用内部组件隔离，如 `aiuiassistant2.0` 的 `:speech` 进程，仅本应用可用 |
| `com.example.remote` | 全局进程，任何签名相同且设置了相同 `sharedUserId` 的应用可共享 | 多 APK 共享服务（如厂商预装的多个应用共享同一语音服务） |

**风险**：误将私有 Service 配置为全局进程，可能导致其他应用绑定/访问该 Service，造成安全漏洞。

### 问题 3：内存层面的本质区别

- **同一进程**：调用方和被调用方共享同一个虚拟地址空间。传递对象时只是传递引用（指针），指向堆中的同一块内存。被调用方修改对象属性，调用方立即可见。
- **跨进程**：两个进程拥有完全独立的虚拟地址空间。对象必须先通过 `Parcel` 序列化为扁平字节流，经由 Binder 驱动复制到目标进程，再反序列化重建对象。目标进程修改的是"副本"，对原对象无任何影响。

在 `aiuiassistant2.0` 中，这意味着：从 SpeechService 返回的识别结果对象，在 App 进程中是一个全新的对象，不能通过"修改入参"的方式向 Service 传值。

---

## 3. 架构图（参考答案）

```
+-----------------------------------------------------------+
|  系统进程 (system_server)                                  |
|  +---------------------+                                  |
|  | ActivityManagerService|  ← 管理所有组件生命周期          |
|  +---------------------+                                  |
|         ▲                                                 |
|         | Binder (IActivityManager)                       |
|         |                                                 |
+---------|-------------------------------------------------+
          |
+---------|-------------------------------------------------+
|         |         App 进程 (com.iflytek.aiui.assistant)    |
|         |         +-------------------------------+        |
|         |         | MainActivity                  |        |
|         |         | +-------------------------+  |        |
|         |         | | ISpeechInterface.Proxy  |  |        |
|         |         | | (AIDL 自动生成)          |  |        |
|         |         | +-------------------------+  |        |
|         |         +-------------------------------+        |
|         |                    |                            |
|         |         bindService()                           |
|         |                    |                            |
+---------|--------------------|----------------------------+
          |                    |
          |         +----------v----------+                 |
          |         |  Binder Driver      |                 |
          |         |  (内核空间，路由)    |                 |
          |         +----------+----------+                 |
          |                    |                            |
+---------|--------------------|----------------------------+
|         |                    |                            |
|         |         +----------v----------+                 |
|         |         | SpeechService 进程   |                 |
|         |         | (:speech)            |                 |
|         |         | +-----------------+  |                 |
|         |         | | ISpeechInterface|  |                 |
|         |         | | .Stub 实现       |  |                 |
|         |         | | (真实业务逻辑)    |  |                 |
|         |         | +-----------------+  |                 |
|         |         +----------------------+                 |
|         |                                                  |
|  DeathRecipient 监听 ←-------------------------------------+
|  (Service 死亡时回调 onServiceDisconnected)                 |
+-----------------------------------------------------------+
```

**DeathRecipient 说明**：

客户端可以通过 `IBinder.linkToDeath(DeathRecipient, 0)` 注册死亡监听。当 SpeechService 进程崩溃或被系统杀死时，Binder 驱动会通知客户端，触发 `DeathRecipient.binderDied()`，App 进程可以在此回调中执行重连逻辑。

---

## 常见错误分析

### 错误 A：认为 `BinderProxy` 是服务端类

**现象**：看到 `IBinder` 类名是 `android.os.BinderProxy`，以为这是远程 Service 的类。

**纠正**：`BinderProxy` 是 Binder 框架在**客户端进程**生成的代理类。真正的 Service 实现类是你在服务端写的 `SpeechService` 或其内部 Stub。

### 错误 B：用 `startService()` 做跨进程通信

**现象**：用 `startService()` 启动远程 Service，然后试图直接调用其方法。

**纠正**：`startService()` 启动的 Service 与调用者没有直接对象连接。跨进程方法调用必须通过 `bindService()` 获取 `IBinder` 代理。

### 错误 C：忽略 `RemoteException`

**现象**：认为跨进程调用和本地调用一样安全，不处理连接断开的情况。

**纠正**：跨进程调用随时可能因对方进程死亡、网络异常（对网络 Binder 而言）而抛出 `RemoteException`。生产代码必须捕获并处理。
