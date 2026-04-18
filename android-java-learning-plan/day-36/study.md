# Day 36：HTTP 基础与 OkHttp 入门

## 学习目标

1. 理解 HTTP 请求的基本概念（GET/POST、请求头、响应码）。
2. 掌握 OkHttp 的基本用法，能发起同步和异步请求。
3. 了解 Android 网络权限的申请。

## 前置知识

- Day 29 ~ Day 35 的内容。

---

## 1. HTTP 基础

### 1.1 请求方法

| 方法 | 用途 |
|------|------|
| GET | 获取资源（参数在 URL 中） |
| POST | 提交数据（参数在请求体中） |
| PUT | 更新资源 |
| DELETE | 删除资源 |

### 1.2 常见响应码

| 状态码 | 含义 |
|--------|------|
| 200 | 成功 |
| 301/302 | 重定向 |
| 400 | 请求参数错误 |
| 401 | 未授权 |
| 403 | 禁止访问 |
| 404 | 资源不存在 |
| 500 | 服务器内部错误 |

### 1.3 请求头与响应头

常见请求头：
- `Content-Type`：请求体数据类型（如 `application/json`）
- `Authorization`：认证信息
- `User-Agent`：客户端标识

---

## 2. 添加网络权限

```xml
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
```

**注意**：Android 9+ 默认禁止明文 HTTP 传输，需要在 `AndroidManifest.xml` 中配置：

```xml
<application
    android:usesCleartextTraffic="true"
    ... >
</application>
```

生产环境应使用 HTTPS。

---

## 3. OkHttp 基本用法

### 对比速查

| 概念 | Android (OkHttp) | Objective-C (NSURLSession) | JavaScript (fetch) |
|------|-----------------|---------------------------|-------------------|
| 创建请求 | OkHttpClient + Request | NSURLSession + NSURLRequest | fetch(url, options) |
| 异步回调 | Callback.onResponse | completionHandler | Promise.then |
| GET 请求 | .url().build() | dataTaskWithURL | fetch(url) |
| POST JSON | RequestBody.create(json, JSON) | setHTTPBody | body: JSON.stringify |
| 拦截器 | addInterceptor | NSURLProtocol | fetch 拦截器需自行封装 |

### 3.1 添加依赖

```gradle
dependencies {
    implementation 'com.squareup.okhttp3:okhttp:4.12.0'
}
```

### 3.2 创建 OkHttpClient

```java
OkHttpClient client = new OkHttpClient();
```

### 3.3 同步 GET 请求

```java
Request request = new Request.Builder()
    .url("https://api.example.com/data")
    .build();

try (Response response = client.newCall(request).execute()) {
    if (response.isSuccessful()) {
        String responseBody = response.body().string();
        System.out.println(responseBody);
    }
} catch (IOException e) {
    e.printStackTrace();
}
```

### 3.4 异步 GET 请求（推荐）

```java
Request request = new Request.Builder()
    .url("https://api.example.com/data")
    .build();

client.newCall(request).enqueue(new Callback() {
    @Override
    public void onFailure(Call call, IOException e) {
        e.printStackTrace();
    }

    @Override
    public void onResponse(Call call, Response response) throws IOException {
        if (response.isSuccessful()) {
            String responseBody = response.body().string();
            // 注意：这里在子线程，不能直接更新 UI
        }
    }
});
```

### 3.5 POST 请求

```java
RequestBody body = new FormBody.Builder()
    .add("username", "Alice")
    .add("password", "123456")
    .build();

Request request = new Request.Builder()
    .url("https://api.example.com/login")
    .post(body)
    .build();
```

### 3.6 POST JSON

```java
MediaType JSON = MediaType.get("application/json; charset=utf-8");
String json = "{\"name\":\"Alice\",\"age\":25}";
RequestBody body = RequestBody.create(json, JSON);

Request request = new Request.Builder()
    .url("https://api.example.com/users")
    .post(body)
    .build();
```

---

## 4. 完整示例：用 OkHttp 请求天气 API

文件路径：`examples/OkHttpWeather/`（完整 Android 项目）

```java
public class WeatherApi {
    private OkHttpClient client = new OkHttpClient();

    public void getWeather(String city, WeatherCallback callback) {
        String url = "https://api.weather.com/v1/current?city=" + city;

        Request request = new Request.Builder()
            .url(url)
            .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                callback.onError(e.getMessage());
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                if (response.isSuccessful()) {
                    String json = response.body().string();
                    callback.onSuccess(json);
                } else {
                    callback.onError("请求失败: " + response.code());
                }
            }
        });
    }

    public interface WeatherCallback {
        void onSuccess(String json);
        void onError(String error);
    }
}
```

---

## 5. 常见坑点

1. **忘记添加 INTERNET 权限**：会抛出 `SecurityException`。
2. **在主线程做同步网络请求**：Android 4.0+ 会抛出 `NetworkOnMainThreadException`。
3. **异步回调中直接更新 UI**：`onResponse` 在子线程执行，需要用 Handler 或 runOnUiThread。
4. **response.body().string() 只能调用一次**：第二次调用会返回空字符串。
5. **没有关闭 Response**：应使用 try-with-resources 或在 finally 中关闭。

---

## 6. 今日作业

见 `exercises.md`。
