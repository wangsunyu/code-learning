# 第五十二天 作业批改标准

## 评分维度（满分 100）

| 维度 | 权重 | 评分标准 |
|------|------|----------|
| 源码理解 | 15% | 准确描述 REFRESH/APPEND 触发条件、`invalidate()` 的观察者模式机制、`MediatorResult` 的边界语义。 |
| Feed 分页 | 25% | RemoteMediator 正确区分 REFRESH/APPEND，Room 写入与清空逻辑无误；Adapter 绑定高效。 |
| 搜索实现 | 20% | Debounce 配置合理，历史记录 DAO capped 且 LRU 正确，ConcatAdapter 使用得当。 |
| 乐观更新 | 25% | 本地先更新、网络后同步、失败回滚完整；RxJava 链式调用无内存泄漏。 |
| 设计分析 | 10% | 详情页策略理由与场景匹配，能权衡弱网、流量、时效性。 |
| 场景排查 | 5% | 卡顿原因分析到位，工具使用正确。 |

---

## 逐题讲解

### 练习 1：源码阅读题 — Paging 3 的加载调度

#### 参考答案
1. **触发场景**：
   - `REFRESH`：首次进入页面、用户下拉刷新、或 `PagingSource.invalidate()` 被调用时触发。
   - `APPEND`：用户滚动到底部，且 `PagingConfig.prefetchDistance` 条件满足时触发。
   - `PREPEND`：向上滚动时触发。对于时间线类 Feed，通常没有更早的数据可加载，直接返回 `MediatorResult.Success(endOfPaginationReached = true)`。

2. **`invalidate()` 的观察者链**：
   - Room 数据库发生写操作时，`InvalidationTracker` 通知注册的 `Observer`。
   - `PagingSource` 内部注册了该 Observer，收到通知后调用 `invalidate()`。
   - `PageFetcher` 订阅了 `PagingSource` 的 invalidation 信号，收到后重新构造 `PagingData` 流。
   - UI 层（`PagingDataAdapter`）提交新的 `PagingData`，触发列表刷新。

3. **`MediatorResult` 的设计优势**：
   - `RemoteMediator` 运行在 Repository/数据源层，不应直接操作 UI 层的 `PagingData`。
   - 通过 `MediatorResult` 返回加载结果，Paging 库可以统一处理加载状态、错误重试、endOfPaginationReached 等逻辑。
   - 这种分层设计使得 RemoteMediator 只关心数据同步，UI 层只关心展示，职责清晰。

#### 常见错误提醒
- 认为 `RemoteMediator` 可以直接修改 `PagingData` 或 `RecyclerView`。
- 混淆 `PagingSource.invalidate()` 和 `Adapter.notifyDataSetChanged()` 的作用层级。

---

### 练习 2：编码题 — Feed 列表与分页适配器

#### 参考答案骨架

**FeedRemoteMediator**：

```java
@OptIn(markerClass = ExperimentalPagingApi.class)
public class FeedRemoteMediator extends RemoteMediator<Integer, FeedItemEntity> {
    private final ApiService apiService;
    private final FeedItemDao feedItemDao;
    private final String category;

    public FeedRemoteMediator(ApiService apiService, FeedItemDao feedItemDao, String category) {
        this.apiService = apiService;
        this.feedItemDao = feedItemDao;
        this.category = category;
    }

    @NonNull
    @Override
    public Single<MediatorResult> loadSingle(@NonNull LoadType loadType,
                                             @NonNull PagingState<Integer, FeedItemEntity> state) {
        if (loadType == LoadType.PREPEND) {
            return Single.just(new MediatorResult.Success(true));
        }

        String cursor = null;
        if (loadType == LoadType.APPEND) {
            FeedItemEntity lastItem = state.lastItemOrNull();
            if (lastItem == null) {
                return Single.just(new MediatorResult.Success(true));
            }
            cursor = lastItem.nextCursor; // 假设 Entity 中有 nextCursor 字段
        }

        return apiService.getFeed(cursor, category, 20)
                .map(response -> {
                    List<FeedItemEntity> items = response.data.items;
                    if (loadType == LoadType.REFRESH) {
                        feedItemDao.clearByCategory(category);
                    }
                    feedItemDao.insertAll(items);
                    return new MediatorResult.Success(!response.data.pagination.hasMore);
                })
                .onErrorReturn(e -> new MediatorResult.Error(e));
    }
}
```

