# 第五十天 作业批改标准

## 评分维度（满分 100）

| 维度 | 权重 | 评分标准 |
|------|------|----------|
| 源码理解 | 20% | 准确描述 `ServiceMethod` 的缓存机制、`CallAdapter.adapt()` 的调用时机，以及重载限制的原因。 |
| 模块设计 | 20% | 模块划分清晰，依赖关系正确（无 feature-to-feature 直接依赖），`AppNavigator` 接口抽象到位。 |
| API 设计 | 20% | 接口语义符合 RESTful 规范，分页 envelope 一致，Room Entity 草图覆盖核心字段与主键。 |
| 技术选型 | 15% | 决策理由与项目规模、团队能力、维护成本挂钩，不盲目追求新技术。 |
| 架构草图 | 15% | 数据流、异常边界、缓存层级表达清楚，图例或 UML 规范。 |
| 编码实现 | 10% | `Result<T>` 封装合理，错误分类明确，链式操作辅助方法可用。 |

---

## 逐题讲解

### 练习 1：源码阅读题 — Retrofit 如何将接口方法转换为 HTTP 请求

#### 参考答案
1. **`parseAnnotations()` 的缓存机制**：
   - Retrofit 在 `Retrofit.serviceMethodCache`（类型为 `ConcurrentHashMap<Method, ServiceMethod<?>>`）中缓存解析结果。
   - 当调用接口方法时，先通过 `method` 对象从缓存中查找；若不存在，则调用 `ServiceMethod.parseAnnotations()` 解析注解、参数类型、返回类型，构造 `HttpServiceMethod` 实例并放入缓存。
   - 缓存不跨 Retrofit 实例共享：每个 `Retrofit` 实例有自己的 `serviceMethodCache`，因此创建多个 Retrofit 实例会导致重复解析。

2. **`CallAdapter.adapt()` 的调用时机**：
   - 调用链：`apiService.getFeed()` -> `Proxy.invoke()` -> `Retrofit.loadServiceMethod()` -> `HttpServiceMethod.invoke()` -> `callAdapter.adapt(okHttpCall)` -> `OkHttpCall.execute()` / `enqueue()`。
   - `HttpServiceMethod.invoke()` 内部创建 `OkHttpCall`，然后调用 `callAdapter.adapt(okHttpCall)`，将 `Call<T>` 转换为用户定义的返回类型（如 `Observable<T>`、`Single<T>` 或 `Call<T>`）。

3. **为什么不能重载**：
   - Retrofit 的缓存 key 是 `Method` 对象，而 Java 中重载方法的 `Method` 对象是不同的（参数类型不同）。
   - 但实际上 Retrofit 内部使用 `method.toGenericString()` 或类似逻辑来区分方法，重载本身在技术上可行。更准确的说法是：Retrofit 的设计哲学要求每个接口方法对应唯一的 HTTP 端点，重载会增加接口的复杂性和不可预测性，且 Retrofit 的注解解析逻辑并未针对重载做特别优化，容易引发混淆。因此官方不推荐重载。

#### 常见错误提醒
- 认为 `serviceMethodCache` 是全局静态缓存，实际上它是 `Retrofit` 实例的成员变量。
- 混淆 `CallAdapter` 和 `Converter` 的作用：`CallAdapter` 负责将 `Call<T>` 适配为其他类型（如 RxJava 的 `Observable`），`Converter` 负责将 HTTP body 转换为 Java 对象。

---

### 练习 2：设计分析题 — 模块依赖图与接口定义

#### 参考答案骨架

**模块依赖图（文字描述）**：

```
app
├── feature:feed
├── feature:detail
├── feature:search
├── feature:collection
├── feature:user
├── core:network
├── core:db
├── core:ui
└── core:navigation

feature:* -> core:network, core:db, core:ui, core:navigation
core:navigation -> core:common (可选)
```

**`AppNavigator` 接口**：

