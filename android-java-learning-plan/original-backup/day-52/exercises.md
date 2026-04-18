# 第五十二天 课后练习

## 练习 1：源码阅读题 — Paging 3 的加载调度

阅读 `androidx.paging.PageFetcher` 与 `RemoteMediator` 源码，回答以下问题：
1. `RemoteMediator.load()` 中的 `LoadType.REFRESH` 与 `LoadType.APPEND` 分别在什么场景下触发？`LoadType.PREPEND` 对于时间线类 Feed 通常如何处理？
2. `PagingSource` 的 `invalidate()` 是如何通知 `PageFetcher` 重新加载的？请描述从 Room 数据变更到 UI 刷新的完整观察者链。
3. 为什么 `RemoteMediator` 的 `load()` 返回 `MediatorResult` 而不是直接修改 `PagingData`？这种设计在架构上有什么优势？

---

## 练习 2：编码题 — Feed 列表与分页适配器

实现以下组件（Java）：
1. `FeedRemoteMediator`：继承 `RemoteMediator<Integer, FeedItemEntity>`。
   - `REFRESH` 时调用 `ApiService.getFeed(null, category)`，成功后清空本地 `feed_item` 表并写入新数据。
   - `APPEND` 时从 `PagingState` 中获取最后一页的 `nextCursor`，调用 `ApiService.getFeed(cursor, category)`，成功后追加写入本地。
   - 返回 `MediatorResult.Success(endOfPaginationReached = !response.hasMore)`。
2. `FeedAdapter`：继承 `PagingDataAdapter<FeedItemEntity, FeedAdapter.ViewHolder>`。
   - 使用 Glide 加载封面图。
   - 点击 item 通过 `AppNavigator` 跳转详情页。
   - 处理占位符开启时 `getItem(position)` 可能返回 `null` 的情况。
3. `FeedViewModel`：暴露 `LiveData<PagingData<FeedItemEntity>>`，使用 `Pager` 和 `RemoteMediator` 构造分页流。

---

## 练习 3：编码题 — 搜索与历史记录

实现以下功能：
1. `SearchViewModel`：使用 `RxJava` `debounce(300, MILLISECONDS)` 监听搜索输入，调用 `ApiService.search(keyword)`。使用 `switchMap` 自动取消旧请求。
2. `SearchHistoryDao`：存储最近 20 条搜索记录，插入新记录时自动删除最旧记录（通过 `trimHistory()` 实现）。
3. 在搜索页展示「历史记录」与「搜索结果」两个列表，使用 `ConcatAdapter` 拼接。当搜索框为空时显示历史记录，有输入时显示搜索结果。

---

## 练习 4：编码题 — 收藏功能的乐观更新

在 `CollectionViewModel` 中实现收藏/取消收藏的完整逻辑：
1. 用户点击收藏按钮时，立即更新本地 Room 中的 `isFavorite` 字段并刷新 UI。
2. 后台调用 `ApiService.toggleCollection(itemId, action)`。
3. 若网络请求失败，回滚本地状态并通过 `SingleLiveEvent` 通知 UI 显示 Snackbar 重试。

要求：写出完整的 RxJava 链式调用（`Completable` 或 `Single`），并说明如何保证后端接口的幂等性。

---

## 练习 5：设计分析题 — 详情页数据加载策略

对比以下两种详情页数据加载策略，选出你推荐的一种并说明理由：
- 策略 A：先读本地缓存（Room）展示骨架屏，再静默请求网络更新。
- 策略 B：直接请求网络，成功后再写入本地缓存并展示。

要求从以下角度分析：首屏打开速度、弱网可用性、流量消耗、数据一致性、实现复杂度。

---

## 练习 6：源码阅读题 — SavedStateHandle 与进程死亡恢复

阅读 `androidx.lifecycle.SavedStateHandle` 源码，回答：
1. `SavedStateHandle` 中的数据在什么时候被保存？什么时候被恢复？
2. 为什么 `SavedStateHandle` 不适合存储 Bitmap 或大列表？如果确实需要恢复复杂对象，有哪些替代方案？
3. 在 `ViewModel` 的构造函数中注入 `SavedStateHandle` 时，Hilt 是如何完成这个注入的？

---

## 练习 7：场景思考题 — 列表滑动卡顿排查

在 Feed 列表测试中，发现快速滑动时帧率从 60fps 骤降到 30fps 左右。请分析可能导致卡顿的 5 个原因，并给出对应的排查工具和优化方案。
