# Day 41：网络状态监听与错误处理

## 学习目标

1. 掌握监听网络状态变化的方法。
2. 了解常见的网络错误处理策略。
3. 能在无网络时显示友好提示。

## 前置知识

- Day 36 ~ Day 40 的内容。

---

## 1. 监听网络状态

### 1.1 判断当前网络是否可用

```java
public static boolean isNetworkAvailable(Context context) {
    ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
    NetworkInfo activeNetwork = cm.getActiveNetworkInfo();
    return activeNetwork != null && activeNetwork.isConnected();
}
```

### 1.2 监听网络变化

```java
public class NetworkReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (isNetworkAvailable(context)) {
            Toast.makeText(context, "网络已连接", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(context, "网络已断开", Toast.LENGTH_SHORT).show();
        }
    }
}
```

在 AndroidManifest.xml 中注册：

```xml
<receiver android:name=".NetworkReceiver">
    <intent-filter>
        <action android:name="android.net.conn.CONNECTIVITY_CHANGE" />
    </intent-filter>
</receiver>
```

---

## 2. 常见网络错误处理

### 2.1 超时处理

```java
OkHttpClient client = new OkHttpClient.Builder()
    .connectTimeout(10, TimeUnit.SECONDS)  // 连接超时
    .readTimeout(30, TimeUnit.SECONDS)     // 读取超时
    .writeTimeout(30, TimeUnit.SECONDS)    // 写入超时
    .build();
```

### 2.2 重试机制

```java
// OkHttp 添加重试拦截器
client.newBuilder().addInterceptor(chain -> {
    Request request = chain.request();
    Response response = chain.proceed(request);
    int retryCount = 0;
    while (!response.isSuccessful() && retryCount < 3) {
        retryCount++;
        response = chain.proceed(request);
    }
    return response;
});
```

### 2.3 无网络提示

```java
if (!isNetworkAvailable(this)) {
    Toast.makeText(this, "无网络连接，请检查网络", Toast.LENGTH_LONG).show();
    return;
}
```

---

## 3. 完整示例：无网络时显示缓存数据

文件路径：`examples/NetworkErrorHandler/`（完整 Android 项目）

```java
public class NewsActivity extends AppCompatActivity {

    private TextView tvStatus;
    private RecyclerView recyclerView;
    private NewsAdapter adapter;
    private List<News> cachedNews = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_news);

        tvStatus = findViewById(R.id.tv_status);
        recyclerView = findViewById(R.id.recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        loadNews();
    }

    private void loadNews() {
        if (!isNetworkAvailable(this)) {
            tvStatus.setText("无网络，显示缓存数据");
            tvStatus.setVisibility(View.VISIBLE);
            showCachedNews();
            return;
        }

        tvStatus.setVisibility(View.GONE);
        // 发起网络请求...
    }

    private void showCachedNews() {
        adapter = new NewsAdapter(cachedNews);
        recyclerView.setAdapter(adapter);
    }

    private boolean isNetworkAvailable(Context context) {
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo info = cm.getActiveNetworkInfo();
        return info != null && info.isConnected();
    }
}
```

---

## 4. 常见坑点

1. **没有处理无网络情况**：直接发起请求导致长时间等待后报错。
2. **ConnectivityManager 返回 null**：某些设备上可能为 null，需要判空。
3. **广播接收器在 Android 7.0+ 受限**：隐式广播（如 CONNECTIVITY_CHANGE）在后台应用不再接收。
4. **超时时间设置不合理**：太短导致正常网络也超时，太长导致用户等待太久。
5. **没有保存失败请求**：网络恢复后没有自动重试之前失败的请求。

---

## 5. 今日作业

见 `exercises.md`。
