# Day 24 习题讲解与评分标准

## 评分维度（练习 1：自定义进度圆环）

| 维度 | 权重 | 说明 |
|------|------|------|
| 自定义 View | 35% | 是否正确继承 View 并实现 onDraw |
| 圆环绘制 | 30% | 圆环、进度弧、文字是否正确绘制 |
| 交互功能 | 25% | SeekBar 是否能实时更新进度 |
| 代码规范 | 10% | Paint 初始化、invalidate 使用 |

---

## CircleProgressView.java 参考答案

```java
public class CircleProgressView extends View {

    private Paint bgPaint;
    private Paint progressPaint;
    private Paint textPaint;
    private float progress = 0f;
    private float strokeWidth = 30f;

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
        progressPaint.setColor(Color.parseColor("#2196F3"));
        progressPaint.setStyle(Paint.Style.STROKE);
        progressPaint.setStrokeWidth(strokeWidth);
        progressPaint.setStrokeCap(Paint.Cap.ROUND);

        textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(Color.BLACK);
        textPaint.setTextSize(80f);
        textPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setProgress(float progress) {
        this.progress = Math.max(0, Math.min(100, progress));
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float radius = Math.min(cx, cy) - strokeWidth;

        canvas.drawCircle(cx, cy, radius, bgPaint);

        RectF rectF = new RectF(cx - radius, cy - radius, cx + radius, cy + radius);
        float sweepAngle = 360 * (progress / 100f);
        canvas.drawArc(rectF, -90, sweepAngle, false, progressPaint);

        canvas.drawText((int) progress + "%", cx, cy + 30, textPaint);
    }
}
```

## MainActivity.java 参考答案

```java
public class MainActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        CircleProgressView progressView = findViewById(R.id.progress_view);
        SeekBar seekBar = findViewById(R.id.seek_bar);

        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                progressView.setProgress(progress);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });
    }
}
```

---

## 常见错误提醒

1. **没有在构造器中初始化 Paint**：onDraw 被频繁调用，Paint 应该只创建一次。
2. **忘记调用 invalidate()**：数据变化后 View 不会自动重绘。
3. **文字没有居中**：drawText 的 y 坐标是文字的基线位置，需要微调。
4. **没有处理 padding**：自定义 View 应该考虑 padding 的设置。
5. **strokeWidth 太粗超出边界**：radius 应该减去 strokeWidth 的一半或全部。
