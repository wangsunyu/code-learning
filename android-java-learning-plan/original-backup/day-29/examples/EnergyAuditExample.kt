package com.example.day29

import android.content.Context
import android.os.PowerManager

/**
 * 演示：唤醒锁泄漏审计与 Energy Profiler 关联
 */

class EnergyAuditExample(private val context: Context) {

    private var wakeLock: PowerManager.WakeLock? = null

    fun acquireWakeLock() {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "MyApp:AuditLock").apply {
            acquire(60 * 1000L)
        }
    }

    fun releaseWakeLockSafely() {
        wakeLock?.let {
            if (it.isHeld) {
                it.release()
            }
        }
        wakeLock = null
    }
}
