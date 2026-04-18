package com.example.day02;

import java.util.concurrent.CountDownLatch;

/**
 * 演示 JMM happens-before 与 volatile 的可见性保证。
 *
 * 若将 ready 改为非 volatile，reader 线程可能永远循环，
 * 或观察到 value == 0，因为写操作之间缺乏 happens-before 边。
 */
public final class VisibilityDemo {

    private volatile boolean ready = false;
    private int value = 0;

    public void runDemo() throws InterruptedException {
        CountDownLatch latch = new CountDownLatch(1);

        Thread writer = new Thread(() -> {
            value = 42;
            ready = true; // volatile write
            latch.countDown();
        });

        Thread reader = new Thread(() -> {
            while (!ready) {
                // busy wait; volatile read 保证可见性
            }
            if (value != 42) {
                throw new AssertionError("Stale read: value=" + value);
            }
        });

        reader.start();
        writer.start();
        latch.await();
        reader.join(1000);
        if (reader.isAlive()) {
            reader.interrupt();
            throw new AssertionError("Reader hung — likely missing happens-before");
        }
    }
}
