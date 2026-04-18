package com.example.day53;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import androidx.annotation.NonNull;

import java.io.File;
import java.io.PrintWriter;
import java.util.Map;

/**
 * 轻量级 ANR 看门狗，检测主线程阻塞并导出所有线程堆栈。
 *
 * <p>建议仅在 debug / beta 构建中启用，避免线上运行时开销。</p>
 */
public class AnrWatchDog extends Thread {

    private static final long THRESHOLD_MS = 2000L;
    private static final long POLL_INTERVAL_MS = 500L;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final File outputDir;
    private volatile long lastTick = 0L;

    public AnrWatchDog(@NonNull File outputDir) {
        super("AnrWatchDog");
        this.outputDir = outputDir;
    }

    @Override
    public void run() {
        while (!isInterrupted()) {
            lastTick = 0L;
            mainHandler.post(() -> lastTick = SystemClock.elapsedRealtime());

            long slept = 0L;
            while (slept < THRESHOLD_MS) {
                try {
                    Thread.sleep(POLL_INTERVAL_MS);
                } catch (InterruptedException e) {
                    return;
                }
                slept += POLL_INTERVAL_MS;
            }

            long delta = SystemClock.elapsedRealtime() - lastTick;
            if (lastTick == 0L || delta >= THRESHOLD_MS) {
                dumpAllThreads();
            }
        }
    }

    private void dumpAllThreads() {
        if (!outputDir.exists()) {
            //noinspection ResultOfMethodCallIgnored
            outputDir.mkdirs();
        }
        File file = new File(outputDir, "anr_" + System.currentTimeMillis() + ".txt");
        try (PrintWriter pw = new PrintWriter(file)) {
            Map<Thread, StackTraceElement[]> stacks = Thread.getAllStackTraces();
            for (Map.Entry<Thread, StackTraceElement[]> entry : stacks.entrySet()) {
                pw.println("--- " + entry.getKey().getName() + " ---");
                for (StackTraceElement e : entry.getValue()) {
                    pw.println("\tat " + e);
                }
                pw.println();
            }
        } catch (Exception ignored) {
        }
    }
}
