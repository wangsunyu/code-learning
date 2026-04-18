# 第五十天：综合实战 — 需求分析、技术选型、模块划分、接口设计

## 学习目标

1. 掌握中大型 Android 项目的需求拆解方法，能够将复杂业务需求转化为可落地的技术任务。
2. 理解领域驱动设计（DDD）在移动端的应用，学会基于业务边界进行模块划分。
3. 掌握技术选型的决策框架，能够结合团队能力、项目规模、维护成本做出合理选择。
4. 学会设计清晰、可演进的 RESTful API 契约和本地数据 Schema。
5. 理解 Clean Architecture 在 Android 项目中的分层思想，明确数据流方向和异常边界。

---

## 核心概念一：需求分析与领域建模

### 1.1 新闻客户端核心需求拆解

假设我们要构建一款面向中高端用户的新闻资讯客户端，核心需求可拆解为：

- **资讯浏览**：首页 Feed 流展示，支持分类切换（推荐、科技、财经、体育等），支持下拉刷新和上拉加载更多。
- **内容详情**：点击资讯进入详情页，展示正文、图片、发布时间、来源，支持相关推荐。
- **搜索发现**：支持关键词搜索，展示搜索历史、热门搜索、搜索结果列表。
- **收藏与阅读历史**：用户可收藏感兴趣的资讯，支持离线阅读；记录阅读历史，支持清空。
- **用户中心**：登录/注册、个人资料管理、消息通知、设置（夜间模式、字体大小、推送开关）。

### 1.2 用例图与领域边界

基于上述需求，可识别出以下核心领域（Domain）：

- **Feed 领域**：资讯列表、分类、分页、缓存策略。
- **Content 领域**：资讯详情、正文渲染、相关推荐。
- **Search 领域**：搜索建议、搜索历史、搜索结果。
- **Collection 领域**：收藏、阅读历史、离线同步。
- **User 领域**：用户身份、个人资料、消息通知。

每个领域对应一个或多个 feature 模块，模块内部包含该领域独有的 UI、业务逻辑和数据访问层。

---

## 核心概念二：模块划分与依赖关系

### 2.1 模块结构

采用静态模块（Static Feature Modules）而非动态功能模块（Dynamic Feature Modules），模块结构如下：

```
app/                    — 应用壳模块，负责依赖注入图组装、Manifest、Application 初始化
├── core/
│   ├── core:network/   — Retrofit + OkHttp 配置、拦截器、通用错误处理
│   ├── core:db/        — Room 数据库、Entity、Dao、Migration
│   ├── core:ui/        — 共享主题、自定义 View、BindingAdapter、通用工具类
│   ├── core:navigation/— 跨模块导航接口（AppNavigator）、DeepLink 定义
│   └── core:common/    — 通用扩展函数、Result 封装、日志工具
├── feature/
│   ├── feature:feed/   — Feed 列表、分类切换、分页加载
│   ├── feature:detail/ — 详情页、正文渲染、相关推荐
│   ├── feature:search/ — 搜索页、历史记录、建议列表
│   ├── feature:collection/ — 收藏页、阅读历史
│   └── feature:user/   — 用户中心、登录、设置
```

### 2.2 依赖规则

- `app` 模块依赖所有 `feature` 和 `core` 模块。
- `feature` 模块之间禁止直接依赖；跨模块通信通过 `core:navigation` 中的接口实现。
- `feature` 模块可依赖任意 `core` 模块，但不得反向依赖 `app` 模块。
- `core` 模块之间可有限度地互相依赖，但应保持最小化。

---

## 核心概念三：技术选型与决策理由

### 3.1 技术栈总览

