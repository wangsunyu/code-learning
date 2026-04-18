# 第十天作业批改标准

## 评分维度
| 维度 | 权重 | 说明 |
|------|------|------|
| 功能完整性 | 40% | 添加/完成/删除/持久化四大功能正常 |
| 代码质量 | 25% | 结构清晰、命名规范、无明显冗余 |
| UI 与交互 | 20% | 布局合理、动画自然、反馈及时 |
| 扩展能力 | 15% | 选做网络同步或数据导出加分 |

## 逐题讲解

### 练习 1
**核心代码框架**：
```java
// MainActivity.java
public class MainActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private EditText etInput;
    private TodoAdapter adapter;
    private TodoDbHelper dbHelper;
    private List<TodoItem> todos = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        dbHelper = new TodoDbHelper(this);
        recyclerView = findViewById(R.id.recyclerView);
        etInput = findViewById(R.id.etInput);
        
        adapter = new TodoAdapter(todos, new TodoAdapter.OnTodoListener() {
            @Override public void onToggle(int position, boolean completed) {
                TodoItem item = todos.get(position);
                item.completed = completed;
                dbHelper.updateTodo(item.id, item.title, item.completed ? 1 : 0);
                adapter.notifyItemChanged(position);
            }
            @Override public void onDelete(int position) {
                dbHelper.deleteTodo(todos.get(position).id);
                todos.remove(position);
                adapter.notifyItemRemoved(position);
            }
        });
        
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
        loadTodos();
        
        findViewById(R.id.btnAdd).setOnClickListener(v -> {
            String title = etInput.getText().toString().trim();
            if (!title.isEmpty()) {
                long id = dbHelper.addTodo(title);
                todos.add(0, new TodoItem((int) id, title, false));
                adapter.notifyItemInserted(0);
                recyclerView.scrollToPosition(0);
                etInput.setText("");
            }
        });
    }
    
    private void loadTodos() {
        todos.clear();
        Cursor cursor = dbHelper.getAllTodos();
        while (cursor.moveToNext()) {
            todos.add(new TodoItem(
                cursor.getInt(cursor.getColumnIndexOrThrow("id")),
                cursor.getString(cursor.getColumnIndexOrThrow("title")),
                cursor.getInt(cursor.getColumnIndexOrThrow("completed")) == 1
            ));
        }
        cursor.close();
        adapter.notifyDataSetChanged();
    }
}
```

### 练习 2
已完成任务的样式切换在 `onBindViewHolder` 中处理：
```java
if (item.completed) {
    holder.tvTitle.setPaintFlags(holder.tvTitle.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
    holder.tvTitle.setTextColor(Color.GRAY);
    holder.itemView.setBackgroundColor(0xFFF0F0F0);
} else {
    holder.tvTitle.setPaintFlags(holder.tvTitle.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
    holder.tvTitle.setTextColor(Color.BLACK);
    holder.itemView.setBackgroundColor(Color.WHITE);
}
```

### 练习 3
```java
Gson gson = new Gson();
List<TodoItem> uncompleted = new ArrayList<>();
for (TodoItem item : todos) {
    if (!item.completed) uncompleted.add(item);
}
String json = gson.toJson(uncompleted);
File file = new File(getExternalFilesDir(null), "backup.json");
try (FileWriter writer = new FileWriter(file)) {
    writer.write(json);
    Toast.makeText(this, "导出成功", Toast.LENGTH_SHORT).show();
} catch (IOException e) {
    e.printStackTrace();
}
```

### 练习 4
网络同步的 ProgressBar 应在主线程控制显示/隐藏。OkHttp 的 `enqueue` 回调中通过 `runOnUiThread` 更新 UI。同步失败时不应阻塞用户的本地操作（"本地优先"策略）。

### 练习 5
- **职责复杂类**：通常是 `MainActivity`。重构方向：将数据库操作下沉到 `TodoRepository`，Activity 只负责 UI 绑定。
- **10,000 条优化**：使用分页加载（Paging）、数据库索引、RecyclerView 缓存优化，避免一次性加载全部数据。
