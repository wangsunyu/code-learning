# Day 77：原子类与 volatile

## 学习目标

1. 能解释 `volatile` 的可见性和有序性语义，并能区分 `volatile` 与 `synchronized` 的适用场景。
2. 能理解 CAS（Compare-And-Swap）原理，并说出 `AtomicInteger` 相比 `synchronized` 的优势。
3. 能在 aiuiassistant2.0 的上下文中识别原子类的使用场景（状态标志、计数器）。

## 前置知识

- Day 10：Thread、Runnable、`synchronized` 基础。
- Day 74~76：HandlerThread、线程池、跨线程通信。
- 了解 Java 内存模型（JMM）的基本概念（主内存 vs 工作内存）。

---

## 1. 核心概念讲解

### 1.1 并发编程的三大问题

多线程环境下，共享变量的访问面临三个核心问题：

| 问题 | 说明 | 解决方案 |
|------|------|----------|
| **可见性** | 一个线程修改了变量，其他线程可能看不到最新值 | `volatile`、`synchronized`、原子类 |
| **有序性** | 编译器和 CPU 可能对指令重排序，导致执行顺序与代码顺序不一致 | `volatile`（禁止指令重排）、`synchronized` |
| **原子性** | 一个操作（如 `i++`）实际上包含多步，可能被其他线程打断 | `synchronized`、原子类、锁 |

### 1.2 volatile：可见性 + 有序性

`volatile` 是 Java 提供的最轻量级同步机制，它保证两个语义：

**1. 可见性**：
- 写 `volatile` 变量时，会将该线程工作内存中的值刷新到主内存。
- 读 `volatile` 变量时，会从主内存重新读取最新值，而不是使用工作内存中的缓存。

```java
public class VolatileExample {
    // ❌ 不用 volatile：线程 B 可能永远看不到 flag 变为 true
    // private boolean flag = false;

    // ✅ 用 volatile：保证可见性
    private volatile boolean flag = false;

    public void shutdown() {
        flag = true; // 写入主内存
    }

    public void doWork() {
        while (!flag) { // 从主内存读取
            // 执行任务
        }
        System.out.println("收到停止信号，退出循环");
    }
}
```

**2. 有序性（禁止指令重排序）**：
- `volatile` 写操作之前的代码不会被重排到 `volatile` 写之后。
- `volatile` 读操作之后的代码不会被重排到 `volatile` 读之前。

**volatile 不能保证原子性**：

```java
private volatile int count = 0;

public void increment() {
    count++; // ❌ 这不是原子操作！实际是：读取 → 加 1 → 写入
}
```

`count++` 包含三个步骤：
1. 从内存读取 `count` 的值到寄存器。
2. 寄存器值加 1。
3. 将寄存器值写回内存。

如果两个线程同时执行，可能都读到 5，都加 1 变成 6，最终结果是 6 而不是 7。这就是原子性问题。

### 1.3 synchronized：原子性 + 可见性 + 有序性

`synchronized` 是重量级锁，同时保证三大特性：

```java
public class SyncCounter {
    private int count = 0;

    public synchronized void increment() {
        count++; // ✅ 原子性：同一时刻只有一个线程能执行
    }

    public synchronized int getCount() {
        return count; // ✅ 可见性：解锁前刷新主内存
    }
}
```

**缺点**：
- 线程竞争锁时需要进入内核态，开销大。
- 可能导致线程阻塞和上下文切换。

### 1.4 CAS：无锁原子操作

CAS（Compare-And-Swap）是一种**无锁**的原子操作，由 CPU 硬件指令支持（如 x86 的 `cmpxchg`）。

**CAS 的逻辑**：

```java
// 伪代码：CAS 是原子操作
boolean compareAndSwap(int expectedValue, int newValue) {
    if (currentValue == expectedValue) {
        currentValue = newValue;
        return true; // 成功
    }
    return false; // 失败，值已被其他线程修改
}
```

