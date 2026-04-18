# Day 16 习题讲解与评分标准

## 评分维度（练习 1：生命周期日志追踪）

| 维度 | 权重 | 说明 |
|------|------|------|
| 日志完整性 | 30% | 是否在所有生命周期方法中都添加了日志 |
| 计数器功能 | 30% | 计数器是否能正确增加和显示 |
| 状态保存 | 30% | 旋转屏幕后计数器是否能正确恢复 |
| 分析能力 | 10% | 是否能解释生命周期回调的顺序 |

---

## MainActivity.java 参考答案

```java
public class MainActivity extends AppCompatActivity {
    private static final String TAG = "Lifecycle";
    private int counter = 0;
    private TextView tvCounter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        Log.d(TAG, "onCreate called");

        tvCounter = findViewById(R.id.tv_counter);
        Button btnIncrement = findViewById(R.id.btn_increment);

        if (savedInstanceState != null) {
            counter = savedInstanceState.getInt("counter", 0);
        }
        updateCounter();

        btnIncrement.setOnClickListener(v -> {
            counter++;
            updateCounter();
        });
    }

    private void updateCounter() {
        tvCounter.setText("计数: " + counter);
    }

    @Override
    protected void onStart() {
        super.onStart();
        Log.d(TAG, "onStart called");
    }

    @Override
    protected void onResume() {
        super.onResume();
        Log.d(TAG, "onResume called");
    }

    @Override
    protected void onPause() {
        super.onPause();
        Log.d(TAG, "onPause called");
    }

    @Override
    protected void onStop() {
        super.onStop();
        Log.d(TAG, "onStop called");
    }

    @Override
    protected void onRestart() {
        super.onRestart();
        Log.d(TAG, "onRestart called");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Log.d(TAG, "onDestroy called");
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        Log.d(TAG, "onSaveInstanceState called");
        outState.putInt("counter", counter);
    }
}
```

---

## 常见错误提醒

1. **日志写在了错误的方法中**：比如把 `onResume` 的日志写到了 `onStart` 中。
2. **没有在 `onSaveInstanceState` 中保存状态**：旋转屏幕后数据丢失。
3. **`savedInstanceState` 为空时没有初始化**：导致 `NullPointerException` 或数据为 0。
4. **`onCreate` 中没有先调用 `super.onCreate`**：会导致崩溃。
5. **混淆了生命周期顺序**：`onRestart` 只在从 `onStop` 返回时调用，第一次启动不会调用。
