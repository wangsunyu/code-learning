# Day 27：事件分发机制基础

## 学习目标

1. 理解 Android 触摸事件的传递流程。
2. 掌握 `dispatchTouchEvent`、`onInterceptTouchEvent`、`onTouchEvent` 的作用。
3. 能解决常见的嵌套滑动冲突。

## 前置知识

- Day 22 ~ Day 26 的内容。

---

## 1. 触摸事件类型

| 事件 | 说明 |
|------|------|
| `ACTION_DOWN` | 手指按下（一个触摸序列的开始） |
| `ACTION_MOVE` | 手指移动 |
| `ACTION_UP` | 手指抬起 |
| `ACTION_CANCEL` | 事件被取消（如被父 View 拦截） |

---

## 2. 事件分发流程

触摸事件从 Activity 开始，逐级向下传递：

```
Activity.dispatchTouchEvent()
    └── ViewGroup.dispatchTouchEvent()
            └── ViewGroup.onInterceptTouchEvent()
                    ├── 返回 true：事件交给自己的 onTouchEvent()
                    └── 返回 false：事件传给子 View
                            └── 子 View.dispatchTouchEvent()
                                    └── 子 View.onTouchEvent()
                                            ├── 返回 true：消费事件
                                            └── 返回 false：事件回传父 View
```

### 三个核心方法

| 方法 | 所在类 | 作用 |
|------|--------|------|
| `dispatchTouchEvent()` | Activity、ViewGroup、View | 分发事件 |
| `onInterceptTouchEvent()` | ViewGroup | 是否拦截事件（View 没有此方法） |
| `onTouchEvent()` | Activity、ViewGroup、View | 处理事件 |

---

## 3. 事件传递规则

### 3.1 ACTION_DOWN 的传递

1. 事件从 Activity → ViewGroup → 子 View。
2. 如果某个 View 的 `onTouchEvent()` 返回 true，事件序列后续事件（MOVE、UP）都会交给它处理。
3. 如果所有 View 都不消费，最终回传给 Activity 的 `onTouchEvent()`。

### 3.2 父 View 拦截

```java
@Override
public boolean onInterceptTouchEvent(MotionEvent ev) {
    // 当用户滑动距离超过阈值时，拦截事件
    if (ev.getAction() == MotionEvent.ACTION_MOVE) {
        if (Math.abs(ev.getX() - startX) > touchSlop) {
            return true;  // 拦截事件
        }
    }
    return super.onInterceptTouchEvent(ev);
}
```

---

## 4. 常见滑动冲突场景

### 4.1 ScrollView + RecyclerView

ScrollView 和 RecyclerView 都能垂直滚动，会导致冲突。

**解决方案**：让 RecyclerView 自己处理滚动，不要让 ScrollView 拦截。

```java
recyclerView.setNestedScrollingEnabled(false);  // 禁用 RecyclerView 的嵌套滚动
```

或者自定义 ScrollView：

```java
public class CustomScrollView extends ScrollView {
    @Override
    public boolean onInterceptTouchEvent(MotionEvent ev) {
        // 不拦截，让子 View 自己处理
        return false;
    }
}
```

### 4.2 ViewPager + RecyclerView

ViewPager 横向滑动，RecyclerView 也可能横向滑动。

**解决方案**：在 RecyclerView 的 `onTouchListener` 中判断滑动方向。

---

## 5. 完整示例：解决嵌套滑动冲突

文件路径：`examples/NestedScrollDemo/`（完整 Android 项目）

```java
public class CustomScrollView extends ScrollView {
    private float startY;

    public CustomScrollView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent ev) {
        switch (ev.getAction()) {
            case MotionEvent.ACTION_DOWN:
                startY = ev.getY();
                break;
            case MotionEvent.ACTION_MOVE:
                float deltaY = ev.getY() - startY;
                // 如果子 View 是 RecyclerView 且还能滚动，不拦截
                View child = getChildAt(0);
                if (child instanceof RecyclerView) {
                    RecyclerView recyclerView = (RecyclerView) child;
                    boolean canScrollVertically = recyclerView.canScrollVertically((int) -deltaY);
                    if (canScrollVertically) {
                        return false;  // 不拦截，让 RecyclerView 处理
                    }
                }
                break;
        }
        return super.onInterceptTouchEvent(ev);
    }
}
```

---

## 6. 常见坑点

1. **没有处理 ACTION_DOWN**：如果父 View 在 DOWN 时拦截，子 View 就收不到整个事件序列。
2. **onTouchEvent 返回 false**：表示不消费事件，事件会回传给父 View。
3. **子 View 的 onTouchListener 和 onClickListener 冲突**：`onTouch` 返回 true 会拦截 `onClick`。
4. **事件序列被中断**：父 View 在 MOVE 时拦截，子 View 会收到 ACTION_CANCEL。
5. **多点触摸没有处理**：如果只需要单点触摸，应在 ACTION_POINTER_DOWN 时忽略额外手指。

---

## 7. 今日作业

见 `exercises.md`。
