package com.example.day51;

import java.util.concurrent.TimeUnit;

import okhttp3.ConnectionPool;
import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.adapter.rxjava3.RxJava3CallAdapterFactory;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * 生产级网络栈配置。
 *
 * <p>提供单例 OkHttpClient，包含共享连接池、超时调优、
 * 日志拦截器（仅 debug 开启 BODY 级别）以及自定义 EnvelopeCallAdapterFactory。</p>
 */
public final class NetworkModule {

    private static final long CONNECT_TIMEOUT_SECONDS = 15;
    private static final long READ_TIMEOUT_SECONDS = 30;
    private static final long WRITE_TIMEOUT_SECONDS = 30;
    private static final int MAX_IDLE_CONNECTIONS = 5;
    private static final long KEEP_ALIVE_MINUTES = 5;

    private NetworkModule() {
    }

    public static OkHttpClient provideOkHttpClient(boolean debug) {
        OkHttpClient.Builder builder = new OkHttpClient.Builder();
        builder.connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .readTimeout(READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .writeTimeout(WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .connectionPool(new ConnectionPool(MAX_IDLE_CONNECTIONS, KEEP_ALIVE_MINUTES, TimeUnit.MINUTES));

        if (debug) {
            HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
            logging.setLevel(HttpLoggingInterceptor.Level.BODY);
            builder.addInterceptor(logging);
        }

        // 可在此添加认证刷新 Authenticator 和重试拦截器
        return builder.build();
    }

    public static Retrofit provideRetrofit(OkHttpClient client, String baseUrl) {
        return new Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                // EnvelopeCallAdapterFactory 必须在 RxJava3CallAdapterFactory 之前注册
                .addCallAdapterFactory(new EnvelopeCallAdapterFactory())
                .addCallAdapterFactory(RxJava3CallAdapterFactory.createSynchronous())
                .build();
    }
}
