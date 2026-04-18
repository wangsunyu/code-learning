# Day 51（项目实战 Day 2）习题讲解与评分标准

## 评分维度

| 维度 | 权重 | 说明 |
|------|------|------|
| Repository 实现 | 25% | 封装 DAO、子线程处理、toggleRecord 逻辑正确 |
| ViewModel 实现 | 25% | AndroidViewModel、LiveData 暴露、方法封装完整 |
| 底部导航 | 20% | BottomNavigationView + NavigationUI 正确绑定 |
| Fragment 容器 | 15% | NavHostFragment + nav_graph 配置正确 |
| 代码规范 | 15% | 命名、包结构清晰 |

---

## HabitRepository.java 参考答案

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

## HabitViewModel.java 参考答案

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

## MainActivity.java 参考答案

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

## nav_graph.xml 参考答案

```xml
<?xml version="1.0" encoding="utf-8"?>
<navigation xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:id="@+id/nav_graph"
    app:startDestination="@id/habitListFragment">

    <fragment
        android:id="@+id/habitListFragment"
        android:name="com.example.habittracker.ui.HabitListFragment"
        android:label="习惯" />

    <fragment
        android:id="@+id/statsFragment"
        android:name="com.example.habittracker.ui.StatsFragment"
        android:label="统计" />

    <fragment
        android:id="@+id/settingsFragment"
        android:name="com.example.habittracker.ui.SettingsFragment"
        android:label="设置" />

</navigation>
```

---

## 常见错误提醒

1. **ViewModel 使用普通 ViewModel 而非 AndroidViewModel**：需要 Application Context 来创建数据库时，必须继承 AndroidViewModel。
2. **Repository 在主线程执行数据库操作**：会导致 `IllegalStateException`，增删改必须在子线程。
3. **BottomNavigationView 的 menu ID 和 nav_graph fragment ID 不匹配**：导致点击导航无反应。
4. **忘记设置 `app:defaultNavHost="true"`**：系统返回键不会正确管理返回栈。
5. **NavHostFragment 的 ID 错误**：`findNavController(this, R.id.nav_host_fragment)` 中的 ID 必须是 FragmentContainerView 的 ID。
6. **同步 DAO 查询在主线程执行**：`getRecord()` 和 `getRecords()` 返回普通对象（非 LiveData）时，必须在子线程调用。解决方案：改为返回 `LiveData<T>`，或在 Repository 中用 ExecutorService 包装。
