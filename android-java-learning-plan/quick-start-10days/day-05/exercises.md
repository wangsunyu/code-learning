# 第五天课后练习

## 练习 1：生命周期日志追踪
创建一个 `LifecycleActivity`，在 7 个生命周期回调中分别打印日志。执行以下操作并记录日志输出顺序：
1. 首次打开 Activity
2. 按 Home 键回到桌面
3. 从最近任务列表切回 Activity
4. 跳转到第二个 Activity
5. 按返回键回到第一个 Activity
6. 按返回键退出应用

## 练习 2：状态保存与恢复
在 Activity 中放置一个 `EditText` 和一个 `TextView`。用户输入内容后旋转屏幕，要求：
1. `EditText` 的内容由系统自动保存（无需代码）。
2. `TextView` 显示的内容（通过代码设置）在旋转后不丢失。分别用 `onSaveInstanceState()` 和 `ViewModel` 两种方式实现。

## 练习 3：Intent 传值
从 `MainActivity` 跳转到 `DetailActivity`，传递一个用户对象（包含 `name` 和 `age`）。要求该对象实现 `Parcelable`，并在 `DetailActivity` 中接收并展示。

## 练习 4：启动模式实验
为 Activity A 设置 `launchMode="singleTop"`，连续调用 `startActivity(new Intent(A.this, A.class))` 三次。观察生命周期回调的输出，解释为什么 `onCreate()` 只调用了一次。

## 练习 5：组件选型
你的 App 需要实现以下功能，请为每个功能选择最合适的组件（Activity/Service/BroadcastReceiver/ContentProvider），并说明理由：
1. 播放背景音乐（即使用户退出了 App）
2. 监听系统网络状态变化并提示用户
3. 展示一个商品详情页
4. 将应用内的笔记数据共享给其他应用
