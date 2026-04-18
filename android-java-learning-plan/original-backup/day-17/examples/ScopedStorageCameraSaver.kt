package com.example.day17

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import java.io.File
import java.io.FileOutputStream

/**
 * 相机应用的照片保存策略示例。
 * 统一封装 Android 10+ 与 Android 9 及以下的保存逻辑，
 * 确保照片能被系统图库立即识别。
 */
object ScopedStorageCameraSaver {

    private const val TAG = "CameraSaver"

    /**
     * 将拍摄的照片字节数组保存到 DCIM/MyCameraApp/ 目录。
     * @param bytes JPEG 字节数组
     * @param displayName 文件名，如 "IMG_20240101_120000.jpg"
     * @return 保存后的 Uri，失败返回 null
     */
    fun savePhoto(context: Context, bytes: ByteArray, displayName: String): Uri? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            saveViaMediaStore(context, bytes, displayName)
        } else {
            saveViaFile(context, bytes, displayName)
        }
    }

    private fun saveViaMediaStore(context: Context, bytes: ByteArray, displayName: String): Uri? {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, "DCIM/MyCameraApp")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = context.contentResolver.insert(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values
        ) ?: return null

        return try {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(bytes)
            } ?: run {
                Log.e(TAG, "openOutputStream returned null")
                return null
            }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            context.contentResolver.update(uri, values, null, null)
            uri
        } catch (e: Exception) {
            Log.e(TAG, "saveViaMediaStore failed", e)
            null
        }
    }

    private fun saveViaFile(context: Context, bytes: ByteArray, displayName: String): Uri? {
        val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM)
        val file = File(dir, "MyCameraApp/$displayName").apply { parentFile?.mkdirs() }
        FileOutputStream(file).use { out ->
            out.write(bytes)
        }
        MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf("image/jpeg"), null)
        return Uri.fromFile(file)
    }
}
