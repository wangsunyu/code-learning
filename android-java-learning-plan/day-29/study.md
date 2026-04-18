# Day 29：SharedPreferences 与 DataStore

## 学习目标

1. 掌握 SharedPreferences 的基本用法和适用场景。
2. 理解 `apply()` 和 `commit()` 的区别。
3. 了解 DataStore 作为 SharedPreferences 的替代方案。

## 前置知识

- Day 15 ~ Day 28 的内容。

---

## 1. SharedPreferences

SharedPreferences 是 Android 中轻量级的**键值对存储**，适合存储简单的配置信息（如用户设置、登录状态）。

### 1.1 基本用法

```java
// 获取 SharedPreferences
SharedPreferences prefs = getSharedPreferences("app_settings", Context.MODE_PRIVATE);

// 写入数据
SharedPreferences.Editor editor = prefs.edit();
editor.putString("username", "Alice");
editor.putInt("age", 25);
editor.putBoolean("dark_mode", false);
editor.apply();  // 异步保存

// 读取数据
String username = prefs.getString("username", "default");
int age = prefs.getInt("age", 0);
boolean darkMode = prefs.getBoolean("dark_mode", false);
```

### 对比速查

| 概念 | Android | Objective-C | JavaScript |
|------|---------|-------------|------------|
| 键值存储 | SharedPreferences | NSUserDefaults | localStorage |
| 异步写入 | apply() | synchronize (自动) | 同步写入 |
| 类型安全 | 无（需手动转换） | 无 | 无（都是 String） |
| 现代替代 | DataStore | 无（继续使用） | IndexedDB |
| 存储位置 | /data/data/<pkg>/shared_prefs | Library/Preferences | 浏览器本地 |

### 1.2 apply() vs commit()

| 方法 | 同步/异步 | 返回值 | 适用场景 |
|------|----------|--------|----------|
| `apply()` | 异步 | void | **推荐**，不会阻塞主线程 |
| `commit()` | 同步 | boolean | 需要确认写入成功时 |

**Android 开发铁律**：优先使用 `apply()`，避免在主线程调用 `commit()` 导致卡顿。

### 1.3 删除数据

```java
editor.remove("username");   // 删除某个 key
editor.clear();              // 删除所有数据
editor.apply();
```

---

## 2. SharedPreferences 的局限

1. **不支持复杂数据类型**：只能存基本类型和 String/Set<String>。
2. **没有类型安全**：读取时可能类型不匹配（如存了 String，按 int 读取会崩溃）。
3. **不支持事务**：多线程并发写入可能丢失数据。
4. **UI 线程风险**：`commit()` 会同步写入磁盘，阻塞主线程。

---

## 3. DataStore（推荐替代方案）

Jetpack DataStore 是 SharedPreferences 的现代替代方案，使用 Kotlin Coroutines 和 Flow（Java 中也可以同步读取）。

### 3.1 Preferences DataStore

```gradle
dependencies {
    implementation "androidx.datastore:datastore-preferences:1.0.0"
}
```

```java
// 创建 DataStore
private final RxDataStore<Preferences> dataStore = 
    new RxPreferenceDataStoreBuilder(this, "settings").build();

// 写入
Preferences.Key<String> USERNAME_KEY = PreferencesKeys.stringKey("username");
dataStore.updateDataAsync(prefs -> {
    MutablePreferences mutablePrefs = prefs.toMutablePreferences();
    mutablePrefs.set(USERNAME_KEY, "Alice");
    return Single.just(mutablePrefs);
});

// 读取
dataStore.data().map(prefs -> prefs.get(USERNAME_KEY)).subscribe(value -> {
    // 使用 value
});
```

### 3.2 DataStore 优势

- 类型安全（通过 Preferences.Key）
- 异步 API，不会阻塞主线程
- 支持事务（原子性更新）
- 可以配合 Flow/LiveData 做响应式 UI

---

## 4. 完整示例：主题切换设置

文件路径：`examples/ThemeSettings/`（完整 Android 项目）

```java
public class SettingsManager {
    private static final String PREFS_NAME = "app_settings";
    private static final String KEY_DARK_MODE = "dark_mode";
    private static final String KEY_FONT_SIZE = "font_size";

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
}
```

---

## 5. 常见坑点

1. **在 `apply()` 后立即读取**：因为是异步的，可能读到旧值。
2. **存储大量数据**：SharedPreferences 不适合存储大量数据（>1MB），会导致 ANR。
3. **多进程访问**：SharedPreferences 不支持多进程安全访问。
4. **存储敏感信息**：SharedPreferences 数据可以被 root 用户读取，不要存密码等敏感信息。
5. **忘记调用 `apply()` 或 `commit()`**：编辑器修改不会自动保存。

---

## 6. 今日作业

见 `exercises.md`。
