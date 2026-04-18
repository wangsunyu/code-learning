# 第七天作业批改标准

## 评分维度
| 维度 | 权重 |
|------|------|
| Adapter 实现 | 35% |
| 交互处理 | 25% |
| 布局多样性 | 20% |
| 性能意识 | 20% |

## 逐题讲解

### 练习 1
标准 Adapter 结构：
```java
public class ContactAdapter extends RecyclerView.Adapter<ContactAdapter.VH> {
    static class VH extends RecyclerView.ViewHolder {
        ImageView ivAvatar;
        TextView tvName, tvPhone;
        VH(View itemView) {
            super(itemView);
            ivAvatar = itemView.findViewById(R.id.iv_avatar);
            tvName = itemView.findViewById(R.id.tv_name);
            tvPhone = itemView.findViewById(R.id.tv_phone);
        }
    }
    // onCreateViewHolder, onBindViewHolder, getItemCount...
}
```

### 练习 2
长按删除：
```java
holder.itemView.setOnLongClickListener(v -> {
    int pos = holder.getBindingAdapterPosition();
    data.remove(pos);
    notifyItemRemoved(pos);
    return true;
});
```

### 练习 3
```java
@Override
public int getItemViewType(int position) {
    return messages.get(position).isSent() ? 1 : 2;
}

@Override
public VH onCreateViewHolder(ViewGroup parent, int viewType) {
    int layoutId = viewType == 1 ? R.layout.item_msg_sent : R.layout.item_msg_received;
    return new VH(LayoutInflater.from(parent.getContext()).inflate(layoutId, parent, false));
}
```

### 练习 4
```java
recyclerView.setLayoutManager(new GridLayoutManager(this, 2));
```
Item 宽度和高度应设置为 match_parent 或固定值，配合 `ConstraintLayout` 或 `FrameLayout` 实现正方形。

### 练习 5
```java
public class ContactDiff extends DiffUtil.ItemCallback<Contact> {
    @Override
    public boolean areItemsTheSame(@NonNull Contact oldItem, @NonNull Contact newItem) {
        return oldItem.getId().equals(newItem.getId());
    }
    @Override
    public boolean areContentsTheSame(@NonNull Contact oldItem, @NonNull Contact newItem) {
        return oldItem.equals(newItem);
    }
}
```
配合 `ListAdapter`：
```java
public class ContactListAdapter extends ListAdapter<Contact, VH> {
    public ContactListAdapter() { super(new ContactDiff()); }
}
```
更新数据：`submitList(newList)`。
