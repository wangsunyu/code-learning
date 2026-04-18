# Day 28 评分标准与参考答案

## 评分维度（满分 100 分 + 扩展 10 分）

| 维度 | 权重 | 说明 |
|------|------|------|
| 统计卡片 | 15% | 总销售额和平均值是否正确计算和显示 |
| 柱状图 | 30% | 是否正确绘制、颜色、标签、动画 |
| 数据列表 | 25% | RecyclerView 是否正确使用、是否有淡入动画 |
| 代码结构 | 20% | 类的划分是否合理，职责是否清晰 |
| 界面设计 | 10% | 整体布局是否整洁美观 |
| 扩展加分 | +10 | 周/月切换、点击高亮 |

---

## SalesBarChartView.java 参考答案

```java
public class SalesBarChartView extends View {
    private Paint barPaint;
    private Paint textPaint;
    private Paint axisPaint;
    private List<SalesData> data = new ArrayList<>();
    private float animationProgress = 0f;
    private int[] colors = {Color.RED, Color.GREEN, Color.BLUE, Color.YELLOW, Color.CYAN, Color.MAGENTA, Color.GRAY};

    public SalesBarChartView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(Color.BLACK);
        textPaint.setTextSize(24f);
        textPaint.setTextAlign(Paint.Align.CENTER);
        axisPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        axisPaint.setColor(Color.LTGRAY);
        axisPaint.setStrokeWidth(2f);
    }

    public void setData(List<SalesData> data) {
        this.data = data;
        startAnimation();
    }

    private void startAnimation() {
        ValueAnimator animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(1000);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.addUpdateListener(animation -> {
            animationProgress = (float) animation.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (data.isEmpty()) return;

        float padding = 40f;
        float chartWidth = getWidth() - 2 * padding;
        float chartHeight = getHeight() - 2 * padding;
        float bottom = getHeight() - padding;

        float maxAmount = 0;
        for (SalesData d : data) {
            maxAmount = Math.max(maxAmount, d.getAmount());
        }

        float barWidth = chartWidth / data.size() * 0.6f;
        float gap = chartWidth / data.size() * 0.4f;

        for (int i = 0; i < data.size(); i++) {
            float x = padding + gap / 2 + i * (barWidth + gap);
            float barHeight = (data.get(i).getAmount() / maxAmount) * chartHeight * animationProgress;
            float top = bottom - barHeight;

            barPaint.setColor(colors[i % colors.length]);
            canvas.drawRect(x, top, x + barWidth, bottom, barPaint);

            canvas.drawText(data.get(i).getDay(), x + barWidth / 2, bottom + 30, textPaint);
        }
    }
}
```

---

## SalesAdapter.java 参考答案

```java
public class SalesAdapter extends RecyclerView.Adapter<SalesAdapter.ViewHolder> {
    private List<SalesData> dataList;

    public SalesAdapter(List<SalesData> dataList) {
        this.dataList = dataList;
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
            .inflate(R.layout.item_sales, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {
        SalesData data = dataList.get(position);
        holder.tvDay.setText(data.getDay());
        holder.tvAmount.setText("¥" + data.getAmount());

        // 淡入动画
        holder.itemView.setAlpha(0f);
        holder.itemView.animate().alpha(1f).setDuration(300)
            .setStartDelay(position * 100).start();
    }

    @Override
    public int getItemCount() {
        return dataList.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvDay, tvAmount;
        ViewHolder(View itemView) {
            super(itemView);
            tvDay = itemView.findViewById(R.id.tv_day);
            tvAmount = itemView.findViewById(R.id.tv_amount);
        }
    }
}
```

---

## 常见错误提醒

1. **柱状图动画没有触发**：忘记调用 `startAnimation()` 或 `invalidate()`。
2. **RecyclerView 淡入动画没有延迟**：所有项同时淡入，效果不明显。应使用 `setStartDelay(position * 100)`。
3. **总销售额计算错误**：用了 int 导致溢出或精度丢失，应该用 long 或 float。
4. **自定义 View 没有处理空数据**：`data.isEmpty()` 时没有返回，导致 `maxAmount` 为 0，产生除零。
5. **RecyclerView 外面套了 ScrollView**：两者都处理滚动事件，RecyclerView 的滚动会失效。
