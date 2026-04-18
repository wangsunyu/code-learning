# Day 16：Activity 生命周期与状态保存

## 学习目标

1. 理解 Activity 的完整生命周期回调顺序。
2. 掌握在配置变更（如旋转屏幕）时保存和恢复状态。
3. 了解 `ViewModel` 的基本概念（为后续 Jetpack 学习做铺垫）。

## 前置知识

- Day 15 的内容（Activity 创建、Intent 跳转）。

---

## 1. Activity 生命周期图

```
                    onCreate()
                       |
                    onStart()
                       |
                    onResume()  ← 用户可见且可交互
                       |
    另一个 Activity 部分遮挡 → onPause()
                       |
    用户返回 → onResume()
                       |
    另一个 Activity 完全覆盖 → onStop()
                       |
    用户返回 → onRestart() → onStart()
                       |
    系统回收或 finish() → onDestroy()
```

---

## 2. 生命周期回调详解

### 2.1 onCreate()

- **调用时机**：Activity 首次创建时。
- **用途**：初始化 UI（`setContentView`）、恢复保存的状态。

```java
@Override
protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    setContentView(R.layout.activity_main);
    
    if (savedInstanceState != null) {
        // 恢复之前保存的状态
        String text = savedInstanceState.getString("edit_text");
        editText.setText(text);
    }
}
```

### 2.2 onStart() / onStop()

- `onStart()`：Activity 对用户可见（但可能不在前台）。
- `onStop()`：Activity 对用户不可见。

### 2.3 onResume() / onPause()

- `onResume()`：Activity 在前台，可接收用户输入。
- `onPause()`：Activity 部分被遮挡，失去焦点。

**注意**：`onPause()` 中不要做耗时操作，否则影响新 Activity 的显示。

### 2.4 onDestroy()

- Activity 被销毁前调用。
- 用途：释放资源、取消网络请求、注销广播接收器等。

### 对比速查

| Android | Objective-C | JavaScript (React) |
|---------|-------------|-------------------|
| onCreate | viewDidLoad | 组件初始化 |
| onStart | viewWillAppear | useEffect (mount) |
| onResume | viewDidAppear | useEffect (focus) |
| onPause | viewWillDisappear | useEffect cleanup |
| onStop | viewDidDisappear | 组件卸载前 |
| onDestroy | dealloc | useEffect cleanup / unmount |

---

## 3. 状态保存与恢复

### 3.1 使用 onSaveInstanceState()

当系统回收 Activity 或配置变更时，会调用此方法保存状态：

```java
@Override
protected void onSaveInstanceState(Bundle outState) {
    super.onSaveInstanceState(outState);
    outState.putString("edit_text", editText.getText().toString());
    outState.putInt("counter", counter);
}
```

### 3.2 在 onCreate() 中恢复

```java
@Override
protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    if (savedInstanceState != null) {
        counter = savedInstanceState.getInt("counter", 0);
    }
}
```

### 3.3 配置变更（如旋转屏幕）

默认情况下，旋转屏幕会导致 Activity 重建（`onDestroy` → `onCreate`）。

**解决方案**：
1. 使用 `onSaveInstanceState()` + `onRestoreInstanceState()`
2. （推荐后续学习）使用 `ViewModel` 保存数据

---

## 4. 完整示例：旋转屏幕保持计数器

文件路径：`examples/LifecycleDemo/`（完整 Android 项目）

```java
public class LifecycleActivity extends AppCompatActivity {
    private int counter = 0;
    private TextView tvCounter;
    private Button btnIncrement;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lifecycle);

        tvCounter = findViewById(R.id.tv_counter);
        btnIncrement = findViewById(R.id.btn_increment);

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
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("counter", counter);
    }
}
```

---

## 5. 常见坑点

1. **在 `onPause()` 中做耗时操作**：会阻塞新 Activity 的显示。
2. **`onSaveInstanceState` 中存大量数据**：Bundle 有大小限制（约 1MB），大数据应持久化到文件或数据库。
3. **忘记调用 `super.onSaveInstanceState()`**：会导致系统保存的状态丢失。
4. **混淆 `onStop()` 和 `onDestroy()`**：`onStop()` 不一定跟着 `onDestroy()`，用户可能返回。
5. **旋转屏幕时 EditText 内容自动恢复**：因为 EditText 有默认的 `saveEnabled`，如果不想恢复需要手动设置 `android:saveEnabled="false"`。

---

## 6. 今日作业

见 `exercises.md`。
