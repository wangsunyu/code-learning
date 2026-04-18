# Day 20 课后练习

## 练习 1：底部导航栏 Fragment 切换（必做）

创建一个包含三个 Fragment 的应用，通过底部导航栏切换。

### 需求

1. 创建三个 Fragment：
   - `HomeFragment`：显示 "首页" 和一个列表（用 TextView 模拟列表项）。
   - `DiscoverFragment`：显示 "发现" 和一个搜索框。
   - `ProfileFragment`：显示 "我的" 和个人头像 + 用户名。
2. 在 MainActivity 中使用 `BottomNavigationView` 切换三个 Fragment。
3. 点击底部导航项时，Fragment 平滑切换。

### 验收标准

- [ ] 底部导航栏能正确切换三个 Fragment
- [ ] 每个 Fragment 有自己的布局和内容
- [ ] 切换时没有明显的卡顿

---

## 练习 2：Fragment 数据传递（选做）

在 `HomeFragment` 中添加一个按钮，点击后将一段文字传递给 `ProfileFragment` 并显示。

### 要求

- 通过 Activity 作为中介传递数据。
- ProfileFragment 接收数据后更新界面。

---

## 提交方式

截图运行效果 + MainActivity.java + 三个 Fragment 代码发送给我。
