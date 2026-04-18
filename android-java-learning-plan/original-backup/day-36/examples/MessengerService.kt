package com.example.day36

import android.app.Service
import android.content.Intent
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.widget.Toast

/**
 * 基于 Messenger 的跨进程服务示例。
 * 适用于单向通知、简单指令下发等不需要同步返回值的场景。
 */
class MessengerService : Service() {

    private val handler = object : Handler(Looper.getMainLooper()) {
        override fun handleMessage(msg: Message) {
            when (msg.what) {
                MSG_SAY_HELLO -> {
                    val name = msg.data.getString("name") ?: "World"
                    Toast.makeText(applicationContext, "Hello, $name!", Toast.LENGTH_SHORT).show()
                }
                else -> super.handleMessage(msg)
            }
        }
    }

    private val messenger = Messenger(handler)

    override fun onBind(intent: Intent): IBinder {
        return messenger.binder
    }

    companion object {
        const val MSG_SAY_HELLO = 1
    }
}
