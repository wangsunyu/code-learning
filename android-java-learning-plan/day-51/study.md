# Day 51（项目实战 Day 2）：基础框架搭建

## 学习目标

1. 完成数据库、网络层（模拟）、图片加载的初始化配置。
2. 搭建 MainActivity + 底部导航 + Fragment 容器。
3. 创建 Repository 和 ViewModel 基类。

## 前置知识

- Day 50：需求分析与模块设计

---

## 1. 添加依赖

```gradle
dependencies {
    implementation 'androidx.room:room-runtime:2.6.1'
    annotationProcessor 'androidx.room:room-compiler:2.6.1'
    implementation 'androidx.lifecycle:lifecycle-viewmodel:2.7.0'
    implementation 'androidx.lifecycle:lifecycle-livedata:2.7.0'
    implementation 'androidx.navigation:navigation-fragment:2.7.7'
    implementation 'androidx.navigation:navigation-ui:2.7.7'
    implementation 'com.google.android.material:material:1.11.0'
    implementation 'com.github.bumptech.glide:glide:4.16.0'
    annotationProcessor 'com.github.bumptech.glide:compiler:4.16.0'
}
```

---

## 2. 数据库搭建

### 2.1 Entity

```java
@Entity(tableName = "habits")
public class Habit {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public String name;
    public String icon;
    public int color;
    public long createdAt;
}

@Entity(tableName = "records")
public class HabitRecord {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public int habitId;
    public long date;
    public boolean completed;
}
```

### 2.2 DAO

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
    LiveData<HabitRecord> getRecord(int habitId, long date);

    @Query("SELECT * FROM records WHERE habitId = :habitId AND date = :date LIMIT 1")
    HabitRecord getRecordSync(int habitId, long date);

    @Query("SELECT * FROM records WHERE habitId = :habitId AND date BETWEEN :start AND :end ORDER BY date")
    LiveData<List<HabitRecord>> getRecords(int habitId, long start, long end);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertRecord(HabitRecord record);
}
```

### 2.3 Database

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

## 3. Repository 层

```java
public class HabitRepository {
    private HabitDao habitDao;
    private ExecutorService executor;

    public HabitRepository(HabitDao habitDao) {
        this.habitDao = habitDao;
        this.executor = Executors.newSingleThreadExecutor();
    }

    public LiveData<List<Habit>> getAllHabits() {
        return habitDao.getAllHabits();
    }

    public void insertHabit(Habit habit) {
        executor.execute(() -> habitDao.insertHabit(habit));
    }

    public void deleteHabit(Habit habit) {
        executor.execute(() -> habitDao.deleteHabit(habit));
    }

    public void toggleRecord(int habitId, long date) {
        executor.execute(() -> {
            // 同步查询需要在子线程执行
            HabitRecord record = habitDao.getRecordSync(habitId, date);
            if (record == null) {
                HabitRecord newRecord = new HabitRecord();
                newRecord.habitId = habitId;
                newRecord.date = date;
                newRecord.completed = true;
                habitDao.insertRecord(newRecord);
            } else {
                record.completed = !record.completed;
                habitDao.insertRecord(record);
            }
        });
    }

    public LiveData<HabitRecord> getRecord(int habitId, long date) {
        return habitDao.getRecord(habitId, date);
    }

    public LiveData<List<HabitRecord>> getWeekRecords(int habitId, long weekStart, long weekEnd) {
        return habitDao.getRecords(habitId, weekStart, weekEnd);
    }
}
```

---

## 4. ViewModel

```java
public class HabitViewModel extends AndroidViewModel {
    private HabitRepository repository;
    private LiveData<List<Habit>> allHabits;

    public HabitViewModel(Application application) {
        super(application);
        HabitDatabase db = HabitDatabase.getInstance(application);
        repository = new HabitRepository(db.habitDao());
        allHabits = repository.getAllHabits();
    }

    public LiveData<List<Habit>> getAllHabits() {
        return allHabits;
    }

    public void insertHabit(Habit habit) {
        repository.insertHabit(habit);
    }

    public void deleteHabit(Habit habit) {
        repository.deleteHabit(habit);
    }

    public void toggleTodayRecord(int habitId) {
        long today = DateUtil.getStartOfDay(System.currentTimeMillis());
        repository.toggleRecord(habitId, today);
    }

    public LiveData<HabitRecord> getTodayRecord(int habitId) {
        long today = DateUtil.getStartOfDay(System.currentTimeMillis());
        return repository.getRecord(habitId, today);
    }

    public LiveData<List<HabitRecord>> getWeekRecords(int habitId, long weekStart, long weekEnd) {
        return repository.getWeekRecords(habitId, weekStart, weekEnd);
    }
}
```

---

## 5. MainActivity + 底部导航

```java
public class MainActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        BottomNavigationView bottomNav = findViewById(R.id.bottom_nav);
        NavController navController = Navigation.findNavController(this, R.id.nav_host_fragment);
        NavigationUI.setupWithNavController(bottomNav, navController);
    }
}
```

```xml
<!-- activity_main.xml -->
<LinearLayout ... android:orientation="vertical">
    <androidx.fragment.app.FragmentContainerView
        android:id="@+id/nav_host_fragment"
        android:name="androidx.navigation.fragment.NavHostFragment"
        android:layout_width="match_parent"
        android:layout_height="0dp"
        android:layout_weight="1"
        app:navGraph="@navigation/nav_graph"
        app:defaultNavHost="true" />

    <com.google.android.material.bottomnavigation.BottomNavigationView
        android:id="@+id/bottom_nav"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        app:menu="@menu/bottom_nav_menu" />
</LinearLayout>
```

---

## 今日作业

见 `exercises.md`。
