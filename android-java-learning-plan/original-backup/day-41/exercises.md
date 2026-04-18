# 第四十一日课后习题

## 习题一：源码阅读分析题（25 分）

请克隆 ARouter 官方仓库，定位到 `com.alibaba.android.arouter.core.LogisticsCenter.java` 与 `Warehouse.java`。结合你今日所学，撰写一篇不少于 300 字的源码分析短文，回答以下问题：
1. `Warehouse.groupsIndex` 与 `Warehouse.routes` 分别存储什么数据？它们的数据结构为何设计为 `Map<String, Class<? extends IRouteGroup>>` 与 `Map<String, RouteMeta>`？
2. ARouter 为何将 Group Map 的加载推迟到首次访问该 group 时才执行？请从冷启动性能、类加载开销、内存占用三个维度论证。
3. 如果某个业务模块有 50 个页面，但用户日常只使用其中 3 个，两级索引相比一级索引能减少多少不必要的类加载？请给出定量估算思路。

## 习题二：编码题 —— ARouter 服务提供者架构（30 分）

你正在设计一个组件化电商应用，包含 `order-module`（订单模块）和 `pay-module`（支付模块）。`order-module` 需要在提交订单前查询用户当前的默认收货地址，该地址由 `user-module` 维护。要求：
1. 创建 `user-api`（Java Library），定义 `IUserService extends IProvider`，暴露方法 `String getDefaultAddress()`。
2. 创建 `user-module`（Android Library），实现 `IUserService` 并用 `@Route(path = "/user/service")` 注册。
3. 创建 `order-module`（Android Library），在 `OrderConfirmActivity` 中通过 `ARouter.getInstance().navigation(IUserService.class)` 获取服务并读取地址，**不允许**在 `build.gradle` 中依赖 `user-module`。
4. 写出三个模块的 `build.gradle` 依赖配置，并解释为何 `order-module` 只能依赖 `user-api` 而非 `user-module`。

## 习题三：设计分析题 —— 带注解的登录拦截器（25 分）

某新闻客户端的部分页面需要登录后才能访问。你决定通过自定义注解 + ARouter 拦截器实现该需求：
1. 定义一个运行时保留的注解 `@RequireLogin`，可标注在 Activity 类上。
2. 设计一个 `LoginInterceptor`（实现 `IInterceptor`），在拦截器中判断目标路由对应的 Activity 是否带有 `@RequireLogin` 注解。若未登录，则中断导航并跳转至 `/user/login`。
3. 请用伪代码或真实代码写出注解定义、拦截器核心逻辑，并说明：拦截器是在哪个线程执行的？如果需要在拦截器中读取本地 SP 判断是否登录，是否安全？

## 习题四：场景思考题 —— 接口契约 vs 事件总线（20 分）

假设你所在团队的 Android 应用已全面组件化，现需为以下三个场景选择模块间通信方式。请分别为每个场景推荐“接口契约”或“事件总线”，并从**可追踪性、耦合度、可测试性**三个维度给出不少于 50 字的理由。

1. **场景 A**：购物车模块需要获取用户模块的当前登录状态（是否登录、用户等级），以决定商品折扣价格。
2. **场景 B**：用户在设置页切换了“深色模式”，需要通知所有已打开的页面重新渲染主题色。
3. **场景 C**：支付模块完成一笔订单支付后，需要通知订单模块更新订单状态为“已支付”，并刷新订单详情页。

## 习题五：源码阅读进阶题（附加 10 分）

阅读 ARouter 源码中 `Autowired` 的 APT 生成逻辑（`AutowiredProcessor.java` 或生成的 `$$ARouter$$Autowired` 类），回答：
1. 如果某个字段标记了 `@Autowired(name = "article_id")`，但 Intent Bundle 中不存在该 key，运行期会发生什么？
2. 生成的注入类是如何处理基本类型（如 `int`、`boolean`）与对象类型（如 `String`、`Parcelable`）的默认值差异的？请引用源码片段说明。
