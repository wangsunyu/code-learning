# 第五十二天：综合实战 — 核心功能开发（列表 + 详情 + 搜索 + 收藏）

## 学习目标

1. 掌握 Paging 3 的完整使用流程，能够结合 `RemoteMediator` 实现网络+本地数据库的分页加载。
2. 学会构建详情页架构，支持本地缓存优先、静默网络刷新、进程死亡恢复和 DeepLink 跳转。
3. 掌握 Debounce 搜索的实现，能够管理搜索历史、搜索建议和搜索结果的分层展示。
4. 理解乐观更新（Optimistic UI）的设计与实现，能够在收藏/取消收藏场景中保证 UI 一致性和可回滚性。
5. 学会使用 `ConcatAdapter`、`DiffUtil`、`SavedStateHandle` 等组件提升列表和详情页的用户体验。

---

## 核心概念一：Feed 列表与 Paging 3 分页

### 1.1 Paging 3 核心组件

Paging 3 是 Jetpack 提供的官方分页库，核心组件包括：

- **PagingSource**：负责从单一数据源（如 Room 或网络）加载分页数据。
- **RemoteMediator**：负责在网络和本地数据库之间协调分页，处理 REFRESH、PREPEND、APPEND 三种加载类型。
- **Pager**：构造 `PagingData` 流的入口，结合 `PagingConfig` 配置分页行为。
- **PagingDataAdapter**：RecyclerView 的专用 Adapter，内置 DiffUtil，支持占位符和加载状态。

### 1.2 RemoteMediator 的工作流程

对于新闻客户端的 Feed 列表，推荐采用 "网络优先写入本地，UI 只观察本地" 的模式：

1. **REFRESH**：用户首次进入页面或下拉刷新时触发。RemoteMediator 从网络获取第一页数据，清空本地旧数据，写入新数据。
2. **APPEND**：用户滚动到底部时触发。RemoteMediator 从网络获取下一页数据，追加到本地数据库。
3. **PREPEND**：通常不需要向上加载更多数据，直接返回 `MediatorResult.Success(endOfPaginationReached = true)`。

### 1.3 PagingConfig 配置

```java
new PagingConfig(
    20,                      // pageSize：每页加载数量
    10,                      // prefetchDistance：距离底部多远时开始预加载
    false,                   // enablePlaceholders：是否开启占位符
    20,                      // initialLoadSize：首次加载数量
    60                       // maxSize：内存中保留的最大条目数
);
```

---

## 核心概念二：详情页架构设计

### 2.1 本地缓存优先 + 静默刷新

详情页接收 `itemId` 作为参数，加载策略如下：

1. **立即展示本地缓存**：从 Room 中查询 `FeedItemEntity`，秒开页面，展示标题、摘要、封面等基础信息。
2. **静默请求网络**：同时发起 `GET /v1/feed/{itemId}` 请求，获取完整正文和相关推荐。
3. **合并更新**：网络成功后，将新数据写入 Room，UI 通过 LiveData/Flow 自动观察到更新。

### 2.2 进程死亡恢复

使用 `SavedStateHandle` 保存详情页的关键参数（如 `itemId`、滚动位置）。当系统因内存不足杀死应用后恢复时：

```java
public class DetailViewModel extends ViewModel {
    private final SavedStateHandle savedStateHandle;

    public DetailViewModel(SavedStateHandle savedStateHandle, ...) {
        this.savedStateHandle = savedStateHandle;
        String itemId = savedStateHandle.get("itemId");
        loadDetail(itemId);
    }
}
```

### 2.3 DeepLink 支持

在 `AndroidManifest.xml` 中注册 DeepLink：

```xml
<activity android:name=".detail.DetailActivity">
    <intent-filter>
        <action android:name="android.intent.action.VIEW" />
        <category android:name="android.intent.category.DEFAULT" />
        <category android:name="android.intent.category.BROWSABLE" />
        <data android:scheme="https"
              android:host="news.example.com"
              android:pathPattern="/detail/.*" />
    </intent-filter>
</activity>
```

---

## 核心概念三：搜索功能实现

