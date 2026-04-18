# Day 24：View 的绘制流程与自定义 View 基础

## 学习目标

1. 理解 View 的测量（Measure）、布局（Layout）、绘制（Draw）流程。
2. 掌握自定义 View 的基本方法。
3. 能完成一个简单的自定义 View。

## 前置知识

- Day 22 ~ Day 23 的内容。

---

## 1. View 的绘制流程

Android 中 View 的绘制分为三个阶段：

### 1.1 Measure（测量）

确定 View 的宽高。系统从根 View 开始，递归测量每个子 View。

```java
@Override
protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
    super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    // widthMeasureSpec 和 heightMeasureSpec 包含了模式和尺寸信息
}
```

### MeasureSpec 模式

| 模式 | 值 | 说明 |
|------|-----|------|
| EXACTLY | 精确值 | 父容器指定了确切大小（如 match_parent 或具体数值） |
| AT_MOST | 最大值 | 父容器指定了最大限制（如 wrap_content） |
| UNSPECIFIED | 无限制 | 父容器不限制大小（如 ScrollView 的子 View） |

### 1.2 Layout（布局）

确定 View 在父容器中的位置。

```java
@Override
protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
    super.onLayout(changed, left, top, right, bottom);
}
```

### 1.3 Draw（绘制）

将 View 绘制到屏幕上。

```java
@Override
protected void onDraw(Canvas canvas) {
    super.onDraw(canvas);
    // 使用 Canvas 绘制内容
}
```

---

## 2. 自定义 View 的基本步骤

### 2.1 继承 View

```java
public class CircleView extends View {

    private Paint paint;
    private int color = Color.RED;
    private float radius = 100f;

    public CircleView(Context context) {
        super(context);
        init();
    }

    public CircleView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(color);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        canvas.drawCircle(cx, cy, radius, paint);
    }
}
```

### 2.2 在 XML 中使用

```xml
<com.example.myapp.CircleView
    android:layout_width="200dp"
    android:layout_height="200dp" />
```

---

## 3. Paint 基础

Paint 是绘制工具，控制颜色、样式、抗锯齿等。

```java
Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);  // 抗锯齿
paint.setColor(Color.RED);           // 颜色
paint.setStyle(Paint.Style.FILL);    // 填充
paint.setStyle(Paint.Style.STROKE);  // 描边
paint.setStrokeWidth(5f);            // 描边宽度
paint.setTextSize(40f);              // 文字大小
```

---

## 4. Canvas 基础绘制

```java
@Override
protected void onDraw(Canvas canvas) {
    // 绘制圆形
    canvas.drawCircle(200, 200, 100, paint);

    // 绘制矩形
    canvas.drawRect(100, 100, 300, 300, paint);

    // 绘制文字
    canvas.drawText("Hello", 100, 100, paint);

    // 绘制点
    canvas.drawPoint(50, 50, paint);

    // 绘制线
    canvas.drawLine(0, 0, 100, 100, paint);
}
```

---

## 5. 完整示例：自定义进度圆环

文件路径：`examples/CircleProgressView.java`

```java
public class CircleProgressView extends View {

    private Paint bgPaint;
    private Paint progressPaint;
    private Paint textPaint;
    private float progress = 0f;  // 0 ~ 100
    private float strokeWidth = 20f;

    public CircleProgressView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        bgPaint.setColor(Color.LTGRAY);
        bgPaint.setStyle(Paint.Style.STROKE);
        bgPaint.setStrokeWidth(strokeWidth);

        progressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        progressPaint.setColor(Color.BLUE);
        progressPaint.setStyle(Paint.Style.STROKE);
        progressPaint.setStrokeWidth(strokeWidth);
        progressPaint.setStrokeCap(Paint.Cap.ROUND);

        textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(Color.BLACK);
        textPaint.setTextSize(60f);
        textPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setProgress(float progress) {
        this.progress = Math.max(0, Math.min(100, progress));
        invalidate();  // 请求重绘
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float radius = Math.min(cx, cy) - strokeWidth;

        // 绘制背景圆环
        canvas.drawCircle(cx, cy, radius, bgPaint);

        // 绘制进度弧
        RectF rectF = new RectF(cx - radius, cy - radius, cx + radius, cy + radius);
        float sweepAngle = 360 * (progress / 100f);
        canvas.drawArc(rectF, -90, sweepAngle, false, progressPaint);

        // 绘制文字
        canvas.drawText((int) progress + "%", cx, cy + 20, textPaint);
    }
}
```

### 使用

```java
CircleProgressView progressView = findViewById(R.id.progress_view);
progressView.setProgress(75f);
```

---

## 6. 常见坑点

1. **没有在构造器中初始化 Paint**：`onDraw` 被频繁调用，Paint 应在初始化时创建。
2. **在 `onDraw` 中创建对象**：会导致大量内存分配和 GC，应在初始化时创建。
3. **忘记调用 `invalidate()`**：数据变化后需要通知 View 重绘。
4. **`wrap_content` 时没有处理 `onMeasure`**：自定义 View 默认可能显示为 0。
5. **没有处理 padding**：自定义 View 应该尊重 XML 中设置的 padding。

---

## 7. 今日作业

见 `exercises.md`。
