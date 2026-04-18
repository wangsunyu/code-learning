# Day 25 习题讲解与评分标准

## 评分维度（练习 1：绘制柱状图）

| 维度 | 权重 | 说明 |
|------|------|------|
| 坐标轴 | 25% | X 轴、Y 轴是否正确绘制 |
| 柱子绘制 | 35% | 柱子位置、高度、颜色是否正确 |
| 文字显示 | 25% | 数值和标签是否正确显示 |
| 代码规范 | 15% | Paint 初始化、绘制逻辑 |

---

## BarChartView.java 参考答案

```java
public class BarChartView extends View {
    private Paint barPaint;
    private Paint textPaint;
    private Paint axisPaint;
    private float[] data = {30, 50, 80, 40, 90, 60, 70};
    private String[] labels = {"周一", "周二", "周三", "周四", "周五", "周六", "周日"};
    private int[] colors = {Color.RED, Color.GREEN, Color.BLUE, Color.YELLOW, Color.CYAN, Color.MAGENTA, Color.GRAY};

    public BarChartView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(Color.BLACK);
        textPaint.setTextSize(30f);
        textPaint.setTextAlign(Paint.Align.CENTER);
        axisPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        axisPaint.setColor(Color.GRAY);
        axisPaint.setStrokeWidth(3f);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float padding = 80f;
        float chartWidth = getWidth() - 2 * padding;
        float chartHeight = getHeight() - 2 * padding;
        float bottom = getHeight() - padding;
        float maxData = 100f;
        float barWidth = chartWidth / data.length * 0.6f;
        float gap = chartWidth / data.length * 0.4f;

        // 坐标轴
        canvas.drawLine(padding, padding, padding, bottom, axisPaint);
        canvas.drawLine(padding, bottom, getWidth() - padding, bottom, axisPaint);

        for (int i = 0; i < data.length; i++) {
            float x = padding + gap / 2 + i * (barWidth + gap);
            float barHeight = (data[i] / maxData) * chartHeight;
            float top = bottom - barHeight;

            barPaint.setColor(colors[i]);
            canvas.drawRect(x, top, x + barWidth, bottom, barPaint);

            // 数值
            canvas.drawText(String.valueOf((int) data[i]), x + barWidth / 2, top - 10, textPaint);
            // 标签
            canvas.drawText(labels[i], x + barWidth / 2, bottom + 40, textPaint);
        }
    }
}
```

---

## 常见错误提醒

1. **柱子位置计算错误**：没有考虑 gap 或 barWidth 的比例。
2. **坐标轴绘制反了**：Canvas 的 Y 轴向下，底部 Y 值大，顶部 Y 值小。
3. **文字没有居中**：`Paint.Align.CENTER` 可以让文字以指定点为中心水平对齐。
4. **没有设置 Paint 的抗锯齿**：图形边缘粗糙。
5. **柱子高度超出 View 边界**：应该根据数据最大值和 chartHeight 计算比例。
