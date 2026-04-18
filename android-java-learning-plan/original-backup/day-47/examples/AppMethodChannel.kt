package com.example.day47

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.webkit.URLUtil
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel
import java.util.concurrent.Executors

/**
 * Day 47 示例 1：MethodChannel 原生端实现
 * 演示如何向 Flutter 暴露应用版本、浏览器打开、文本分享能力
 */
class AppMethodChannel(private val activity: Activity) {
    companion object {
        const val CHANNEL = "com.example.news/app"
    }

    private var methodChannel: MethodChannel? = null
    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    fun register(engine: FlutterEngine) {
        methodChannel = MethodChannel(engine.dartExecutor.binaryMessenger, CHANNEL).apply {
            setMethodCallHandler { call, result ->
                when (call.method) {
                    "getAppVersion" -> {
                        result.success("2.3.1")
                    }
                    "openBrowser" -> {
                        val url = call.argument<String>("url")
                        if (url.isNullOrEmpty() || !URLUtil.isValidUrl(url)) {
                            result.error("INVALID_URL", "URL 不合法: $url", null)
                            return@setMethodCallHandler
                        }
                        try {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                            activity.startActivity(intent)
                            result.success(true)
                        } catch (e: Exception) {
                            result.error("OPEN_FAILED", e.message, null)
                        }
                    }
                    "shareText" -> {
                        val text = call.argument<String>("text")
                        if (text.isNullOrEmpty()) {
                            result.error("INVALID_TEXT", "文本不能为空", null)
                            return@setMethodCallHandler
                        }
                        // 模拟：如果需要在分享前查询数据库
                        executor.execute {
                            // 子线程执行查询
                            val validatedText = text.trim()
                            mainHandler.post {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, validatedText)
                                }
                                activity.startActivity(Intent.createChooser(intent, "分享到"))
                                result.success(true)
                            }
                        }
                    }
                    else -> result.notImplemented()
                }
            }
        }
    }

    fun unregister() {
        methodChannel?.setMethodCallHandler(null)
        methodChannel = null
        executor.shutdown()
    }
}
