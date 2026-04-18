package com.example.day18;

import androidx.annotation.NonNull;
import java.io.IOException;
import java.security.MessageDigest;
import java.util.Map;
import java.util.TreeMap;
import okhttp3.FormBody;
import okhttp3.Interceptor;
import okhttp3.MultipartBody;
import okhttp3.Request;
import okhttp3.Response;

/**
 * 自定义签名拦截器（Application Interceptor）。
 * 为每个请求附加时间戳和 MD5 签名，不破坏原有请求体。
 * 支持 FormBody 和 MultipartBody 的只读读取。
 */
public class SignInterceptor implements Interceptor {

    private final String secretKey;

    public SignInterceptor(String secretKey) {
        this.secretKey = secretKey;
    }

    @NonNull
    @Override
    public Response intercept(@NonNull Chain chain) throws IOException {
        Request request = chain.request();
        long timestamp = System.currentTimeMillis() / 1000;
        String sign = computeSign(request, timestamp);

        Request newRequest = request.newBuilder()
                .header("X-Timestamp", String.valueOf(timestamp))
                .header("X-Sign", sign)
                .build();
        return chain.proceed(newRequest);
    }

    private String computeSign(Request request, long timestamp) {
        Map<String, String> params = new TreeMap<>();

        // 读取 URL query 参数
        if (request.url().querySize() > 0) {
            for (int i = 0; i < request.url().querySize(); i++) {
                String name = request.url().queryParameterName(i);
                String value = request.url().queryParameterValue(i);
                if (name != null && value != null) {
                    params.put(name, value);
                }
            }
        }

        // 读取 FormBody 参数（仅支持读取，不消费流）
        if (request.body() instanceof FormBody) {
            FormBody formBody = (FormBody) request.body();
            for (int i = 0; i < formBody.size(); i++) {
                params.put(formBody.name(i), formBody.value(i));
            }
        } else if (request.body() instanceof MultipartBody) {
            MultipartBody multipart = (MultipartBody) request.body();
            for (int i = 0; i < multipart.size(); i++) {
                MultipartBody.Part part = multipart.part(i);
                String disposition = part.headers().get("Content-Disposition");
                if (disposition != null) {
                    params.put("part_" + i, disposition);
                }
            }
        }

        params.put("timestamp", String.valueOf(timestamp));

        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> entry : params.entrySet()) {
            sb.append(entry.getKey()).append("=").append(entry.getValue()).append("&");
        }
        sb.append("secretKey=").append(secretKey);
        return md5(sb.toString());
    }

    private String md5(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] digest = md.digest(input.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
