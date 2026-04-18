package com.example.day28

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.*
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

/**
 * 演示：Hilt 注入的 SyncWorker + CleanupWorker 链式任务
 */

@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val repository: NewsRepository
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            repository.refresh()
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    companion object {
        fun enqueuePeriodic(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.UNMETERED)
                .setRequiresBatteryNotLow(true)
                .build()

            val request = PeriodicWorkRequestBuilder<SyncWorker>(6, TimeUnit.HOURS)
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.MINUTES)
                .build()

            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(
                    "news_sync",
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
                )
        }
    }
}

class CleanupWorker(
    context: Context,
    params: WorkerParameters
) : Worker(context, params) {

    override fun doWork(): Result {
        // 清理 7 天前的旧数据
        return Result.success()
    }
}

object NewsWorkChain {
    fun scheduleMaintenance(context: Context) {
        val syncWork = OneTimeWorkRequestBuilder<SyncWorker>().build()
        val cleanupWork = OneTimeWorkRequestBuilder<CleanupWorker>().build()

        WorkManager.getInstance(context)
            .beginUniqueWork("news_maintenance", ExistingWorkPolicy.KEEP, syncWork)
            .then(cleanupWork)
            .enqueue()
    }
}