```java
package com.example.navigation;

import android.content.Context;

public interface AppNavigator {
    void navigateToFeed(Context context);
    void navigateToDetail(Context context, String itemId);
    void navigateToSearch(Context context);
    void navigateToCollection(Context context);
    void navigateToUserCenter(Context context);
}
```

**新增「视频播放」feature 的最小改动**：
1. 新建 `feature:video` 模块，依赖 `core:navigation`、`core:network`、`core:ui`。
2. 在 `core:navigation` 的 `AppNavigator` 接口中新增 `navigateToVideoPlayer(Context context, String videoUrl)` 方法。
3. 在 `app` 模块中实现 `AppNavigator` 的具体逻辑，将 `navigateToVideoPlayer` 路由到 `VideoPlayerActivity`。
4. 在需要跳转的 feature 模块（如 `feature:feed` 或 `feature:detail`）中，通过 `AppNavigator` 调用新方法。

#### 常见错误提醒
- 模块图中出现 feature 模块互相依赖（如 `feature:feed` 直接依赖 `feature:detail`），破坏编译隔离。
- `AppNavigator` 直接暴露 `Intent` 或 `Fragment` 类，导致模块间隐式耦合。

---

### 练习 3：设计分析题 — API 设计与 Room Entity 草图

#### 参考答案骨架

**统一响应 envelope**：

```json
{
  "code": 0,
  "message": "ok",
  "data": { ... },
  "pagination": {
    "next_cursor": "abc123",
    "has_more": true
  }
}
```

**接口定义**：

| 接口 | 请求参数 | 响应 data | 错误码 |
|------|----------|-----------|--------|
| `GET /v1/feed?cursor=&category=&limit=20` | cursor, category, limit | `FeedListResponse`（含 items 数组） | 1001 参数错误，5000 服务器错误 |
| `GET /v1/search?q=&cursor=` | q, cursor | `SearchResultResponse`（含 items 数组） | 1001 参数错误，1002 未授权 |
| `POST /v1/collections` | Body: item_id, action | `CollectionResult`（含当前收藏状态） | 1002 未授权，1003 资源不存在 |
| `GET /v1/feed/{itemId}` | Path: itemId | `FeedDetailResponse`（正文、推荐列表） | 1003 资源不存在，5000 服务器错误 |

**Room Entity 草图**：

```java
@Entity(tableName = "feed_item", indices = {@Index(value = "category"), @Index(value = "publishedAt")})
public class FeedItemEntity {
    @PrimaryKey @NonNull
    public String itemId;
    public String title;
    public String summary;
    public String coverUrl;
    public String category;
    public long publishedAt;
    public String source;
    public boolean isFavorite;
    public long lastReadAt;
}

@Entity(tableName = "search_history")
public class SearchHistoryEntity {
    @PrimaryKey(autoGenerate = true)
    public int id;
    @Index(unique = true)
    public String keyword;
    public long timestamp;
}
```

#### 常见错误提醒
- API 设计使用动词路径（如 `/getFeedList`），不符合 RESTful 资源语义。
- Room Entity 缺少主键或索引，导致查询性能差或 schema 无法编译。
- 忽略错误码统一，导致客户端异常处理分支爆炸。

---

### 练习 4：设计分析题 — 技术选型辩论

#### 参考答案

**网络层选择：Retrofit + OkHttp**

不可妥协的理由：
1. **拦截器链成熟**：新闻客户端需要在网络层统一处理日志、签名、重试、埋点、缓存策略，OkHttp 的拦截器链是业界最成熟的实现，自研 HttpEngine 很难在稳定性和灵活性上与之匹敌。
2. **与 RxJava 集成完善**：项目中大量使用 RxJava 进行异步处理，Retrofit 官方提供 RxJava CallAdapter，无需额外封装；Volley 对 RxJava 的支持较弱。
3. **社区生态和文档丰富**：15 人团队中并非所有人都是网络专家，Retrofit + OkHttp 拥有海量文档和 StackOverflow 解答，能显著降低学习和排障成本。

