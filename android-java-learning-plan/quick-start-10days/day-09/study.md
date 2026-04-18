# 第九天：Android 网络请求基础

## 学习目标
1. 理解 HTTP/HTTPS 基础，掌握 RESTful API 的基本调用方式。
2. 学会使用 OkHttp 发送 GET/POST 请求，处理请求头和响应体。
3. 掌握 JSON 数据的解析方法（原生 org.json 和 Gson 库）。
4. 理解 Android 主线程限制，学会将网络请求放到后台线程执行。

## 核心概念

### 1. HTTP 基础回顾
- **GET**：从服务器获取资源，参数附加在 URL 后（`?key=value`），有长度限制，幂等。
- **POST**：向服务器提交数据，参数放在请求体（body）中，无长度限制，非幂等。
- **请求头（Header）**：`Content-Type`（如 `application/json`）、`Authorization`（认证 token）、`User-Agent` 等。
- **响应码**：200（OK）、201（Created）、400（Bad Request）、401（Unauthorized）、404（Not Found）、500（Internal Server Error）。

### 2. Android 主线程限制
Android 4.0（API 14）起，系统禁止在主线程（UI 线程）执行网络请求，否则会抛出 `NetworkOnMainThreadException`。这是为了防止网络阻塞导致 UI 卡顿和 ANR。

解决方案：
- **AsyncTask**（已废弃，不推荐）：Android 提供的轻量级异步任务框架。
- **Thread + Handler**：在子线程执行网络请求，通过 Handler 将结果 post 到主线程更新 UI。
- **Callback/Listener**：现代框架（如 OkHttp）自带异步回调机制，在子线程执行请求，在回调中通过 `runOnUiThread()` 更新 UI。
- **Kotlin 协程 / Java Executor**：更现代的并发方案（进阶内容）。

### 3. OkHttp 基础用法
OkHttp 是 Square 开源的高性能 HTTP 客户端，是 Android 开发的事实标准：

```java
OkHttpClient client = new OkHttpClient();

Request request = new Request.Builder()
    .url("https://api.example.com/users")
    .build();

client.newCall(request).enqueue(new Callback() {
    @Override public void onFailure(Call call, IOException e) {
        // 失败处理
    }
    @Override public void onResponse(Call call, Response response) throws IOException {
        String body = response.body().string();
        // 解析并更新 UI（需切到主线程）
    }
});
```

POST 请求示例：
```java
RequestBody body = RequestBody.create(
    MediaType.parse("application/json"), 
    "{\"name\":\"Alice\"}");
Request request = new Request.Builder()
    .url("https://api.example.com/users")
    .post(body)
    .build();
```

### 4. JSON 解析
- **org.json（原生）**：`JSONObject`、`JSONArray`，无需额外依赖，但代码冗长且类型不安全。
- **Gson（Google）**：通过 `Gson.fromJson()` 将 JSON 直接映射为 Java 对象，简洁高效。需要定义与 JSON 结构对应的 POJO 类。

示例 JSON → POJO：
```json
{
  "id": 1,
  "title": "Hello",
  "completed": false
}
```

```java
public class Todo {
    int id;
    String title;
    boolean completed;
}
// Gson gson = new Gson();
// Todo todo = gson.fromJson(jsonString, Todo.class);
```

## 源码分析重点
1. `OkHttpClient.java`：连接池（ConnectionPool）和拦截器链（Interceptor Chain）的简化版设计。
2. `StrictMode.java`：理解 `detectNetwork()` 如何监控主线程网络请求并抛出异常。

## 最佳实践
1. 网络请求始终放在后台线程，UI 更新切回主线程。
2. 对网络请求结果做判空和异常处理，避免 NPE 和崩溃。
3. 敏感 API（如登录、支付）使用 HTTPS，不信任自签名证书时应做证书校验。
4. 图片、大文件下载使用 OkHttp 的流式读取，避免一次性加载到内存。
5. 在 `AndroidManifest.xml` 中声明 `INTERNET` 权限，这是最容易被遗忘的基础权限。

## 常见坑点
1. 在主线程调用 `OkHttp` 的同步方法 `execute()` 直接崩溃。
2. `response.body().string()` 只能调用一次，第二次调用返回空。
3. JSON 字段类型与 POJO 不匹配（如服务器返回字符串 `"true"` 但 POJO 是 `boolean`），导致 Gson 解析异常。
4. 未处理网络不可用的情况（如飞行模式），应用直接崩溃或无反馈。
5. 回调中直接操作 UI 控件，导致 `ViewRootImpl$CalledFromWrongThreadException`。
