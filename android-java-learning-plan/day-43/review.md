# Day 43 习题讲解与评分标准

## 评分维度（练习 1：计数器 ViewModel）

| 维度 | 权重 | 说明 |
|------|------|------|
| ViewModel 创建 | 30% | 是否正确继承 ViewModel |
| 功能实现 | 30% | 增减功能是否正确 |
| 生命周期测试 | 30% | 旋转屏幕后数据是否保留 |
| 代码规范 | 10% | 命名、结构 |

---

## CounterViewModel.java 参考答案

```java
public class CounterViewModel extends ViewModel {
    private int count = 0;

    public int getCount() {
        return count;
    }

    public void increment() {
        count++;
    }

    public void decrement() {
        count--;
    }
}
```

## MainActivity.java 参考答案

```java
public class MainActivity extends AppCompatActivity {
    private CounterViewModel viewModel;
    private TextView tvCount;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        viewModel = new ViewModelProvider(this).get(CounterViewModel.class);
        tvCount = findViewById(R.id.tv_count);

        findViewById(R.id.btn_increment).setOnClickListener(v -> {
            viewModel.increment();
            updateUI();
        });

        findViewById(R.id.btn_decrement).setOnClickListener(v -> {
            viewModel.decrement();
            updateUI();
        });

        updateUI();
    }

    private void updateUI() {
        tvCount.setText(String.valueOf(viewModel.getCount()));
    }
}
```

---

## 常见错误提醒

1. **直接 new ViewModel()**：必须使用 ViewModelProvider，否则无法绑定生命周期。
2. **ViewModel 中持有 View/Activity 引用**：会导致内存泄漏。
3. **在 ViewModel 中做耗时操作**：应在子线程执行。
4. **旋转屏幕后数据丢失**：可能使用了 onSaveInstanceState 而非 ViewModel。
5. **多个 Fragment 没有共享 ViewModel**：可以通过传入同一个 Activity 来获取同一个实例。
