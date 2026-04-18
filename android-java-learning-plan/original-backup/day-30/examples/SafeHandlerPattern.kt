package com.example.day30

import android.app.Activity
import android.os.Handler
import android.os.Looper
import java.lang.ref.WeakReference

/**
 * 演示：使用 static 内部类 + WeakReference 避免 Handler 导致的 Activity 泄漏
 */
class SafeHandlerPattern {

    private val handler = Handler(Looper.getMainLooper())

    fun postDelayedAction(activity: Activity) {
        // 切勿在此处使用匿名内部 Runnable，它会通过 synthetic this$0 捕获 Activity
        handler.postDelayed(
            SafeRunnable(activity),
            30_000L
        )
    }

    fun clear() {
        handler.removeCallbacksAndMessages(null)
    }

    private class SafeRunnable(activity: Activity) : Runnable {
        private val activityRef = WeakReference(activity)

        override fun run() {
            val act = activityRef.get() ?: return
            if (act.isFinishing || act.isDestroyed) return
            // 安全地操作 Activity UI
            act.title = "Delayed update applied"
        }
    }
}
