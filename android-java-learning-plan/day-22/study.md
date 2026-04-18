# Day 22：RecyclerView 基础 — Adapter、ViewHolder、LayoutManager

## 学习目标

1. 理解 RecyclerView 的作用和优势（对比 ListView）。
2. 掌握 Adapter、ViewHolder、LayoutManager 的基本用法。
3. 能独立完成一个 RecyclerView 列表展示。

## 前置知识

- Day 15 ~ Day 21 的内容。

---

## 1. 为什么用 RecyclerView

ListView 的痛点：
- 没有强制使用 ViewHolder，容易写出性能差的代码。
- 动画支持弱。
- 只能垂直滚动。

RecyclerView 的优势：
- **强制 ViewHolder 模式**：复用视图，减少 findViewById 次数。
- **灵活的 LayoutManager**：支持线性、网格、瀑布流布局。
- **Item 动画内置**：增删改都有默认动画。
- **解耦设计**：Adapter 负责数据，LayoutManager 负责布局。

### 对比速查

| 特性 | ListView | RecyclerView |
|------|----------|--------------|
| ViewHolder | 可选 | 强制 |
| 动画 | 无内置 | 内置增删改动画 |
| 布局方向 | 仅垂直 | 垂直/水平/网格/瀑布流 |
| 分割线 | 需手动添加 | 需 ItemDecoration |
| 点击监听 | 内置 | 需在 ViewHolder 中设置 |

---

## 2. RecyclerView 基础

### 对比速查

| 概念 | Android | Objective-C | JavaScript |
|------|---------|-------------|------------|
| 列表控件 | RecyclerView | UITableView / UICollectionView | ul / div 列表 |
| 复用机制 | ViewHolder | UITableViewCell (dequeue) | 虚拟列表 / key |
| 数据源 | Adapter + List | UITableViewDataSource | state / props 数组 |
| 点击事件 | 接口回调 | didSelectRowAtIndexPath | onClick / onPress |
| 布局切换 | LayoutManager | UITableViewStyle / UICollectionViewLayout | CSS display |

---

## 2. RecyclerView 三要素

### 2.1 Adapter（适配器）

连接数据和视图：

```java
public class ContactAdapter extends RecyclerView.Adapter<ContactAdapter.ViewHolder> {

    private List<Contact> contacts;

    public ContactAdapter(List<Contact> contacts) {
        this.contacts = contacts;
    }

    // 创建 ViewHolder
    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
            .inflate(R.layout.item_contact, parent, false);
        return new ViewHolder(view);
    }

    // 绑定数据到 ViewHolder
    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {
        Contact contact = contacts.get(position);
        holder.tvName.setText(contact.getName());
        holder.tvPhone.setText(contact.getPhone());
    }

    @Override
    public int getItemCount() {
        return contacts.size();
    }

    // ViewHolder 内部类
    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvName;
        TextView tvPhone;

        ViewHolder(View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tv_name);
            tvPhone = itemView.findViewById(R.id.tv_phone);
        }
    }
}
```

### 2.2 ViewHolder（视图持有者）

缓存 Item 中的子视图引用，避免重复 findViewById。

### 2.3 LayoutManager（布局管理器）

```java
// 垂直线性布局
recyclerView.setLayoutManager(new LinearLayoutManager(this));

// 水平线性布局
recyclerView.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));

// 网格布局（2列）
recyclerView.setLayoutManager(new GridLayoutManager(this, 2));

// 瀑布流布局
recyclerView.setLayoutManager(new StaggeredGridLayoutManager(2, StaggeredGridLayoutManager.VERTICAL));
```

---

## 3. 完整示例：联系人列表

文件路径：`examples/ContactRecyclerView/`（完整 Android 项目）

### item_contact.xml

```xml
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:orientation="horizontal"
    android:padding="16dp">

    <ImageView
        android:id="@+id/iv_avatar"
        android:layout_width="48dp"
        android:layout_height="48dp"
        android:src="@drawable/ic_person"
        android:background="@drawable/circle_bg" />

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="vertical"
        android:layout_marginStart="16dp"
        android:layout_gravity="center_vertical">

        <TextView
            android:id="@+id/tv_name"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:textSize="16sp"
            android:textStyle="bold" />

        <TextView
            android:id="@+id/tv_phone"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:textSize="14sp"
            android:textColor="#666666"
            android:layout_marginTop="4dp" />

    </LinearLayout>
</LinearLayout>
```

### Contact.java

```java
public class Contact {
    private String name;
    private String phone;

    public Contact(String name, String phone) {
        this.name = name;
        this.phone = phone;
    }

    public String getName() { return name; }
    public String getPhone() { return phone; }
}
```

### MainActivity.java

```java
public class MainActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        RecyclerView recyclerView = findViewById(R.id.recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        List<Contact> contacts = Arrays.asList(
            new Contact("张三", "13800138000"),
            new Contact("李四", "13900139000"),
            new Contact("王五", "13700137000"),
            new Contact("赵六", "13600136000")
        );

        ContactAdapter adapter = new ContactAdapter(contacts);
        recyclerView.setAdapter(adapter);
    }
}
```

---

## 4. 常见坑点

1. **忘记在 build.gradle 中添加 RecyclerView 依赖**：
   ```gradle
   implementation 'androidx.recyclerview:recyclerview:1.3.2'
   ```
2. **ViewHolder 没有声明为 static**：会隐式持有外部 Adapter 引用，导致内存泄漏。
3. **onCreateViewHolder 中 inflate 没有传 parent, false**：导致 Item 宽度不对。
4. **数据变化后没有调用 notifyDataSetChanged()**：界面不会更新。
5. **RecyclerView 外面套了 ScrollView**：两者都处理滚动事件，会冲突。

---

## 5. 今日作业

见 `exercises.md`。
