# Day 38：Retrofit 入门 — 接口定义、注解、CallAdapter

## 学习目标

1. 理解 Retrofit 的作用和基本用法。
2. 掌握接口定义和常用注解。
3. 能使用 Retrofit 发起网络请求并解析响应。

## 前置知识

- Day 36 ~ Day 37 的内容。

---

## 1. 什么是 Retrofit

Retrofit 是一个**类型安全的 HTTP 客户端**，基于 OkHttp 封装。它通过注解将 HTTP API 转换为 Java 接口。

### Retrofit vs OkHttp

| 特性 | OkHttp | Retrofit |
|------|--------|----------|
| 层级 | 底层网络库 | 高层 HTTP 客户端 |
| 使用方式 | 手动构造 Request | 注解驱动 |
| JSON 解析 | 手动解析 | 自动集成 Converter |
| 代码量 | 较多 | 较少 |

---

## 2. 添加依赖

```gradle
dependencies {
    implementation 'com.squareup.retrofit2:retrofit:2.9.0'
    implementation 'com.squareup.retrofit2:converter-gson:2.9.0'
}
```

---

## 3. 定义 API 接口

```java
public interface ApiService {

    @GET("posts/{id}")
    Call<Post> getPost(@Path("id") int id);

    @GET("posts")
    Call<List<Post>> getPosts();

    @POST("posts")
    Call<Post> createPost(@Body Post post);

    @GET("posts")
    Call<List<Post>> searchPosts(@Query("userId") int userId);
}
```

### 常用注解

| 注解 | 作用 |
|------|------|
| `@GET` | GET 请求 |
| `@POST` | POST 请求 |
| `@PUT` | PUT 请求 |
| `@DELETE` | DELETE 请求 |
| `@Path` | URL 路径参数 |
| `@Query` | URL 查询参数 |
| `@Body` | 请求体（JSON） |
| `@Header` | 请求头 |

---

## 4. 创建 Retrofit 实例

```java
Retrofit retrofit = new Retrofit.Builder()
    .baseUrl("https://jsonplaceholder.typicode.com/")
    .addConverterFactory(GsonConverterFactory.create())
    .build();

ApiService apiService = retrofit.create(ApiService.class);
```

---

## 5. 发起请求

### 5.1 同步请求

```java
Call<Post> call = apiService.getPost(1);
Response<Post> response = call.execute();
if (response.isSuccessful()) {
    Post post = response.body();
}
```

### 5.2 异步请求（推荐）

```java
Call<Post> call = apiService.getPost(1);
call.enqueue(new Callback<Post>() {
    @Override
    public void onResponse(Call<Post> call, Response<Post> response) {
        if (response.isSuccessful()) {
            Post post = response.body();
            // Retrofit 的 Callback 默认在主线程回调，可直接更新 UI
        }
    }

    @Override
    public void onFailure(Call<Post> call, Throwable t) {
        t.printStackTrace();
    }
});
```

**注意**：Retrofit 的 `Callback.onResponse` 和 `onFailure` 默认在主线程回调（通过 Handler 切换）。

---

## 6. 完整示例：用 Retrofit 封装天气 API

文件路径：`examples/RetrofitWeather/`（完整 Android 项目）

```java
// 数据模型
public class WeatherResponse {
    private Main main;
    private String name;

    public static class Main {
        private double temp;
        private int humidity;
        // getter...
    }
    // getter...
}

// API 接口
public interface WeatherApi {
    @GET("data/2.5/weather")
    Call<WeatherResponse> getWeather(@Query("q") String city, @Query("appid") String apiKey);
}

// 使用
Retrofit retrofit = new Retrofit.Builder()
    .baseUrl("https://api.openweathermap.org/")
    .addConverterFactory(GsonConverterFactory.create())
    .build();

WeatherApi api = retrofit.create(WeatherApi.class);
api.getWeather("Beijing", "your_api_key").enqueue(new Callback<WeatherResponse>() {
    @Override
    public void onResponse(Call<WeatherResponse> call, Response<WeatherResponse> response) {
        if (response.isSuccessful()) {
            WeatherResponse weather = response.body();
            double temp = weather.getMain().getTemp();
        }
    }

    @Override
    public void onFailure(Call<WeatherResponse> call, Throwable t) {
        t.printStackTrace();
    }
});
```

---

## 7. 常见坑点

1. **baseUrl 必须以 `/` 结尾**：否则拼接路径时会出错。
2. **接口路径以 `/` 开头**：`@GET("/posts")` 会从域名根路径开始，`@GET("posts")` 会从 baseUrl 后开始。
3. **没有添加 ConverterFactory**：Retrofit 默认不解析 JSON，返回 ResponseBody。
4. **Call 只能执行一次**：execute() 或 enqueue() 后不能再次调用，需要重新创建 Call。
5. **@Body 的类没有无参构造器**：Gson 需要无参构造器来反序列化。

---

## 8. 今日作业

见 `exercises.md`。
