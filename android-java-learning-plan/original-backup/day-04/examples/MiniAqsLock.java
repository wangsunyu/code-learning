package com.example.day04;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.AbstractQueuedSynchronizer;

/**
 * 基于 AbstractQueuedSynchronizer 的非重入互斥锁。
 *
 * AQS 负责排队、阻塞、唤醒；子类 Sync 只决定 state 如何映射到获取/释放语义。
 */
public final class MiniAqsLock {

    private final Sync sync = new Sync();

    private static final class Sync extends AbstractQueuedSynchronizer {
        @Override
        protected boolean tryAcquire(int acquires) {
            // 非重入：state 必须为 0，然后通过 CAS 设为 1
            return compareAndSetState(0, 1);
        }

        @Override
        protected boolean tryRelease(int releases) {
            // 直接清 0；必须返回 true，否则 AQS 不会唤醒后继节点
            setState(0);
            return true;
        }
    }

    public void lock() {
        sync.acquire(1);
    }

    public void unlock() {
        sync.release(1);
    }

    public boolean tryLock(long timeout, TimeUnit unit) throws InterruptedException {
        return sync.tryAcquireNanos(1, unit.toNanos(timeout));
    }

    /** 压力测试：4 个线程各对共享计数器自增 100,000 次 */
    public static void main(String[] args) throws InterruptedException {
        MiniAqsLock lock = new MiniAqsLock();
        AtomicInteger counter = new AtomicInteger(0);
        int iterations = 100_000;
        int threads = 4;

        Runnable task = () -> {
            for (int i = 0; i < iterations; i++) {
                lock.lock();
                try {
                    counter.incrementAndGet();
                } finally {
                    lock.unlock();
                }
            }
        };

        Thread[] ts = new Thread[threads];
        for (int i = 0; i < threads; i++) {
            ts[i] = new Thread(task);
            ts[i].start();
        }
        for (Thread t : ts) {
            t.join();
        }

        int expected = threads * iterations;
        if (counter.get() != expected) {
            throw new AssertionError("Expected " + expected + " but got " + counter.get());
        }
        System.out.println("OK: counter = " + counter.get());
    }
}
