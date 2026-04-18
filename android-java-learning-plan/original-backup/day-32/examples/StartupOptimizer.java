package com.example.day32;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 演示：基于 DAG 的极简异步初始化框架。
 * 无依赖任务在线程池并行执行；主线程任务在依赖完成后通过 Handler 调度到主线程。
 */
public class StartupOptimizer {

    private static final String TAG = "StartupOptimizer";
    private final ExecutorService mExecutor = Executors.newFixedThreadPool(2);
    private final Handler mMainHandler = new Handler(Looper.getMainLooper());
    private final List<Task> mTasks = new ArrayList<>();

    public StartupOptimizer addTask(@NonNull Task task) {
        mTasks.add(task);
        return this;
    }

    public void start() {
        Map<String, Task> taskMap = new HashMap<>();
        for (Task t : mTasks) {
            taskMap.put(t.name, t);
        }

        for (Task t : mTasks) {
            if (t.dependencies.isEmpty()) {
                executeTask(t, taskMap);
            }
        }
    }

    private void executeTask(@NonNull Task task, @NonNull Map<String, Task> taskMap) {
        Runnable runnable = () -> {
            long start = System.currentTimeMillis();
            try {
                task.run();
            } catch (Exception e) {
                Log.e(TAG, "Task " + task.name + " failed", e);
            }
            long cost = System.currentTimeMillis() - start;
            Log.d(TAG, "Task " + task.name + " finished in " + cost + " ms");

            for (Task next : mTasks) {
                if (next.dependencies.contains(task.name)) {
                    next.latch.countDown();
                    if (next.latch.getCount() == 0) {
                        executeTask(next, taskMap);
                    }
                }
            }
        };

        if (task.mainThread) {
            mMainHandler.post(() -> {
                try {
                    task.latch.await();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                runnable.run();
            });
        } else {
            mExecutor.execute(() -> {
                try {
                    task.latch.await();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                runnable.run();
            });
        }
    }

    public void shutdown() {
        mExecutor.shutdown();
    }

    public static abstract class Task {
        final String name;
        final List<String> dependencies;
        final boolean mainThread;
        final CountDownLatch latch;

        public Task(String name, List<String> dependencies, boolean mainThread) {
            this.name = name;
            this.dependencies = new ArrayList<>(dependencies);
            this.mainThread = mainThread;
            this.latch = new CountDownLatch(dependencies.size());
        }

        public abstract void run();
    }
}
