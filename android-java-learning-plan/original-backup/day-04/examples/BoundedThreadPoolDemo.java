package com.example.day04;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 演示有界线程池 + CallerRunsPolicy 的行为。
 * core=2, max=4, queue=2，共 10 个任务。
 */
public final class BoundedThreadPoolDemo {

    public static void main(String[] args) throws InterruptedException {
        AtomicInteger counter = new AtomicInteger(1);
        ThreadPoolExecutor pool = new ThreadPoolExecutor(
                2,
                4,
                60L, TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(2),
                r -> new Thread(r, "Worker-" + counter.getAndIncrement()),
                new ThreadPoolExecutor.CallerRunsPolicy()
        );

        String callerName = Thread.currentThread().getName();
        for (int i = 1; i <= 10; i++) {
            final int taskId = i;
            pool.execute(() -> {
                String threadName = Thread.currentThread().getName();
                System.out.println("Task " + taskId + " running on " + threadName
                        + (threadName.equals(callerName) ? " [CALLER]" : ""));
                try {
                    Thread.sleep(500);
                } catch (InterruptedException ignored) {
                }
            });
        }

        pool.shutdown();
        pool.awaitTermination(1, TimeUnit.MINUTES);
    }
}
