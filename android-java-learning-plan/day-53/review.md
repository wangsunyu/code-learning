# Day 53（项目实战 Day 4）习题讲解与评分标准

## 评分维度

| 维度 | 权重 | 说明 |
|------|------|------|
| 自定义柱状图 | 35% | Canvas 绘制、柱子位置计算、标签绘制正确 |
| 数据聚合 | 25% | 按天聚合、日期计算正确 |
| 统计 Fragment | 25% | 完成率计算、数据显示正确 |
| UI 美观度 | 15% | 颜色、间距、字体大小合理 |

---

## WeekBarChartView.java 参考答案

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
        this.maxValue = data.isEmpty() ? 1 : Math.max(1, Collections.max(data));
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        if (data.isEmpty() || labels.isEmpty()) return;

        float width = getWidth();
        float height = getHeight();
        float padding = 80;
        float chartHeight = height - padding * 2;
        float barWidth = (width - padding * 2) / data.size() * 0.6f;
        float gap = (width - padding * 2) / data.size();

        // 绘制 X 轴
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
            if (data.get(i) > 0) {
                canvas.drawText(String.valueOf(data.get(i)), x, top - 15, textPaint);
            }

            // 绘制标签
            canvas.drawText(labels.get(i), x, height - padding + 45, textPaint);
        }
    }
}
```

## DateUtil.java 参考答案

```java
public class DateUtil {
    public static long getStartOfDay(long timestamp) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(timestamp);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }

    public static long[] getCurrentWeekRange() {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
        long start = getStartOfDay(cal.getTimeInMillis());
        long end = start + 7 * 86400000L - 1;
        return new long[]{start, end};
    }

    public static String formatDayShort(long timestamp) {
        String[] days = {"周一", "周二", "周三", "周四", "周五", "周六", "周日"};
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(timestamp);
        int dayOfWeek = cal.get(Calendar.DAY_OF_WEEK);
        int index = (dayOfWeek + 5) % 7; // 周一为 0
        return days[index];
    }
}
```

## StatsFragment.java 参考答案

```java
public class StatsFragment extends Fragment {
    private HabitViewModel viewModel;
    private WeekBarChartView barChart;
    private TextView tvRate;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_stats, container, false);
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        barChart = view.findViewById(R.id.bar_chart);
        tvRate = view.findViewById(R.id.tv_rate);

        viewModel = new ViewModelProvider(requireActivity(),
            ViewModelProvider.AndroidViewModelFactory.getInstance(requireActivity().getApplication())
        ).get(HabitViewModel.class);

        loadStats();
    }

    private void loadStats() {
        long[] range = DateUtil.getCurrentWeekRange();
        List<Habit> habits = viewModel.getAllHabits().getValue();
        if (habits == null) return;

        int totalPossible = habits.size() * 7; // 总习惯数 × 7天
        int totalCompleted = 0;

        List<Integer> dailyData = new ArrayList<>();
        List<String> dailyLabels = new ArrayList<>();

        for (int i = 0; i < 7; i++) {
            long day = range[0] + i * 86400000L;
            int completedCount = 0;

            for (Habit habit : habits) {
                if (viewModel.isCompleted(habit.id, day)) {
                    completedCount++;
                    totalCompleted++;
                }
            }

            dailyData.add(completedCount);
            dailyLabels.add(DateUtil.formatDayShort(day));
        }

        barChart.setData(dailyData, dailyLabels);

        int rate = totalPossible > 0 ? (totalCompleted * 100 / totalPossible) : 0;
        tvRate.setText("本周完成率: " + rate + "%");
    }
}
```

---

## 常见错误提醒

1. **柱子高度计算错误**：没有除以 `maxValue` 做归一化，导致数据小时柱子太矮，数据大时超出屏幕。
2. **日期计算错误**：没有统一使用当天 0 点的时间戳，导致跨天时查询结果不一致。
3. **Canvas 坐标系混淆**：Android Canvas 的 Y 轴向下为正，柱子底部是 `height - padding`，顶部需要减去柱子高度。
4. **没有处理空数据**：`data.isEmpty()` 时没有返回，可能导致除以 0 或数组越界。
5. **完成率计算错误**：应该用"已完成数 / (习惯数 × 7天)"，而不是"已完成数 / 习惯数"。
