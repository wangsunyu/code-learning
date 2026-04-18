# 第七天课后练习

## 练习 1：基础 RecyclerView
实现一个展示联系人列表的 RecyclerView，每个 item 包含头像（ImageView）、姓名（TextView）、电话（TextView）。使用自定义 Adapter 和 ViewHolder。

## 练习 2：点击事件与删除
在练习 1 的基础上：
1. 点击 item 弹出 Toast 显示该联系人的姓名。
2. 长按 item 从列表中删除该联系人，并调用 `notifyItemRemoved(position)`。
3. 观察删除时的默认动画效果。

## 练习 3：多 ViewType
实现一个聊天界面 RecyclerView，支持两种消息类型：
- 发送的消息（右侧气泡，蓝色背景）
- 接收的消息（左侧气泡，灰色背景）
使用 `getItemViewType()` 区分并加载不同的布局。

## 练习 4：网格布局
将练习 1 的列表改为 2 列网格布局（`GridLayoutManager`），每个 item 为正方形，图片占满，姓名显示在图片下方。

## 练习 5：DiffUtil 初体验
将练习 1 的 Adapter 升级为 `ListAdapter`，使用 `DiffUtil.ItemCallback` 实现增量更新。测试：修改列表中某个联系人的电话，观察是否只有该 item 发生刷新动画。
