package com.example.day17

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Log
import androidx.documentfile.provider.DocumentFile
import java.io.File
import java.io.FileInputStream

/**
 * 基于 SAF 的文档备份管理器。
 * 用户选择目标目录后，通过 takePersistableUriPermission 持久化权限，
 * 应用重启后仍可访问。
 * 新增功能：
 * 1. 支持检查持久化权限是否仍然有效。
 * 2. 大文件备份时使用 ContentResolver.openOutputStream() 直接写入，避免 DocumentFile 逐字节 IPC。
 * 3. 支持可选的初始目录（EXTRA_INITIAL_URI）。
 */
class SafBackupManager(private val context: Context) {

    companion object {
        const val REQUEST_CODE_TREE = 1001
        private const val PREF_KEY_TREE_URI = "saf_tree_uri"
        private const val TAG = "SafBackupManager"
    }

    fun openTreePicker(activity: Activity, initialUri: Uri? = null) {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
            initialUri?.let {
                putExtra(DocumentsContract.EXTRA_INITIAL_URI, it)
            }
        }
        activity.startActivityForResult(intent, REQUEST_CODE_TREE)
    }

    fun handleActivityResult(requestCode: Int, resultCode: Int, data: Intent?): Boolean {
        if (requestCode != REQUEST_CODE_TREE || resultCode != Activity.RESULT_OK) return false
        val treeUri = data?.data ?: return false
        context.contentResolver.takePersistableUriPermission(
            treeUri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        )
        context.getSharedPreferences("saf_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString(PREF_KEY_TREE_URI, treeUri.toString())
            .apply()
        return true
    }

    fun hasPersistedPermission(): Boolean {
        val uriString = context.getSharedPreferences("saf_prefs", Context.MODE_PRIVATE)
            .getString(PREF_KEY_TREE_URI, null) ?: return false
        val uri = Uri.parse(uriString)
        return context.contentResolver.persistedUriPermissions.any {
            it.uri == uri && it.isWritePermission
        }
    }

    /**
     * 将本地文件复制到用户授权的 SAF 目录下。
     * 使用 ContentResolver.openOutputStream() 直接获取输出流，提升大文件写入性能。
     */
    fun backupFile(localFile: File, displayName: String): Boolean {
        val uriString = context.getSharedPreferences("saf_prefs", Context.MODE_PRIVATE)
            .getString(PREF_KEY_TREE_URI, null) ?: return false
        val treeUri = Uri.parse(uriString)
        val destDir = DocumentFile.fromTreeUri(context, treeUri) ?: return false
        val existing = destDir.findFile(displayName)
        existing?.delete()
        val destFile = destDir.createFile("application/octet-stream", displayName) ?: return false

        return try {
            context.contentResolver.openOutputStream(destFile.uri, "w")?.use { out ->
                FileInputStream(localFile).use { input ->
                    input.copyTo(out)
                }
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "backupFile failed", e)
            false
        }
    }

    /**
     * 获取已持久化的目录 URI，若权限无效则返回 null。
     */
    fun getPersistedTreeUri(): Uri? {
        if (!hasPersistedPermission()) return null
        val uriString = context.getSharedPreferences("saf_prefs", Context.MODE_PRIVATE)
            .getString(PREF_KEY_TREE_URI, null) ?: return null
        return Uri.parse(uriString)
    }
}
