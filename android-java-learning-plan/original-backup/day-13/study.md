# 第十三天：事件分发机制源码全解析（Activity.dispatchTouchEvent → View.onTouchEvent），嵌套滑动冲突处理

## 学习目标

- 深入阅读 Android 框架源码，完整理解触摸事件从系统 InputDispatcher 到 Activity、ViewGroup、View 的传递链路。
- 精准掌握 `dispatchTouchEvent()`、`onInterceptTouchEvent()`、`onTouchEvent()` 三者的交互关系与返回值语义。
- 理解嵌套滑动（Nested Scrolling）的协作机制，能够独立实现 `NestedScrollingParent` 与 `NestedScrollingChild`。
- 具备分析和解决复杂嵌套容器之间滑动冲突的能力。

## 核心概念

### 一、触摸事件的产生与系统投递

当用户触摸屏幕时，硬件产生中断，Linux 内核的输入子系统读取原始触摸数据，经过 `EventHub` 和 `InputReader` 解析后，生成标准的 `MotionEvent`。`InputDispatcher` 负责将这些事件分发给目标窗口。

`InputDispatcher` 维护了一个窗口焦点栈，前台 Activity 的窗口位于栈顶。它会通过 Socket 将事件发送给应用进程的 `NativeInputEventReceiver`。应用进程的主线程 Looper 监听到该 Socket 的可读事件后，将其封装为 `NativeMessage`，投递到 Java 层的 `ViewRootImpl.WindowInputEventReceiver.onInputEvent()`。

`ViewRootImpl` 是触摸事件进入应用视图层的第一站。它调用 `mView.dispatchPointerEvent()`，而 `mView` 就是 DecorView。从此，事件开始了在视图树中的下行传递。

### 二、Activity.dispatchTouchEvent()：应用层的入口

`Activity.dispatchTouchEvent()` 是触摸事件进入应用业务代码的第一个方法。它的默认实现是：

1. 先调用 `getWindow().superDispatchTouchEvent(ev)`，将事件传递给 PhoneWindow，进而传递给 DecorView，开始视图树的分发。
2. 如果视图树中没有任何视图消费该事件（即所有 `dispatchTouchEvent()` 都返回 `false`），则事件回传到 Activity，Activity 调用自己的 `onTouchEvent()` 进行处理。

这意味着：如果所有子视图都不处理触摸事件，Activity 的 `onTouchEvent()` 会成为最后的兜底处理者。

### 三、ViewGroup.dispatchTouchEvent()：事件分发的核心决策

`ViewGroup.dispatchTouchEvent()` 是整个事件分发机制中最复杂、最重要的方法。它负责决定事件是继续向下传递给子视图，还是被当前 ViewGroup 拦截并自行处理。

**关键逻辑（简化版）：**

1. **ACTION_DOWN 时重置状态**：清除 `mFirstTouchTarget`，重置 `mGroupFlags` 中的 disallow intercept 标志。
2. **检查是否需要拦截**：调用 `onInterceptTouchEvent()`。如果返回 `true`，则事件不再传递给子视图，而是直接交给当前 ViewGroup 的 `onTouchEvent()`。
3. **如果不拦截，寻找目标子视图**：遍历子视图（从后往前，即 z-index 从高到低），检查触摸点是否落在子视图区域内。如果找到合适的子视图，调用 `child.dispatchTouchEvent()`。
4. **如果子视图消费了事件**：将子视图记录为 `mFirstTouchTarget`。
5. **后续事件（ACTION_MOVE / ACTION_UP）**：如果 `mFirstTouchTarget` 不为空，且当前 ViewGroup 没有拦截，事件继续传递给该子视图；如果当前 ViewGroup 在 ACTION_MOVE 时决定拦截（`onInterceptTouchEvent()` 返回 `true`），则向子视图发送一个 `ACTION_CANCEL`，然后清空 `mFirstTouchTarget`，后续事件由当前 ViewGroup 自己处理。

**mFirstTouchTarget 的作用**：它是一个链表节点，记录了当前手势的目标子视图。一旦在 ACTION_DOWN 时确定了目标，后续同一手势序列的事件都会优先发给该目标，除非父视图中途拦截。

### 四、View.dispatchTouchEvent()：事件处理的终点

`View.dispatchTouchEvent()` 的逻辑相对简单：

