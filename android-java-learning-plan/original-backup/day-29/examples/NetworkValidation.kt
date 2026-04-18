package com.example.day29

import android.net.TrafficStats
import android.os.Process
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

/**
 * 演示：用 TrafficStats 校验 Network Profiler 的数据准确性
 */

object NetworkValidation {

    private val client = OkHttpClient()

    @Throws(IOException::class)
    fun downloadAndValidate(url: String): ValidationResult {
        val uid = Process.myUid()
        val rxBefore = TrafficStats.getUidRxBytes(uid)
        val txBefore = TrafficStats.getUidTxBytes(uid)

        val request = Request.Builder().url(url).build()
        client.newCall(request).execute().use { response ->
            response.body?.byteString()
        }

        val rxAfter = TrafficStats.getUidRxBytes(uid)
        val txAfter = TrafficStats.getUidTxBytes(uid)

        return ValidationResult(
            rxDelta = rxAfter - rxBefore,
            txDelta = txAfter - txBefore
        )
    }

    data class ValidationResult(val rxDelta: Long, val txDelta: Long)
}
