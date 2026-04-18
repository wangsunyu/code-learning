# Day 36 习题讲解与评分标准

## 评分维度（练习 1：用 OkHttp 请求天气数据）

| 维度 | 权重 | 说明 |
|------|------|------|
| OkHttp 使用 | 35% | 是否正确创建 Request 和 enqueue |
| 异步处理 | 25% | 是否在子线程请求，主线程更新 UI |
| 错误处理 | 20% | 是否处理了网络错误 |
| JSON 显示 | 20% | 是否正确解析和显示数据 |

---

## MainActivity.java 参考答案

```java
public class MainActivity extends AppCompatActivity {

    private TextView tvResult;
    private OkHttpClient client = new OkHttpClient();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvResult = findViewById(R.id.tv_result);
        Button btnLoad = findViewById(R.id.btn_load);

        btnLoad.setOnClickListener(v -> loadData());
    }

    private void loadData() {
        Request request = new Request.Builder()
            .url("https://jsonplaceholder.typicode.com/posts/1")
            .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> {
                    Toast.makeText(MainActivity.this, "请求失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                if (response.isSuccessful()) {
                    String json = response.body().string();
                    runOnUiThread(() -> tvResult.setText(json));
                } else {
                    runOnUiThread(() -> {
                        Toast.makeText(MainActivity.this, "响应码: " + response.code(), Toast.LENGTH_SHORT).show();
                    });
                }
            }
        });
    }
}
```

---

## 常见错误提醒

1. **在主线程调用 execute()**：Android 4.0+ 会抛出 NetworkOnMainThreadException。
2. **异步回调中直接更新 UI**：onResponse 在子线程，必须用 runOnUiThread 或 Handler。
3. **忘记添加 INTERNET 权限**：应用无法访问网络。
4. **response.body().string() 调用多次**：第二次会返回空字符串。
5. **没有处理 HTTPS 证书问题**：测试环境可能使用自签名证书，需要配置信任策略。