1. 如果设置了 `OnTouchListener`，先调用 `listener.onTouch(this, event)`。如果 listener 返回 `true`，则事件被消费，`onTouchEvent()` 不会被执行。
2. 如果没有 TouchListener 或 listener 返回 `false`，则调用 `View.onTouchEvent()`。
3. `onTouchEvent()` 的默认实现处理了点击、长按、触摸反馈等逻辑。如果在 ACTION_DOWN 时返回 `true`，表示该视图愿意处理后续事件；如果返回 `false`，则事件会回传给父视图。

**重要规则**：一个视图只有在 ACTION_DOWN 时返回 `true`，才能收到同一手势序列的后续 ACTION_MOVE 和 ACTION_UP 事件。如果在 ACTION_DOWN 时返回 `false`，框架会认为该视图不感兴趣，后续事件不会再发给它。

### 五、onInterceptTouchEvent() 的拦截语义

`onInterceptTouchEvent()` 只在 `ViewGroup` 中存在。它的返回值决定了当前 ViewGroup 是否"窃取"事件流：

- 返回 `false`（默认）：不拦截，事件继续向下传递给子视图。
- 返回 `true`：拦截事件。对于当前事件，如果它原本是 ACTION_DOWN，则直接交给自己的 `onTouchEvent()`；如果它是在事件流已经发给子视图之后（如 ACTION_MOVE）才拦截的，则子视图会先收到一个 `ACTION_CANCEL`，然后 `mFirstTouchTarget` 被清空，后续事件由当前 ViewGroup 自己处理。

**关键细节**：一旦某个 ViewGroup 在事件流中拦截了事件（如在 ACTION_MOVE 时返回 `true`），该手势序列的剩余事件（包括当前的 ACTION_MOVE 和后续的 ACTION_UP）都不会再调用该 ViewGroup 的 `onInterceptTouchEvent()`，而是直接交给它的 `onTouchEvent()`。

### 六、嵌套滑动（Nested Scrolling）机制

嵌套滑动是 Android 5.0 引入的一套标准协议，用于解决可滚动容器之间的协作问题（如 `CoordinatorLayout` + `RecyclerView`、`NestedScrollView` + `RecyclerView`）。

核心接口：
- `NestedScrollingChild` / `NestedScrollingChild2` / `NestedScrollingChild3`：由子视图实现，表示它能够将未消费的滑动距离传递给父视图。
- `NestedScrollingParent` / `NestedScrollingParent2` / `NestedScrollingParent3`：由父视图实现，表示它能够接收并消费子视图传递过来的滑动距离。

辅助类：
- `NestedScrollingChildHelper`：封装了嵌套滑动的分发逻辑，子视图通过它向父视图发送滑动偏移。
- `NestedScrollingParentHelper`：辅助父视图管理嵌套滑动状态。

**滑动传递流程（以垂直滑动为例）：**

1. 子视图在 `ACTION_DOWN` 时调用 `startNestedScroll(ViewCompat.SCROLL_AXIS_VERTICAL)`，通知父视图嵌套滑动开始。
2. 在 `ACTION_MOVE` 时，子视图先计算滑动距离 `dy`。
3. 调用 `dispatchNestedPreScroll(0, dy, consumed, offsetInWindow)`，将 `dy` 传递给父视图。父视图在 `onNestedPreScroll()` 中可以选择消费一部分或全部 `dy`，消费掉的距离通过 `consumed` 数组返回。
4. 子视图消费剩余的距离 `dy - consumed[1]`。
5. 如果子视图消费后还有剩余距离（如到达边界），调用 `dispatchNestedScroll(0, consumed[1], 0, remaining, offsetInWindow)`，将剩余距离再次传递给父视图。父视图在 `onNestedScroll()` 中可以继续消费。
6. 在 `ACTION_UP` 或 `ACTION_CANCEL` 时，调用 `stopNestedScroll()` 结束嵌套滑动。

对于 Fling（快速滑动）也有类似的 `dispatchNestedPreFling()` / `dispatchNestedFling()` / `onNestedPreFling()` / `onNestedFling()` 协议。

### 七、TouchSlop 与 VelocityTracker

`TouchSlop` 是系统定义的最小滑动距离阈值。只有当手指移动的距离超过 `TouchSlop` 时，才被认为是有效的滑动操作。这个值可以通过 `ViewConfiguration.get(context).getScaledTouchSlop()` 获取。

`VelocityTracker` 用于追踪触摸事件的速度，常用于实现 Fling 效果。它通过记录连续多个 `MotionEvent` 的坐标和时间戳，计算出水平和垂直方向的速度。使用完毕后必须调用 `recycle()` 释放资源，否则会造成内存泄漏。

