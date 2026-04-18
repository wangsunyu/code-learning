# Day 77 习题参考答案与评分标准

## 评分维度表

| 维度 | 权重 | 说明 |
|------|------|------|
| volatile 验证 | 30% | 正确展示 volatile 的可见性效果 |
| 原子类计数正确性 | 30% | AtomicInteger 计数结果 100% 正确 |
| 性能对比 | 20% | AtomicInteger 与 synchronized 的耗时对比合理 |
| 代码规范 | 10% | Stats 不可变、命名清晰、有注释 |
| 分析深度 | 10% | 能解释为什么 volatile 不能保证原子性 |

---

## 练习 1 参考答案：VolatileVisibilityDemo

```java
package com.example.day77;

/**
 * 验证 volatile 可见性的命令行程序
 */
public class VolatileVisibilityDemo {

    // 测试 1：不加 volatile
    private static boolean flagWithoutVolatile = false;
    private static int counterWithoutVolatile = 0;

    // 测试 2：加 volatile
    private static volatile boolean flagWithVolatile = false;
    private static int counterWithVolatile = 0;

    public static void main(String[] args) throws InterruptedException {
        System.out.println("=== 测试 1：不加 volatile ===");
        testWithoutVolatile();

        System.out.println("\n=== 测试 2：加 volatile ===");
        testWithVolatile();
    }

    private static void testWithoutVolatile() throws InterruptedException {
        flagWithoutVolatile = false;
        counterWithoutVolatile = 0;

        Thread writer = new Thread(() -> {
            for (int i = 0; i < 1000; i++) {
                counterWithoutVolatile++;
            }
            flagWithoutVolatile = true;
            System.out.println("[Writer] flag = true, counter = " + counterWithoutVolatile);
        });

        Thread reader = new Thread(() -> {
            long start = System.currentTimeMillis();
            while (!flagWithoutVolatile) {
                // 自旋等待
                if (System.currentTimeMillis() - start > 5000) {
                    System.out.println("[Reader] 超时！flag 仍未变为 true，可见性失效");
                    return;
                }
            }
            System.out.println("[Reader] 读到 counter = " + counterWithoutVolatile);
        });

        reader.start();
        Thread.sleep(100); // 确保 reader 先进入自旋
        writer.start();

        writer.join();
        reader.join();
    }

    private static void testWithVolatile() throws InterruptedException {
        flagWithVolatile = false;
        counterWithVolatile = 0;

        Thread writer = new Thread(() -> {
            for (int i = 0; i < 1000; i++) {
                counterWithVolatile++;
            }
            flagWithVolatile = true;
            System.out.println("[Writer] flag = true, counter = " + counterWithVolatile);
        });

        Thread reader = new Thread(() -> {
            long start = System.currentTimeMillis();
            while (!flagWithVolatile) {
                if (System.currentTimeMillis() - start > 5000) {
                    System.out.println("[Reader] 超时！");
                    return;
                }
            }
            System.out.println("[Reader] 读到 counter = " + counterWithVolatile);
        });

        reader.start();
        Thread.sleep(100);
        writer.start();

        writer.join();
        reader.join();
    }
}
```

### 关键设计点

1. **超时机制**：读线程设置 5 秒超时，防止不加 `volatile` 时无限等待导致程序卡死。
2. **确保时序**：`reader.start()` 后 `sleep(100)`，确保读线程先进入自旋状态，再启动写线程。
3. **多次运行**：由于可见性问题是概率性的，建议运行 5~10 次观察结果。

---

## 练习 2 参考答案：ConcurrentStatsCollector

```java
package com.example.day77;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * 无锁并发统计收集器
 */
public class ConcurrentStatsCollector {

    /**
     * 不可变的统计快照
     */
    public static class Stats {
        public final int totalRequests;
        public final int successCount;
        public final int failureCount;

        public Stats(int totalRequests, int successCount, int failureCount) {
            this.totalRequests = totalRequests;
            this.successCount = successCount;
            this.failureCount = failureCount;
        }

        @Override
        public String toString() {
            return String.format("Stats{total=%d, success=%d, failure=%d}",
                    totalRequests, successCount, failureCount);
        }
    }

    private final AtomicInteger mTotalRequests = new AtomicInteger(0);
    private final AtomicInteger mSuccessCount = new AtomicInteger(0);
    private final AtomicInteger mFailureCount = new AtomicInteger(0);

    public void recordRequest(boolean success) {
        mTotalRequests.incrementAndGet();
        if (success) {
            mSuccessCount.incrementAndGet();
        } else {
            mFailureCount.incrementAndGet();
        }
    }

    /**
     * 获取统计快照。
     * 注意：三个 AtomicInteger 的读取不是原子操作，
     * 在极端并发下，total 可能不等于 success + failure。
     */
    public Stats getStats() {
        return new Stats(
                mTotalRequests.get(),
                mSuccessCount.get(),
                mFailureCount.get()
        );
    }
}
```

