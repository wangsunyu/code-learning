# Day 28（周末项目）：带图表和列表的统计页面

## 学习目标

1. 综合运用 Week 4 所学的 UI 知识。
2. 结合 RecyclerView、自定义 View 和动画完成一个统计页面。
3. 完成一个可独立运行的 Android 应用。

## 前置知识

- Day 22 ~ Day 27 的全部内容。

---

## 项目需求

实现一个**月度销售统计 App**，包含以下功能：

1. **数据列表**：使用 RecyclerView 展示每天的销售额（日期 + 金额）。
2. **柱状图**：自定义 View 绘制月度销售额柱状图（7 天或 30 天）。
3. **动画效果**：
   - 柱状图加载时柱子从底部生长动画。
   - 列表项加载时淡入动画。
4. **顶部统计卡片**：显示总销售额和平均销售额。

### 数据

使用静态数据模拟：

```java
List<SalesData> salesData = Arrays.asList(
    new SalesData("1日", 1200),
    new SalesData("2日", 1800),
    new SalesData("3日", 900),
    new SalesData("4日", 2100),
    new SalesData("5日", 1500),
    new SalesData("6日", 2400),
    new SalesData("7日", 1700)
);
```

---

## 页面设计

### 主页面布局

```
+------------------+
| 总销售额: ¥11,600 |
| 平均: ¥1,657     |
+------------------+
|    [柱状图]      |
|    [柱状图]      |
|    [柱状图]      |
+------------------+
| 1日   ¥1,200    |
| 2日   ¥1,800    |
| 3日   ¥900      |
| ...              |
+------------------+
```

---

## 类设计参考

```
MainActivity          → 主页面
SalesBarChartView     → 自定义柱状图 View
SalesAdapter          → RecyclerView Adapter
SalesData             → 数据模型
```

---

## 完整参考实现

参考实现位于 `examples/weekly-demo/` 目录下。

---

## 常见坑点

1. **RecyclerView 和自定义 View 高度冲突**：确保 ScrollView 只包含一个直接子视图（LinearLayout）。
2. **动画没有触发**：自定义 View 的动画需要配合 `invalidate()` 和 `ValueAnimator`。
3. **数据计算错误**：总销售额和平均值的计算要注意精度。
4. **RecyclerView 嵌套在 ScrollView 中**：RecyclerView 自身会处理滚动，不需要再包 ScrollView。
5. **柱子动画卡顿**：避免在 `onDraw` 中创建对象。

---

## 今日作业

见 `exercises.md`。
