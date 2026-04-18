package com.example.day16;

import android.database.sqlite.SQLiteDatabase;

public class WalBenchmark {

    public static void runBenchmark(SQLiteDatabase db) {
        // 测试 WAL 模式 vs Journal 模式
        // 1. 创建表
        db.execSQL("CREATE TABLE IF NOT EXISTS perf_test (id INTEGER PRIMARY KEY, data TEXT)");
        
        // 2. 写入线程
        new Thread(() -> {
            long start = System.currentTimeMillis();
            db.beginTransaction();
            for (int i = 0; i < 1000; i++) {
                db.execSQL("INSERT INTO perf_test (data) VALUES (?)", new Object[]{"data_" + i});
            }
            db.setTransactionSuccessful();
            db.endTransaction();
            long cost = System.currentTimeMillis() - start;
            android.util.Log.d("WALBenchmark", "Write cost: " + cost + "ms");
        }).start();
        
        // 3. 读取线程
        new Thread(() -> {
            long totalLatency = 0;
            for (int i = 0; i < 100; i++) {
                long start = System.currentTimeMillis();
                db.rawQuery("SELECT * FROM perf_test ORDER BY id DESC LIMIT 50", null);
                totalLatency += System.currentTimeMillis() - start;
                try {
                    Thread.sleep(10);
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }
            android.util.Log.d("WALBenchmark", "Avg read latency: " + (totalLatency / 100) + "ms");
        }).start();
    }
}
