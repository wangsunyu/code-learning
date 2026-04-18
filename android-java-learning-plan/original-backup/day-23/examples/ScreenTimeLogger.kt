package com.example.day23

import android.util.Log
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner

/**
 * Lifecycle-aware screen time logger.
 * Attach to any LifecycleOwner to track resume/pause without leaking the owner.
 */
class ScreenTimeLogger : DefaultLifecycleObserver {

    override fun onResume(owner: LifecycleOwner) {
        Log.d(TAG, "onResume: ${owner.javaClass.simpleName} at ${System.currentTimeMillis()}")
    }

    override fun onPause(owner: LifecycleOwner) {
        Log.d(TAG, "onPause: ${owner.javaClass.simpleName} at ${System.currentTimeMillis()}")
    }

    companion object {
        private const val TAG = "ScreenTimeLogger"
    }
}