**FeedAdapter**：

```java
public class FeedAdapter extends PagingDataAdapter<FeedItemEntity, FeedAdapter.ViewHolder> {
    private final OnItemClickListener listener;

    public FeedAdapter(OnItemClickListener listener) {
        super(new DiffUtil.ItemCallback<FeedItemEntity>() {
            @Override public boolean areItemsTheSame(@NonNull FeedItemEntity old, @NonNull FeedItemEntity newItem) {
                return old.itemId.equals(newItem.itemId);
            }
            @Override public boolean areContentsTheSame(@NonNull FeedItemEntity old, @NonNull FeedItemEntity newItem) {
                return old.equals(newItem);
            }
        });
        this.listener = listener;
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        FeedItemEntity item = getItem(position);
        if (item != null) {
            holder.bind(item, listener);
        } else {
            holder.showPlaceholder();
        }
    }
}
```

#### 常见错误提醒
- `RemoteMediator` 在 APPEND 时未计算正确的 `nextCursor`，导致重复加载同一页。
- `PagingDataAdapter` 未在 `onBindViewHolder` 中处理 `getItem(position)` 为 `null` 的情况（占位符开启时）。

---

### 练习 3：编码题 — 搜索与历史记录

#### 参考答案骨架

**SearchHistoryDao**：

```java
@Dao
public interface SearchHistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertOrUpdate(SearchHistoryEntity entity);

    @Query("DELETE FROM search_history WHERE id NOT IN (SELECT id FROM search_history ORDER BY timestamp DESC LIMIT 20)")
    void trimHistory();

    @Query("SELECT * FROM search_history ORDER BY timestamp DESC LIMIT 20")
    Single<List<SearchHistoryEntity>> getRecentHistory();
}
```

**SearchViewModel 中的 Debounce**：

```java
public class SearchViewModel extends ViewModel {
    private final CompositeDisposable disposables = new CompositeDisposable();
    private final MutableLiveData<List<SearchResult>> _results = new MutableLiveData<>();
    public final LiveData<List<SearchResult>> results = _results;

    private final PublishSubject<String> searchSubject = PublishSubject.create();

    public SearchViewModel(ApiService apiService) {
        disposables.add(searchSubject
                .debounce(300, TimeUnit.MILLISECONDS)
                .distinctUntilChanged()
                .switchMapSingle(apiService::search)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(response -> _results.setValue(response.data.items),
                           error -> { /* handle error */ }));
    }

    public void onQueryChanged(String query) {
        searchSubject.onNext(query);
    }
}
```

#### 常见错误提醒
- 搜索 `debounce` 时间过短（如 50ms）导致请求仍然过多，或过长（如 2s）导致用户感知延迟。
- 未使用 `switchMap`，导致旧请求的结果覆盖新请求的结果。

---

### 练习 4：编码题 — 收藏功能的乐观更新

#### 参考答案骨架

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

**幂等性保证**：
- 后端 `POST /v1/collections` 接收 `item_id` 和 `action`（add/remove）。
- 数据库中对 `(user_id, item_id)` 建立唯一索引，`add` 时执行 `INSERT ... ON DUPLICATE KEY UPDATE` 或 `UPSERT`，保证不会重复插入。
- `remove` 时执行 `DELETE`，无论删除多少次结果一致。

#### 常见错误提醒
- 乐观更新未在失败时回滚，导致收藏状态与服务器不一致。
- 回滚操作未切换到 IO 线程执行，在主线程操作数据库可能引发 ANR。

---

### 练习 5：设计分析题 — 详情页数据加载策略

