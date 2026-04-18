# Day 45 课后练习

## 练习 1：单 Activity 多 Fragment 新闻应用（必做）

创建一个使用 Navigation 组件的底部导航新闻应用。

### 需求

1. 创建 3 个 Fragment：
   - `HomeFragment`：显示"首页"标题和一个按钮"查看详情"
   - `DetailFragment`：显示新闻标题和内容（从 HomeFragment 传参）
   - `ProfileFragment`：显示"我的"标题
2. 使用 Navigation Graph 配置页面跳转关系：
   - HomeFragment → DetailFragment（带参数 `newsId` 和 `newsTitle`）
   - ProfileFragment 独立页面
3. 使用 `BottomNavigationView` 切换 HomeFragment 和 ProfileFragment
4. 在 DetailFragment 中：
   - 显示传入的 `newsId` 和 `newsTitle`
   - 提供返回按钮，点击返回 HomeFragment

### 提示

- BottomNavigationView 的 menu item ID 必须和 nav_graph 中的 fragment ID 一致
- 传参使用 `Bundle`，在 nav_graph 中声明 `<argument>`
- 返回使用 `Navigation.findNavController(v).navigateUp()`

### 验收标准

- [ ] 底部导航能正常切换首页和我的页面
- [ ] 首页点击"查看详情"按钮跳转到详情页
- [ ] 详情页正确显示传入的新闻 ID 和标题
- [ ] 详情页点击返回按钮回到首页
- [ ] 按系统返回键行为符合预期（不直接退出应用）

---

## 练习 2：带返回栈管理的导航（选做）

在上面的项目中，修改导航行为：

1. 从首页跳转到详情页时，配置 `popUpTo` 和 `popUpToInclusive`，使得从详情页返回时直接回到首页（如果首页已在栈中则不再创建新实例）
2. 添加一个 `SettingsFragment`，从 ProfileFragment 可以点击进入设置页

---

## 提交方式

截图运行效果（底部导航切换 + 页面跳转）+ nav_graph.xml + 相关 Fragment 代码发送给我。
