package com.example.day17

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import java.io.File
import java.io.FileOutputStream

/**
 * 将 Bitmap 保存到公共 DCIM/MyApp 目录。
 * Android 10+ 使用 MediaStore + IS_PENDING；Android 9 及以下使用 File 直接写入。
 * 增加了异常处理与 openOutputStream 为空的安全检查。
 */
object MediaStoreSaver {

    private const val TAG = "MediaStoreSaver"

    fun saveBitmap(context: Context, bitmap: Bitmap, displayName: String): Uri? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, "DCIM/MyApp")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = context.contentResolver.insert(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values
            ) ?: return null

            try {
                val out = context.contentResolver.openOutputStream(uri)
                if (out == null) {
                    Log.e(TAG, "openOutputStream returned null for uri=$uri")
                    return null
                }
                out.use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 90, stream)
                }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
                uri
            } catch (e: Exception) {
                Log.e(TAG, "Failed to save bitmap", e)
                null
            }
        } else {
            val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM)
            val file = File(dir, "MyApp/$displayName").apply { parentFile?.mkdirs() }
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
            MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), null, null)
            Uri.fromFile(file)
        }
    }
}