#### 参考答案

**推荐策略 A：本地缓存优先 + 静默网络更新**

分析：
- **首屏打开速度**：本地缓存可立即展示，实现秒开；策略 B 在弱网下可能白屏数秒。
- **弱网可用性**：策略 A 在完全断网时仍能展示缓存内容；策略 B 断网时无法进入详情页。
- **流量消耗**：策略 A 可通过 `If-None-Match` 减少重复请求流量；策略 B 每次都请求完整数据。
- **数据一致性**：策略 A 通过静默更新保证最终一致；策略 B 一致性更好但可用性更差。
- **实现复杂度**：策略 A 需要处理缓存与网络数据的合并和冲突，复杂度略高，但 Room + LiveData 已提供成熟方案。

#### 常见错误提醒
- 只考虑数据时效性，忽略了新闻客户端用户更关心"能否看到内容"。
- 未提及缓存失效策略（如缓存超过 1 小时强制刷新）。

---

### 练习 6：源码阅读题 — SavedStateHandle 与进程死亡恢复

#### 参考答案
1. **保存与恢复时机**：
   - 保存：当系统触发 `onSaveInstanceState()` 时（如配置变更、内存不足杀进程），`SavedStateHandle` 中的数据被序列化到 `Bundle`。
   - 恢复：新 Activity/Fragment 创建时，`SavedStateViewModelFactory` 从传入的 `Bundle` 中恢复 `SavedStateHandle`。

2. **不适合存储大对象的原因**：
   - `SavedStateHandle` 底层是 `Bundle`，而 `Bundle` 的传输大小受 Binder 限制（通常约 1MB）。存储 Bitmap 或大列表会触发 `TransactionTooLargeException`。
   - 替代方案：只存储对象的唯一标识（如 `itemId`），恢复时重新从数据库或网络加载完整数据。

3. **Hilt 的注入机制**：
   - Hilt 的 `SavedStateHandle` 注入通过 `AbstractSavedStateViewModelFactory` 实现。
   - 在 `hiltViewModel()` 或 `ViewModelProvider` 创建 ViewModel 时，Hilt 自动将 `SavedStateHandle` 作为构造参数传入。

#### 常见错误提醒
- `SavedStateHandle` 中存储大对象（如 Bitmap 或列表），触发 `TransactionTooLargeException`。
- 混淆 `SavedStateHandle` 和 `ViewModel` 的普通内存保持能力，认为所有数据都能跨进程死亡存活。

---

### 练习 7：场景思考题 — 列表滑动卡顿排查

#### 参考答案
可能导致卡顿的 5 个原因及优化方案：

1. **图片加载尺寸过大**
   - 排查：Android Profiler 内存曲线中 Bitmap 分配频繁。
   - 优化：Glide 使用 `override(width, height)` 限制加载尺寸，对不透明图片使用 `RGB_565`。

2. **RecyclerView item 布局层级过深**
   - 排查：Layout Inspector 查看 item 布局层级。
   - 优化：将嵌套的 `RelativeLayout`/`LinearLayout` 替换为 `ConstraintLayout`，减少 measure 次数。

3. **`onBindViewHolder` 中执行耗时操作**
   - 排查：Systrace 查看 `bindViewHolder` 耗时。
   - 优化：字符串格式化、日期解析提前在数据层完成；避免在 bind 中创建对象。

4. **过度绘制（Overdraw）**
   - 排查：开启 "Debug GPU overdraw"。
   - 优化：移除不必要的背景层，使用 `clipChildren="false"` 减少重绘区域。

5. **PagingData 刷新频率过高**
   - 排查：Profiler 中观察 `submitData` 调用频率。
   - 优化：减少不必要的 `invalidate()` 调用，合并多次数据变更为一次更新。

#### 常见错误提醒
- 只关注布局优化，忽略了图片加载是 Feed 列表卡顿的最常见原因。
- 未使用 Systrace/Profiler 等工具，仅凭猜测优化。
