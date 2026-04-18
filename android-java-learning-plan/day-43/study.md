# Day 43：MVVM 模式与 ViewModel

## 学习目标

1. 理解 MVVM 架构模式的核心理念。
2. 掌握 ViewModel 的基本用法和生命周期特性。
3. 能在项目中使用 ViewModel 分离 UI 逻辑。

## 前置知识

- Day 36 ~ Day 42 的内容。

---

## 1. Android 架构模式演进

| 模式 | 特点 | 问题 |
|------|------|------|
| MVC | Activity 既做 View 又做 Controller | 代码臃肿，难以测试 |
| MVP | Presenter 作为中间层 | 接口过多，内存泄漏风险 |
| MVVM | ViewModel + 数据绑定 | 官方推荐，生命周期感知 |

### 对比速查

| 概念 | Android (Jetpack) | Objective-C (iOS) | JavaScript (React) |
|------|------------------|-------------------|-------------------|
| 架构模式 | MVVM | MVC / MVVM | 组件化 + Hooks |
| 数据持有 | ViewModel | ViewModel (自定义) | useState / useReducer |
| 生命周期感知 | LiveData | KVO / Notification | useEffect |
| UI 绑定 | DataBinding / ViewBinding | 手动绑定 (KVO) | JSX 直接绑定 |
| 数据流 | UI → ViewModel → Repository → Room | UI → ViewModel → Model | UI → State → Action |

### MVVM 三层职责

- **Model**：数据层（Room、Retrofit、Repository）
- **View**：UI 层（Activity/Fragment），只负责展示
- **ViewModel**：逻辑层，持有 UI 数据，处理业务逻辑

---

## 2. ViewModel

ViewModel 是 Jetpack 组件，**在配置变更（如旋转屏幕）时存活**，避免数据丢失。

### 2.1 添加依赖

```gradle
dependencies {
    implementation 'androidx.lifecycle:lifecycle-viewmodel:2.7.0'
}
```

### 2.2 创建 ViewModel

```java
public class CounterViewModel extends ViewModel {
    private int count = 0;

    public int getCount() {
        return count;
    }

    public void increment() {
        count++;
    }
}
```

### 2.3 在 Activity 中使用

```java
public class MainActivity extends AppCompatActivity {
    private CounterViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // 获取 ViewModel 实例
        viewModel = new ViewModelProvider(this).get(CounterViewModel.class);

        TextView tvCount = findViewById(R.id.tv_count);
        Button btnIncrement = findViewById(R.id.btn_increment);

        tvCount.setText(String.valueOf(viewModel.getCount()));

        btnIncrement.setOnClickListener(v -> {
            viewModel.increment();
            tvCount.setText(String.valueOf(viewModel.getCount()));
        });
    }
}
```

### 2.4 ViewModel 的生命周期

- 创建于 Activity 的 `onCreate()` 时（或首次获取时）。
- 存活到 Activity 的 `onDestroy()` 且不是配置变更时。
- **旋转屏幕后数据不丢失**。

---

## 3. 完整示例：计数器 MVVM 重构

文件路径：`examples/MvvmCounter/`（完整 Android 项目）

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

```java
public class CounterActivity extends AppCompatActivity {
    private CounterViewModel viewModel;
    private TextView tvCount;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_counter);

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

## 4. 常见坑点

1. **在 ViewModel 中持有 Activity/View 引用**：会导致内存泄漏。ViewModel 不应引用任何生命周期相关的对象。
2. **ViewModel 中做耗时操作**：应在子线程执行，避免阻塞。
3. **直接 new ViewModel()**：必须用 ViewModelProvider，否则无法绑定生命周期。
4. **ViewModel 中存储大量数据**：ViewModel 不是持久化存储，大量数据应放到 Room/文件。
5. **多个 Fragment 共享 ViewModel**：可以通过传入同一个 Activity 来获取同一个 ViewModel 实例。

---

## 5. 今日作业

见 `exercises.md`。
