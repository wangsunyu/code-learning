# Day 29 习题讲解与评分标准

## 评分维度（练习 1：主题设置保存）

| 维度 | 权重 | 说明 |
|------|------|------|
| 功能完整性 | 40% | 所有设置项是否能正确保存和读取 |
| 数据持久化 | 30% | SharedPreferences 使用是否正确 |
| 自动加载 | 20% | 重启应用后是否能恢复设置 |
| 代码规范 | 10% | 命名、封装 |

---

## SettingsManager.java 参考答案

```java
public class SettingsManager {
    private static final String PREFS_NAME = "app_settings";
    private static final String KEY_DARK_MODE = "dark_mode";
    private static final String KEY_FONT_SIZE = "font_size";
    private static final String KEY_USERNAME = "username";

    private SharedPreferences prefs;

    public SettingsManager(Context context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public void setDarkMode(boolean enabled) {
        prefs.edit().putBoolean(KEY_DARK_MODE, enabled).apply();
    }

    public boolean isDarkMode() {
        return prefs.getBoolean(KEY_DARK_MODE, false);
    }

    public void setFontSize(int size) {
        prefs.edit().putInt(KEY_FONT_SIZE, size).apply();
    }

    public int getFontSize() {
        return prefs.getInt(KEY_FONT_SIZE, 14);
    }

    public void setUsername(String username) {
        prefs.edit().putString(KEY_USERNAME, username).apply();
    }

    public String getUsername() {
        return prefs.getString(KEY_USERNAME, "");
    }
}
```

---

## 常见错误提醒

1. **使用 commit() 而非 apply()**：commit() 会阻塞主线程。
2. **Context 传了 Activity**：SharedPreferences 应该用 Application Context，避免内存泄漏。
3. **没有处理默认值**：getString/getInt 等方法的第二个参数（默认值）不能省略。
4. **Editor 没有调用 apply/commit**：修改不会保存。
5. **在子线程中读取 SharedPreferences**：虽然读取很快，但大量读取仍可能影响性能。
