# 第七天课后习题

## 习题 1：核心数据结构设计与线程安全（编码题）

你正在实现简化版 EventBus 的订阅表。

要求：
1. 选择合适的数据结构存储 "事件类型 -> 订阅列表" 的映射，并说明为什么选择 `CopyOnWriteArrayList` 而不是 `ArrayList` 或 `Collections.synchronizedList`。
2. 实现 `register(Object subscriber)` 方法：通过反射扫描所有 `@Subscribe` 注解的方法，要求方法只有一个参数，且不能是静态方法。
3. 实现 `unregister(Object subscriber)` 方法：精确移除该订阅者的所有订阅方法，不能影响其他订阅者。
4. 编写单元测试：创建两个订阅者 A 和 B，注册后发布事件，验证两者都收到；然后注销 A，再次发布，验证只有 B 收到。

---

## 习题 2：线程切换实现（编码题）

你的 EventBus 需要支持 `POSTING`、`MAIN`、`ASYNC` 三种线程模式。

要求：
1. 实现 `postToSubscription(Subscription sub, Object event)`，支持三种模式的正确分发。
2. `MAIN` 模式：如果当前是主线程则直接调用，否则通过 `Handler(Looper.getMainLooper())` post 到主线程。
3. `ASYNC` 模式：使用 `ExecutorService` 异步执行反射调用。
4. 编写单元测试或 Demo：在子线程发布事件，主线程订阅方法更新 UI；在主线程发布事件，`ASYNC` 订阅方法执行耗时操作。
5. 讨论：`newCachedThreadPool()` 在事件洪峰时可能创建大量线程，如何改为有界线程池 + `CallerRunsPolicy`？

---

## 习题 3：粘性事件（编码题 + 设计分析题）

你的应用需要在用户登录后广播登录状态，而新打开的页面在注册时应立即收到最新的登录事件。

要求：
1. 在 EventBus 中实现 `postSticky(Object event)` 和 `removeStickyEvent(Class<?> eventType)`。
2. `register` 时，如果存在匹配的粘性事件，应立即补发给新订阅者。
3. 编写单元测试：先 `postSticky` 一个 `LoginEvent`，然后注册订阅者，验证订阅者立即收到事件；再调用 `removeStickyEvent`，重新注册另一个订阅者，验证不再收到。
4. 讨论：粘性事件长期驻留内存，可能带来什么问题？你的框架是否应该限制粘性事件的数量或生命周期？

---

## 习题 4：源码对比 — GreenRobot EventBus（源码阅读题）

阅读 GreenRobot EventBus 源码（版本 3.x）中的 `EventBus.java` 和 `SubscriberMethodFinder.java`。

要求：
1. 说明 `EventBus` 中的 `subscriptionsByEventType` 和 `typesBySubscriber` 两个 Map 各自的作用。
2. `SubscriberMethodFinder` 在没有编译期索引时，如何通过反射找到订阅方法？它是否缓存了反射结果？
3. 解释编译期索引（`SubscriberInfoIndex`）是如何消除运行时反射的。
4. 对比你的手写实现与 GreenRobot EventBus 在以下方面的差异：线程安全策略、反射缓存、异常处理、线程池管理。

---

## 习题 5：内存泄漏排查（场景思考题）

你的同事在使用你写的 EventBus 时，发现 `Activity` 销毁后仍然被泄漏。

经过排查，泄漏链如下：
`Activity` -> `EventBus` 订阅者 -> `EventBus` 实例 -> `Handler` -> `MessageQueue` -> 主线程 `Looper`。

要求：
1. 分析泄漏的根本原因：为什么 `Activity` 销毁后，EventBus 仍然持有它的引用？
2. 给出至少两种修复方案，并比较各自的优缺点。
3. 如果你在手写 EventBus 时已经要求用户必须在 `onDestroy()` 中调用 `unregister()`，为什么仍然可能泄漏？（提示：考虑 `ASYNC` 模式和 `Handler` post 的延迟消息）
4. 讨论：Lifecycle-aware 的 EventBus（自动在 `onDestroy` 时注销）是否是更好的设计？如何实现？

---

## 习题 6：事件继承与类型匹配（编码题）

你定义了以下事件类层次结构：

```java
class BaseEvent { }
class LoginEvent extends BaseEvent { }
class LogoutEvent extends BaseEvent { }
```

当前 EventBus 使用 `event.getClass() == subscribedType` 进行匹配。

要求：
1. 修改事件匹配逻辑，使得订阅 `BaseEvent` 的方法能同时收到 `LoginEvent` 和 `LogoutEvent`。
2. 讨论：这种继承匹配会带来什么性能开销？如果事件类型非常多，是否应该在注册时预先计算所有父类/接口的映射关系？
3. 如果同时支持精确匹配和继承匹配，API 应该如何设计？（例如 `@Subscribe` 增加一个 `sticky` 类似的布尔参数）

---

## 习题 7：从 EventBus 到 Kotlin Flow（设计分析题）

你的团队正在考虑用 Kotlin Flow 替代手写 EventBus。

要求：
1. 用 `MutableSharedFlow` 和 `MutableStateFlow` 分别实现一个简化版事件总线，对比两者在以下场景的差异：普通事件广播、粘性事件、多订阅者。
2. 从类型安全、生命周期感知、背压处理、线程切换四个维度，对比 Flow 与手写 EventBus。
3. 如果你的项目已经大量使用了手写 EventBus，给出一个渐进式迁移方案，要求风险可控、可回滚。
