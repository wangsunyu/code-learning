# day-61 作业答案与评分标准

## 评分标准

| 题目 | 分值 | 评分要点 |
|------|------|----------|
| 1. 完成双 APK 项目 | 30 分 | 编译通过 (10)、安装运行 (10)、跨进程验证 (10) |
| 2. 多客户端支持 | 25 分 | 多实例运行 (10)、双向同步 (10)、解绑隔离 (5) |
| 3. 持久化计数 | 25 分 | SharedPreferences 读写 (15)、重启验证 (10) |
| 4. 代码审查 | 20 分 | AtomicInteger (7)、workerHandler (7)、removeCallbacks (6) |
| **总分** | **100 分** | 80 分及格，95 分优秀 |

---

## 1. 完成双 APK 项目（参考答案）

已在 `study.md` 中提供完整代码。关键验证点：

### Logcat 验证跨进程

```
# Client 进程
D/CounterClient: bindService success=true
D/CounterClient: onServiceConnected

# Service 进程（不同 PID）
D/CounterService: Service created, PID=12389
D/CounterService: onBind called
D/CounterService: callback registered, total=1
D/CounterService: increment -> 1
```

### 常见编译问题排查

| 问题 | 解决方案 |
|------|----------|
| `Could not find com.android.tools.build:gradle:8.2.0` | 检查 `gradle/wrapper/gradle-wrapper.properties` 中的 Gradle 版本是否匹配 |
| `AIDL 编译失败` | 确认 `buildFeatures { aidl true }` 已开启 |
| `找不到 ICounterService` | 确认 Client 和 Service 都 `implementation project(':counter-api')` |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | 先卸载旧版本 APK：`adb uninstall com.example.counterservice` |

---

## 2. 多客户端支持（参考答案）

### 启动多实例

```bash
# 启动第一个实例（正常点击图标）
# 启动第二个实例（新任务栈）
adb shell am start -n com.example.counterclient/.MainActivity --activity-new-task
```

### 验证 Logcat

```
D/CounterService: callback registered, total=1   # Client A 绑定
D/CounterService: callback registered, total=2   # Client B 绑定
D/CounterService: increment -> 1                 # Client A 点击
# 此时两个 Client 都收到 onCountChanged(1)
D/CounterService: onUnbind called                # Client A 解绑
D/CounterService: decrement -> 0                 # Client B 点击
# Client B 正常收到 onCountChanged(0)
```

### 核心机制

`RemoteCallbackList` 自动处理多客户端：
- `register()` 增加回调。
- `unregister()` 移除回调。
- `beginBroadcast()` / `finishBroadcast()` 遍历所有活跃回调。
- 客户端进程死亡时，Binder 驱动通知 `RemoteCallbackList` 自动清理。

---

## 3. 持久化计数（参考答案）

### Service 修改

```java
public class CounterService extends Service {
    private static final String PREFS_NAME = "counter_prefs";
    private static final String KEY_COUNT = "count";
    private SharedPreferences prefs;

    @Override
    public void onCreate() {
        super.onCreate();
        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        int savedCount = prefs.getInt(KEY_COUNT, 0);
        count.set(savedCount);
        Log.d(TAG, " restored count=" + savedCount);
        // ...
    }

    private void persistCount(int value) {
        prefs.edit().putInt(KEY_COUNT, value).apply();
    }

    // 在每个修改方法中持久化
    @Override
    public void increment() throws RemoteException {
        int newCount = count.incrementAndGet();
        persistCount(newCount);
        notifyCountChanged(newCount);
    }

    @Override
    public void onDestroy() {
        persistCount(count.get()); // 最终保存
        workerThread.quitSafely();
        super.onDestroy();
    }
}
```

**注意**：`onDestroy()` 不保证一定被调用（如系统强制杀死进程），所以每次修改后立即 `apply()` 更可靠。

---

## 4. 代码审查（参考答案）

### 问题 1：为什么使用 `AtomicInteger`？

`CounterService` 的 `increment()` / `decrement()` / `reset()` / `getCount()` 都运行在 Binder 线程池中。Binder 线程池有多个线程（通常等于 CPU 核心数），这些方法可能被**并发调用**（多个 Client 同时操作，或同一 Client 的快速连续点击）。

`AtomicInteger` 提供原子操作（`incrementAndGet`、`getAndSet`），无需额外 `synchronized` 就能保证线程安全。如果用普通 `int`，可能出现竞态条件：

```
线程 A 读取 count=5
线程 B 读取 count=5
线程 A 写入 count=6
线程 B 写入 count=6  // 期望是 7，但实际是 6，丢失一次更新
```

### 问题 2：为什么 `notifyCountChanged()` 提交到 `workerHandler`？

`notifyCountChanged()` 在 Binder 线程中被调用（因为调用方是 `increment()` 等 Binder 方法）。如果直接在 Binder 线程中执行 `beginBroadcast()` 和回调通知：

1. **阻塞其他 Binder 调用**：`beginBroadcast()` 内部需要遍历回调列表，如果某个回调客户端响应慢，会阻塞该 Binder 线程，导致其他 Client 的方法调用被延迟。
2. **死锁风险**：如果回调客户端在 `onCountChanged()` 中反向调用 Service 的方法，可能触发 Binder 线程池死锁。

提交到 `workerHandler`（后台线程）后，Binder 方法立即返回，回调通知异步执行，解耦了调用方和通知方的线程。

### 问题 3：`removeCallbacksAndMessages(null)` 的作用

`mainHandler.removeCallbacksAndMessages(null)` 会移除 Handler 中所有待执行的 Runnable 和 Message。

