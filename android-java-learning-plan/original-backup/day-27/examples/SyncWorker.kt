package com.example.day27

import android.content.Context
import androidx.work.*
import java.util.concurrent.TimeUnit

/**
 * 演示：带约束条件、指数退避、输入数据的周期性 SyncWorker
 */

class SyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val userId = inputData.getString("user_id") ?: return Result.failure()
        return try {
            // 幂等同步逻辑
            syncNewsForUser(userId)
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    private suspend fun syncNewsForUser(userId: String) {
        // 网络请求 + 本地数据库写入
    }

    companion object {
        fun enqueue(context: Context, userId: String) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.UNMETERED)
                .setRequiresBatteryNotLow(true)
                .build()

            val request = PeriodicWorkRequestBuilder<SyncWorker>(6, TimeUnit.HOURS)
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.MINUTES)
                .setInputData(workDataOf("user_id" to userId))
                .build()

            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(
                    "sync_news_$userId",
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
                )
        }
    }
}
