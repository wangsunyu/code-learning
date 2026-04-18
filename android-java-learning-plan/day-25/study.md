# Day 25：Canvas、Paint、Path 基础

## 学习目标

1. 掌握 Canvas 的常用绘制方法。
2. 理解 Path 的使用，能绘制复杂形状。
3. 了解 Matrix 变换的基本概念。

## 前置知识

- Day 24 的内容（自定义 View 基础）。

---

## 1. Canvas 进阶绘制

### 1.1 绘制圆角矩形

```java
RectF rectF = new RectF(50, 50, 300, 200);
canvas.drawRoundRect(rectF, 20, 20, paint);  // xRadius, yRadius
```

### 1.2 绘制椭圆

```java
RectF rectF = new RectF(50, 50, 300, 200);
canvas.drawOval(rectF, paint);
```

### 1.3 绘制弧形

```java
RectF rectF = new RectF(50, 50, 300, 300);
// startAngle: 起始角度, sweepAngle: 扫过角度, useCenter: 是否连接圆心
canvas.drawArc(rectF, 0, 90, true, paint);
```

---

## 2. Path（路径）

Path 可以绘制任意复杂的形状。

### 2.1 基本用法

```java
Path path = new Path();
path.moveTo(100, 100);      // 移动到起点
path.lineTo(200, 100);      // 画直线到 (200, 100)
path.lineTo(150, 200);      // 画直线到 (150, 200)
path.close();               // 闭合路径

canvas.drawPath(path, paint);
```

### 2.2 绘制贝塞尔曲线

```java
Path path = new Path();
path.moveTo(100, 500);
// 二次贝塞尔曲线：控制点 (300, 100)，终点 (500, 500)
path.quadTo(300, 100, 500, 500);
canvas.drawPath(path, paint);
```

### 2.3 绘制圆形路径

```java
Path path = new Path();
path.addCircle(200, 200, 100, Path.Direction.CW);
canvas.drawPath(path, paint);
```

---

## 3. 完整示例：绘制静态折线图

文件路径：`examples/LineChartView.java`

```java
public class LineChartView extends View {

    private Paint linePaint;
    private Paint pointPaint;
    private Paint textPaint;
    private Paint axisPaint;
    private float[] data = {20, 45, 30, 60, 50, 80, 65};

    public LineChartView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        linePaint.setColor(Color.BLUE);
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(4f);

        pointPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        pointPaint.setColor(Color.RED);
        pointPaint.setStyle(Paint.Style.FILL);

        textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(Color.BLACK);
        textPaint.setTextSize(30f);

        axisPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        axisPaint.setColor(Color.GRAY);
        axisPaint.setStrokeWidth(2f);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float padding = 80f;
        float width = getWidth() - 2 * padding;
        float height = getHeight() - 2 * padding;

        // 绘制坐标轴
        canvas.drawLine(padding, padding, padding, getHeight() - padding, axisPaint);
        canvas.drawLine(padding, getHeight() - padding, getWidth() - padding, getHeight() - padding, axisPaint);

        // 绘制折线
        Path path = new Path();
        float maxData = 100f;
        float xStep = width / (data.length - 1);

        for (int i = 0; i < data.length; i++) {
            float x = padding + i * xStep;
            float y = getHeight() - padding - (data[i] / maxData) * height;

            if (i == 0) {
                path.moveTo(x, y);
            } else {
                path.lineTo(x, y);
            }

            // 绘制数据点
            canvas.drawCircle(x, y, 8f, pointPaint);
            // 绘制数值
            canvas.drawText(String.valueOf((int) data[i]), x - 15, y - 15, textPaint);
        }

        canvas.drawPath(path, linePaint);
    }
}
```

---

## 4. Matrix 变换

Matrix 用于对 Canvas 进行平移、旋转、缩放、错切等变换。

```java
// 保存当前状态
canvas.save();

// 平移
canvas.translate(100, 100);

// 旋转（以原点为中心）
canvas.rotate(45);

// 缩放
canvas.scale(2, 2);

// 绘制内容（会在变换后的坐标系中绘制）
canvas.drawRect(0, 0, 100, 100, paint);

// 恢复之前的状态
canvas.restore();
```

---

## 5. 常见坑点

1. **Path 没有 close()**：不闭合的路径填充时可能不会按预期显示。
2. **drawArc 的 useCenter 参数**：true 会连接圆心形成扇形，false 只是弧线。
3. **Matrix 变换后忘记 restore()**：后续的绘制都会受变换影响。
4. **坐标计算错误**：Canvas 的坐标原点在左上角，y 轴向下。
5. **没有设置 Paint 的 ANTI_ALIAS_FLAG**：图形边缘会有锯齿。

---

## 6. 延伸阅读：图片加载与内存管理

学完 Canvas 和自定义绘制后，你可能会遇到一个现实问题：**图片太大，直接加载会崩溃（OOM）**。

这个话题在 **Day 33：Bitmap 加载与内存管理** 中有详细讲解，包括：
- Bitmap 内存占用计算（为什么一张 1920×1080 的图片占 8MB）
- `inSampleSize` 采样率压缩
- Bitmap 复用（`inBitmap`）

**学习建议**：如果你正在做带图片的自定义 View（如相册、画板），可以在学完 Week 4 后提前阅读 Day 33。

---

## 7. 今日作业

见 `exercises.md`。
