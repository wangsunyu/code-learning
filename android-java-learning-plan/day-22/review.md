# Day 22 习题讲解与评分标准

## 评分维度（练习 1：新闻列表）

| 维度 | 权重 | 说明 |
|------|------|------|
| RecyclerView 使用 | 40% | 是否正确创建 Adapter、ViewHolder、LayoutManager |
| 布局设计 | 30% | 列表项布局是否合理、信息展示是否清晰 |
| 点击事件 | 20% | 是否正确处理了 Item 点击 |
| 代码规范 | 10% | 命名、ViewHolder 是否为 static |

---

## NewsAdapter.java 参考答案

```java
public class NewsAdapter extends RecyclerView.Adapter<NewsAdapter.ViewHolder> {

    private List<News> newsList;
    private OnItemClickListener listener;

    public interface OnItemClickListener {
        void onItemClick(News news);
    }

    public NewsAdapter(List<News> newsList, OnItemClickListener listener) {
        this.newsList = newsList;
        this.listener = listener;
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
            .inflate(R.layout.item_news, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {
        News news = newsList.get(position);
        holder.tvTitle.setText(news.getTitle());
        holder.tvSource.setText(news.getSource());
        holder.tvTime.setText(news.getTime());
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onItemClick(news);
        });
    }

    @Override
    public int getItemCount() {
        return newsList.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvSource, tvTime;
        ImageView ivThumbnail;

        ViewHolder(View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tv_title);
            tvSource = itemView.findViewById(R.id.tv_source);
            tvTime = itemView.findViewById(R.id.tv_time);
            ivThumbnail = itemView.findViewById(R.id.iv_thumbnail);
        }
    }
}
```

---

## 常见错误提醒

1. **没有添加 RecyclerView 依赖**：编译报错找不到 RecyclerView 类。
2. **ViewHolder 不是 static**：内存泄漏风险。
3. **inflate 没有传 parent, false**：Item 宽度异常。
4. **在 onBindViewHolder 中设置点击监听但没有使用 holder.getAdapterPosition()**：虽然在这个简单场景中不影响，但复杂场景需要注意位置变化。
5. **忘记调用 setLayoutManager()**：RecyclerView 不会显示任何内容。
