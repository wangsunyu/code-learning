# Day 31 习题讲解与评分标准

## 评分维度（练习 1：Room 版笔记数据库）

| 维度 | 权重 | 说明 |
|------|------|------|
| Entity 定义 | 25% | 注解使用是否正确 |
| DAO 实现 | 30% | SQL 语句是否正确，方法是否完整 |
| Database 配置 | 20% | 数据库类定义是否正确 |
| 功能测试 | 25% | 增删改查是否正常运行 |

---

## AppDatabase.java 参考答案

```java
@Database(entities = {Note.class}, version = 1)
public abstract class AppDatabase extends RoomDatabase {
    public abstract NoteDao noteDao();
}
```

## NoteDao.java 参考答案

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

    @Query("SELECT * FROM notes WHERE title LIKE '%' || :keyword || '%' ORDER BY create_time DESC")
    List<Note> searchNotes(String keyword);
}
```

---

## 常见错误提醒

1. **没有添加 annotationProcessor**：Room 不会生成实现类，编译报错。
2. **Entity 字段没有 getter/setter**：Room 需要访问字段，必须有 getter/setter 或 public 字段。
3. **主键冲突**：insert 时如果 id 已存在会报错，可用 @Insert(onConflict = OnConflictStrategy.REPLACE)。
4. **在主线程查询**：Room 默认不允许，会抛出 IllegalStateException。
5. **SQL 语法错误**：Room 在编译时检查 SQL，写错会编译失败。
