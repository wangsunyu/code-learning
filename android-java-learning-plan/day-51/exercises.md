# Day 51（项目实战 Day 2）课后练习

## 练习：完成 Repository、ViewModel 和主界面框架（必做）

为习惯追踪 App 搭建数据层和 UI 框架。

### 需求

1. 创建 `HabitRepository`：
   - 封装 DAO 的所有操作
   - 增删改放在子线程执行
   - 提供 `toggleRecord(int habitId, long date)` 方法：如果当天没有记录则创建（completed=true），如果有则取反
2. 创建 `HabitViewModel`（继承 AndroidViewModel）：
   - 持有 Repository
   - 对外暴露 `LiveData<List<Habit>>`
   - 提供插入习惯、删除习惯、切换今日打卡状态的方法
3. 创建 `MainActivity` + 底部导航：
   - 使用 FragmentContainerView + NavHostFragment
   - 底部导航包含：习惯列表、统计、设置 三个 Tab
   - 创建对应的空 Fragment（HabitListFragment、StatsFragment、SettingsFragment）
4. 创建 `nav_graph.xml` 配置三个 fragment

### 提示

- Repository 的 `toggleRecord` 需要在子线程查询当前记录状态，再决定是插入还是更新
- ViewModel 通过 `ViewModelProvider` + `AndroidViewModelFactory` 获取
- BottomNavigationView 的 menu item ID 必须和 nav_graph 的 fragment ID 一致

### 验收标准

- [ ] Repository 封装完整，子线程处理正确
- [ ] ViewModel 能正确获取和暴露 LiveData
- [ ] 底部导航能正常切换三个 Tab
- [ ] 切换 Tab 时不会重建 Fragment（使用 Navigation 默认行为）

---

## 提交方式

截图运行效果（底部导航切换）+ Repository + ViewModel + MainActivity 代码发送给我。