放弃方案适用场景：
- Volley：适合小型项目或需要频繁取消请求的图片加载场景。
- 自研 HttpEngine：适合对网络协议有极致定制需求的大型公司（如字节、阿里）。

**持久化层选择：Room + SQLite**

不可妥协的理由：
1. **关系型查询支持复杂过滤**：新闻客户端需要按分类、时间、收藏状态进行多条件查询，SQLite 的 SQL 能力远胜键值存储；MMKV 无法高效支持这类查询。
2. **编译时校验和迁移机制**：Room 在编译期检查 SQL 语法错误，并提供 Migration 框架，对于需要长期维护的中型项目至关重要。
3. **与 Paging 3 深度集成**：Feed 列表的分页加载是核心功能，Room + Paging 3 的组合能大幅减少样板代码。

放弃方案适用场景：
- MMKV：适合存储用户设置、开关状态等简单键值对。
- 自研文件缓存：适合缓存大文件（如视频、图片），不适合结构化数据。

#### 常见错误提醒
- 决策理由空泛（如"Retrofit 很流行"），未与项目实际需求和团队能力挂钩。
- 贬低其他方案，未说明它们在什么场景下更合适。

---

### 练习 5：设计分析题 — 架构草图与数据流

#### 参考答案骨架

**数据流方向**：

```
UI (Activity/Fragment)
  -> ViewModel (UiState, LiveData)
    -> UseCase (业务逻辑编排)
      -> Repository (数据源决策)
        -> LocalDataSource (Room DAO)
        -> RemoteDataSource (Retrofit Service)
```

**异常处理边界**：
- **RemoteDataSource**：捕获 `IOException`、`HttpException`、`JsonSyntaxException`，转换为 `AppError.NetworkError`、`AppError.ServerError`、`AppError.ParseError`。
- **Repository**：捕获本地数据库异常，转换为 `AppError.DatabaseError`；将 Remote 和 Local 的结果合并为 `Result<T>`。
- **UseCase**：处理业务规则异常（如参数校验失败），转换为 `AppError.BusinessError`。
- **ViewModel**：将 `Result<T>` 映射为 `UiState`，通过 `LiveData` 通知 UI。
- **UI**：根据 `UiState.Error` 展示 Snackbar / Toast / 错误页面；Fatal 错误上报到崩溃收集平台。

**缓存策略**：

```
Memory Cache (LruCache / Glide Memory Cache)
  -> Disk Cache (Room Database / OkHttp Cache / Glide Disk Cache)
    -> Network (Retrofit + OkHttp)
```

**测试策略**：
- **单元测试**：ViewModel、UseCase、Mapper、工具类（占比 70%）。
- **集成测试**：Repository + Fake DataSource、Room Migration（占比 20%）。
- **UI 测试**：Espresso 覆盖核心用户路径（Feed 滑动、搜索、收藏）（占比 10%）。

#### 常见错误提醒
- 异常处理全部堆在 UI 层，导致 Activity 代码臃肿。
- 缓存层次不清晰，内存缓存和磁盘缓存的职责重叠。

---

### 练习 6：场景思考题 — 弱网环境下的 Feed 加载策略

#### 参考答案

**推荐策略 A：本地缓存优先 + 静默网络更新**

分析：
- **首屏打开速度**：本地缓存可立即展示，首屏秒开；策略 B 在弱网下可能长时间白屏或加载中。
- **流量消耗**：策略 A 可在请求头中加入 `If-None-Match`，若内容未变更则返回 304，几乎不消耗额外流量；策略 B 每次都请求完整列表。
- **数据时效性**：策略 A 通过静默更新保证数据最终一致；下拉刷新时强制网络请求，满足用户主动获取最新内容的需求。
- **用户体验一致性**：弱网下用户更关心"能否看到内容"而非"内容是否最新"，策略 A 更符合用户心理预期。
- **实现复杂度**：策略 A 需要处理本地缓存与网络数据的合并逻辑，复杂度略高，但 Paging 3 + Room 已提供成熟方案。

