# 第十三天 课后练习

## 1. 触摸事件分发时序图

阅读 AOSP `ViewGroup.dispatchTouchEvent()` 和 `View.dispatchTouchEvent()`。假设一个 `ACTION_DOWN` 事件最初被分发给子视图，但在 `ACTION_MOVE` 时被父 ViewGroup 拦截。请绘制一张时序图，展示从 `Activity.dispatchTouchEvent()` 到最终 `ViewGroup.onTouchEvent()` 的完整方法调用链，并标注 `mFirstTouchTarget` 在每一步的状态变化（null / 指向子视图 / 被清空）。

## 2. 拦截逻辑实验室

创建一个自定义 ViewGroup（例如一个水平翻页容器 `HorizontalPager`），内部包含一个垂直方向的 `RecyclerView`。实现 `onInterceptTouchEvent()`，要求：
- 当用户进行水平滑动时，翻页容器拦截事件，RecyclerView 停止滚动；
- 当用户进行垂直滑动时，事件正常传递给 RecyclerView；
- 使用 `TouchSlop` 和 `VelocityTracker` 使判断更加鲁棒；
- 在 `RecyclerView` 开始垂直滚动时，调用 `requestDisallowInterceptTouchEvent(true)` 防止父容器误拦截。

## 3. 嵌套滑动源码阅读

打开 AOSP `NestedScrollingChildHelper.java`，阅读 `dispatchNestedPreScroll()` 方法。请用 300 字左右的篇幅，详细解释：
- `consumed[]` 数组的两个元素分别代表什么？
- 父视图在 `onNestedPreScroll()` 中消费了一部分滑动距离后，子视图如何计算自己还需要滑动多少？
- `offsetInWindow` 参数在什么场景下会被使用？它的值对子视图有什么意义？

## 4. 嵌套滑动冲突解决实战

实现一个自定义的 `NestedScrollingParent`（例如一个可折叠的头部容器 `CollapsingHeaderLayout`），内部放置一个 `RecyclerView` 作为 `NestedScrollingChild`。要求：
- 当 RecyclerView 向上滚动时，头部容器逐渐折叠；
- 当 RecyclerView 向下滚动到顶部时，头部容器逐渐展开；
- 当用户在 RecyclerView 顶部快速下滑（Fling）时，头部容器也应跟随展开；
- 请完整实现 `onNestedPreScroll()`、`onNestedScroll()`、`onNestedPreFling()` 和 `onNestedFling()`。

## 5. ACTION_CANCEL 的合成与发送

模拟一个场景：父 ViewGroup 在 `ACTION_MOVE` 时决定拦截事件。请阅读框架源码，解释 `ACTION_CANCEL` 是在 `ViewGroup.dispatchTouchEvent()` 的哪一行代码中被合成的？它是如何被发送给子视图的？子视图收到 `ACTION_CANCEL` 后应该做什么？

## 6. 设计分析题：ViewPager2 + SwipeRefreshLayout 的冲突

在实际项目中，`ViewPager2`（水平滑动）嵌套在 `SwipeRefreshLayout`（垂直下拉刷新）中常常发生冲突。请分析：
- 为什么用户水平滑动时，SwipeRefreshLayout 有时会误拦截事件？
- ViewPager2 内部是如何通过 `requestDisallowInterceptTouchEvent()` 和嵌套滑动协议来解决这一问题的？
- 如果你需要手动实现一个类似 ViewPager2 的容器，你会如何设计其 `onInterceptTouchEvent()` 和嵌套滑动交互，以确保水平和垂直手势互不干扰？

## 7. 场景思考题：多点触控下的图片缩放

你正在开发一个支持双指缩放的图片查看器。请分析：
- 在 `ACTION_POINTER_DOWN` 时，如何记录第二个手指的 ID 和初始位置？
- 在 `ACTION_MOVE` 时，如何根据两个手指当前位置与初始位置的距离比例计算缩放因子？
- 如果用户在缩放过程中抬起了一根手指，如何平滑过渡到单指平移模式，而不是让图片突然跳变？

## 8. 编码题：带边缘回弹效果的自定义滚动容器

编写一个自定义的垂直滚动容器 `BounceScrollView`（继承 `ViewGroup`），要求：
- 支持手指拖拽内容上下滚动；
- 当滚动到边界时，内容继续跟随手指移动，但移动距离按阻尼系数衰减（如 0.4 倍）；
- 手指抬起后，内容通过 `ValueAnimator` 平滑回弹到边界位置；
- 不使用 `Scroller` 或 `OverScroller`，完全基于 `onTouchEvent()` 和 `ValueAnimator` 实现；
- 在 `onInterceptTouchEvent()` 中正确处理与内部可点击子视图的冲突。