### 3.1 Debounce 与搜索输入

搜索框的输入变化频率很高，必须通过 Debounce 减少无效请求：

```java
RxTextView.textChanges(searchEditText)
    .debounce(300, TimeUnit.MILLISECONDS)
    .distinctUntilChanged()
    .observeOn(AndroidSchedulers.mainThread())
    .subscribe(query -> viewModel.search(query.toString()));
```

- `debounce(300ms)`：用户停止输入 300ms 后才触发搜索。
- `distinctUntilChanged()`：连续相同的搜索词不重复请求。
- `switchMap`：如果新请求发出时旧请求尚未返回，自动取消旧请求。

### 3.2 搜索历史管理

搜索历史存储在 Room 中，上限 20 条，采用 LRU 淘汰策略：

```java
@Query("DELETE FROM search_history WHERE id NOT IN (SELECT id FROM search_history ORDER BY timestamp DESC LIMIT 20)")
void trimHistory();

@Insert(onConflict = OnConflictStrategy.REPLACE)
void insertOrUpdate(SearchHistoryEntity entity);
```

每次插入新记录后调用 `trimHistory()`，自动删除最旧记录。

### 3.3 搜索页列表拼接

搜索页通常需要展示 "历史记录"、"热门搜索"、"搜索结果" 三个列表。使用 `ConcatAdapter` 将它们拼接在一起：

```java
ConcatAdapter concatAdapter = new ConcatAdapter(
    historyAdapter,
    hotSearchAdapter,
    searchResultAdapter
);
recyclerView.setAdapter(concatAdapter);
```

---

## 核心概念四：收藏功能的乐观更新

### 4.1 乐观更新的三步流程

收藏/取消收藏是典型的高频交互，必须采用乐观更新提升感知性能：

1. **本地先更新**：立即修改 Room 中 `FeedItemEntity.isFavorite` 字段，并刷新 UI。
2. **后台同步**：发起 `POST /v1/collections` 网络请求。
3. **失败回滚**：如果网络请求失败，恢复本地 `isFavorite` 字段，并通过 `SingleLiveEvent` 通知 UI 显示 Snackbar 重试。

### 4.2 RxJava 实现

```java
public void toggleFavorite(String itemId, boolean targetState) {
    disposables.add(
        localDataSource.setFavorite(itemId, targetState)
            .andThen(remoteDataSource.toggleCollection(itemId, targetState ? "add" : "remove"))
            .subscribeOn(Schedulers.io())
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe(
                () -> { /* success */ },
                error -> {
                    localDataSource.setFavorite(itemId, !targetState).subscribe();
                    _rollbackEvent.setValue(itemId);
                }
            )
    );
}
```

### 4.3 幂等性设计

后端 `POST /v1/collections` 必须保证幂等：多次相同的 `action=add` 请求不会导致重复收藏。客户端在弱网环境下可能会重试，幂等性可避免数据异常。

---

## 源码分析/实战分析

### Paging 3 RemoteMediator 源码分析

阅读 `androidx.paging.RemoteMediator`，`load()` 方法接收 `LoadType` 和 `PagingState`：

- `LoadType.REFRESH`：首次加载或用户显式刷新时触发。RemoteMediator 应清空本地旧数据并写入新数据。
- `LoadType.APPEND`：滚动到底部时触发。RemoteMediator 应计算 `nextCursor` 并请求下一页。
- `LoadType.PREPEND`：向上滚动时触发。对于时间线类 Feed，通常直接返回 `endOfPaginationReached = true`。

`RemoteMediator` 不直接操作 `PagingData`，而是通过 `MediatorResult.Success` 或 `MediatorResult.Error` 通知 Paging 库加载结果。这种设计的优势在于：RemoteMediator 只负责数据同步，UI 层完全解耦。

### RecyclerView DiffUtil 源码分析

`PagingDataAdapter` 内部使用 `AsyncDifferConfig` 和 `DiffUtil` 计算列表差异。DiffUtil 基于 Myers 差分算法，能够在 O(N*D) 时间内计算出最小操作集（insert/remove/move）。这意味着即使 Feed 列表数据量很大，UI 更新也能保持 60fps 流畅度。

