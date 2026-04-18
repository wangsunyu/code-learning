package com.example.day32

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri

/**
 * 演示：Content Provider 的 onCreate 会阻塞应用启动，早于 Application.onCreate 执行。
 */
class SlowInitProvider : ContentProvider() {

    override fun onCreate(): Boolean {
        // 模拟耗时初始化，直接延长启动白屏时间
        Thread.sleep(500)
        return true
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor? = null

    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0
}
