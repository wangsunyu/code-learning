# Day 30：SQLite 基础 — 建表、CRUD、Cursor

## 学习目标

1. 理解 SQLite 在 Android 中的基本用法。
2. 掌握数据库的创建、表的增删改查操作。
3. 了解 Cursor 的使用和关闭。

## 前置知识

- Day 29 的内容。

---

## 1. SQLiteOpenHelper

Android 提供了 `SQLiteOpenHelper` 来管理数据库的创建和版本升级。

```java
public class NoteDbHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "notes.db";
    private static final int DATABASE_VERSION = 1;

    public static final String TABLE_NAME = "notes";
    public static final String COLUMN_ID = "_id";
    public static final String COLUMN_TITLE = "title";
    public static final String COLUMN_CONTENT = "content";
    public static final String COLUMN_TIME = "create_time";

    private static final String SQL_CREATE_TABLE =
        "CREATE TABLE " + TABLE_NAME + " (" +
        COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
        COLUMN_TITLE + " TEXT, " +
        COLUMN_CONTENT + " TEXT, " +
        COLUMN_TIME + " INTEGER)";

    public NoteDbHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(SQL_CREATE_TABLE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_NAME);
        onCreate(db);
    }
}
```

---

## 2. 增删改查（CRUD）

### 2.1 插入（Create）

```java
SQLiteDatabase db = dbHelper.getWritableDatabase();

ContentValues values = new ContentValues();
values.put(NoteDbHelper.COLUMN_TITLE, "第一条笔记");
values.put(NoteDbHelper.COLUMN_CONTENT, "这是笔记内容");
values.put(NoteDbHelper.COLUMN_TIME, System.currentTimeMillis());

long newRowId = db.insert(NoteDbHelper.TABLE_NAME, null, values);
```

### 2.2 查询（Read）

```java
SQLiteDatabase db = dbHelper.getReadableDatabase();

Cursor cursor = db.query(
    NoteDbHelper.TABLE_NAME,    // 表名
    null,                       // 查询的列（null 表示全部）
    null,                       // WHERE 条件
    null,                       // WHERE 参数
    null,                       // GROUP BY
    null,                       // HAVING
    NoteDbHelper.COLUMN_TIME + " DESC"  // ORDER BY
);

List<Note> notes = new ArrayList<>();
while (cursor.moveToNext()) {
    long id = cursor.getLong(cursor.getColumnIndexOrThrow(NoteDbHelper.COLUMN_ID));
    String title = cursor.getString(cursor.getColumnIndexOrThrow(NoteDbHelper.COLUMN_TITLE));
    String content = cursor.getString(cursor.getColumnIndexOrThrow(NoteDbHelper.COLUMN_CONTENT));
    long time = cursor.getLong(cursor.getColumnIndexOrThrow(NoteDbHelper.COLUMN_TIME));
    notes.add(new Note(id, title, content, time));
}
cursor.close();  // 必须关闭！
```

### 2.3 更新（Update）

```java
SQLiteDatabase db = dbHelper.getWritableDatabase();

ContentValues values = new ContentValues();
values.put(NoteDbHelper.COLUMN_TITLE, "更新后的标题");

String selection = NoteDbHelper.COLUMN_ID + " = ?";
String[] selectionArgs = { String.valueOf(noteId) };

int count = db.update(NoteDbHelper.TABLE_NAME, values, selection, selectionArgs);
```

### 2.4 删除（Delete）

```java
SQLiteDatabase db = dbHelper.getWritableDatabase();

String selection = NoteDbHelper.COLUMN_ID + " = ?";
String[] selectionArgs = { String.valueOf(noteId) };

db.delete(NoteDbHelper.TABLE_NAME, selection, selectionArgs);
```

---

## 3. 原始 SQL 查询

```java
// 执行原始 SQL
Cursor cursor = db.rawQuery("SELECT * FROM notes WHERE title LIKE ?", new String[]{"%关键词%"});

// 执行非查询 SQL
db.execSQL("DELETE FROM notes WHERE _id = " + noteId);
```

---

## 4. 完整示例：笔记数据库封装

文件路径：`examples/NoteDbHelper.java`

```java
public class NoteDao {
    private NoteDbHelper dbHelper;

    public NoteDao(Context context) {
        dbHelper = new NoteDbHelper(context);
    }

    public long insert(Note note) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(NoteDbHelper.COLUMN_TITLE, note.getTitle());
        values.put(NoteDbHelper.COLUMN_CONTENT, note.getContent());
        values.put(NoteDbHelper.COLUMN_TIME, note.getCreateTime());
        return db.insert(NoteDbHelper.TABLE_NAME, null, values);
    }

    public List<Note> queryAll() {
        List<Note> notes = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.query(NoteDbHelper.TABLE_NAME, null, null, null, null, null,
                NoteDbHelper.COLUMN_TIME + " DESC");

        while (cursor.moveToNext()) {
            notes.add(cursorToNote(cursor));
        }
        cursor.close();
        return notes;
    }

    public int update(Note note) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(NoteDbHelper.COLUMN_TITLE, note.getTitle());
        values.put(NoteDbHelper.COLUMN_CONTENT, note.getContent());
        String where = NoteDbHelper.COLUMN_ID + " = ?";
        String[] args = { String.valueOf(note.getId()) };
        return db.update(NoteDbHelper.TABLE_NAME, values, where, args);
    }

    public int delete(long id) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return db.delete(NoteDbHelper.TABLE_NAME, NoteDbHelper.COLUMN_ID + " = ?",
                new String[]{ String.valueOf(id) });
    }

    private Note cursorToNote(Cursor cursor) {
        return new Note(
            cursor.getLong(cursor.getColumnIndexOrThrow(NoteDbHelper.COLUMN_ID)),
            cursor.getString(cursor.getColumnIndexOrThrow(NoteDbHelper.COLUMN_TITLE)),
            cursor.getString(cursor.getColumnIndexOrThrow(NoteDbHelper.COLUMN_CONTENT)),
            cursor.getLong(cursor.getColumnIndexOrThrow(NoteDbHelper.COLUMN_TIME))
        );
    }
}
```

---

## 5. 常见坑点

1. **Cursor 没有关闭**：会导致内存泄漏。用 try-finally 或 try-with-resources。
2. **getColumnIndex 返回 -1**：列名拼写错误或表中不存在该列。
3. **在主线程操作数据库**：大量数据查询会导致 ANR。应放到子线程（后续学 Room 会自动处理）。
4. **数据库版本升级没有处理**：用户升级 App 后数据库结构不匹配会崩溃。
5. **SQL 注入**：拼接 SQL 字符串时传入用户输入，应使用参数化查询（`?` 占位符）。

---

## 6. 今日作业

见 `exercises.md`。
