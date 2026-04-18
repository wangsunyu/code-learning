# 第十三天作业批改与参考答案

## 评分维度（满分 100）

| 维度 | 权重 | 评分标准 |
|------|------|----------|
| 触摸事件时序图 | 15% | 包含 Activity、ViewGroup、View 的完整调用链；`mFirstTouchTarget` 状态变化标注准确。 |
| 拦截逻辑实验 | 15% | `onInterceptTouchEvent` 判断逻辑正确，`TouchSlop` 和 `VelocityTracker` 使用到位。 |
| 嵌套滑动源码 | 15% | `consumed[]`、`offsetInWindow` 的解释准确；对子视图剩余距离的计算逻辑描述清晰。 |
| 嵌套滑动实战 | 20% | `NestedScrollingParent` 四个方法实现完整；头部折叠/展开与 Fling 的协同正确。 |
| ACTION_CANCEL 分析 | 10% | 能准确指出源码位置并解释合成与发送机制；子视图的处理建议合理。 |
| 设计与场景题 | 25% | ViewPager2 冲突分析深入；多点触控缩放设计合理；BounceScrollView 代码健壮。 |

---

## 逐题讲解

### 第 1 题：触摸事件分发时序图

**参考答案核心链路：**

1. `Activity.dispatchTouchEvent(DOWN)` → `PhoneWindow.superDispatchTouchEvent()` → DecorView 分发
2. `ParentViewGroup.dispatchTouchEvent(DOWN)` → `onInterceptTouchEvent(DOWN)` 返回 `false`
   - `mFirstTouchTarget = null`（初始状态）
3. `ChildView.dispatchTouchEvent(DOWN)` → `onTouchEvent(DOWN)` 返回 `true`
   - `mFirstTouchTarget = ChildView`（记录目标）
4. `ParentViewGroup.dispatchTouchEvent(MOVE)` → `onInterceptTouchEvent(MOVE)` 返回 `true`
   - 向 `ChildView` 发送 `ACTION_CANCEL`
   - `mFirstTouchTarget = null`（清空目标）
5. `ParentViewGroup.dispatchTouchEvent(MOVE)`（重新分发给自己）→ `ParentViewGroup.onTouchEvent(MOVE)`
6. 后续 MOVE / UP 直接交给 `ParentViewGroup.onTouchEvent()`

**核心思路分析：**
- `mFirstTouchTarget` 是事件分发的"状态机"。它为 null 表示没有子视图消费事件，父视图自己处理；非 null 表示事件已交给子视图。
- 父视图在 MOVE 时拦截，是事件分发中最容易出问题的场景，因为子视图可能已经在处理滑动了。

**常见错误：**
- 时序图中遗漏了 `ACTION_CANCEL` 的发送步骤。
- 认为父视图拦截后子视图仍然能收到后续事件，忽略了 `mFirstTouchTarget` 被清空的事实。

---

### 第 2 题：拦截逻辑实验室

**参考答案代码骨架：**

```java
public class HorizontalPager extends ViewGroup {
    private float lastX, lastY;
    private int touchSlop;
    private VelocityTracker velocityTracker;

    public HorizontalPager(Context context, AttributeSet attrs) {
        super(context, attrs);
        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent ev) {
        if (velocityTracker == null) velocityTracker = VelocityTracker.obtain();
        velocityTracker.addMovement(ev);
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                lastX = ev.getX();
                lastY = ev.getY();
                break;
            case MotionEvent.ACTION_MOVE:
                float dx = Math.abs(ev.getX() - lastX);
                float dy = Math.abs(ev.getY() - lastY);
                if (dx > touchSlop || dy > touchSlop) {
                    if (dx > dy) {
                        // 水平滑动，拦截
                        return true;
                    } else {
                        // 垂直滑动，不拦截，但请求子视图不要阻止我们
                        // 实际上应该由子视图（RecyclerView）调用 requestDisallowInterceptTouchEvent
                    }
                }
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (velocityTracker != null) {
                    velocityTracker.recycle();
                    velocityTracker = null;
                }
                break;
        }
        return super.onInterceptTouchEvent(ev);
    }
}
```

**核心思路分析：**
- 水平滑动与垂直滑动的区分应以 `dx > dy` 为准，而不是单独判断 `dx > touchSlop`。
- `RecyclerView` 在检测到垂直滑动时会自动调用 `requestDisallowInterceptTouchEvent(true)`，这是 `RecyclerView` 内部已经实现的逻辑。