在 `onDestroy()` 中调用的原因：
- `deathRecipient` 的回调中通过 `mainHandler.postDelayed(this::bindService, 3000)` 提交了一个延迟重连任务。
- 如果 Activity 正常销毁（用户退出），这个延迟任务应该被取消，否则 3 秒后 `bindService()` 会被执行，但 Activity 已经销毁，导致内存泄漏或空指针。
- `removeCallbacksAndMessages(null)` 是防御性清理，确保所有通过 `mainHandler` 提交的待执行任务都被取消。

**如果不调用**：Activity 销毁后，Handler 仍然持有 Activity 的引用（通过匿名内部类或 lambda），导致 Activity 无法被 GC 回收，造成内存泄漏。

---

## 5. 自定义 Parcelable 扩展（选做参考答案）

### CountEvent.java

```java
package com.example.counter;

import android.os.Parcel;
import android.os.Parcelable;

public class CountEvent implements Parcelable {
    private final int oldValue;
    private final int newValue;
    private final long timestamp;
    private final String action;

    public CountEvent(int oldValue, int newValue, String action) {
        this.oldValue = oldValue;
        this.newValue = newValue;
        this.timestamp = System.currentTimeMillis();
        this.action = action;
    }

    protected CountEvent(Parcel in) {
        oldValue = in.readInt();
        newValue = in.readInt();
        timestamp = in.readLong();
        action = in.readString();
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeInt(oldValue);
        dest.writeInt(newValue);
        dest.writeLong(timestamp);
        dest.writeString(action);
    }

    @Override
    public int describeContents() {
        return 0;
    }

    public static final Creator<CountEvent> CREATOR = new Creator<CountEvent>() {
        @Override
        public CountEvent createFromParcel(Parcel in) {
            return new CountEvent(in);
        }

        @Override
        public CountEvent[] newArray(int size) {
            return new CountEvent[size];
        }
    };

    // Getters...
}
```

### CountEvent.aidl

```aidl
package com.example.counter;

parcelable CountEvent;
```

### ICounterService.aidl 新增方法

```aidl
import com.example.counter.CountEvent;

interface ICounterService {
    // ... 原有方法
    List<CountEvent> getHistory(int limit);
}
```

### Service 维护历史

```java
private final List<CountEvent> history = new ArrayList<>();

private void recordEvent(String action, int oldVal, int newVal) {
    history.add(new CountEvent(oldVal, newVal, action));
}

@Override
public void increment() throws RemoteException {
    int oldVal = count.get();
    int newVal = count.incrementAndGet();
    recordEvent("increment", oldVal, newVal);
    persistCount(newVal);
    notifyCountChanged(newVal);
}

@Override
public List<CountEvent> getHistory(int limit) throws RemoteException {
    int end = Math.min(limit, history.size());
    return new ArrayList<>(history.subList(0, end));
}
```

---

## 6. 性能测试（选做参考答案）

### 测试代码

```java
// 在 Client 中执行
new Thread(() -> {
    int times = 1000;
    long start = System.currentTimeMillis();
    for (int i = 0; i < times; i++) {
        try {
            counterService.increment();
        } catch (RemoteException e) {
            e.printStackTrace();
        }
    }
    long cost = System.currentTimeMillis() - start;
    Log.d(TAG, "IPC " + times + "次耗时: " + cost + "ms, 平均=" + (cost / (float)times) + "ms");
}).start();
```

### 预期结果

| 调用方式 | 1000 次耗时 | 单次平均 |
|----------|-------------|----------|
| 跨进程 Binder IPC | 500~2000ms | 0.5~2ms |
| 同一进程直接调用 | 1~5ms | 0.001~0.005ms |

### 优化策略（`aiuiassistant2.0` 实践）

1. **批量传输**：不要每次音频帧都 IPC，积累到一定大小（如 200ms）再批量发送。
2. **本地缓存**：Client 缓存 Service 的状态，减少 `getState()` 这类查询型 IPC。
3. **oneway 通知**：状态变更用 `oneway` 异步推送，避免阻塞引擎线程。
4. **共享内存**：大数据（如原始音频）使用 `MemoryFile` 或 `SharedMemory`（API 27+），只通过 Binder 传递文件描述符。

---

## 常见错误分析

### 错误 A：多客户端时计数不同步

**现象**：Client A 点击 +1，Client B 没有更新。

**原因**：`notifyCountChanged()` 只在 `increment()` 等方法中调用，但 Client B 绑定后没有收到初始值。

**纠正**：在 `registerCallback()` 中立即向新注册的回调推送当前值（已在参考代码中实现）。

### 错误 B：Service 重启后 Client 无法自动恢复

**现象**：强制停止 Service 后，Client 显示"Service 断开"，不再更新。

**原因**：`DeathRecipient` 中的重连逻辑可能失败，因为系统不会自动重启被强制停止的 Service。

**纠正**：
1. Service 使用 `START_STICKY`（如果是 startService 启动）。
2. Client 在检测到断开后，提供手动"重新绑定"按钮。
3. 使用 `JobScheduler` 或 `WorkManager` 定期尝试重连。

### 错误 C：历史记录返回后修改导致 Service 数据被污染

**现象**：Client 修改返回的 `List<CountEvent>`，Service 中的历史也被修改。

**原因**：虽然跨进程传递的是拷贝，但如果在同一进程内测试（Service 和 Client 在同一进程），返回的是同一个列表引用。

**纠正**：Service 返回 `new ArrayList<>(history.subList(...))` 的拷贝，不要直接返回内部列表。
