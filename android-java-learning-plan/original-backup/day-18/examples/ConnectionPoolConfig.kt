package com.example.day18

import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/**
 * 演示 OkHttp 连接池调优配置。
 * 适用于高频短连接场景（如图片上传服务）。
 */
object ConnectionPoolConfig {

    fun createClient(): OkHttpClient {
        // 最大空闲连接数 20，保活时间 10 分钟
        val connectionPool = ConnectionPool(20, 10, TimeUnit.MINUTES)

        return OkHttpClient.Builder()
            .connectionPool(connectionPool)
            .protocols(listOf(okhttp3.Protocol.HTTP_2, okhttp3.Protocol.HTTP_1_1))
            .build()
    }
}