**常见错误：**
- 在 `ACTION_DOWN` 时就根据初始位置判断滑动方向，此时手指尚未移动，无法确定方向。
- 没有重置 `VelocityTracker`，导致内存泄漏。

---

### 第 3 题：嵌套滑动源码阅读

**参考答案：**

`consumed[]` 是一个长度为 2 的整型数组，`consumed[0]` 表示父视图在水平方向（X 轴）上消费的滑动距离，`consumed[1]` 表示在垂直方向（Y 轴）上消费的滑动距离。

子视图在调用 `dispatchNestedPreScroll(dx, dy, consumed, ...)` 后，实际应该自己滑动的距离为 `dx - consumed[0]`（水平）和 `dy - consumed[1]`（垂直）。如果父视图消费了全部距离，子视图就不需要滑动；如果父视图没有消费，子视图消费全部距离。

`offsetInWindow` 用于记录父视图消费滑动后，子视图在窗口坐标系中的位置变化。某些父视图在处理滑动时可能会改变子视图的布局位置（如 `CoordinatorLayout` 中的 `AppBarLayout` 折叠时，子视图的位置会向上移动）。子视图可以通过 `offsetInWindow` 来同步调整自己的坐标或滚动状态，避免视觉上的跳跃。

**核心思路分析：**
- `consumed` 是"父视图吃了多少"，`offsetInWindow` 是"父视图移动了多少"。
- 子视图必须根据这两个值来调整自己的滚动计算。

**常见错误：**
- 认为 `consumed` 是子视图消费的距离，实际上恰恰相反。
- 忽略 `offsetInWindow` 的作用，在复杂的 CoordinatorLayout 场景中出现位置不一致的 bug。

---

### 第 4 题：嵌套滑动冲突解决实战

**参考答案代码骨架：**

```java
public class CollapsingHeaderLayout extends LinearLayout implements NestedScrollingParent {
    private int maxHeaderHeight = 400;
    private int minHeaderHeight = 100;
    private int currentHeaderHeight = 400;
    private View header;

    @Override
    public boolean onStartNestedScroll(View child, View target, int nestedScrollAxes) {
        return (nestedScrollAxes & ViewCompat.SCROLL_AXIS_VERTICAL) != 0;
    }

    @Override
    public void onNestedPreScroll(View target, int dx, int dy, int[] consumed) {
        if (dy > 0 && currentHeaderHeight > minHeaderHeight) {
            // 向上滑动，折叠头部
            int consume = Math.min(dy, currentHeaderHeight - minHeaderHeight);
            currentHeaderHeight -= consume;
            consumed[1] = consume;
            updateHeaderHeight();
        } else if (dy < 0 && !target.canScrollVertically(-1)) {
            // 向下滑动且子视图已到顶部，展开头部
            int consume = Math.min(-dy, maxHeaderHeight - currentHeaderHeight);
            currentHeaderHeight += consume;
            consumed[1] = consume;
            updateHeaderHeight();
        }
    }

    @Override
    public void onNestedScroll(View target, int dxConsumed, int dyConsumed,
                               int dxUnconsumed, int dyUnconsumed) {
        // 子视图滑动后还有剩余，可在此继续处理
    }

    @Override
    public boolean onNestedPreFling(View target, float velocityX, float velocityY) {
        if (velocityY < 0 && !target.canScrollVertically(-1)) {
            // 快速下滑且子视图在顶部，展开头部
            animateHeaderTo(maxHeaderHeight);
            return true;
        }
        return false;
    }

    @Override
    public boolean onNestedFling(View target, float velocityX, float velocityY, boolean consumed) {
        if (velocityY > 0 && currentHeaderHeight > minHeaderHeight) {
            // 快速上滑，折叠头部
            animateHeaderTo(minHeaderHeight);
            return true;
        }
        return false;
    }

    private void updateHeaderHeight() {
        ViewGroup.LayoutParams lp = header.getLayoutParams();
        lp.height = currentHeaderHeight;
        header.setLayoutParams(lp);
    }
}
```

**核心思路分析：**
- `onNestedPreScroll` 处理滑动前的距离分配，优先消费折叠/展开的距离。
- `onNestedPreFling` 处理快速下滑到顶部时的头部展开动画。
- `onNestedFling` 处理快速上滑时的头部折叠动画。

