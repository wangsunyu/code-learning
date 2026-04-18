# Day 27 课后练习

## 练习 1：触摸事件日志（必做）

创建一个自定义 ViewGroup，打印触摸事件的分发流程。

### 需求

1. 创建 `CustomLayout extends FrameLayout`。
2. 重写 `dispatchTouchEvent`、`onInterceptTouchEvent`、`onTouchEvent`，在每个方法中打印日志（包含事件类型）。
3. 在 CustomLayout 中添加一个 Button。
4. 运行程序，点击 Button，观察 Logcat 中事件传递的顺序。

### 问题

1. 点击 Button 时，事件是如何从 CustomLayout 传递到 Button 的？
2. 在 CustomLayout 的 `onInterceptTouchEvent` 中返回 true，会发生什么？

---

## 练习 2：解决 ScrollView + RecyclerView 冲突（选做）

创建一个包含 ScrollView 和 RecyclerView 的界面，解决它们的滑动冲突。

### 要求

- ScrollView 内包含一个 RecyclerView。
- 两者都能正常滚动，不互相拦截。

---

## 提交方式

Logcat 截图（显示事件传递日志）+ CustomLayout.java 代码发送给我。