## 源码分析

### 一、ViewGroup.dispatchTouchEvent() 逐行解读

```java
@Override
public boolean dispatchTouchEvent(MotionEvent ev) {
    boolean handled = false;
    // 1. 安全检查：如果窗口被遮挡，可能丢弃事件
    if (onFilterTouchEventForSecurity(ev)) {
        final int action = ev.getAction();
        final int actionMasked = action & MotionEvent.ACTION_MASK;

        // 2. ACTION_DOWN 时重置所有触摸状态
        if (actionMasked == MotionEvent.ACTION_DOWN) {
            cancelAndClearTouchTargets(ev);
            resetTouchState();
        }

        // 3. 检查是否拦截
        final boolean intercepted;
        if (actionMasked == MotionEvent.ACTION_DOWN || mFirstTouchTarget != null) {
            final boolean disallowIntercept = (mGroupFlags & FLAG_DISALLOW_INTERCEPT) != 0;
            if (!disallowIntercept) {
                intercepted = onInterceptTouchEvent(ev);
                ev.setAction(action); // restore action in case it was changed
            } else {
                intercepted = false;
            }
        } else {
            // 没有目标子视图且不是 DOWN，直接拦截
            intercepted = true;
        }

        // 4. 如果不拦截，寻找子视图并分发
        if (!canceled && !intercepted) {
            if (actionMasked == MotionEvent.ACTION_DOWN) {
                final int childrenCount = mChildrenCount;
                if (childrenCount != 0) {
                    // 从后往前遍历子视图（z-index 从高到低）
                    for (int i = childrenCount - 1; i >= 0; i--) {
                        final int childIndex = getAndVerifyPreorderedIndex(childrenCount, i, customOrder);
                        final View child = getAndVerifyPreorderedView(preorderedList, children, childIndex);
                        // 检查触摸点是否在子视图可点击区域内
                        if (!canViewReceivePointerEvents(child) || !isTransformedTouchPointInView(x, y, child, null)) {
                            continue;
                        }
                        // 找到目标子视图，调用 dispatchTransformedTouchEvent
                        if (dispatchTransformedTouchEvent(ev, false, child, idBitsToAssign)) {
                            // 子视图消费了事件，记录为 mFirstTouchTarget
                            newTouchTarget = addTouchTarget(child, idBitsToAssign);
                            alreadyDispatchedToNewTouchTarget = true;
                            break;
                        }
                    }
                }
            }
        }

        // 5. 如果没有目标子视图，或已拦截，则自己处理
        if (mFirstTouchTarget == null) {
            handled = dispatchTransformedTouchEvent(ev, canceled, null, TouchTarget.ALL_POINTER_IDS);
        } else {
            // 6. 向已有的目标子视图分发后续事件
            TouchTarget predecessor = null;
            TouchTarget target = mFirstTouchTarget;
            while (target != null) {
                final TouchTarget next = target.next;
                if (alreadyDispatchedToNewTouchTarget && target == newTouchTarget) {
                    handled = true;
                } else {
                    final boolean cancelChild = resetCancelNextUpFlag(target.child) || intercepted;
                    if (dispatchTransformedTouchEvent(ev, cancelChild, target.child, target.pointerIdBits)) {
                        handled = true;
                    }
                    if (cancelChild) {
                        // 父视图拦截了，移除该目标
                        if (predecessor == null) {
                            mFirstTouchTarget = next;
                        } else {
                            predecessor.next = next;
                        }
                        target.recycle();
                        target = next;
                        continue;
                    }
                }
                predecessor = target;
                target = next;
            }
        }
    }
    return handled;
}
```

这段代码展示了事件分发的核心逻辑：拦截判断、子视图查找、目标记录、后续事件分发、以及 ACTION_CANCEL 的合成与发送。

### 二、View.dispatchTouchEvent() 的 Listener 优先机制

```java
public boolean dispatchTouchEvent(MotionEvent event) {
    boolean result = false;
    // 1. 如果设置了 OnTouchListener，先调用它
    if (mOnTouchListener != null && (mViewFlags & ENABLED_MASK) == ENABLED &&
            mOnTouchListener.onTouch(this, event)) {
        result = true;
    }
    // 2. 如果 Listener 没有消费，再调用 onTouchEvent
    if (!result && onTouchEvent(event)) {
        result = true;
    }
    return result;
}
```