**常见错误：**
- 只在 `onNestedScroll()` 中处理头部折叠，导致头部折叠有延迟感（因为子视图先滚动，父视图后折叠）。
- 没有处理 `canScrollVertically(-1)`，导致向下滑动时头部始终展开，即使子视图内部还可以继续向下滚动。

---

### 第 5 题：ACTION_CANCEL 的合成与发送

**参考答案：**

在 `ViewGroup.dispatchTouchEvent()` 中，当父视图决定拦截事件时（`intercepted = true`），会执行以下逻辑（源码简化）：

```java
final boolean cancelChild = resetCancelNextUpFlag(target.child) || intercepted;
if (dispatchTransformedTouchEvent(ev, cancelChild, target.child, target.pointerIdBits)) {
    handled = true;
}
if (cancelChild) {
    // 移除该 touch target
    ...
}
```

`dispatchTransformedTouchEvent()` 方法的第三个参数 `cancelChild` 为 `true` 时，会将当前事件（原本是 ACTION_MOVE）转换为 `ACTION_CANCEL`，然后调用 `child.dispatchTouchEvent(cancelEvent)`。这就是子视图收到 `ACTION_CANCEL` 的来源。

子视图收到 `ACTION_CANCEL` 后应该：
- 重置所有手势状态（如 `mIsDragging = false`、`mActivePointerId = INVALID_POINTER`）。
- 回收 `VelocityTracker`。
- 移除任何延迟任务（如长按检测、点击检测）。
- 恢复 UI 状态（如 `setPressed(false)`）。

**核心思路分析：**
- `ACTION_CANCEL` 不是系统硬件产生的，而是由框架在事件分发逻辑中"合成"的。
- 它的语义是"当前手势被中断了，请清理状态"，与 `ACTION_UP`（手势正常结束）完全不同。

**常见错误：**
- 将 `ACTION_CANCEL` 当作 `ACTION_UP` 处理，触发了不应该发生的点击或滑动完成逻辑。
- 在 `ACTION_CANCEL` 中没有重置状态，导致下一次手势开始时使用了上一次遗留的脏数据。

---

### 第 6 题：ViewPager2 + SwipeRefreshLayout 的冲突

**参考答案：**

`SwipeRefreshLayout` 在 `onInterceptTouchEvent()` 中会检测垂直下拉手势。如果用户的手指移动轨迹稍微偏垂直（即使主要是水平滑动），`SwipeRefreshLayout` 可能会过早地拦截事件，导致 `ViewPager2` 无法收到水平滑动的 MOVE 事件。

`ViewPager2` 内部通过以下机制解决冲突：
1. 在 `onTouchEvent()` 中，一旦检测到水平滑动的距离超过 `TouchSlop`，就调用 `requestDisallowInterceptTouchEvent(true)`，阻止 `SwipeRefreshLayout` 拦截。
2. `ViewPager2` 实现了 `NestedScrollingChild`，在滑动时会先调用 `dispatchNestedPreScroll()`，将垂直分量传递给父视图（`SwipeRefreshLayout` 作为 `NestedScrollingParent` 可以消费垂直分量）。
3. 这样，水平滑动归 `ViewPager2`，垂直下拉归 `SwipeRefreshLayout`，两者通过 disallow intercept 和嵌套滑动协议实现了和平共处。

如果手动实现类似容器，设计策略是：
- 在 `onInterceptTouchEvent()` 的 `ACTION_MOVE` 中，只有当垂直移动明显大于水平移动时（`dy > dx + touchSlop`）才拦截。
- 一旦检测到水平滑动趋势，子容器应立即调用 `requestDisallowInterceptTouchEvent(true)`。
- 同时实现 `NestedScrollingChild`，让父容器有机会在嵌套滑动协议中消费垂直分量。

**常见错误：**
- 在 `ACTION_DOWN` 时就拦截事件，导致子容器完全没有机会处理任何手势。
- 只使用 `requestDisallowInterceptTouchEvent` 而忽略了嵌套滑动协议，导致在复杂嵌套场景（如 CoordinatorLayout）中行为不一致。

---

### 第 7 题：多点触控下的图片缩放

**参考答案：**

**记录第二个手指：**
在 `ACTION_POINTER_DOWN` 中：
```java
mSecondaryPointerId = ev.getPointerId(ev.getActionIndex());
mSecondaryStartX = ev.getX(ev.getActionIndex());
mSecondaryStartY = ev.getY(ev.getActionIndex());
```

