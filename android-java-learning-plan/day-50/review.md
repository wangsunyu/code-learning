# Day 50（项目实战 Day 1）习题讲解与评分标准

## 评分维度

| 维度 | 权重 | 说明 |
|------|------|------|
| 项目创建 | 20% | Android Studio 项目配置正确，能编译运行 |
| 依赖配置 | 15% | Room、Navigation、Material 等依赖正确添加 |
| Entity 设计 | 25% | Habit 和 HabitRecord 字段完整、类型正确 |
| DAO 设计 | 20% | 查询方法覆盖需求，返回类型正确 |
| Database 实现 | 20% | 单例模式正确，版本号配置正确 |

---

## Habit.java 参考答案

```java
@Entity(tableName = "habits")
public class Habit {
    @PrimaryKey(autoGenerate = true)
    public int id;

    public String name;
    public String icon;
    public int color;
    public long createdAt;

    public Habit(String name, String icon, int color) {
        this.name = name;
        this.icon = icon;
        this.color = color;
        this.createdAt = System.currentTimeMillis();
    }
}
```

## HabitRecord.java 参考答案

```java
@Entity(tableName = "records")
public class HabitRecord {
    @PrimaryKey(autoGenerate = true)
    public int id;

    public int habitId;
    public long date;
    public boolean completed;

    public HabitRecord(int habitId, long date, boolean completed) {
        this.habitId = habitId;
        this.date = date;
        this.completed = completed;
    }
}
```

## HabitDao.java 参考答案

```java
@Dao
public interface HabitDao {
    @Query("SELECT * FROM habits")
    LiveData<List<Habit>> getAllHabits();

    @Insert
    void insertHabit(Habit habit);

    @Update
    void updateHabit(Habit habit);

    @Delete
    void deleteHabit(Habit habit);

    @Query("SELECT * FROM records WHERE habitId = :habitId AND date = :date LIMIT 1")
    HabitRecord getRecord(int habitId, long date);

    @Query("SELECT * FROM records WHERE habitId = :habitId AND date BETWEEN :start AND :end ORDER BY date")
    List<HabitRecord> getRecords(int habitId, long start, long end);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertRecord(HabitRecord record);
}
```

## HabitDatabase.java 参考答案

```java
@Database(entities = {Habit.class, HabitRecord.class}, version = 1)
public abstract class HabitDatabase extends RoomDatabase {
    public abstract HabitDao habitDao();

    private static volatile HabitDatabase INSTANCE;

    public static HabitDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (HabitDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                        context.getApplicationContext(),
                        HabitDatabase.class,
                        "habit_db"
                    ).build();
                }
            }
        }
        return INSTANCE;
    }
}
```

---

## 常见错误提醒

1. **忘记添加 Room Compiler**：`annotationProcessor 'androidx.room:room-compiler'` 必须添加，否则不会生成实现类。
2. **Entity 没有无参构造器**：Room 需要无参构造器或所有字段都在构造器中初始化。
3. **date 字段用 String 存储**：应该用 long 存储时间戳，便于范围查询和排序。
4. **Database 没有单例化**：多次创建数据库实例会导致资源浪费和并发问题。
5. **DAO 查询方法返回类型错误**：如 `getAllHabits()` 应返回 `LiveData<List<Habit>>` 而不是普通 `List<Habit>`，以便自动通知 UI 更新。
