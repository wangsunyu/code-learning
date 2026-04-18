# 第二十八天 课后练习

## 必做任务

### 任务 1：Navigation 组件实现列表 → 详情跳转（90 分钟）
使用 Jetpack Navigation 组件重构新闻客户端的页面跳转逻辑。要求：
- 整个应用只有一个 `MainActivity`，内部通过 `NavHostFragment` 承载所有页面。
- 底部导航栏（`BottomNavigationView`）包含三个 Tab：首页、收藏、设置。
- 首页列表点击某条新闻后，跳转到详情页 `NewsDetailFragment`，并传递 `articleId` 参数。
- 详情页支持 DeepLink：`https://example.com/news/{id}`。当外部浏览器访问该链接时，应直接打开详情页。

### 任务 2：ViewModel + SavedStateHandle 恢复列表状态（60 分钟）
在 `NewsListFragment` 中：
- 使用 `ViewModel` + `StateFlow` 管理新闻列表的加载状态（Loading / Success / Error）。
- 当用户旋转屏幕或进程重建后，列表应恢复到之前的滚动位置（如第一个可见 item 的索引）。
- 使用 `SavedStateHandle` 保存和恢复该滚动位置。

### 任务 3：WorkManager 实现定时同步（60 分钟）
- 实现 `SyncWorker`，每 6 小时从网络同步一次最新新闻数据并写入 Room。
- 实现 `CleanupWorker`，每周清理一次 7 天前的旧新闻数据。
- 使用 `WorkManager.beginWith().then().enqueue()` 将两个 Worker 编排为链式任务（可选：也可以分别独立调度）。
- 在 `SyncWorker` 中记录执行日志（开始时间、结束时间、同步条数）到本地文件或数据库。

### 任务 4：Room Database View 展示收藏摘要（45 分钟）
- 创建 `FavoriteSummary` Database View，只查询 `article` 表中被收藏的条目，字段包含 `id`、`title`、`author`。
- 在 `FavoriteFragment` 中使用 RecyclerView 展示收藏摘要列表。
- 收藏状态变更时，列表应自动更新（通过 Room Flow 观察）。

## 选做任务

### 任务 5：Hilt 依赖注入（60 分钟）
- 使用 Hilt 为 `NewsRepository`、`NewsViewModel`、`SyncWorker` 提供依赖注入。
- `SyncWorker` 需使用 `HiltWorkerFactory`，通过构造函数注入 `NewsRepository`。

### 任务 6：搜索功能（90 分钟）
- 在首页顶部添加 `SearchView`。
- 用户输入关键词后，使用 Kotlin Flow 的 `debounce` 和 `flatMapLatest` 实现实时搜索。
- 搜索结果从 Room 中模糊查询标题和正文，展示在列表中。

### 任务 7：Paging 3 加载分页列表（90 分钟）
- 将首页新闻列表从普通 RecyclerView 改为 Paging 3 架构。
- 使用 `RemoteMediator` 实现网络-本地双数据源分页同步。
- 列表底部展示加载状态（加载中 / 加载失败 / 没有更多数据）。

## 交付物清单
1. 可编译运行的完整项目代码（至少包含必做任务）。
2. 一张架构图（draw.io、ASCII 或手绘拍照均可），标明各层组件和依赖关系。
3. 一份关键类说明文档（`ARCHITECTURE.md`），说明 Repository、ViewModel、Worker 的职责边界。
