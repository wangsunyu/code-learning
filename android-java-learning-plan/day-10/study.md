# Day 10：Java 并发基础 — Thread、Runnable、synchronized

## 学习目标

1. 理解 Java 多线程的基本概念，能创建和启动线程。
2. 掌握 `synchronized` 关键字的基本用法。
3. 了解 Android 主线程限制的概念。

## 前置知识

- Day 01 ~ Day 09 的全部内容。

---

## 1. 创建线程的两种方式

### 1.1 继承 Thread 类

```java
class MyThread extends Thread {
    @Override
    public void run() {
        System.out.println("Thread running: " + Thread.currentThread().getName());
    }
}

MyThread t = new MyThread();
t.start();  // 启动线程，调用 run()
```

### 1.2 实现 Runnable 接口（推荐）

```java
class MyRunnable implements Runnable {
    @Override
    public void run() {
        System.out.println("Runnable running: " + Thread.currentThread().getName());
    }
}

Thread t = new Thread(new MyRunnable());
t.start();
```

### 1.3 Lambda 方式（最简洁）

```java
new Thread(() -> {
    System.out.println("Lambda thread running");
}).start();
```

### 对比速查

| 概念 | Java | Swift | JavaScript |
|------|------|-------|------------|
| 创建线程 | `new Thread(() -> {}).start()` | `DispatchQueue.global().async {}` | `new Worker()` / `setTimeout` |
| 主线程 | `Looper.getMainLooper()` (Android) | `DispatchQueue.main` | 单线程 Event Loop |
| 线程睡眠 | `Thread.sleep(ms)` | `Thread.sleep` | `setTimeout` |

---

## 2. 线程状态

- **NEW**：刚创建，未启动。
- **RUNNABLE**：正在运行或等待 CPU。
- **BLOCKED**：等待锁释放。
- **WAITING**：无限期等待（如 `wait()`）。
- **TIMED_WAITING**：限时等待（如 `sleep()`）。
- **TERMINATED**：执行完毕。

---

## 3. synchronized 关键字

用于解决多线程访问共享资源的竞争问题。

### 3.1 同步方法

```java
public class Counter {
    private int count = 0;

    public synchronized void increment() {
        count++;
    }

    public synchronized int getCount() {
        return count;
    }
}
```

### 3.2 同步代码块

```java
public void increment() {
    synchronized (this) {
        count++;
    }
}
```

### 3.3 静态同步方法

```java
public static synchronized void staticMethod() {
    // 锁的是类的 Class 对象
}
```

---

## 4. ExecutorService 与线程池

频繁创建和销毁线程开销很大。Java 提供了线程池来复用线程。

### 4.1 创建线程池

```java
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// 单线程池（适合串行任务）
ExecutorService singleExecutor = Executors.newSingleThreadExecutor();

// 固定大小线程池
ExecutorService fixedExecutor = Executors.newFixedThreadPool(4);
```

### 4.2 提交任务

```java
// 执行无返回值任务
executor.execute(() -> {
    System.out.println("Task running in thread pool");
});

// 执行有返回值任务
Future<Integer> future = executor.submit(() -> {
    return 42;
});
Integer result = future.get(); // 阻塞等待结果
```

### 4.3 关闭线程池

```java
executor.shutdown(); // 优雅关闭，等待任务完成
// executor.shutdownNow(); // 立即关闭
```

### 对比速查

| 概念 | Java | Objective-C | JavaScript |
|------|------|-------------|------------|
| 线程池 | `Executors.newFixedThreadPool()` | `NSOperationQueue` | — |
| 串行队列 | `newSingleThreadExecutor()` | `maxConcurrentOperationCount = 1` | — |
| 获取结果 | `Future.get()` | `NSOperation.completionBlock` | `Promise` |

---

## 5. Android 主线程限制

Android 有一个规则：**不能在主线程（UI 线程）中执行耗时操作**（如网络请求、文件读写）。否则会导致界面卡顿（ANR）。

```java
// 使用线程池在子线程执行耗时操作
ExecutorService executor = Executors.newSingleThreadExecutor();
executor.execute(() -> {
    // 耗时操作：如网络请求、数据库查询
    String data = loadDataFromNetwork();
    
    // 更新 UI 需要回到主线程
    runOnUiThread(() -> {
        textView.setText(data);
    });
});
```

在 Android 中，后续会学习 `Handler`、`runOnUiThread` 等方式将结果回调到主线程更新 UI。

---

## 6. 完整示例：多线程计数器

文件路径：`examples/ThreadCounter.java`

```java
public class ThreadCounter {
    private int count = 0;

    public synchronized void increment() {
        count++;
    }

    public int getCount() {
        return count;
    }

    public static void main(String[] args) throws InterruptedException {
        ThreadCounter counter = new ThreadCounter();

        // 创建 5 个线程，每个线程对计数器加 1000 次
        Thread[] threads = new Thread[5];
        for (int i = 0; i < 5; i++) {
            threads[i] = new Thread(() -> {
                for (int j = 0; j < 1000; j++) {
                    counter.increment();
                }
            });
            threads[i].start();
        }

        // 等待所有线程执行完毕
        for (Thread t : threads) {
            t.join();
        }

        System.out.println("最终结果: " + counter.getCount());  // 应为 5000
    }
}
```

---

## 6. 常见坑点

1. **调用 `run()` 而不是 `start()`**：`run()` 只是普通方法调用，不会创建新线程。
2. **`synchronized` 用错对象**：不同线程如果锁的不是同一个对象，同步会失效。
3. **`sleep()` 不释放锁**：`Thread.sleep()` 期间仍然持有锁。
4. **没有 `join()` 就打印结果**：主线程可能比子线程先执行完，导致结果不正确。
5. **并发修改集合**：多线程同时 `add/remove` `ArrayList` 会抛出 `ConcurrentModificationException`，应使用 `CopyOnWriteArrayList` 或 `Collections.synchronizedList`。

---

## 7. 今日作业

见 `exercises.md`。