### 测试与对比代码

```java
package com.example.day77;

public class StatsCollectorBenchmark {

    private static final int THREAD_COUNT = 10;
    private static final int REQUESTS_PER_THREAD = 10000;

    public static void main(String[] args) throws InterruptedException {
        // 1. AtomicInteger 版本
        ConcurrentStatsCollector atomicCollector = new ConcurrentStatsCollector();
        long atomicTime = benchmarkAtomic(atomicCollector);
        System.out.println("AtomicInteger 耗时: " + atomicTime + "ms");
        System.out.println("最终结果: " + atomicCollector.getStats());

        // 2. synchronized 版本
        SyncStatsCollector syncCollector = new SyncStatsCollector();
        long syncTime = benchmarkSync(syncCollector);
        System.out.println("\nsynchronized 耗时: " + syncTime + "ms");
        System.out.println("最终结果: " + syncCollector.getStats());
    }

    private static long benchmarkAtomic(ConcurrentStatsCollector collector) throws InterruptedException {
        long start = System.currentTimeMillis();
        Thread[] threads = new Thread[THREAD_COUNT];
        for (int i = 0; i < THREAD_COUNT; i++) {
            threads[i] = new Thread(() -> {
                for (int j = 0; j < REQUESTS_PER_THREAD; j++) {
                    collector.recordRequest(Math.random() > 0.3);
                }
            });
            threads[i].start();
        }
        for (Thread t : threads) t.join();
        return System.currentTimeMillis() - start;
    }

    private static long benchmarkSync(SyncStatsCollector collector) throws InterruptedException {
        long start = System.currentTimeMillis();
        Thread[] threads = new Thread[THREAD_COUNT];
        for (int i = 0; i < THREAD_COUNT; i++) {
            threads[i] = new Thread(() -> {
                for (int j = 0; j < REQUESTS_PER_THREAD; j++) {
                    collector.recordRequest(Math.random() > 0.3);
                }
            });
            threads[i].start();
        }
        for (Thread t : threads) t.join();
        return System.currentTimeMillis() - start;
    }
}

/**
 * synchronized 版本（用于对比）
 */
class SyncStatsCollector {
    private int totalRequests = 0;
    private int successCount = 0;
    private int failureCount = 0;

    public synchronized void recordRequest(boolean success) {
        totalRequests++;
        if (success) {
            successCount++;
        } else {
            failureCount++;
        }
    }

    public synchronized String getStats() {
        return String.format("Stats{total=%d, success=%d, failure=%d}",
                totalRequests, successCount, failureCount);
    }
}
```

### 关键设计点

1. **不可变 Stats**：所有字段 `final`，创建后不可修改，线程安全。
2. **原子操作分离**：`totalRequests.incrementAndGet()` 和 `successCount.incrementAndGet()` 各自是原子的，但两者之间没有原子性保证。这是无锁设计的权衡。
3. **性能对比**：`AtomicInteger` 使用 CAS 自旋，无线程阻塞；`synchronized` 涉及内核态切换，高并发下性能差距明显。

---

## 常见错误提醒

### 错误 1：认为 volatile 可以保证原子性

```java
private volatile int count = 0;

public void increment() {
    count++; // ❌ 非原子！
}
```

**原因**：`count++` 是读取-修改-写入三步操作，volatile 只保证每一步的可见性，不保证三步整体不被打断。

### 错误 2：用 synchronized 做纯状态标志

```java
private boolean running = false;

public synchronized void shutdown() { running = true; }
```

**修正**：纯状态标志用 `volatile`，性能更好，语义更清晰。

### 错误 3：读取多个 AtomicInteger 时期望严格一致性

```java
int total = totalRequests.get();
int success = successCount.get();
int failure = failureCount.get();
// ❌ 这三行之间可能有其他线程修改，total 不一定等于 success + failure
```

**修正**：如果必须保证三者一致，需要使用 `synchronized` 或 `ReentrantLock` 将读写操作包裹起来。

### 错误 4：CAS 自旋不限制重试次数

```java
while (!atomic.compareAndSet(expected, newValue)) {
    // ❌ 无限自旋，CPU 100%
}
```

**修正**：实际框架中通常限制自旋次数，超过后升级为锁（如 JVM 的偏向锁 → 轻量级锁 → 重量级锁的升级过程）。

### 错误 5：混淆可见性和有序性

```java
volatile int a = 0;
int b = 0;

// 线程 1
b = 1;
a = 1; // volatile 写

// 线程 2
if (a == 1) { // volatile 读
    System.out.println(b); // ✅ 保证看到 b = 1
}
```

**说明**：`volatile` 的 happens-before 规则保证了 `volatile` 写之前的代码不会被重排到 `volatile` 写之后，`volatile` 读之后的代码不会被重排到 `volatile` 读之前。这是有序性的体现。
