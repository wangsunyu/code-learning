# Day 46：Room + ViewModel + LiveData 组合使用

## 学习目标

1. 理解 Repository 模式的作用，能独立搭建 Repository 层。
2. 掌握 Room + ViewModel + LiveData 的组合用法，实现数据自动从数据库流向 UI。
3. 能写出完整的 Jetpack 版待办事项应用。

## 前置知识

- Day 31：Room 入门（Entity、DAO、Database）
- Day 43：ViewModel
- Day 44：LiveData

---

## 1. 为什么要组合使用

前面我们分别学了 Room（数据库）、ViewModel（生命周期数据容器）、LiveData（生命周期感知的数据观察者）。但它们单独使用时，存在一个架构问题：

- **Activity/Fragment 直接操作 Room**：如果后期要把数据库换成网络 API，需要改动大量 UI 代码。
- **没有统一的数据来源**：UI 不知道数据来自本地还是网络。

**解决方案**：引入 **Repository 模式** 作为数据层的统一入口。

### Repository 是什么

Repository（仓库）是介于 ViewModel 和数据源（Room、网络、SharedPreferences 等）之间的一层抽象。它的职责是：
- 向 ViewModel 提供统一的数据接口
- 隐藏数据来源细节（本地/网络/缓存）
- 处理数据转换和异常

```
UI (Activity/Fragment)
    ↓ observe
ViewModel + LiveData
    ↓ 调用
Repository
    ↓ 操作
Room / 网络 / 缓存
```

### 与 iOS / 前端的对比

| 概念 | Java/Android | Swift/iOS | 前端/JS |
|------|-------------|-----------|---------|
| 数据层抽象 | Repository | Repository / Service Layer | API Client / Service |
| 本地数据库 | Room | Core Data / Realm | IndexedDB / localStorage |
| 生命周期感知数据 | LiveData + ViewModel | `@Published` + `ObservableObject` | React `useState` + `useEffect` |
| 单向数据流 | UI ← LiveData ← VM ← Repository ← Room | SwiftUI ← `@Published` ← VM ← Service | React ← state ← hook ← API |

iOS 的 MVVM 中，ViewModel 通过 `@Published` 向 SwiftUI 自动推送数据；Android 中，ViewModel 通过 LiveData 向 UI 推送数据。两者都是"数据驱动 UI"的思想。

---

## 2. 完整示例：Jetpack 待办事项 App

这是一个使用 Room + ViewModel + LiveData + Repository 的完整待办事项应用。

### 2.1 添加依赖

```gradle
dependencies {
    implementation 'androidx.room:room-runtime:2.6.1'
    annotationProcessor 'androidx.room:room-compiler:2.6.1'
    implementation 'androidx.lifecycle:lifecycle-viewmodel:2.7.0'
    implementation 'androidx.lifecycle:lifecycle-livedata:2.7.0'
}
```

### 2.2 Entity — 待办事项实体

```java
// Todo.java
import androidx.room.Entity;
import androidx.room.PrimaryKey;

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

### 2.3 DAO — 数据访问接口

```java
// TodoDao.java
import androidx.lifecycle.LiveData;
import androidx.room.*;
import java.util.List;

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

    @Query("DELETE FROM todos")
    void deleteAll();
}
```

**关键点**：`getAllTodos()` 返回 `LiveData<List<Todo>>`，当数据库数据变化时，LiveData 会自动通知观察者。

### 2.4 Database

```java
// AppDatabase.java
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import android.content.Context;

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
                        "todo_database"
                    ).build();
                }
            }
        }
        return INSTANCE;
    }
}
```

### 2.5 Repository — 数据仓库

```java
// TodoRepository.java
import androidx.lifecycle.LiveData;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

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

    public void deleteAll() {
        executor.execute(() -> todoDao.deleteAll());
    }
}
```

**关键点**：
- Repository 持有 DAO 引用，但对外只暴露业务方法
- 数据库操作放在子线程执行（`ExecutorService`）
- 查询操作返回 `LiveData`，由 Room 内部在子线程执行并自动切回主线程

### 2.6 ViewModel — 连接 Repository 和 UI

```java
// TodoViewModel.java
import android.app.Application;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import java.util.List;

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

    public void deleteAll() {
        repository.deleteAll();
    }
}
```

**关键点**：
- 继承 `AndroidViewModel`（带 Application 上下文的 ViewModel）
- 通过 `ViewModelProvider` 获取实例时会自动传入 Application
- ViewModel 不直接操作数据库，而是通过 Repository

### 2.7 Activity 和布局

```java
// MainActivity.java
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