| 层级 | 选型 | 决策理由 |
|------|------|----------|
| 编程语言 | Java 17 | 学习者首次系统学习 Android/Java，保持一致性；与 Kotlin 可互操作。 |
| 架构模式 | MVVM + Repository | Jetpack 官方推荐，生命周期安全，测试友好。 |
| 异步框架 | RxJava 3 | 显式线程调度、背压支持、Java 生态成熟。 |
| 网络层 | Retrofit 2 + OkHttp 3 | 拦截器链灵活、与 RxJava 集成完善、社区文档丰富。 |
| 图片加载 | Glide 4 | 生命周期感知、缩略图支持、内存调优能力强。 |
| 持久化 | Room 2 | 编译时 SQL 校验、迁移机制完善、与 Paging 集成好。 |
| 依赖注入 | Hilt（基于 Dagger 2） | 编译时安全、注解驱动、与 ViewModel 集成无缝。 |
| 分页 | Paging 3 | 官方库，RemoteMediator 支持网络+本地缓存。 |
| 导航 | Jetpack Navigation | 单 Activity 架构、DeepLink 支持、返回栈管理清晰。 |

### 3.2 决策框架

技术选型不是追求最新，而是追求"最合适"。决策时应考虑：

- **团队熟悉度**：团队对 RxJava 的掌握程度是否足以支撑项目？
- **生态成熟度**：是否有足够的文档、社区支持、第三方集成？
- **维护成本**：框架升级是否频繁？Breaking Change 是否多？
- **性能与规模**：项目预期 DAU 多少？是否需要极端的性能优化？
- **招聘与交接**：该技术栈在市场上是否容易找到替代者？

---

## 核心概念四：API 契约设计

### 4.1 统一响应信封

所有接口采用统一的响应格式，便于客户端统一解析和错误处理：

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

- `code == 0` 表示业务成功，`code != 0` 表示业务失败（如参数错误、权限不足）。
- `message` 供调试和 Toast 提示使用。
- `data` 为实际业务数据。
- `pagination` 仅在列表接口中出现。

### 4.2 核心接口定义

| 接口 | 方法 | 说明 |
|------|------|------|
| 获取 Feed 列表 | `GET /v1/feed?cursor={cursor}&category={cat}&limit=20` | cursor 分页，category 过滤 |
| 获取详情 | `GET /v1/feed/{itemId}` | 返回正文、图片、来源、相关推荐 |
| 搜索 | `GET /v1/search?q={keyword}&cursor={cursor}` | 关键词搜索，结果分页 |
| 收藏/取消收藏 | `POST /v1/collections` | Body: `{ "item_id": "xxx", "action": "add|remove" }` |
| 搜索建议 | `GET /v1/search/suggestions?q={keyword}` | 返回联想词列表 |

### 4.3 错误码设计

| 错误码 | 含义 | 客户端处理 |
|--------|------|------------|
| 0 | 成功 | 正常展示 |
| 1001 | 参数错误 | 提示用户检查输入 |
| 1002 | 未授权 | 跳转登录页 |
| 1003 | 资源不存在 | 展示空页面或 404 提示 |
| 2001 | 请求过于频繁 | 降低请求频率或稍后重试 |
| 5000 | 服务器内部错误 | 展示通用错误页，允许重试 |

---

## 核心概念五：本地数据 Schema 优先

### 5.1 Room Entity 设计

在定义 API 接口之前，先定义本地数据模型，确保离线场景下的可用性。

```java
@Entity(tableName = "feed_item")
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
    public String keyword;
    public long timestamp;
}
```

### 5.2 缓存策略

- **Feed 列表**：网络优先，本地缓存作为兜底。下拉刷新时清空本地旧数据并重新加载；上拉加载时追加本地数据。
- **详情页**：本地缓存优先（秒开），同时静默请求网络更新正文和推荐。
- **搜索历史**：纯本地存储，上限 20 条，按时间戳 LRU 淘汰。
- **收藏列表**：本地写优先（乐观更新），后台同步到服务器。

---

## 源码分析/实战分析

### OkHttp 拦截器链设计

阅读 `okhttp3.RealCall.getResponseWithInterceptorChain()` 源码，可以发现 OkHttp 的拦截器链采用责任链模式（Chain of Responsibility）。每个 `Interceptor` 都有机会在请求发送前和响应返回后进行处理。这种设计的优势在于：

