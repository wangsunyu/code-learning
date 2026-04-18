# Day 23：RecyclerView 进阶 — 点击事件、数据更新、DiffUtil

## 学习目标

1. 掌握 RecyclerView 的 Item 点击事件处理。
2. 理解数据更新时的各种 notify 方法。
3. 了解 DiffUtil 的基本用法。

## 前置知识

- Day 22 的内容（RecyclerView 基础）。

---

## 1. Item 点击事件

RecyclerView 没有内置的 `setOnItemClickListener`，需要在 ViewHolder 中处理。

### 方式 1：在 Adapter 中定义接口

```java
public class ContactAdapter extends RecyclerView.Adapter<ContactAdapter.ViewHolder> {

    public interface OnItemClickListener {
        void onItemClick(Contact contact, int position);
        void onItemLongClick(Contact contact, int position);
    }

    private OnItemClickListener listener;

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {
        Contact contact = contacts.get(position);
        holder.tvName.setText(contact.getName());

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onItemClick(contact, holder.getAdapterPosition());
            }
        });

        holder.itemView.setOnLongClickListener(v -> {
            if (listener != null) {
                listener.onItemLongClick(contact, holder.getAdapterPosition());
                return true;
            }
            return false;
        });
    }
}
```

### 使用

```java
adapter.setOnItemClickListener(new ContactAdapter.OnItemClickListener() {
    @Override
    public void onItemClick(Contact contact, int position) {
        Toast.makeText(MainActivity.this, "点击: " + contact.getName(), Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onItemLongClick(Contact contact, int position) {
        Toast.makeText(MainActivity.this, "长按: " + contact.getName(), Toast.LENGTH_SHORT).show();
    }
});
```

---

## 2. 数据更新

### 2.1 全部刷新

```java
contacts.add(new Contact("新联系人", "13500135000"));
adapter.notifyDataSetChanged();  // 刷新全部，性能差
```

### 2.2 局部刷新

```java
contacts.add(newContact);
adapter.notifyItemInserted(contacts.size() - 1);  // 只刷新新增的位置

contacts.remove(position);
adapter.notifyItemRemoved(position);  // 只刷新删除的位置

contacts.set(position, newContact);
adapter.notifyItemChanged(position);  // 只刷新修改的位置
```

---

## 3. DiffUtil

DiffUtil 用于计算两个列表的差异，自动执行最小化的刷新操作。

```java
public class ContactDiffCallback extends DiffUtil.Callback {
    private List<Contact> oldList;
    private List<Contact> newList;

    public ContactDiffCallback(List<Contact> oldList, List<Contact> newList) {
        this.oldList = oldList;
        this.newList = newList;
    }

    @Override
    public int getOldListSize() {
        return oldList.size();
    }

    @Override
    public int getNewListSize() {
        return newList.size();
    }

    @Override
    public boolean areItemsTheSame(int oldPosition, int newPosition) {
        // 判断是否是同一个 Item（比如用 ID）
        return oldList.get(oldPosition).getId() == newList.get(newPosition).getId();
    }

    @Override
    public boolean areContentsTheSame(int oldPosition, int newPosition) {
        // 判断内容是否相同
        return oldList.get(oldPosition).equals(newList.get(newPosition));
    }
}
```

### 使用 DiffUtil

```java
List<Contact> newList = new ArrayList<>(contacts);
newList.add(new Contact("新联系人", "13500135000"));

ContactDiffCallback diffCallback = new ContactDiffCallback(contacts, newList);
DiffUtil.DiffResult diffResult = DiffUtil.calculateDiff(diffCallback);

contacts.clear();
contacts.addAll(newList);
diffResult.dispatchUpdatesTo(adapter);
```

---

## 4. 完整示例：带增删改的待办列表

文件路径：`examples/TodoRecyclerView/`（完整 Android 项目）

```java
public class TodoAdapter extends RecyclerView.Adapter<TodoAdapter.ViewHolder> {

    private List<String> todos = new ArrayList<>();

    public void addItem(String item) {
        todos.add(item);
        notifyItemInserted(todos.size() - 1);
    }

    public void removeItem(int position) {
        todos.remove(position);
        notifyItemRemoved(position);
    }

    // ... onCreateViewHolder, onBindViewHolder, getItemCount

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvTodo;
        Button btnDelete;

        ViewHolder(View itemView) {
            super(itemView);
            tvTodo = itemView.findViewById(R.id.tv_todo);
            btnDelete = itemView.findViewById(R.id.btn_delete);
        }
    }
}
```

---

## 5. 常见坑点

1. **notifyDataSetChanged() 滥用**：会导致全部 Item 重绘，性能差。尽量用局部刷新。
2. **数据修改后没有同步更新列表**：先修改数据，再调用 notify 方法。
3. **position 和 getAdapterPosition() 混淆**：在点击回调中用 `holder.getAdapterPosition()` 获取当前位置。
4. **DiffUtil areItemsTheSame 判断错误**：如果返回 true 但内容不同，界面不会更新。
5. **在子线程调用 notifyXxx()**：必须在主线程调用。

---

## 6. 今日作业

见 `exercises.md`。
