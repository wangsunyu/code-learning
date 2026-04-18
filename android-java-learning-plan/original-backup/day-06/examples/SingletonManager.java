package com.example.day06;

import android.content.Context;

/**
 * 线程安全单例示例：DCL + volatile，且仅持有 ApplicationContext。
 */
public class SingletonManager {

    private static volatile SingletonManager sInstance;
    private final Context mAppContext;

    private SingletonManager(Context context) {
        mAppContext = context.getApplicationContext();
    }

    public static SingletonManager getInstance(Context context) {
        if (sInstance == null) {
            synchronized (SingletonManager.class) {
                if (sInstance == null) {
                    sInstance = new SingletonManager(context);
                }
            }
        }
        return sInstance;
    }
}
