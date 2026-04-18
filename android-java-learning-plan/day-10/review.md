# Day 10 习题讲解与评分标准

## 评分维度（练习 1：多线程下载模拟器）

| 维度 | 权重 | 说明 |
|------|------|------|
| 功能正确性 | 50% | 多线程是否正确创建、synchronized 是否正确使用 |
| 线程安全 | 30% | 总下载量是否正确累加 |
| 代码规范 | 20% | Runnable 实现、join 使用 |

---

## 练习 1 参考答案

```java
public class DownloadSimulator {
    private int totalBytes = 0;

    public synchronized void addBytes(int bytes) {
        totalBytes += bytes;
    }

    public int getTotalBytes() {
        return totalBytes;
    }

    static class DownloadTask implements Runnable {
        private DownloadSimulator simulator;
        private int bytesToDownload;

        DownloadTask(DownloadSimulator simulator, int bytesToDownload) {
            this.simulator = simulator;
            this.bytesToDownload = bytesToDownload;
        }

        @Override
        public void run() {
            try {
                Thread.sleep(10);  // 模拟下载耗时
                simulator.addBytes(bytesToDownload);
                System.out.println(Thread.currentThread().getName() + " 下载完成 " + bytesToDownload + " 字节");
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
    }

    public static void main(String[] args) throws InterruptedException {
        DownloadSimulator simulator = new DownloadSimulator();

        int threadCount = 10;
        int bytesPerThread = 1000;
        Thread[] threads = new Thread[threadCount];

        for (int i = 0; i < threadCount; i++) {
            threads[i] = new Thread(new DownloadTask(simulator, bytesPerThread));
            threads[i].start();
        }

        for (Thread t : threads) {
            t.join();
        }

        System.out.println("总下载量: " + simulator.getTotalBytes() + " 字节");
    }
}
```

---

## 练习 2 参考答案

```java
public class ConfigManager {
    private static ConfigManager instance;
    private static final Object lock = new Object();

    private ConfigManager() {}

    public static ConfigManager getInstance() {
        if (instance == null) {
            synchronized (lock) {
                if (instance == null) {
                    instance = new ConfigManager();
                }
            }
        }
        return instance;
    }
}
```

---

## 常见错误提醒

1. **`addBytes` 没有 `synchronized`**：导致多个线程同时修改 `totalBytes`，结果小于预期。
2. **`Thread.sleep` 没有 try-catch**：`InterruptedException` 必须处理。
3. **没有 `join()` 就打印结果**：主线程比子线程先执行完，看到的结果是不完整的。
4. **`new Thread()` 后直接 `run()`**：没有创建新线程，所有任务串行执行。
5. **单例的 `synchronized` 锁在 `getInstance` 方法上**：每次调用都同步，性能差。应使用双重检查锁定。
