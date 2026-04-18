# Day 27 习题讲解与评分标准

## 评分维度（练习 1：触摸事件日志）

| 维度 | 权重 | 说明 |
|------|------|------|
| 日志完整性 | 40% | 是否在所有相关方法中添加了日志 |
| 事件顺序 | 30% | 是否能正确解释事件传递顺序 |
| 拦截实验 | 20% | 拦截后是否能正确描述现象 |
| 代码规范 | 10% | 日志格式、命名 |

---

## CustomLayout.java 参考答案

```java
public class CustomLayout extends FrameLayout {
    private static final String TAG = "TouchEvent";

    public CustomLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        Log.d(TAG, "CustomLayout dispatchTouchEvent: " + actionToString(ev.getAction()));
        return super.dispatchTouchEvent(ev);
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent ev) {
        Log.d(TAG, "CustomLayout onInterceptTouchEvent: " + actionToString(ev.getAction()));
        return super.onInterceptTouchEvent(ev);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        Log.d(TAG, "CustomLayout onTouchEvent: " + actionToString(event.getAction()));
        return super.onTouchEvent(event);
    }

    private String actionToString(int action) {
        switch (action) {
            case MotionEvent.ACTION_DOWN: return "DOWN";
            case MotionEvent.ACTION_MOVE: return "MOVE";
            case MotionEvent.ACTION_UP: return "UP";
            case MotionEvent.ACTION_CANCEL: return "CANCEL";
            default: return "UNKNOWN";
        }
    }
}
```

---

## 常见错误提醒

1. **只重写了部分方法**：需要同时重写 dispatchTouchEvent、onInterceptTouchEvent、onTouchEvent 才能看到完整流程。
2. **日志中没有包含事件类型**：不清楚具体是哪个事件触发了方法调用。
3. **onInterceptTouchEvent 返回 true 后没有处理 onTouchEvent**：拦截后需要消费事件，否则会无限循环传递。
4. **混淆了 ViewGroup 和 View 的事件方法**：View 没有 onInterceptTouchEvent。
5. **没有调用 super 方法**：破坏了正常的事件传递链。