这个顺序非常重要：`OnTouchListener` 的优先级高于 `onTouchEvent()`。这也是为什么通过 `setOnTouchListener()` 可以拦截 View 自身的点击逻辑。

### 三、View.onTouchEvent() 的点击与长按逻辑

```java
public boolean onTouchEvent(MotionEvent event) {
    final boolean clickable = ((viewFlags & CLICKABLE) == CLICKABLE
            || (viewFlags & LONG_CLICKABLE) == LONG_CLICKABLE)
            || (viewFlags & CONTEXT_CLICKABLE) == CONTEXT_CLICKABLE;

    if (clickable) {
        switch (action) {
            case MotionEvent.ACTION_UP:
                // 1. 移除长按检测
                removeLongPressCallback();
                // 2. 如果处于按下状态，触发 performClick()
                if ((mPrivateFlags & PFLAG_PRESSED) != 0) {
                    setPressed(false);
                    if (!mHasPerformedLongPress && !mIgnoreNextUpEvent) {
                        performClickInternal();
                    }
                }
                break;
            case MotionEvent.ACTION_DOWN:
                // 1. 设置按下状态
                setPressed(true);
                // 2. 启动长按检测
                checkForLongClick(...);
                break;
            case MotionEvent.ACTION_CANCEL:
                setPressed(false);
                removeTapCallback();
                removeLongPressCallback();
                break;
            case MotionEvent.ACTION_MOVE:
                // 检查手指是否移出了视图边界
                if (!pointInView(x, y, mTouchSlop)) {
                    removeLongPressCallback();
                    setPressed(false);
                }
                break;
        }
        return true;
    }
    return false;
}
```

`onTouchEvent()` 的默认实现已经处理了点击、长按、按下状态等完整逻辑。如果自定义 View 覆写了 `onTouchEvent()` 并返回 `true`，但忘记了处理点击逻辑，用户会发现 View 无法响应点击事件。

### 四、NestedScrollingChildHelper 的滑动分发

```java
public boolean dispatchNestedPreScroll(int dx, int dy, int[] consumed, int[] offsetInWindow) {
    if (isNestedScrollingEnabled() && mNestedScrollingParent != null) {
        if (dx != 0 || dy != 0) {
            if (offsetInWindow != null) {
                mView.getLocationInWindow(offsetInWindow);
            }
            // 调用父视图的 onNestedPreScroll
            ViewParentCompat.onNestedPreScroll(mNestedScrollingParent, mView, dx, dy, consumed);
            if (offsetInWindow != null) {
                mView.getLocationInWindow(offsetInWindow);
                offsetInWindow[0] -= offsetInWindow[0];
                offsetInWindow[1] -= offsetInWindow[1];
            }
            return consumed[0] != 0 || consumed[1] != 0;
        }
    }
    return false;
}
```

`consumed` 数组的长度为 2，`consumed[0]` 表示父视图在水平方向上消费的距离，`consumed[1]` 表示在垂直方向上消费的距离。子视图根据这个数组计算自己实际需要滑动的距离。

## 最佳实践

1. **在 ACTION_DOWN 时确定手势意图**：如果自定义 View 或 ViewGroup 打算处理某个手势，必须在 ACTION_DOWN 时返回 `true`，否则将失去整个手势序列的控制权。
2. **在 ACTION_CANCEL 中重置所有手势状态**：包括 `mActivePointerId`、`mLastX`、`mLastY`、`VelocityTracker`、按下状态等。ACTION_CANCEL 可能在父视图拦截、系统弹窗、电话呼入等场景下触发。
3. **子视图使用 requestDisallowInterceptTouchEvent(true) 阻止父视图拦截**：当子视图检测到有效的水平滑动时，可以调用该方法通知父视图不要拦截。但必须在手势结束时（ACTION_UP / ACTION_CANCEL）调用 `requestDisallowInterceptTouchEvent(false)` 恢复默认行为。
4. **优先使用系统提供的嵌套滑动容器**：如 `NestedScrollView`、`CoordinatorLayout`、`ViewPager2`，它们已经完整实现了嵌套滑动协议。只有在需要深度定制时才手动实现 `NestedScrollingParent`。
5. **VelocityTracker 必须配对使用 recycle()**：在 ACTION_UP 或 ACTION_CANCEL 中调用 `mVelocityTracker.recycle()` 并置空引用，否则会造成内存泄漏。
6. **TouchSlop 是区分点击与滑动的关键阈值**：在自定义滑动容器中，不要对任何微小的移动都做出响应，应使用 `TouchSlop` 过滤掉误触。
7. **Log 调试时移除日志**：在事件分发链路中打印日志是常见的调试手段，但 `MotionEvent` 的触发频率很高（尤其是 ACTION_MOVE），发布前必须移除这些日志，避免性能损耗。
8. **嵌套滑动父视图应同时实现 onNestedPreFling 和 onNestedFling**：如果只实现了 `onNestedScroll()` 而没有处理 Fling，用户快速滑动时父视图（如折叠头部）将无法跟随子视图的惯性滚动。

