# Day 54（项目实战 Day 5）习题讲解与评分标准

## 评分维度

| 维度 | 权重 | 说明 |
|------|------|------|
| 夜间模式切换 | 40% | AppCompatDelegate 使用正确，即时生效 |
| 主题持久化 | 25% | SharedPreferences 保存，重启恢复 |
| 清除数据功能 | 20% | 确认对话框 + 数据库清空 + Toast 提示 |
| 设置页面 UI | 15% | 布局清晰，分组合理 |

---

## SettingsFragment.java 参考答案

```java
public class SettingsFragment extends Fragment {

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_settings, container, false);
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Switch switchDarkMode = view.findViewById(R.id.switch_dark_mode);
        Button btnClear = view.findViewById(R.id.btn_clear_data);
        TextView tvVersion = view.findViewById(R.id.tv_version);

        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(requireContext());

        // 读取当前设置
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
                    Toast.makeText(requireContext(), "数据已清除", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("取消", null)
                .show();
        });

        tvVersion.setText("习惯追踪 v1.0");
    }
}
```

## MainActivity.java 中恢复主题

```java
public class MainActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this);
        boolean isDark = prefs.getBoolean("dark_mode", false);
        AppCompatDelegate.setDefaultNightMode(
            isDark ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO
        );

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        // ...
    }
}
```

---

## 常见错误提醒

1. **在 super.onCreate() 之后设置主题**：会导致主题切换时 Activity 重建闪烁，应在 super.onCreate() 之前设置。
2. **没有保存主题设置到 SharedPreferences**：应用重启后恢复为系统默认主题。
3. **使用 apply() 还是 commit()**：apply() 是异步的，不会阻塞 UI；commit() 是同步的，会返回 boolean 结果。主题切换用 apply() 即可。
4. **数据库清空后没有通知 UI**：clearAllTables() 不会触发 LiveData 更新，需要手动刷新或重新观察。
5. **忘记给 Button 添加确认对话框**：直接清除数据容易导致误操作。