- **解耦**：日志、重试、认证刷新、埋点、加密等逻辑可以独立实现，互不干扰。
- **可测试性**：每个拦截器可以单独单元测试。
- **可扩展性**：业务方可以按需插入自定义拦截器，无需修改 OkHttp 核心代码。

### Retrofit ServiceMethod 解析机制

阅读 `retrofit2.ServiceMethod.parseAnnotations()` 源码，Retrofit 在首次调用接口方法时，通过反射解析方法上的注解（如 `@GET`、`@Path`、`@Query`），并将解析结果缓存到 `ConcurrentHashMap` 中。这解释了：

- 为什么 Retrofit 接口方法不能重载：缓存 key 是方法的完整签名（含参数类型），重载会导致 key 冲突。
- 为什么首次调用较慢：需要反射解析注解；后续调用直接从缓存中获取 `ServiceMethod`。
- 为什么自定义 `CallAdapter` 需要注册 Factory：Retrofit 在解析阶段通过 Factory 判断哪个 `CallAdapter` 能够适配当前方法的返回类型。

---

## 最佳实践

1. **模块必须独立编译**：每个 feature 模块应能通过 `./gradlew :feature:xxx:assembleDebug` 独立编译通过。
2. **跨模块跳转使用接口抽象**：定义 `AppNavigator` 接口放在 `core:navigation` 中，避免 feature 模块之间直接构造 `Intent`。
3. **API 契约文档化**：维护一份 `api-contracts.md` 或 OpenAPI YAML，确保前后端对齐。
4. **错误分类明确**：区分网络错误、解析错误、服务器错误、业务错误，每层只处理自己擅长的部分。
5. **分页从第一天就规划好**：cursor 分页比 offset 分页更适合高并发场景，且与 Paging 3 的 `RemoteMediator` 天然契合。
6. **本地 Schema 先于网络 DTO**：先定义 Room Entity，再定义 Retrofit DTO，通过 Mapper 进行转换，避免 DTO 泄露到 UI 层。
7. **避免过度设计**：除非 APK 超过 150MB 或有明确的按需加载需求，否则不要使用 Dynamic Feature Modules。

---

## 常见坑点

1. **业务逻辑泄露到 app 模块**：`app` 模块只负责组装依赖，不应包含任何业务规则或 UI 逻辑。
2. **feature 模块之间直接依赖**：一旦 feature A 依赖 feature B，模块边界就被破坏，编译隔离和独立发布能力丧失。
3. **API DTO 直接传到 UI 层**：DTO 中可能包含服务端冗余字段或嵌套结构，直接传给 UI 会导致 Adapter/ViewHolder 逻辑复杂且难以测试。
4. **忽略 Room 迁移**：开发阶段频繁修改 Entity 但从不写 Migration，导致用户升级时数据库崩溃。
5. **技术选型盲目追新**：选择尚未经过大规模验证的框架，导致后期升级困难或社区支持不足。
6. **错误处理全部堆在 UI 层**：网络超时、JSON 解析失败、业务错误码都交给 Activity 处理，导致 Activity 代码臃肿。
7. **DeepLink 未做参数校验**：直接将从 URL 解析出的参数用于数据库查询，可能引发 SQL 注入或空指针崩溃。

---

## 知识延伸

- **组件化与插件化**：当项目规模进一步扩大时，可探索 ARouter/WMSRouter 进行组件化解耦，或 RePlugin/Small 进行插件化开发。
- **GraphQL 替代 REST**：对于前端驱动的项目，GraphQL 可以减少过度获取和数据往返，但会增加缓存和错误处理的复杂度。
- **BFF（Backend for Frontend）模式**：为移动端单独维护一个 BFF 层，聚合多个后端服务的数据，简化客户端逻辑。
- **Clean Architecture 的边界**：了解 Uncle Bob 的 Clean Architecture，明确 Entities、Use Cases、Interface Adapters、Frameworks & Drivers 四层边界在 Android 中的映射。
