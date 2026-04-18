# 第八天作业批改标准

## 评分维度
| 维度 | 权重 |
|------|------|
| SP 封装 | 20% |
| SQLite 操作 | 35% |
| 文件读写 | 20% |
| 性能与选型 | 25% |

## 逐题讲解

### 练习 1
```java
public class SettingsManager {
    private static final String PREF_NAME = "app_settings";
    private final SharedPreferences prefs;

    public SettingsManager(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public void setUsername(String username) {
        prefs.edit().putString("username", username).apply();
    }

    public String getUsername() {
        return prefs.getString("username", "");
    }

    public void setDarkMode(boolean enabled) {
        prefs.edit().putBoolean("dark_mode", enabled).apply();
    }

    public boolean isDarkMode() {
        return prefs.getBoolean("dark_mode", false);
    }
}
```

### 练习 2
```java
public class TodoDbHelper extends SQLiteOpenHelper {
    private static final String DB_NAME = "todo.db";
    private static final int DB_VERSION = 1;

    public TodoDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE todos (id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT, completed INTEGER)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) { }

    public long addTodo(String title) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("title", title);
        cv.put("completed", 0);
        return db.insert("todos", null, cv);
    }

    public Cursor getAllTodos() {
        SQLiteDatabase db = getReadableDatabase();
        return db.query("todos", null, null, null, null, null, null);
    }
}
```

### 练习 3
```java
public void saveLog(Context context, String content) {
    File dir = new File(context.getFilesDir(), "logs");
    dir.mkdirs();
    File file = new File(dir, "app_log.txt");
    try (FileWriter fw = new FileWriter(file, true)) {
        fw.append(content).append("\n");
    } catch (IOException e) {
        e.printStackTrace();
    }
}
```

### 练习 4
事务批量插入耗时通常在几十毫秒，逐条插入可能达到数秒。核心代码：
```java
db.beginTransaction();
try {
    for (int i = 0; i < 1000; i++) {
        db.insert("todos", null, cv);
    }
    db.setTransactionSuccessful();
} finally {
    db.endTransaction();
}
```

### 练习 5
1. **SharedPreferences**：简单布尔标记，快速读写。
2. **外部存储私有目录 / MediaStore**：图片文件大，不适合数据库。
3. **SQLite**：结构化数据，支持查询、排序、搜索。
4. **EncryptedSharedPreferences**：敏感数据，需要加密存储。
