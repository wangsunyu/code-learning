# Day 23 习题讲解与评分标准

## 评分维度（练习 1：带删除动画的待办列表）

| 维度 | 权重 | 说明 |
|------|------|------|
| 添加功能 | 30% | 是否能正确添加待办项 |
| 删除功能 | 30% | 是否能正确删除并播放动画 |
| 动画效果 | 25% | 是否正确使用了 notifyItemInserted/Removed |
| 代码规范 | 15% | 命名、结构 |

---

## TodoAdapter.java 参考答案

```java
public class TodoAdapter extends RecyclerView.Adapter<TodoAdapter.ViewHolder> {

    private List<String> todos = new ArrayList<>();

    public void addItem(String item) {
        todos.add(item);
        notifyItemInserted(todos.size() - 1);
    }

    public void removeItem(int position) {
        if (position >= 0 && position < todos.size()) {
            todos.remove(position);
            notifyItemRemoved(position);
        }
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
            .inflate(R.layout.item_todo, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {
        String todo = todos.get(position);
        holder.tvTodo.setText(todo);
        holder.btnDelete.setOnClickListener(v -> {
            int pos = holder.getAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) {
                removeItem(pos);
            }
        });
    }

    @Override
    public int getItemCount() {
        return todos.size();
    }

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

## 常见错误提醒

1. **删除后 position 错乱**：删除某项后，后面的 item position 会变化。应使用 `holder.getAdapterPosition()` 获取当前位置。
2. **直接修改数据没有 notify**：数据变了但界面没更新。
3. **notifyDataSetChanged 替代了局部 notify**：失去了动画效果。
4. **没有判断 position 合法性**：可能导致 IndexOutOfBoundsException。
5. **在 onBindViewHolder 中创建新的 OnClickListener**：虽然不影响功能，但每次绑定都创建新对象不够高效。
