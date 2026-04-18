package com.example.day02;

import android.app.Activity;
import android.os.Handler;
import android.os.Message;
import java.lang.ref.WeakReference;

public class SafeHandler extends Handler {
    private final WeakReference<Activity> ref;

    public SafeHandler(Activity activity) {
        this.ref = new WeakReference<>(activity);
    }

    @Override
    public void handleMessage(Message msg) {
        Activity activity = ref.get();
        if (activity != null && !activity.isFinishing()) {
            // 安全地更新 UI
        }
    }
}
