package com.example.day19

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/**
 * 演示同一个 Retrofit 实例同时支持 JSON 和 protobuf 接口。
 * ProtoConverterFactory 放在 GsonConverterFactory 之前，
 * 因为 protobuf 的返回类型是 MessageLite 子类，会被 ProtoConverterFactory 优先匹配。
 */
object RetrofitMixedFactoryDemo {

    fun createRetrofit(baseUrl: String): Retrofit {
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .addConverterFactory(ProtoConverterFactory())
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }
}
