# Day 44：LiveData 与数据绑定

## 学习目标

1. 理解 LiveData 的作用和生命周期感知特性。
2. 掌握 LiveData 与 ViewModel 的配合使用。
3. 了解基本的数据绑定概念。

## 前置知识

- Day 43 的内容（ViewModel）。

---

## 1. 什么是 LiveData

LiveData 是一个**可观察的数据持有者**，具有生命周期感知能力：
- 只在 Activity/Fragment 处于活跃状态（STARTED/RESUMED）时才会通知观察者。
- 自动处理生命周期，避免内存泄漏。
- 配置变更后自动重新订阅。

---

## 2. LiveData 基本用法

### 2.1 添加依赖

```gradle
dependencies {
    implementation 'androidx.lifecycle:lifecycle-livedata:2.7.0'
}
```

### 2.2 在 ViewModel 中使用

```java
public class UserViewModel extends ViewModel {
    private MutableLiveData<String> userName = new MutableLiveData<>();

    public LiveData<String> getUserName() {
        return userName;
    }

    public void setUserName(String name) {
        userName.setValue(name);
    }
}
```

### 2.3 在 Activity 中观察

```java
public class UserActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_user);

        UserViewModel viewModel = new ViewModelProvider(this).get(UserViewModel.class);

        TextView tvName = findViewById(R.id.tv_name);

        // 观察 LiveData
        viewModel.getUserName().observe(this, name -> {
            tvName.setText(name);
        });

        // 修改数据
        viewModel.setUserName("Alice");
    }
}
```

---

## 3. MutableLiveData vs LiveData

| 类型 | 可修改 | 用途 |
|------|--------|------|
| `MutableLiveData` | 是（`setValue/postValue`） | ViewModel 内部使用 |
| `LiveData` | 否（只读） | 对外暴露，防止外部修改 |

**最佳实践**：ViewModel 内部用 MutableLiveData，对外暴露 LiveData。

---

## 4. 完整示例：实时搜索

文件路径：`examples/LiveDataSearch/`（完整 Android 项目）

```java
public class SearchViewModel extends ViewModel {
    private MutableLiveData<String> query = new MutableLiveData<>("");
    private MutableLiveData<List<String>> results = new MutableLiveData<>();

    public LiveData<List<String>> getResults() {
        return results;
    }

    public void setQuery(String newQuery) {
        query.setValue(newQuery);
        performSearch(newQuery);
    }

    private void performSearch(String query) {
        List<String> resultList = new ArrayList<>();
        // 模拟搜索逻辑
        for (int i = 1; i <= 5; i++) {
            resultList.add(query + " 结果 " + i);
        }
        results.setValue(resultList);
    }
}
```

```java
public class SearchActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_search);

        SearchViewModel viewModel = new ViewModelProvider(this).get(SearchViewModel.class);
        EditText etSearch = findViewById(R.id.et_search);
        RecyclerView recyclerView = findViewById(R.id.recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        viewModel.getResults().observe(this, results -> {
            recyclerView.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, results));
        });

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                viewModel.setQuery(s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }
}
```

---

## 5. 常见坑点

1. **在 observe 中做耗时操作**：LiveData 的 observe 在主线程回调，耗时操作应放到子线程。
2. **setValue 在子线程调用**：会抛出异常，子线程应使用 postValue。
3. **没有移除观察者**：虽然 LiveData 会自动处理生命周期，但如果是手动观察（不用 observe(owner)），需要手动移除。
4. **LiveData 持有大量数据**：大对象会导致内存问题，应存储 ID 或轻量数据。
5. **循环更新 LiveData**：A 观察 B，B 观察 A，导致无限循环。

---

## 6. 今日作业

见 `exercises.md`。
