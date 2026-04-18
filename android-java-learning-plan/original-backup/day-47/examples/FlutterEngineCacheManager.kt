package com.example.day47

import android.content.Context
import android.util.LruCache
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.embedding.engine.dart.DartExecutor

/**
 * Day 47 示例 2：FlutterEngine 缓存管理
 * 演示 LRU 缓存、预加载、安全释放
 */
class FlutterEngineCacheManager(private val context: Context) {
    private val cache = object : LruCache<String, FlutterEngine>(2) {
        override fun entryRemoved(
            evicted: Boolean,
            key: String?,
            oldValue: FlutterEngine?,
            newValue: FlutterEngine?
        ) {
            super.entryRemoved(evicted, key, oldValue, newValue)
            oldValue?.destroy()
        }
    }

    fun warmUp(engineId: String, initialRoute: String = "/home"): FlutterEngine {
        var engine = cache.get(engineId)
        if (engine == null) {
            engine = FlutterEngine(context)
            engine.navigationChannel.setInitialRoute(initialRoute)
            engine.dartExecutor.executeDartEntrypoint(
                DartExecutor.DartEntrypoint.createDefault()
            )
            cache.put(engineId, engine)
        }
        return engine
    }

    fun get(engineId: String): FlutterEngine? = cache.get(engineId)

    fun release(engineId: String) {
        cache.remove(engineId)?.destroy()
    }

    fun releaseAll() {
        while (cache.size() > 0) {
            val key = cache.snapshot().keySet().iterator().next()
            cache.remove(key)?.destroy()
        }
    }
}

/**
 * 在 Application.onCreate() 中使用：
 *
 * class MyApp : Application() {
 *     lateinit var engineCache: FlutterEngineCacheManager
 *     override fun onCreate() {
 *         super.onCreate()
 *         engineCache = FlutterEngineCacheManager(this)
 *         engineCache.warmUp("main", "/home")
 *     }
 * }
 *
 * 在 Activity.onDestroy() 中使用：
 *
 * override fun onDestroy() {
 *     super.onDestroy()
 *     (application as MyApp).engineCache.release("detail_engine")
 * }
 */