**CAS 的特点**：
- **无锁**：不涉及线程阻塞，开销远小于 `synchronized`。
- **自旋**：如果 CAS 失败，通常会重试（循环执行 CAS）。
- **ABA 问题**：如果一个值从 A 变成 B 又变回 A，CAS 会认为没有变化。`AtomicStampedReference` 通过版本号解决。

### 1.5 AtomicInteger：基于 CAS 的原子类

`java.util.concurrent.atomic.AtomicInteger` 是 CAS 的典型应用：

```java
import java.util.concurrent.atomic.AtomicInteger;

public class AtomicCounter {
    private AtomicInteger count = new AtomicInteger(0);

    public void increment() {
        count.incrementAndGet(); // 基于 CAS 的原子 +1
    }

    public void add(int delta) {
        count.addAndGet(delta); // 基于 CAS 的原子加法
    }

    public int get() {
        return count.get();
    }
}
```

**常用方法**：

| 方法 | 说明 |
|------|------|
| `get()` | 获取当前值 |
| `set(int)` | 设置值 |
| `incrementAndGet()` | 原子 +1，返回新值 |
| `decrementAndGet()` | 原子 -1，返回新值 |
| `addAndGet(int)` | 原子加法，返回新值 |
| `compareAndSet(expected, update)` | CAS 操作，成功返回 true |

### 1.6 volatile vs synchronized vs AtomicInteger

| 特性 | volatile | synchronized | AtomicInteger |
|------|----------|--------------|---------------|
| 可见性 | ✅ | ✅ | ✅ |
| 有序性 | ✅ | ✅ | ✅ |
| 原子性 | ❌ | ✅ | ✅ |
| 性能 | 最高 | 低（涉及内核态） | 高（无锁自旋） |
| 适用场景 | 状态标志、单次写 | 复杂临界区 | 计数器、简单原子操作 |
| 阻塞线程 | 否 | 是 | 否 |

**选择建议**：
- 纯状态标志（如 `boolean running`）：`volatile`。
- 计数器、累加器：`AtomicInteger` / `LongAdder`（JDK 8+ 推荐）。
- 复杂的多步操作（如先检查再修改）：`synchronized` 或 `ReentrantLock`。

### 1.7 Swift / JS 对比

| 概念 | Java | Swift | JavaScript |
|------|------|-------|------------|
| 可见性保证 | `volatile` | `atomic` 属性（Objective-C 遗留）| 单线程，无可见性问题 |
| 原子整数 | `AtomicInteger` | `OSAtomicInt32`（已废弃）/ `actor` | 无（单线程） |
| 无锁 CAS | `Unsafe.compareAndSwapInt` | `ManagedBuffer` + `withUnsafeMutablePointer` | 无 |
| 线程安全计数 | `AtomicInteger.incrementAndGet()` | `DispatchQueue` 串行队列保护 | 无并发修改问题 |
| 内存屏障 | `volatile` 隐含内存屏障 | `OSMemoryBarrier`（已废弃） | 无 |

**设计差异说明**：

- **Swift**：现代 Swift 使用 `actor` 和 `Sendable` 协议处理并发安全，而不是暴露底层的 `volatile` 或 CAS。`actor` 保证其内部状态在同一时刻只被一个任务访问，类似于 Java 的 `synchronized` 但语法更简洁。
- **JavaScript**：单线程 Event Loop，没有真正的多线程共享内存（Web Worker 通过 `postMessage` 通信）。因此 JS 开发者不需要考虑可见性、CAS 等概念。
- **Android**：车载系统需要极致性能，无锁的 `AtomicInteger` 比 `synchronized` 更适合高频计数场景（如帧率统计、消息计数）。

### 1.8 设计意图

`volatile` 和原子类的存在是为了在**不需要完整锁**的场景下提供轻量级同步：
- `volatile`：解决 "一个线程修改，其他线程立即可见" 的问题，开销几乎为零。
- 原子类：解决 "单个变量的原子操作" 问题，通过 CAS 自旋避免线程阻塞。

在 aiuiassistant2.0 中，这些机制用于：
- `volatile boolean mIsInitialized`：标记 SDK 是否已初始化，多线程可见。
- `AtomicInteger mMsgCount`：统计 HMI 消息数量，无锁高效。

