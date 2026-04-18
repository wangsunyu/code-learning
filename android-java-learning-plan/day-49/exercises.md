# Day 49（周末项目）课后练习

## 练习：Jetpack 新闻阅读 App v2（必做）

使用 MVVM + ViewModel + LiveData + Room + Repository + Navigation 重构新闻阅读应用。

### 需求

1. **首页新闻列表**
   - 从网络 API 获取新闻列表（可用模拟数据）
   - 用 RecyclerView 展示（标题 + 图片 + 摘要）
   - 点击进入详情页
   - 下拉刷新功能

2. **新闻详情页**
   - 展示完整新闻内容
   - 提供"收藏"按钮
   - 用 Navigation 从首页跳转，带参数 `newsId`

3. **收藏功能**
   - 详情页点击收藏/取消收藏
   - 收藏状态保存到 Room 数据库
   - 新闻实体添加 `isFavorite` 字段

4. **"我的收藏"页面**
   - 展示所有收藏的新闻
   - 点击可进入详情页
   - 空状态时显示提示文字

5. **底部导航**
   - 首页 / 我的收藏 / 个人中心 三个 Tab
   - 用 BottomNavigationView + Navigation 实现
   - Menu item ID 和 nav_graph fragment ID 对应

6. **离线缓存**
   - 首页数据缓存到 Room
   - 无网络时显示缓存数据（网络请求失败时仍然显示缓存）

7. **架构要求**
   - 必须使用 Repository 模式
   - 必须使用 ViewModel + LiveData
   - 必须使用 Navigation 组件
   - 数据库操作必须在子线程

### 提示

- 可用模拟 API 返回假数据，无需真实服务器
- Repository 中判断网络状态，决定从网络还是数据库获取数据
- ViewModel 通过 AndroidViewModel 获取 Application Context
- 图片加载使用 Glide

### 验收标准

- [ ] 首页显示新闻列表，包含图片
- [ ] 点击新闻进入详情页，显示完整内容
- [ ] 详情页可以收藏/取消收藏
- [ ] 底部导航切换到"我的收藏"显示已收藏的新闻
- [ ] 无网络时显示缓存数据（可关闭WiFi测试）
- [ ] 旋转屏幕数据不丢失
- [ ] 代码结构清晰：Entity → DAO → Database → Repository → ViewModel → UI

---

## 提交方式

截图运行效果（首页/详情页/收藏页/离线状态）+ 项目核心代码（Repository、ViewModel、nav_graph）发送给我。
