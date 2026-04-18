# Day 54（项目实战 Day 5）：设置页与主题切换

## 学习目标

1. 掌握 SharedPreferences / DataStore 存储用户设置。
2. 实现夜间模式切换功能。
3. 完成设置页面的 UI。

## 前置知识

- Day 29：SharedPreferences 与 DataStore
- Day 17-18：基础布局和 UI 控件

---

## 1. 设置页功能清单

1. **夜间模式切换**：切换 AppCompat 的 DayNight 主题
2. **清除所有数据**：删除数据库和设置
3. **关于页面**：显示应用版本和简介

---

## 2. 夜间模式实现

### 2.1 主题配置

```xml
<!-- themes.xml -->
<style name="Theme.HabitTracker" parent="Theme.Material3.DayNight.NoActionBar">
    <item name="colorPrimary">@color/purple_500</item>
    <item name="colorPrimaryDark">@color/purple_700</item>
    <item name="colorAccent">@color/teal_200</item>
</style>
```

### 2.2 切换逻辑

```java
public class SettingsFragment extends Fragment {
    private Switch switchDarkMode;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_settings, container, false);
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        switchDarkMode = view.findViewById(R.id.switch_dark_mode);
        Button btnClear = view.findViewById(R.id.btn_clear_data);

        // 读取当前设置
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(requireContext());
        boolean isDark = prefs.getBoolean("dark_mode", false);
        switchDarkMode.setChecked(isDark);

        switchDarkMode.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean("dark_mode", isChecked).apply();

            int mode = isChecked
                ? AppCompatDelegate.MODE_NIGHT_YES
                : AppCompatDelegate.MODE_NIGHT_NO;
            AppCompatDelegate.setDefaultNightMode(mode);
        });

        btnClear.setOnClickListener(v -> {
            new AlertDialog.Builder(requireContext())
                .setTitle("确认清除")
                .setMessage("这将删除所有习惯和记录，不可恢复！")
                .setPositiveButton("清除", (dialog, which) -> {
                    HabitDatabase.getInstance(requireContext()).clearAllTables();
                })
                .setNegativeButton("取消", null)
                .show();
        });
    }
}
```

### 2.3 应用启动时恢复主题

在 Application 或 MainActivity 中：

```java
@Override
protected void onCreate(Bundle savedInstanceState) {
    SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this);
    boolean isDark = prefs.getBoolean("dark_mode", false);
    AppCompatDelegate.setDefaultNightMode(
        isDark ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO
    );
    super.onCreate(savedInstanceState);
    // ...
}
```

---

## 3. 设置页面布局

```xml
<LinearLayout ... android:orientation="vertical" android:padding="16dp">

    <TextView
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="外观"
        android:textSize="14sp"
        android:textColor="?attr/colorPrimary"
        android:layout_marginTop="16dp" />

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="horizontal"
        android:gravity="center_vertical"
        android:paddingVertical="12dp">

        <TextView
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_weight="1"
            android:text="夜间模式"
            android:textSize="16sp" />

        <Switch
            android:id="@+id/switch_dark_mode"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content" />
    </LinearLayout>

    <View android:layout_width="match_parent" android:layout_height="1dp" android:background="#EEEEEE" />

    <TextView
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="数据"
        android:textSize="14sp"
        android:textColor="?attr/colorPrimary"
        android:layout_marginTop="24dp" />

    <Button
        android:id="@+id/btn_clear_data"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="清除所有数据"
        android:textColor="@android:color/holo_red_dark"
        android:background="?attr/selectableItemBackground"
        android:gravity="start|center_vertical"
        android:paddingVertical="12dp" />

    <View android:layout_width="match_parent" android:layout_height="1dp" android:background="#EEEEEE" />

    <TextView
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="关于"
        android:textSize="14sp"
        android:textColor="?attr/colorPrimary"
        android:layout_marginTop="24dp" />

    <TextView
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="习惯追踪 v1.0"
        android:textSize="16sp"
        android:paddingVertical="12dp" />

</LinearLayout>
```

---

## 与 iOS / 前端的对比

| 主题切换 | Android | iOS | 前端 |
|---------|---------|-----|------|
| API | AppCompatDelegate | UIUserInterfaceStyle | CSS media query |
| 存储 | SharedPreferences | UserDefaults | localStorage |
| 作用范围 | 整个应用 | 整个应用 | 页面/组件 |

iOS 的 `UIUserInterfaceStyle` 和 Android 的 `AppCompatDelegate` 非常相似，都是系统级的主题切换 API。

---

## 今日作业

见 `exercises.md`。
