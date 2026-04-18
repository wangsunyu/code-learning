# Day 40 习题讲解与评分标准

## 评分维度（练习 1：用 Glide 加载网络图片列表）

| 维度 | 权重 | 说明 |
|------|------|------|
| Glide 使用 | 35% | 是否正确使用 Glide 加载图片 |
| RecyclerView | 30% | 列表是否正确显示 |
| 图片配置 | 20% | placeholder、error、centerCrop 是否正确 |
| 生命周期 | 15% | Glide.with 是否传入了正确的参数 |

---

## NewsAdapter.java 参考答案

```java
public class NewsAdapter extends RecyclerView.Adapter<NewsAdapter.ViewHolder> {

    private List<News> newsList;
    private Context context;

    public NewsAdapter(Context context, List<News> newsList) {
        this.context = context;
        this.newsList = newsList;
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

        Glide.with(context)
            .load(news.getImageUrl())
            .placeholder(R.drawable.placeholder)
            .error(R.drawable.error)
            .centerCrop()
            .into(holder.ivImage);
    }

    @Override
    public int getItemCount() {
        return newsList.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivImage;
        TextView tvTitle;

        ViewHolder(View itemView) {
            super(itemView);
            ivImage = itemView.findViewById(R.id.iv_image);
            tvTitle = itemView.findViewById(R.id.tv_title);
        }
    }
}
```

---

## 常见错误提醒

1. **Glide.with 传入了 Application Context**：无法感知生命周期，可能导致内存泄漏。
2. **没有添加网络权限**：图片无法加载。
3. **RecyclerView 快速滑动时图片错位**：Glide 会自动处理，但如果自定义加载逻辑可能会出现问题。
4. **图片尺寸太大导致 OOM**：没有使用 override() 限制加载尺寸。
5. **忘记设置 placeholder**：网络慢时空白区域用户体验差。
