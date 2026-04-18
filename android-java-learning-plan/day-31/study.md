# Day 31：Room 入门 — Entity、DAO、Database

## 学习目标

1. 理解 Room 作为 SQLite 的 ORM 封装层的作用。
2. 掌握 Entity、DAO、Database 三个核心组件。
3. 能用 Room 完成基本的数据库操作。

## 前置知识

- Day 30 的内容（SQLite 基础）。

---

## 1. 什么是 Room

Room 是 Jetpack 提供的 SQLite 抽象层，优势：
- **编译期 SQL 检查**：写错 SQL 在编译时就报错。
- **减少样板代码**：自动生成实现类。
- **与 LiveData/Flow 集成**：查询结果自动响应数据变化。
- **类型安全**：自动处理 Cursor 到对象的转换。

---

## 2. 添加依赖

```gradle
dependencies {
    implementation "androidx.room:room-runtime:2.6.1"
    annotationProcessor "androidx.room:room-compiler:2.6.1"
}
```

---

## 3. Entity（实体）

对应数据库中的表：

```java
@Entity(tableName = "notes")
public class Note {
    @PrimaryKey(autoGenerate = true)
    private long id;

    @ColumnInfo(name = "title")
    private String title;

    @ColumnInfo(name = "content")
    private String content;

    @ColumnInfo(name = "create_time")
    private long createTime;

    // 构造器、getter、setter
    public Note(String title, String content, long createTime) {
        this.title = title;
        this.content = content;
        this.createTime = createTime;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public long getCreateTime() { return createTime; }
    public void setCreateTime(long createTime) { this.createTime = createTime; }
}
```

---

## 4. DAO（数据访问对象）

```java
@Dao
public interface NoteDao {

    @Insert
    long insert(Note note);

    @Update
    int update(Note note);

    @Delete
    int delete(Note note);

    @Query("SELECT * FROM notes ORDER BY create_time DESC")
    List<Note> getAllNotes();

    @Query("SELECT * FROM notes WHERE id = :id")
    Note getNoteById(long id);

    @Query("SELECT * FROM notes WHERE title LIKE '%' || :keyword || '%'")
    List<Note> searchNotes(String keyword);
}
```

---

## 5. Database（数据库）

```java
@Database(entities = {Note.class}, version = 1)
public abstract class AppDatabase extends RoomDatabase {
    public abstract NoteDao noteDao();
}
```

### 创建数据库实例

```java
AppDatabase db = Room.databaseBuilder(
    getApplicationContext(),
    AppDatabase.class,
    "notes_database"
).build();

NoteDao noteDao = db.noteDao();
```

---

## 6. 完整示例：用 Room 重构笔记数据库

文件路径：`examples/RoomNoteDemo/`（完整 Android 项目）

```java
public class NoteRepository {
    private NoteDao noteDao;
    private ExecutorService executor;

    public NoteRepository(Context context) {
        AppDatabase db = Room.databaseBuilder(context, AppDatabase.class, "notes_db")
            .build();
        noteDao = db.noteDao();
        executor = Executors.newSingleThreadExecutor();
    }

    public void addNote(String title, String content, Callback<Long> callback) {
        executor.execute(() -> {
            Note note = new Note(title, content, System.currentTimeMillis());
            long id = noteDao.insert(note);
            new Handler(Looper.getMainLooper()).post(() -> callback.onResult(id));
        });
    }

    public List<Note> getAllNotes() {
        return noteDao.getAllNotes();
    }

    public void updateNote(Note note) {
        executor.execute(() -> noteDao.update(note));
    }

    public void deleteNote(Note note) {
        executor.execute(() -> noteDao.delete(note));
    }

    public interface Callback<T> {
        void onResult(T result);
    }
}
```

---

## 7. 数据库迁移（Migration）

当你修改了 Entity（如新增字段）后，必须**升级数据库版本**并编写 Migration，否则应用会崩溃。

### 7.1 修改 Entity

```java
@Entity(tableName = "notes")
public class Note {
    // ... 原有字段

    @ColumnInfo(name = "category")
    private String category;  // 新增字段
}
```

### 7.2 升级版本并添加 Migration

```java
@Database(entities = {Note.class}, version = 2)  // version 从 1 升级到 2
public abstract class AppDatabase extends RoomDatabase {
    public abstract NoteDao noteDao();
}

// Migration 1 -> 2：新增 category 列
Migration MIGRATION_1_2 = new Migration(1, 2) {
    @Override
    public void migrate(@NonNull SupportSQLiteDatabase database) {
        database.execSQL("ALTER TABLE notes ADD COLUMN category TEXT");
    }
};

// 创建数据库时添加 Migration
AppDatabase db = Room.databaseBuilder(context, AppDatabase.class, "notes_db")
    .addMigrations(MIGRATION_1_2)
    .build();
```

### 7.3 常见场景

| 变更 | Migration 写法 |
|------|----------------|
| 新增列 | `ALTER TABLE xxx ADD COLUMN ...` |
| 新增表 | `CREATE TABLE xxx (...)` |
| 删除列 | SQLite 不支持直接删除列，需创建新表并迁移数据 |
| 修改列类型 | 创建新表 → 复制数据 → 删除旧表 → 重命名 |

---

## 8. 常见坑点

1. **没有添加 kapt/annotationProcessor**：Room 依赖需要注解处理器才能生成实现类。
2. **Entity 没有无参构造器**：Room 需要无参构造器或所有字段的构造器。
3. **主键冲突**：`@Insert` 默认如果主键冲突会报错，可用 `OnConflictStrategy.REPLACE`。
4. **在主线程查询大量数据**：Room 默认不允许主线程查询（去掉 `allowMainThreadQueries()` 会报错）。
5. **忘记升级数据库版本**：修改 Entity 后必须增加 version 并提供 Migration。
6. **Migration 版本号不连续**：如果数据库当前是 v1，直接升级到 v3 而没有 v2->v3 的 Migration，会报错。需要提供 v1->v2 和 v2->v3。

---

## 9. 今日作业

见 `exercises.md`。