---

## 2. 项目中的应用（aiuiassistant2.0）

### 场景 1：初始化状态标志

```java
public class SpeechSdk {
    // 多个线程可能同时检查初始化状态
    private volatile boolean mIsInitialized = false;

    public void init() {
        if (mIsInitialized) {
            return; // 已初始化，跳过
        }
        // 执行耗时初始化...
        mIsInitialized = true; // 其他线程立即可见
    }

    public boolean isInitialized() {
        return mIsInitialized; // 读取主内存最新值
    }
}
```

### 场景 2：无锁消息计数器

```java
public class HmiMsgCounter {
    private final AtomicInteger mCount = new AtomicInteger(0);

    public void onMessageReceived() {
        int current = mCount.incrementAndGet();
        if (current % 100 == 0) {
            System.out.println("已处理 " + current + " 条 HMI 消息");
        }
    }

    public int getCount() {
        return mCount.get();
    }
}
```

---

## 3. 完整代码示例

### 示例 1：命令行演示 volatile、sync、AtomicInteger 的差异

文件路径：`examples/ConcurrencyComparison.java`

```java
package com.example.day77;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * 对比 volatile、synchronized、AtomicInteger 在计数场景的表现
 */
public class ConcurrencyComparison {

    private static final int THREAD_COUNT = 10;
    private static final int INCREMENTS_PER_THREAD = 10000;

    public static void main(String[] args) throws InterruptedException {
        System.out.println("=== 1. volatile（非原子操作，结果错误）===");
        demoVolatile();

        System.out.println("\n=== 2. synchronized（正确，但性能较低）===");
        demoSynchronized();

        System.out.println("\n=== 3. AtomicInteger（正确，性能高）===");
        demoAtomic();
    }

    // ❌ volatile 不能保证原子性
    private static volatile int volatileCount = 0;

    private static void demoVolatile() throws InterruptedException {
        volatileCount = 0;
        Thread[] threads = new Thread[THREAD_COUNT];
        for (int i = 0; i < THREAD_COUNT; i++) {
            threads[i] = new Thread(() -> {
                for (int j = 0; j < INCREMENTS_PER_THREAD; j++) {
                    volatileCount++; // 非原子！
                }
            });
            threads[i].start();
        }
        for (Thread t : threads) t.join();
        System.out.println("期望: " + (THREAD_COUNT * INCREMENTS_PER_THREAD));
        System.out.println("实际: " + volatileCount);
    }

    // ✅ synchronized 保证原子性
    private static int syncCount = 0;

    private static synchronized void syncIncrement() {
        syncCount++;
    }

    private static void demoSynchronized() throws InterruptedException {
        syncCount = 0;
        Thread[] threads = new Thread[THREAD_COUNT];
        for (int i = 0; i < THREAD_COUNT; i++) {
            threads[i] = new Thread(() -> {
                for (int j = 0; j < INCREMENTS_PER_THREAD; j++) {
                    syncIncrement();
                }
            });
            threads[i].start();
        }
        for (Thread t : threads) t.join();
        System.out.println("期望: " + (THREAD_COUNT * INCREMENTS_PER_THREAD));
        System.out.println("实际: " + syncCount);
    }

    // ✅ AtomicInteger 基于 CAS，无锁高效
    private static AtomicInteger atomicCount = new AtomicInteger(0);

    private static void demoAtomic() throws InterruptedException {
        atomicCount.set(0);
        Thread[] threads = new Thread[THREAD_COUNT];
        for (int i = 0; i < THREAD_COUNT; i++) {
            threads[i] = new Thread(() -> {
                for (int j = 0; j < INCREMENTS_PER_THREAD; j++) {
                    atomicCount.incrementAndGet();
                }
            });
            threads[i].start();
        }
        for (Thread t : threads) t.join();
        System.out.println("期望: " + (THREAD_COUNT * INCREMENTS_PER_THREAD));
        System.out.println("实际: " + atomicCount.get());
    }
}
```