## 常见坑点

1. **在非 ViewGroup 上调用 requestDisallowInterceptTouchEvent() 无效**：该方法会沿着父视图链向上传播，但如果某个父视图不是 `ViewGroup`（理论上不可能，但自定义窗口结构时需注意），调用会静默失败。
2. **onInterceptTouchEvent() 拦截后不会再次收到 ACTION_DOWN**：当 ViewGroup 在 ACTION_MOVE 时拦截事件，框架会向子视图发送 ACTION_CANCEL，然后将同一个 ACTION_MOVE 事件重新作为 ACTION_DOWN 分发给该 ViewGroup 的 `onTouchEvent()`（注意：不是再次调用 `onInterceptTouchEvent()`）。
3. **VelocityTracker 未 recycle 导致内存泄漏**：`VelocityTracker` 内部持有 native 资源，如果不释放，会导致 OOM 或应用崩溃。
4. **NestedScrollingParent 默认不接收 Fling 事件**：很多开发者实现了 `onNestedScroll()` 后发现 Fling 时父视图没有响应，这是因为没有实现 `onNestedPreFling()` 和 `onNestedFling()`。
5. **ACTION_DOWN 返回 false 后收不到后续事件**：这是框架的设计规则，但很多初学者不理解，导致在 ACTION_DOWN 中不做任何处理，然后奇怪为什么收不到 MOVE 和 UP。
6. **子视图设置 clickable="false" 后 onTouchEvent 返回 false**：如果一个 View 的 `clickable` 和 `longClickable` 都为 false，且没有设置 TouchListener，它的 `onTouchEvent()` 会返回 `false`，这意味着父视图可以接管事件。
7. **多点触控处理不当导致指针混乱**：在 `ACTION_POINTER_DOWN`、`ACTION_POINTER_UP`、`ACTION_MOVE` 中，必须使用 `MotionEvent.getPointerId()` 和 `MotionEvent.findPointerIndex()` 追踪正确的指针，否则在多点触控时会出现坐标跳跃。
8. **RecyclerView 的 ItemTouchHelper 与父视图滑动冲突**：当 `RecyclerView` 内部有侧滑删除（`ItemTouchHelper`）且外部有 `ViewPager` 时，容易出现水平滑动冲突。需要在 `ItemTouchHelper` 的回调中合理控制 `requestDisallowInterceptTouchEvent()`。

## 知识延伸

- **GestureDetector 与 ScaleGestureDetector**：`GestureDetector` 封装了单击、双击、长按、滑动、Fling 等常见手势的检测逻辑；`ScaleGestureDetector` 专门用于检测双指缩放。它们是自定义 View 处理复杂手势的利器。
- **EdgeEffect 与 Overscroll**：Android 提供了 `EdgeEffect` 类来实现滚动到边界时的发光效果（Glow）和拉伸效果（Stretch，Android 12+）。自定义滚动容器可以通过 `EdgeEffect` 实现与系统一致的 overscroll 视觉反馈。
- **PointerIcon 与鼠标/触控板支持**：Android 支持外接鼠标和触控板。`PointerIcon` 允许自定义鼠标悬停时的光标样式，这在平板和桌面模式（如 Android 13+ 的桌面窗口模式）中越来越重要。
- **Predictive Back Gesture（Android 13+）**：Android 13 引入了预测性返回手势，系统会在用户开始侧滑返回时向应用发送 `OnBackInvokedDispatcher` 回调。这与传统的触摸事件分发是独立的，但会影响应用的手势冲突设计。
- **Jetpack Compose 的 PointerInput**：Compose 使用 `Modifier.pointerInput()` 处理触摸输入，其底层仍然基于 Android 的 `MotionEvent` 和 `Choreographer`。掌握 View 系统的事件分发有助于理解 Compose 的 `detectTapGestures`、`detectDragGestures` 等 API。