**计算缩放因子：**
在 `ACTION_MOVE` 中：
```java
float currentDistance = distance(ev.getX(0), ev.getY(0), ev.getX(1), ev.getY(1));
float initialDistance = distance(mPrimaryStartX, mPrimaryStartY, mSecondaryStartX, mSecondaryStartY);
float scaleFactor = currentDistance / initialDistance;
matrix.setScale(scaleFactor, scaleFactor, focusX, focusY);
```
其中 `focusX`、`focusY` 是两个手指的中心点。

**平滑过渡到单指平移：**
当 `ACTION_POINTER_UP` 发生时：
1. 确定剩余手指的索引（通过 `ev.getPointerId()` 和 `ev.findPointerIndex()`）。
2. 将剩余手指的当前位置设为新的平移起始点。
3. 将当前的 `Matrix` 状态保存下来（如 `matrix.getValues(mMatrixValues)`），后续的单指平移在此基础上累加。
4. 重置 `mSecondaryPointerId` 为 `INVALID_POINTER`，避免后续 MOVE 中仍然尝试读取已抬起的手指。

**常见错误：**
- 在 `ACTION_POINTER_UP` 后没有更新 `mActivePointerId`，导致后续 MOVE 读取到错误的指针索引，图片突然跳变。
- 缩放中心点没有使用双指中心，导致缩放时图片偏离手指中心。

---

### 第 8 题：带边缘回弹效果的自定义滚动容器

**参考答案代码骨架：**

```java
public class BounceScrollView extends ViewGroup {
    private float lastY;
    private int touchSlop;
    private float offsetY = 0f;
    private ValueAnimator bounceAnimator;

    public BounceScrollView(Context context, AttributeSet attrs) {
        super(context, attrs);
        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent ev) {
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                lastY = ev.getY();
                if (bounceAnimator != null) bounceAnimator.cancel();
                break;
            case MotionEvent.ACTION_MOVE:
                float dy = ev.getY() - lastY;
                if (Math.abs(dy) > touchSlop) {
                    return true; // 拦截滚动
                }
                break;
        }
        return super.onInterceptTouchEvent(ev);
    }

    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                lastY = ev.getY();
                break;
            case MotionEvent.ACTION_MOVE:
                float dy = ev.getY() - lastY;
                lastY = ev.getY();
                if ((offsetY > 0 && dy > 0) || (offsetY < getScrollRange() && dy < 0)) {
                    // 在边界内正常滚动
                    offsetY -= dy;
                    offsetY = Math.max(0, Math.min(offsetY, getScrollRange()));
                } else {
                    // 超出边界，阻尼回弹
                    offsetY -= dy * 0.4f;
                }
                requestLayout();
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                startBounceAnimation();
                break;
        }
        return true;
    }

    private int getScrollRange() {
        return Math.max(0, getChildAt(0).getMeasuredHeight() - getHeight());
    }

    private void startBounceAnimation() {
        if (offsetY >= 0 && offsetY <= getScrollRange()) return;
        float target = Math.max(0, Math.min(offsetY, getScrollRange()));
        bounceAnimator = ValueAnimator.ofFloat(offsetY, target);
        bounceAnimator.setDuration(300);
        bounceAnimator.setInterpolator(new DecelerateInterpolator());
        bounceAnimator.addUpdateListener(a -> {
            offsetY = (float) a.getAnimatedValue();
            requestLayout();
        });
        bounceAnimator.start();
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        View child = getChildAt(0);
        if (child != null) {
            child.layout(0, (int) -offsetY, child.getMeasuredWidth(), (int) (-offsetY + child.getMeasuredHeight()));
        }
    }
}
```

**核心思路分析：**
- `onInterceptTouchEvent()` 在检测到有效滑动距离后拦截事件，但 `ACTION_DOWN` 时不拦截，确保内部可点击子视图能正常收到点击事件。
- 超出边界时应用阻尼系数（0.4f），产生"拉不动"的视觉效果。
- 手指抬起后通过 `ValueAnimator` 平滑回弹到合法范围。

**常见错误：**
- 在 `ACTION_DOWN` 时就拦截事件，导致内部按钮无法点击。
- 回弹动画没有限制边界，导致容器无限回弹或停留在非法位置。
- 在 `onTouchEvent()` 中没有返回 `true`，导致拦截后收不到后续事件。