public class MainActivity extends AppCompatActivity {
    private TodoViewModel todoViewModel;
    private TodoAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        RecyclerView recyclerView = findViewById(R.id.recycler_view);
        EditText etTodo = findViewById(R.id.et_todo);
        Button btnAdd = findViewById(R.id.btn_add);

        adapter = new TodoAdapter(todo -> {
            todo.completed = !todo.completed;
            todoViewModel.update(todo);
        });
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        // 获取 ViewModel
        todoViewModel = new ViewModelProvider(
            this,
            ViewModelProvider.AndroidViewModelFactory.getInstance(getApplication())
        ).get(TodoViewModel.class);

        // 观察 LiveData，自动更新 UI
        todoViewModel.getAllTodos().observe(this, todos -> {
            adapter.setTodos(todos);
        });

        btnAdd.setOnClickListener(v -> {
            String title = etTodo.getText().toString().trim();
            if (!title.isEmpty()) {
                todoViewModel.insert(new Todo(title, false));
                etTodo.setText("");
            }
        });
    }
}
```

### 2.8 Adapter

```java
// TodoAdapter.java
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;

public class TodoAdapter extends RecyclerView.Adapter<TodoAdapter.TodoHolder> {
    private List<Todo> todos = new ArrayList<>();
    private OnTodoClickListener listener;

    public interface OnTodoClickListener {
        void onTodoClick(Todo todo);
    }

    public TodoAdapter(OnTodoClickListener listener) {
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
        holder.cbCompleted.setChecked(todo.completed);

        // 点击整行触发回调（Activity 中调用 ViewModel 更新数据）
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onTodoClick(todo);
        });
    }

    @Override
    public int getItemCount() {
        return todos.size();
    }

    public void setTodos(List<Todo> todos) {
        this.todos = todos != null ? todos : new ArrayList<>();
        notifyDataSetChanged();
    }

    static class TodoHolder extends RecyclerView.ViewHolder {
        TextView tvTitle;
        CheckBox cbCompleted;

        TodoHolder(View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tv_title);
            cbCompleted = itemView.findViewById(R.id.cb_completed);
        }
    }
}
```

### 2.9 布局文件

**activity_main.xml**：

```xml
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="vertical"
    android:padding="16dp">

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="horizontal">

        <EditText
            android:id="@+id/et_todo"
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_weight="1"
            android:hint="输入待办事项" />

        <Button
            android:id="@+id/btn_add"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="添加" />
    </LinearLayout>

    <androidx.recyclerview.widget.RecyclerView
        android:id="@+id/recycler_view"
        android:layout_width="match_parent"
        android:layout_height="match_parent" />

</LinearLayout>
```

**item_todo.xml**：

```xml
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:orientation="horizontal"
    android:padding="12dp">

    <CheckBox
        android:id="@+id/cb_completed"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content" />

    <TextView
        android:id="@+id/tv_title"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:textSize="16sp"
        android:layout_marginStart="8dp" />

</LinearLayout>
```

---

## 3. 数据流动图解

```
用户点击"添加"按钮
    ↓
MainActivity 调用 todoViewModel.insert()
    ↓
TodoViewModel 调用 repository.insert()
    ↓
TodoRepository 在子线程执行 todoDao.insert()
    ↓
Room 写入数据库
    ↓
Room 检测到数据变化 → 触发 LiveData 更新
    ↓
LiveData 在主线程通知观察者
    ↓
MainActivity 的 observe 回调执行 → adapter.setTodos()
    ↓
RecyclerView 刷新显示新数据
```

**核心优势**：UI 层完全不需要关心数据从哪里来、什么时候更新。只需观察 LiveData，数据会自动推送到 UI。

---

## 4. 常见坑点

1. **直接在主线程执行数据库操作**：Room 会抛出 `IllegalStateException`。增删改必须通过子线程（Repository 中用 ExecutorService 处理）。
2. **ViewModel 直接持有 Activity/Context**：ViewModel 比 Activity 生命周期更长，持有引用会导致内存泄漏。使用 `AndroidViewModel` 获取 Application Context。
3. **忘记给 Query 返回 LiveData**：如果 DAO 返回普通 `List<Todo>`，数据变化时不会自动通知 UI，需要手动刷新。
4. **Repository 中查询方法没有返回 LiveData**：Repository 的 `getAllTodos()` 必须返回 LiveData，否则 ViewModel 和 UI 都无法感知数据变化。
5. **Database 实例没有单例化**：每次 `Room.databaseBuilder()` 都会创建新实例，消耗大量资源。必须通过单例模式管理。
6. **ViewModel 中直接 new ViewModel()**：必须使用 `ViewModelProvider`，并传入正确的 Factory（AndroidViewModel 需要 `AndroidViewModelFactory`）。

---

## 今日作业

见 `exercises.md`。