### SavedStateHandle 源码分析

`SavedStateHandle` 是一个 `Bundle` -backed 的 key-value 存储。当系统因内存不足杀死进程时，`ComponentActivity.onSaveInstanceState()` 会将 `ViewModelStore` 中的 `SavedStateHandle` 持久化到 `Bundle` 中。新 Activity 创建时，`SavedStateViewModelFactory` 从 `Bundle` 中恢复这些值。这解释了为什么 `itemId` 和简单的 UI 状态可以跨进程死亡存活。

---

## 最佳实践

1. **使用 ConcatAdapter 拼接列表**：搜索页的历史记录和搜索结果不要混在一个 Adapter 中，ConcatAdapter 更清晰。
2. **ViewHolder 绑定控制在 16ms 内**：图片解码、字符串格式化尽量在数据层完成，避免在 `onBindViewHolder` 中做耗时操作。
3. **搜索历史 capped + LRU**：设定明确的上限（如 20 条），避免数据库无限增长。
4. **收藏操作幂等**：后端接口设计必须保证幂等，客户端才能放心重试。
5. **显式处理空状态和错误状态**：定义 `FeedUiState` 密封类，包含 `Loading`、`Content`、`Empty`、`Error` 分支，强制 UI 层考虑所有情况。
6. **DeepLink 参数必须校验**：从 URL 或 Intent 中解析出的 `itemId` 应校验格式（如非空、符合 UUID 规则），避免非法参数导致数据库查询崩溃。
7. **RemoteMediator 中正确处理 endOfPaginationReached**：当服务端返回空列表或 `has_more=false` 时，必须返回 `MediatorResult.Success(true)`，否则 Paging 库会持续触发 APPEND。

---

## 常见坑点

1. **从后台线程调用 `LiveData.setValue()`**：`setValue` 必须在主线程调用，后台线程应使用 `postValue`。
2. **忘记 invalidate PagingSource**：Room 的 `InvalidationTracker` 通常能自动处理，但如果直接操作 `SQLiteDatabase` 写入数据，PagingSource 不会自动刷新。
3. **搜索 Debounce 时间设置不当**：50ms 太短无法减少请求，2s 太长用户感知延迟，推荐 300ms。
4. **乐观更新未回滚**：网络失败后不恢复本地状态，导致 UI 和服务器数据永久不一致。
5. **SavedStateHandle 中存放大对象**：Bitmap、大列表等数据存入 `SavedStateHandle` 会触发 `TransactionTooLargeException`。
6. **ConcatAdapter 中子 Adapter 的 ViewType 冲突**：每个子 Adapter 应确保自己的 ViewType 唯一，或在 ConcatAdapter 中配置 `config.setIsolateViewTypes(true)`。
7. **RemoteMediator 中未处理并发刷新**：用户快速下拉刷新时，如果上一次 REFRESH 尚未完成，可能导致数据重复或覆盖不完整。应通过 Paging 库的内部机制或自定义锁控制并发。

---

## 知识延伸

- **Paging 3 与 Flow/RxJava 的集成**：除了 `LiveData`，Paging 3 原生支持 Kotlin `Flow` 和 RxJava `Observable`/`Flowable`，在 Kotlin 项目中更推荐使用 `Flow` 进行响应式编程。
- **Room 的 FTS4 全文搜索**：如果本地新闻数据量达到数万条，可以结合 Room 的 FTS4 扩展实现毫秒级的本地全文检索，避免全部走服务端搜索。
- **WorkManager 与离线同步**：对于收藏、阅读历史等需要同步到服务端的数据，可以结合 WorkManager 实现可靠的离线同步队列，保证弱网或断网情况下的数据最终一致性。
- **MVI 架构在 Feed 列表中的应用**：如果项目规模进一步扩大，可以将 MVVM 演进为 MVI（Model-View-Intent），通过单一不可变的 `State` 对象管理 UI，配合 `StateFlow` 实现更严格的状态一致性。
