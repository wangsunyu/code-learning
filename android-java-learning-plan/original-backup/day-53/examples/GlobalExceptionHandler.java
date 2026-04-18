package com.example.day53;

import android.content.Context;
import android.content.Intent;

import androidx.annotation.NonNull;

import java.io.File;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;

/**
 * 全局未捕获异常处理器。
 *
 * <p>崩溃前将堆栈和最近日志写入本地文件，并启动友好的错误边界页面，
 * 最后委托给系统默认 Handler 以生成 tombstone。</p>
 */
public class GlobalExceptionHandler implements Thread.UncaughtExceptionHandler {

    private static final int MAX_LOG_LINES = 10;
    private static final List<String> recentLogs = new ArrayList<>();

    private final Thread.UncaughtExceptionHandler defaultHandler;
    private final Context appContext;

    public GlobalExceptionHandler(@NonNull Context context,
                                  @NonNull Thread.UncaughtExceptionHandler defaultHandler) {
        this.appContext = context.getApplicationContext();
        this.defaultHandler = defaultHandler;
    }

    /**
     * 供业务代码调用，记录最近日志以便崩溃时附加到报告中。
     */
    public static void log(String message) {
        synchronized (recentLogs) {
            recentLogs.add(message);
            if (recentLogs.size() > MAX_LOG_LINES) {
                recentLogs.remove(0);
            }
        }
    }

    @Override
    public void uncaughtException(@NonNull Thread t, @NonNull Throwable e) {
        try {
            File dir = new File(appContext.getFilesDir(), "crash");
            if (!dir.exists()) {
                //noinspection ResultOfMethodCallIgnored
                dir.mkdirs();
            }
            File file = new File(dir, System.currentTimeMillis() + ".txt");
            try (PrintWriter pw = new PrintWriter(file)) {
                pw.println("Thread: " + t.getName());
                e.printStackTrace(pw);
                pw.println();
                pw.println("--- Recent Logs ---");
                synchronized (recentLogs) {
                    for (String log : recentLogs) {
                        pw.println(log);
                    }
                }
            }

            Intent intent = new Intent(appContext, ErrorBoundaryActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            appContext.startActivity(intent);
        } catch (Throwable ignored) {
            // best-effort: do not crash the crash handler
        } finally {
            defaultHandler.uncaughtException(t, e);
        }
    }
}
