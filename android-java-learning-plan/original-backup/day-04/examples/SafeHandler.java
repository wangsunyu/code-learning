package com.example.day04;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import java.lang.ref.WeakReference;

/**
 * 无泄漏的 Handler 模式：使用静态嵌套类 + WeakReference 切断对 Activity 的强引用链。
 */
public final class SafeHandler {

    private SafeHandler() {}

    public static class H extends Handler {
        private final WeakReference<Activity> activityRef;

        public H(Activity activity) {
            super(Looper.getMainLooper());
            this.activityRef = new WeakReference<>(activity);
        }

        @Override
        public void handleMessage(Message msg) {
            Activity activity = activityRef.get();
            if (activity == null || activity.isDestroyed()) {
                return;
            }
            // 安全地更新 UI
        }
    }

    /** 在 onDestroy() 中调用，移除所有 pending 消息和 Runnable */
    public static void cleanup(Handler handler) {
        handler.removeCallbacksAndMessages(null);
    }
}
