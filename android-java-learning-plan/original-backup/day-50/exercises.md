# 第五十天 课后练习

## 练习 1：源码阅读题 — Retrofit 如何将接口方法转换为 HTTP 请求

阅读 `retrofit2.ServiceMethod` 与 `retrofit2.HttpServiceMethod` 源码（或反编译 `retrofit-2.9.0.jar`），回答以下问题：
1. `parseAnnotations()` 是如何缓存方法元数据的？缓存的数据结构是什么？如果同一个接口被多个 Retrofit 实例创建，缓存是否共享？
2. `CallAdapter` 的 `adapt()` 在什么时候被调用？请描述从 `apiService.getFeed()` 到 `OkHttpCall.execute()` 的完整调用链。
3. 为什么 Retrofit 接口方法不能重载（overload）？如果强行重载会发生什么？

---

## 练习 2：设计分析题 — 模块依赖图与接口定义

为「新闻客户端」App 绘制模块依赖图，要求：
1. 至少包含 7 个模块：app、2 个 core 模块、3 个 feature 模块、1 个 navigation 模块。
2. feature 模块之间不允许直接依赖；跨模块跳转必须通过 `core:navigation` 中的接口实现。
3. 用 Java 定义一个 `AppNavigator` 接口，放在 `core:navigation` 中，包含至少 5 个导航方法（如跳转到 Feed、详情、搜索、收藏、用户中心）。
4. 说明如果未来要新增一个「视频播放」feature 模块，现有模块结构需要做哪些最小改动。

---

## 练习 3：设计分析题 — API 设计与 Room Entity 草图

为新闻客户端设计以下 RESTful 接口（用 Markdown 表格描述请求参数和响应字段）：
1. `GET /v1/feed` — 支持 cursor 分页、分类过滤、下拉刷新。
2. `GET /v1/search` — 支持关键字联想、历史记录、结果分页。
3. `POST /v1/collections` — 收藏/取消收藏某条资讯。
4. `GET /v1/feed/{itemId}` — 获取资讯详情，包含正文和相关推荐。

要求：
- 定义统一的响应 envelope（code/message/data/pagination）。
- 为每个接口定义对应的错误码和处理建议。
- 画出对应的 Room Entity 草图（至少包含 `FeedItemEntity` 和 `SearchHistoryEntity`），标注主键、索引和必要的关系。

---

## 练习 4：设计分析题 — 技术选型辩论

从以下候选方案中为网络层和持久化层各选一个，并写出 3 条不可妥协的决策理由：
- 网络层候选：Retrofit + OkHttp vs Volley vs 自研 HttpEngine
- 持久化层候选：Room + SQLite vs MMKV（仅键值） vs 自研文件缓存

要求：
1. 决策理由必须与项目规模（中型新闻客户端）、团队能力（15 人 Android 团队）、维护成本直接挂钩。
2. 说明你放弃的其他方案在什么场景下可能更合适。

---

## 练习 5：设计分析题 — 架构草图与数据流

手绘或用 PlantUML 画出 Day 50~55 新闻客户端的整体架构图，要求包含：
1. 数据流方向：从 UI -> ViewModel -> UseCase -> Repository -> Local/Remote 的完整路径。
2. 异常处理边界：在哪一层捕获原始异常、在哪一层转换为业务异常、在哪一层上报崩溃/展示错误提示。
3. 缓存策略：用图示表达内存缓存（LruCache）-> 磁盘缓存（Room）-> 网络请求的三级缓存层次。
4. 标出每个层级的测试策略（单元测试、集成测试、UI 测试的覆盖重点）。

---

## 练习 6：场景思考题 — 弱网环境下的 Feed 加载策略

假设用户处于地铁弱网环境（带宽低、延迟高、频繁断连），对比以下两种 Feed 加载策略，选出你推荐的一种并说明理由：
- 策略 A：进入首页时优先展示本地缓存（可能较旧），同时静默请求网络更新；下拉刷新时强制请求网络。
- 策略 B：进入首页时始终先请求网络，成功后再展示并更新本地缓存；网络失败时才展示本地缓存。

要求从以下角度分析：首屏打开速度、流量消耗、数据时效性、用户体验一致性、实现复杂度。

---

## 练习 7：编码题 — 定义 Result 封装与错误分类

在 `core:common` 模块中实现一个泛型 `Result<T>` 类（Java），用于封装网络/数据库操作的结果。要求：
1. 包含 `Success(T data)`、`Error(AppError error)`、`Loading` 三种状态。
2. `AppError` 需细分为 `NetworkError`、`ServerError`、`ParseError`、`BusinessError(int code, String message)`、`UnknownError`。
3. 提供 `map()` 和 `onSuccess()` 等链式操作辅助方法。
4. 写出一段示例代码：Repository 从网络获取数据后，将异常转换为 `Result<T>` 并返回给 ViewModel。
