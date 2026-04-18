package com.example.day18

import okhttp3.Cache
import okhttp3.CacheControl
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * 演示 OkHttp 缓存策略配置：
 * 1. 对特定接口在离线时强制返回缓存（max-stale=7 天）。
 * 2. 对实时性接口禁用缓存。
 * 3. 显式配置 50MB 磁盘缓存。
 */
object CacheControlConfig {

    fun createClient(cacheDir: File): OkHttpClient {
        val cache = Cache(cacheDir, 50L * 1024 * 1024) // 50MB
        return OkHttpClient.Builder()
            .cache(cache)
            .addInterceptor(CacheStrategyInterceptor())
            .build()
    }

    class CacheStrategyInterceptor : Interceptor {
        override fun intercept(chain: Interceptor.Chain): okhttp3.Response {
            val request = chain.request()
            val builder = request.newBuilder()

            when {
                request.url().encodedPath().contains("/api/news/list") -> {
                    // 离线时允许使用过期缓存最多 7 天
                    val cacheControl = CacheControl.Builder()
                        .maxStale(7, TimeUnit.DAYS)
                        .build()
                    builder.cacheControl(cacheControl)
                }
                request.url().encodedPath().contains("/api/stock/price") -> {
                    // 禁用缓存，强制网络请求
                    builder.cacheControl(CacheControl.FORCE_NETWORK)
                }
            }

            return chain.proceed(builder.build())
        }
    }
}
