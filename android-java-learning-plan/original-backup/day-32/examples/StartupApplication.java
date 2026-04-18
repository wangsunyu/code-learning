package com.example.day32;

import android.app.Application;
import android.util.Log;

import java.util.Arrays;
import java.util.Collections;

/**
 * 演示：在 Application.onCreate 中集成 StartupOptimizer，将耗时初始化任务移到后台线程 DAG 执行。
 */
public class StartupApplication extends Application {

    private static final String TAG = "StartupApplication";

    @Override
    public void onCreate() {
        super.onCreate();

        StartupOptimizer optimizer = new StartupOptimizer();

        // 任务 A：分析 SDK 初始化（无依赖，后台线程）
        optimizer.addTask(new StartupOptimizer.Task("analytics", Collections.emptyList(), false) {
            @Override
            public void run() {
                try {
                    Thread.sleep(300);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                Log.d(TAG, "Analytics initialized");
            }
        });

        // 任务 B：网络配置（依赖 analytics，后台线程）
        optimizer.addTask(new StartupOptimizer.Task("network", Collections.singletonList("analytics"), false) {
            @Override
            public void run() {
                Log.d(TAG, "Network config applied");
            }
        });

        // 任务 C：UI 主题缓存（无依赖，主线程）
        optimizer.addTask(new StartupOptimizer.Task("ui_theme", Collections.emptyList(), true) {
            @Override
            public void run() {
                Log.d(TAG, "UI theme loaded");
            }
        });

        // 任务 D：路由初始化（依赖 network + ui_theme，主线程）
        optimizer.addTask(new StartupOptimizer.Task("router", Arrays.asList("network", "ui_theme"), true) {
            @Override
            public void run() {
                Log.d(TAG, "Router initialized on main thread");
            }
        });

        optimizer.start();
    }
}