### 示例 2：Android App — 无锁计数器与状态标志

文件路径：`examples/AtomicCounterActivity.java`

```java
package com.example.day77;

import android.os.Bundle;
import android.os.SystemClock;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 演示 AtomicInteger 计数 + volatile 状态标志
 */
public class AtomicCounterActivity extends AppCompatActivity {

    private TextView tvCounter;
    private TextView tvStatus;
    private Button btnStart;
    private Button btnStop;

    // volatile 状态标志：多线程可见
    private volatile boolean mIsRunning = false;

    // AtomicInteger 计数器：无锁原子操作
    private final AtomicInteger mCounter = new AtomicInteger(0);

    private ExecutorService mExecutor;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_atomic_counter);

        tvCounter = findViewById(R.id.tv_counter);
        tvStatus = findViewById(R.id.tv_status);
        btnStart = findViewById(R.id.btn_start);
        btnStop = findViewById(R.id.btn_stop);

        mExecutor = Executors.newFixedThreadPool(4);

        btnStart.setOnClickListener(v -> startWorkers());
        btnStop.setOnClickListener(v -> stopWorkers());
    }

    private void startWorkers() {
        mIsRunning = true;
        mCounter.set(0);
        tvStatus.setText("状态：运行中");
        btnStart.setEnabled(false);
        btnStop.setEnabled(true);

        // 启动 4 个工作线程，同时累加计数器
        for (int i = 0; i < 4; i++) {
            final int workerId = i;
            mExecutor.execute(() -> {
                while (mIsRunning) {
                    int value = mCounter.incrementAndGet();
                    // 每 100 次更新一次 UI
                    if (value % 100 == 0) {
                        runOnUiThread(() -> tvCounter.setText("计数: " + value));
                    }
                    SystemClock.sleep(10);
                }
                System.out.println("[Worker " + workerId + "] 退出");
            });
        }
    }

    private void stopWorkers() {
        mIsRunning = false; // volatile 保证所有线程立即可见
        tvStatus.setText("状态：已停止，最终计数: " + mCounter.get());
        btnStart.setEnabled(true);
        btnStop.setEnabled(false);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        mIsRunning = false;
        mExecutor.shutdownNow();
    }
}
```

布局文件：`examples/res/layout/activity_atomic_counter.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="vertical"
    android:gravity="center"
    android:padding="24dp">

    <TextView
        android:id="@+id/tv_status"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="状态：就绪"
        android:textSize="18sp"
        android:layout_marginBottom="16dp" />

    <TextView
        android:id="@+id/tv_counter"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="计数: 0"
        android:textSize="48sp"
        android:textStyle="bold"
        android:layout_marginBottom="32dp" />

    <LinearLayout
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:orientation="horizontal">

        <Button
            android:id="@+id/btn_start"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="启动 4 线程"
            android:layout_marginEnd="16dp" />

        <Button
            android:id="@+id/btn_stop"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="停止"
            android:enabled="false" />
    </LinearLayout>
</LinearLayout>
```

---

## 4. 常见错误

### 错误 1：认为 volatile 可以保证原子性

```java
private volatile int count = 0;

public void increment() {
    count++; // ❌ 不是原子操作！
}
```

**修正**：计数场景使用 `AtomicInteger`，复杂场景使用 `synchronized`。

### 错误 2：用 synchronized 做简单的状态标志

```java
private boolean running = false;

public synchronized void shutdown() {
    running = true;
}

public synchronized boolean isRunning() {
    return running;
}
```

**修正**：纯状态标志用 `volatile`，性能更好，代码更简洁。

### 错误 3：CAS 自旋导致 CPU 空转

```java
// ❌ 高并发下 CAS 失败率很高，大量自旋浪费 CPU
while (!atomic.compareAndSet(expected, newValue)) {
    // 空转
}
```

**修正**：JDK 8+ 的 `LongAdder` 使用分段锁思想，高并发下性能远优于 `AtomicLong`。

---

## 5. 今日作业

见 `exercises.md`。
