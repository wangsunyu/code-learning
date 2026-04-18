# Day 46 习题讲解与评分标准

## 评分维度（练习 1：Jetpack 待办事项应用）

| 维度 | 权重 | 说明 |
|------|------|------|
| Room 数据库设计 | 20% | Entity、DAO、Database 是否正确 |
| Repository 封装 | 20% | 是否封装 DAO、子线程处理是否正确 |
| ViewModel + LiveData | 25% | AndroidViewModel 使用、LiveData 暴露是否正确 |
| UI 交互 | 25% | 增删改查功能是否完整、RecyclerView 是否正确使用 |
| 旋转屏幕测试 | 10% | 数据是否保留 |

---

## Todo.java 参考答案

```java
@Entity(tableName = "todos")
public class Todo {
    @PrimaryKey(autoGenerate = true)
    public int id;

    public String title;
    public boolean completed;

    public Todo(String title, boolean completed) {
        this.title = title;
        this.completed = completed;
    }
}
```

## TodoDao.java 参考答案

```java
@Dao
public interface TodoDao {
    @Query("SELECT * FROM todos ORDER BY id DESC")
    LiveData<List<Todo>> getAllTodos();

    @Insert
    void insert(Todo todo);

    @Update
    void update(Todo todo);

    @Delete
    void delete(Todo todo);
}
```

## AppDatabase.java 参考答案

```java
@Database(entities = {Todo.class}, version = 1)
public abstract class AppDatabase extends RoomDatabase {
    public abstract TodoDao todoDao();

    private static volatile AppDatabase INSTANCE;

    public static AppDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                        context.getApplicationContext(),
                        AppDatabase.class,
                        "todo_db"
                    ).build();
                }
            }
        }
        return INSTANCE;
    }
}
```

## TodoRepository.java 参考答案

```java
public class TodoRepository {
    private TodoDao todoDao;
    private ExecutorService executor;

    public TodoRepository(TodoDao todoDao) {
        this.todoDao = todoDao;
        this.executor = Executors.newSingleThreadExecutor();
    }

    public LiveData<List<Todo>> getAllTodos() {
        return todoDao.getAllTodos();
    }

    public void insert(Todo todo) {
        executor.execute(() -> todoDao.insert(todo));
    }

    public void update(Todo todo) {
        executor.execute(() -> todoDao.update(todo));
    }

    public void delete(Todo todo) {
        executor.execute(() -> todoDao.delete(todo));
    }
}
```

## TodoViewModel.java 参考答案

```java
public class TodoViewModel extends AndroidViewModel {
    private TodoRepository repository;
    private LiveData<List<Todo>> allTodos;

    public TodoViewModel(Application application) {
        super(application);
        AppDatabase db = AppDatabase.getInstance(application);
        repository = new TodoRepository(db.todoDao());
        allTodos = repository.getAllTodos();
    }

    public LiveData<List<Todo>> getAllTodos() {
        return allTodos;
    }

    public void insert(Todo todo) {
        repository.insert(todo);
    }

    public void update(Todo todo) {
        repository.update(todo);
    }

    public void delete(Todo todo) {
        repository.delete(todo);
    }
}
```

## MainActivity.java 参考答案

```java
public class MainActivity extends AppCompatActivity {
    private TodoViewModel viewModel;
    private TodoAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        RecyclerView recyclerView = findViewById(R.id.recycler_view);
        EditText etTodo = findViewById(R.id.et_todo);
        Button btnAdd = findViewById(R.id.btn_add);

        adapter = new TodoAdapter(new TodoAdapter.OnItemClickListener() {
            @Override
            public void onItemClick(Todo todo) {
                todo.completed = !todo.completed;
                viewModel.update(todo);
            }

            @Override
            public void onItemLongClick(Todo todo) {
                viewModel.delete(todo);
            }
        });

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        viewModel = new ViewModelProvider(
            this,
            ViewModelProvider.AndroidViewModelFactory.getInstance(getApplication())
        ).get(TodoViewModel.class);

        viewModel.getAllTodos().observe(this, todos -> {
            adapter.setTodos(todos);
        });

        btnAdd.setOnClickListener(v -> {
            String title = etTodo.getText().toString().trim();
            if (!title.isEmpty()) {
                viewModel.insert(new Todo(title, false));
                etTodo.setText("");
            }
        });
    }
}
```

## TodoAdapter.java 参考答案（带点击回调）

```java
public class TodoAdapter extends RecyclerView.Adapter<TodoAdapter.TodoHolder> {
    private List<Todo> todos = new ArrayList<>();
    private OnItemClickListener listener;

    public interface OnItemClickListener {
        void onItemClick(Todo todo);
        void onItemLongClick(Todo todo);
    }

    public TodoAdapter(OnItemClickListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public TodoHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
            .inflate(R.layout.item_todo, parent, false);
        return new TodoHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TodoHolder holder, int position) {
        Todo todo = todos.get(position);
        holder.tvTitle.setText(todo.title);
        holder.tvTitle.setPaintFlags(todo.completed
            ? holder.tvTitle.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG
            : holder.tvTitle.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
        holder.cbCompleted.setChecked(todo.completed);
    }

    @Override
    public int getItemCount() {
        return todos.size();
    }

    public void setTodos(List<Todo> todos) {
        this.todos = todos;
        notifyDataSetChanged();
    }

    class TodoHolder extends RecyclerView.ViewHolder {
        TextView tvTitle;
        CheckBox cbCompleted;

        TodoHolder(View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tv_title);
            cbCompleted = itemView.findViewById(R.id.cb_completed);

            itemView.setOnClickListener(v -> {
                int pos = getAdapterPosition();
                if (pos != RecyclerView.NO_POSITION && listener != null) {
                    listener.onItemClick(todos.get(pos));
                }
            });

            itemView.setOnLongClickListener(v -> {
                int pos = getAdapterPosition();
                if (pos != RecyclerView.NO_POSITION && listener != null) {
                    listener.onItemLongClick(todos.get(pos));
                    return true;
                }
                return false;
            });
        }
    }
}
```

---

## 常见错误提醒

1. **在主线程执行数据库操作**：Room 会抛出 `IllegalStateException`，增删改必须放在子线程。
2. **ViewModel 直接持有 Activity Context**：会导致内存泄漏，应使用 `AndroidViewModel` 获取 Application Context。
3. **DAO 查询没有返回 LiveData**：返回普通 List 时数据变化不会自动通知 UI。
4. **没有使用单例管理 Database**：多次创建数据库实例浪费资源，且可能导致并发问题。
5. **RecyclerView 点击事件直接操作数据库**：应该通过回调通知 Activity，再由 Activity 调用 ViewModel 方法，保持数据流单向。
6. **旋转屏幕后 ViewModel 没有保留数据**：可能使用了普通 ViewModel 而不是通过 ViewModelProvider 获取，或者 Repository/Database 没有正确重建。
