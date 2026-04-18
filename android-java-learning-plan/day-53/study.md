# Day 53（项目实战 Day 4）：数据展示与统计图表

## 学习目标

1. 掌握自定义 View 绘制柱状图的方法。
2. 理解数据统计和聚合查询。
3. 完成统计页面的 UI 和数据展示。

## 前置知识

- Day 24-25：自定义 View 基础、Canvas/Paint
- Day 51-52：数据库查询、Repository 模式

---

## 1. 统计需求分析

习惯追踪 App 需要展示以下统计信息：

1. **本周打卡情况**：柱状图展示近 7 天每天的完成习惯数
2. **本月打卡热力图**：简化版，展示本月每日完成状态
3. **总完成率**：已完成天数 / 总天数

### 数据查询

在 DAO 中添加统计查询：

```java
@Query("SELECT date, COUNT(*) as count FROM records WHERE completed = 1 AND date BETWEEN :start AND :end GROUP BY date ORDER BY date")
List<DayStat> getDailyStats(long start, long end);

public static class DayStat {
    public long date;
    public int count;
}
```

---

## 2. 自定义柱状图 View

```java
public class WeekBarChartView extends View {
    private Paint barPaint;
    private Paint textPaint;
    private Paint axisPaint;
    private List<Integer> data = new ArrayList<>();
    private List<String> labels = new ArrayList<>();
    private int maxValue = 1;

    public WeekBarChartView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        barPaint.setColor(0xFF6200EE);

        textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(0xFF666666);
        textPaint.setTextSize(32);
        textPaint.setTextAlign(Paint.Align.CENTER);

        axisPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        axisPaint.setColor(0xFFCCCCCC);
        axisPaint.setStrokeWidth(2);
    }

    public void setData(List<Integer> data, List<String> labels) {
        this.data = data;
        this.labels = labels;
        this.maxValue = Math.max(1, Collections.max(data));
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        if (data.isEmpty()) return;

        float width = getWidth();
        float height = getHeight();
        float padding = 60;
        float chartHeight = height - padding * 2;
        float barWidth = (width - padding * 2) / data.size() * 0.6f;
        float gap = (width - padding * 2) / data.size();

        // 绘制坐标轴
        canvas.drawLine(padding, height - padding, width - padding, height - padding, axisPaint);

        for (int i = 0; i < data.size(); i++) {
            float x = padding + gap * i + gap / 2;
            float barHeight = (data.get(i) / (float) maxValue) * chartHeight * 0.8f;
            float top = height - padding - barHeight;

            // 绘制柱子
            float left = x - barWidth / 2;
            float right = x + barWidth / 2;
            canvas.drawRoundRect(left, top, right, height - padding, 8, 8, barPaint);

            // 绘制数值
            canvas.drawText(String.valueOf(data.get(i)), x, top - 10, textPaint);

            // 绘制标签
            canvas.drawText(labels.get(i), x, height - padding + 40, textPaint);
        }
    }
}
```

---

## 3. 统计 Fragment

```java
public class StatsFragment extends Fragment {
    private HabitViewModel viewModel;
    private WeekBarChartView barChart;
    private TextView tvTotalRate;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_stats, container, false);
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        barChart = view.findViewById(R.id.bar_chart);
        tvTotalRate = view.findViewById(R.id.tv_total_rate);

        viewModel = new ViewModelProvider(requireActivity(),
            ViewModelProvider.AndroidViewModelFactory.getInstance(requireActivity().getApplication())
        ).get(HabitViewModel.class);

        loadWeekStats();
    }

    private void loadWeekStats() {
        // 获取近7天数据
        long[] weekRange = DateUtil.getCurrentWeekRange();
        List<HabitRecord> records = viewModel.getRecordsBetween(weekRange[0], weekRange[1]);

        // 聚合数据
        Map<Long, Integer> dailyCount = new TreeMap<>();
        for (HabitRecord r : records) {
            if (r.completed) {
                dailyCount.put(r.date, dailyCount.getOrDefault(r.date, 0) + 1);
            }
        }

        List<Integer> data = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            long day = weekRange[0] + i * 86400000L;
            data.add(dailyCount.getOrDefault(day, 0));
            labels.add(DateUtil.formatDayShort(day));
        }

        barChart.setData(data, labels);
    }
}
```

---

## 与 iOS / 前端的对比

| 图表方案 | Android | iOS | 前端 |
|---------|---------|-----|------|
| 原生绘制 | Canvas + Paint | Core Graphics | Canvas 2D |
| 第三方库 | MPAndroidChart | Charts (danielgindi) | ECharts |
| 性能 | GPU 加速渲染 | GPU 加速 | DOM/Canvas 混合 |

对于简单的柱状图，直接使用 Canvas 绘制比引入第三方库更轻量。

---

## 今日作业

见 `exercises.md`。
