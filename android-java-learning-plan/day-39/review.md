# Day 39 习题讲解与评分标准

## 评分维度（练习 1：子线程请求 + 主线程更新 UI）

| 维度 | 权重 | 说明 |
|------|------|------|
| 子线程执行 | 30% | 是否正确在子线程执行耗时操作 |
| UI 更新 | 35% | 是否正确切换到主线程更新 UI |
| 两种方式 | 20% | runOnUiThread 和 Handler 是否都实现 |
| 代码规范 | 15% | 命名、线程安全 |

---

## MainActivity.java 参考答案

```java
public class MainActivity extends AppCompatActivity {

    private TextView tvResult;
    private Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvResult = findViewById(R.id.tv_result);
        Button btnRunOnUi = findViewById(R.id.btn_run_on_ui);
        Button btnHandler = findViewById(R.id.btn_handler);

        btnRunOnUi.setOnClickListener(v -> loadWithRunOnUiThread());
        btnHandler.setOnClickListener(v -> loadWithHandler());
    }

    private void loadWithRunOnUiThread() {
        tvResult.setText("加载中...");
        new Thread(() -> {
            try {
                Thread.sleep(2000);
                runOnUiThread(() -> tvResult.setText("加载完成！（runOnUiThread）"));
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void loadWithHandler() {
        tvResult.setText("加载中...");
        new Thread(() -> {
            try {
                Thread.sleep(2000);
                mainHandler.post(() -> tvResult.setText("加载完成！（Handler）"));
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }).start();
    }
}
```

---

## 常见错误提醒

1. **在子线程直接更新 UI**：会抛出 CalledFromWrongThreadException。
2. **Handler 持有 Activity 引用导致内存泄漏**：非静态内部类会持有外部引用，Activity 销毁时 Handler 消息还在队列中。
3. **runOnUiThread 在 Activity 销毁后执行**：如果 Activity 已经 finish，更新 UI 没有意义。
4. **忘记调用 Looper.prepare()**：在子线程创建 Handler 时必须先 prepare。
5. **AsyncTask 被滥用**：已经废弃，不要在新的代码中使用。