#### 常见错误提醒
- 只考虑数据时效性而忽略弱网场景下用户的真实痛点（首屏速度和可用性）。
- 未提及 `If-None-Match` 或类似缓存控制机制，导致流量分析不深入。

---

### 练习 7：编码题 — 定义 Result 封装与错误分类

#### 参考答案骨架

```java
package com.example.common;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public abstract class Result<T> {
    public static <T> Result<T> loading() {
        return new Loading<>();
    }
    public static <T> Result<T> success(@Nullable T data) {
        return new Success<>(data);
    }
    public static <T> Result<T> error(@NonNull AppError error) {
        return new Error<>(error);
    }

    public abstract boolean isSuccess();
    public abstract boolean isLoading();
    public abstract boolean isError();

    @Nullable public abstract T getData();
    @Nullable public abstract AppError getError();

    public <R> Result<R> map(@NonNull Mapper<T, R> mapper) {
        if (this instanceof Success) {
            return success(mapper.map(getData()));
        } else if (this instanceof Loading) {
            return loading();
        } else {
            return error(getError());
        }
    }

    public Result<T> onSuccess(@NonNull Action<T> action) {
        if (this instanceof Success) {
            action.run(getData());
        }
        return this;
    }

    private static class Loading<T> extends Result<T> {
        @Override public boolean isSuccess() { return false; }
        @Override public boolean isLoading() { return true; }
        @Override public boolean isError() { return false; }
        @Override @Nullable public T getData() { return null; }
        @Override @Nullable public AppError getError() { return null; }
    }

    private static class Success<T> extends Result<T> {
        @Nullable private final T data;
        Success(@Nullable T data) { this.data = data; }
        @Override public boolean isSuccess() { return true; }
        @Override public boolean isLoading() { return false; }
        @Override public boolean isError() { return false; }
        @Override @Nullable public T getData() { return data; }
        @Override @Nullable public AppError getError() { return null; }
    }

    private static class Error<T> extends Result<T> {
        @NonNull private final AppError error;
        Error(@NonNull AppError error) { this.error = error; }
        @Override public boolean isSuccess() { return false; }
        @Override public boolean isLoading() { return false; }
        @Override public boolean isError() { return true; }
        @Override @Nullable public T getData() { return null; }
        @Override @NonNull public AppError getError() { return error; }
    }

    public interface Mapper<T, R> { R map(@Nullable T value); }
    public interface Action<T> { void run(@Nullable T value); }
}
```

**AppError 定义**：

```java
package com.example.common;

public abstract class AppError {
    public static class NetworkError extends AppError {}
    public static class ServerError extends AppError {
        public final int httpCode;
        public ServerError(int httpCode) { this.httpCode = httpCode; }
    }
    public static class ParseError extends AppError {}
    public static class BusinessError extends AppError {
        public final int code;
        public final String message;
        public BusinessError(int code, String message) { this.code = code; this.message = message; }
    }
    public static class UnknownError extends AppError {
        public final Throwable cause;
        public UnknownError(Throwable cause) { this.cause = cause; }
    }
}
```

**Repository 使用示例**：

```java
public Single<Result<List<FeedItemEntity>>> getFeed(String cursor, String category) {
    return remoteDataSource.getFeed(cursor, category)
        .map(data -> Result.success(data))
        .onErrorReturn(throwable -> {
            if (throwable instanceof IOException) {
                return Result.error(new AppError.NetworkError());
            } else if (throwable instanceof HttpException) {
                return Result.error(new AppError.ServerError(((HttpException) throwable).code()));
            } else if (throwable instanceof JsonSyntaxException) {
                return Result.error(new AppError.ParseError());
            } else {
                return Result.error(new AppError.UnknownError(throwable));
            }
        });
}
```

#### 常见错误提醒
- `Result` 使用 Java 的泛型擦除特性时未注意 `@Nullable` / `@NonNull` 标注，导致 Kotlin 互操作时产生空安全警告。
- 错误分类过于粗糙（如只分 Success 和 Error），未区分网络错误、业务错误和解析错误。
