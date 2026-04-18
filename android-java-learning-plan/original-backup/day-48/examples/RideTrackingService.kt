package com.example.day48

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import android.app.ForegroundServiceStartNotAllowedException

/**
 * Day 48 示例 2：Android 14 兼容的前台定位服务
 * 演示前台服务类型声明、异常捕获与降级通知
 */
class RideTrackingService : Service() {

    companion object {
        const val CHANNEL_ID = "ride_tracking"

        fun start(context: Context) {
            try {
                ContextCompat.startForegroundService(
                    context,
                    Intent(context, RideTrackingService::class.java)
                )
            } catch (e: ForegroundServiceStartNotAllowedException) {
                NotificationManagerCompat.from(context).notify(
                    2,
                    NotificationCompat.Builder(context, CHANNEL_ID)
                        .setContentTitle("骑行记录已暂停")
                        .setContentText("请点击重新打开 App 继续记录")
                        .setSmallIcon(android.R.drawable.ic_dialog_info)
                        .setContentIntent(
                            PendingIntent.getActivity(
                                context,
                                0,
                                context.packageManager.getLaunchIntentForPackage(context.packageName),
                                PendingIntent.FLAG_IMMUTABLE
                            )
                        )
                        .build()
                )
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(1, buildNotification())
        // 开始 GPS 轨迹记录...
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun buildNotification(): Notification {
        val pauseIntent = PendingIntent.getService(
            this, 0,
            Intent(this, RideTrackingService::class.java).setAction("PAUSE"),
            PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this, 1,
            Intent(this, RideTrackingService::class.java).setAction("STOP"),
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("正在记录骑行轨迹")
            .setContentText("骑行中，GPS 定位正常")
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .addAction(android.R.drawable.ic_media_pause, "暂停", pauseIntent)
            .addAction(android.R.drawable.ic_delete, "结束", stopIntent)
            .setOngoing(true)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "骑行记录",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }
}
