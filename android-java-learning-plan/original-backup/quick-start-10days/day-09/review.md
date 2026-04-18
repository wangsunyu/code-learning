# 第九天作业批改标准

## 评分维度
| 维度 | 权重 |
|------|------|
| OkHttp 使用 | 35% |
| JSON 解析 | 25% |
| 线程安全 | 25% |
| 异常处理 | 15% |

## 逐题讲解

### 练习 1
```java
OkHttpClient client = new OkHttpClient();
Request request = new Request.Builder()
    .url("https://jsonplaceholder.typicode.com/posts/1")
    .build();
client.newCall(request).enqueue(new Callback() {
    @Override public void onFailure(Call call, IOException e) {
        e.printStackTrace();
    }
    @Override public void onResponse(Call call, Response response) throws IOException {
        String body = response.body().string();
        Log.d("Network", body);
    }
});
```

### 练习 2
```java
public class Todo {
    int id;
    String title;
    boolean completed;
}

Gson gson = new Gson();
Type listType = new TypeToken<List<Todo>>(){}.getType();
List<Todo> todos = gson.fromJson(jsonString, listType);
for (Todo todo : todos) {
    Log.d("Todo", todo.title);
}
```

### 练习 3
```java
RequestBody body = RequestBody.create(
    MediaType.parse("application/json"),
    "{\"username\":\"admin\",\"password\":\"123456\"}");
Request request = new Request.Builder()
    .url("https://httpbin.org/post")
    .post(body)
    .build();
```

### 练习 4
```java
client.newCall(request).enqueue(new Callback() {
    @Override public void onResponse(Call call, Response response) throws IOException {
        final String title = parseTitle(response.body().string());
        runOnUiThread(() -> textView.setText(title));
    }
});
```
或使用 `Handler(Looper.getMainLooper()).post(...)`。

### 练习 5
```java
OkHttpClient client = new OkHttpClient.Builder()
    .connectTimeout(10, TimeUnit.SECONDS)
    .build();

// 在 onResponse 中检查响应码
int code = response.code();
if (code == 404) {
    runOnUiThread(() -> Toast.makeText(..., "资源不存在", Toast.LENGTH_SHORT).show());
}
```

**常见错误**：未切主线程就弹 Toast；response.body() 读取两次导致第二次为空。
