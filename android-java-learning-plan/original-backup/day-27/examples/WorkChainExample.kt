package com.example.day27

import android.content.Context
import androidx.work.*

/**
 * 演示：WorkManager 链式任务编排
 * CompressWorker -> UploadWorker（顺序执行）
 */

class CompressWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        // 执行图片压缩
        return Result.success()
    }
}

class UploadWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        // 执行上传（依赖压缩结果）
        return Result.success()
    }
}

object WorkChainExample {
    fun enqueueImageUpload(context: Context) {
        val compressWork = OneTimeWorkRequestBuilder<CompressWorker>().build()
        val uploadConstraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val uploadWork = OneTimeWorkRequestBuilder<UploadWorker>()
            .setConstraints(uploadConstraints)
            .build()

        WorkManager.getInstance(context)
            .beginWith(compressWork)
            .then(uploadWork)
            .enqueue()
    }
}
