package com.example.day34

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * WorkManager 日志批量上传 Worker 示例。
 * 约束条件：仅在 Wi-Fi 连接且电量充足时执行。
 * Worker 内部读取本地缓存的日志文件，批量上传后删除已上传文件。
 */
class LogUploadWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val logDir = File(applicationContext.cacheDir, "logs")
        val logFiles = logDir.listFiles()?.filter { it.extension == "log" } ?: emptyList()
        if (logFiles.isEmpty()) {
            return Result.success()
        }

        // 模拟批量上传：将文件内容合并后上传
        val batch = logFiles.take(100)
        val payload = batch.joinToString("\n") { it.readText() }

        // 此处替换为真实的网络上传逻辑
        val success = uploadToServer(payload)
        return if (success) {
            batch.forEach { it.delete() }
            Result.success()
        } else {
            Result.retry()
        }
    }

    private fun uploadToServer(payload: String): Boolean {
        // 模拟上传成功
        return payload.isNotEmpty()
    }

    companion object {
        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.UNMETERED)
                .setRequiresBatteryNotLow(true)
                .build()

            val request = PeriodicWorkRequestBuilder<LogUploadWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .setBackoffCriteria(
                    androidx.work.BackoffPolicy.EXPONENTIAL,
                    androidx.work.PeriodicWorkRequest.MIN_BACKOFF_MILLIS,
                    java.util.concurrent.TimeUnit.MILLISECONDS
                )
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "log_upload_work",
                androidx.work.ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
