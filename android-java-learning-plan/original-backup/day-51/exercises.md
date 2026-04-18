# 第五十一天 课后练习

## 练习 1：源码阅读题 — Glide 的生命周期绑定

阅读 Glide 源码中的 `RequestManagerRetriever` 与 `RequestManagerFragment`，回答以下问题：
1. `RequestManagerFragment` 是如何被添加到 `FragmentManager` 的？如果该 Fragment 已经存在，Glide 会重复添加吗？
2. 当 Activity 因配置变更（如旋转屏幕）重建时，Glide 如何确保旧的请求被取消、新的请求重新绑定到新的 Activity 实例？
3. 为什么在 `Service` 或 `Application` 上下文中使用 Glide 不会触发生命周期自动清理？这种情况下如果加载了大量图片，可能引发什么问题？

---

## 练习 2：编码题 — 网络层封装

在 `core:network` 模块中实现以下组件（Java）：
1. `NetworkModule`：使用 Hilt/Dagger 提供单例 `OkHttpClient`，包含日志拦截器（debug 级别 BODY，release 级别 NONE）、15s 连接超时、30s 读写超时、连接池配置（maxIdleConnections=5, keepAliveDuration=5min）。
2. `ApiService`：Retrofit 接口，定义 `GET /v1/feed`（返回 `Single<ApiResult<FeedListResponse>>`）与 `POST /v1/collections`（返回 `Single<ApiResult<CollectionResult>>`）。
3. `EnvelopeCallAdapterFactory`：自定义 CallAdapter，自动解析统一响应 envelope，将 `data` 节点映射为泛型 `T`；当 `code != 0` 时，抛出 `ApiException`（包含 code 和 message）。

要求：写出完整的 `EnvelopeCallAdapterFactory` 实现代码，并说明它如何与 `RxJava3CallAdapterFactory` 协同工作。

---

## 练习 3：编码题 — Room 数据库与迁移

编写 `AppDatabase`（version = 2）并包含：
1. `FeedItemEntity`（字段：itemId【主键】, title, summary, coverUrl, category, publishedAt, source, isFavorite）。
2. `SearchHistoryEntity`（字段：id【自增主键】, keyword, timestamp）。
3. `CollectionDao`：提供插入/更新 FeedItem、按分类查询 FeedItem、分页查询 FeedItem（`LIMIT :limit OFFSET :offset`）、删除过期搜索历史（`timestamp < :expireTime`）。
4. 从 version 1 到 2 的 `Migration`，新增 `source` 列（String，默认空字符串）到 `feed_item` 表。
5. 提供一个 instrumentation test，验证迁移后已有数据的 `itemId`、`title` 保留，且新字段 `source` 默认值为空字符串。

---

## 练习 4：架构实践 — Base 类设计

实现以下基类（Java），要求不持有 Activity/Fragment 强引用：
1. `BaseViewModel<T>`：管理 `MutableLiveData<UiState<T>>`，在 `onCleared()` 中清空 `CompositeDisposable`。提供 `launch()` 辅助方法，自动将 Disposable 加入管理。
2. `BaseRepository`：定义 `remoteDataSource` 与 `localDataSource` 的抽象获取方式，提供 `runWithNetworkCheck()` 辅助方法，在无网络时直接返回本地缓存。
3. 说明为什么 `BaseActivity` 不应该重写 `setContentView(int)` 来注入全局 Loading 或 Toolbar，并给出更合理的替代方案。

---

## 练习 5：集成挑战 — 编译隔离验证

将 Day 50 的模块依赖图在 Gradle 中落地，确保：
1. `feature:feed` 能依赖 `core:network`、`core:db`、`core:ui`、`core:navigation`。
2. `feature:feed` 不能访问 `app` 模块中的任何类（编译隔离验证）。
3. 运行 `./gradlew :feature:feed:assembleDebug` 成功。
4. 如果在 `feature:feed` 中尝试导入 `com.example.newsclient.MainActivity`（属于 app 模块），编译应失败。

请写出验证步骤和预期结果。

---

## 练习 6：设计分析题 — 图片加载接口的演进

在 `core:ui` 中定义了 `ImageLoader` 接口，未来可能需要支持以下新需求：
1. 圆角/圆形裁剪。
2. 图片占位符和错误图按主题动态切换（夜间模式）。
3. 图片加载进度回调（用于大图预览页）。

请设计一个可向后兼容的 `ImageLoader` 接口升级方案，要求：
- 不破坏现有 feature 模块的调用代码。
- 新功能通过 Builder 模式或 Options 对象注入，避免接口方法爆炸。
- 说明 Glide 实现中如何利用 `RequestOptions` 和 `RequestListener` 完成上述需求。

---

## 练习 7：场景思考题 — 数据库访问线程与 ANR

某开发者在 `Repository` 中直接返回 `feedItemDao().getAll()`（返回类型为 `List<FeedItemEntity>`），并在 `ViewModel` 中通过 `LiveData.postValue()` 更新 UI。在测试设备上运行正常，但在低端设备上频繁出现 ANR。请分析：
1. 这个 ANR 的根本原因是什么？
2. Room 的 `@Query` 返回 `List<T>` 和返回 `Flowable<List<T>>` / `Single<List<T>>` 在线程调度上有什么区别？
3. 如果业务场景确实需要同步返回结果（如某个工具类），有哪些安全的替代方案？
