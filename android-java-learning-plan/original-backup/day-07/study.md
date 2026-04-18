# 第七天：周末项目 — 手写基于反射和注解的 EventBus（支持 MAIN/ASYNC 线程切换）

## 学习目标

1. 综合运用反射、注解、Handler/Looper、线程池等知识，从零实现一个简化版 EventBus。
2. 理解事件总线的核心数据结构、订阅者索引构建、事件分发与线程切换机制。
3. 通过手写实现，掌握编译期零依赖、纯运行时反射框架的设计边界与性能权衡。
4. 能够识别并修复 EventBus 类框架中常见的内存泄漏、并发修改、线程安全等问题。

---

## 核心概念一：EventBus 的整体架构

EventBus 是一种发布-订阅（Pub-Sub）模式的事件总线框架，解耦了事件发布者和订阅者。一个典型的 EventBus 包含以下核心组件：

- **事件（Event）**：任意 Java 对象，通常使用 POJO 或 data class。
- **订阅者（Subscriber）**：注册了事件监听的对象，通过注解标记订阅方法。
- **订阅方法（Subscriber Method）**：带有 `@Subscribe` 注解的方法，参数类型即为它监听的事件类型。
- **线程模式（ThreadMode）**：定义订阅方法在哪个线程执行。常见模式包括：
  - `POSTING`：在发布线程直接同步执行。
  - `MAIN`：切换到主线程执行。
  - `ASYNC`：在后台线程池异步执行。
- **事件总线（EventBus）**：负责维护订阅表、分发事件、管理线程切换。

---

## 核心概念二：订阅表的数据结构

EventBus 的核心数据结构是将**事件类型**映射到**订阅列表**：

```java
Map<Class<?>, List<Subscription>> subscriptionsByEventType
```

`Subscription` 封装了订阅者对象、目标方法、线程模式：

```java
class Subscription {
    final Object subscriber;
    final Method method;
    final ThreadMode threadMode;
}
```

当调用 `register(Object subscriber)` 时，EventBus 通过反射扫描订阅者的所有方法，找出带有 `@Subscribe` 注解且只有一个参数的方法，按事件类型分组存入 Map。

当调用 `post(Object event)` 时，EventBus 根据 `event.getClass()` 查找订阅列表，依次调用 `postToSubscription`。

**并发安全**：由于 `register` 和 `unregister` 可能与其他线程的 `post` 并发执行，订阅列表应使用 `CopyOnWriteArrayList`，或者对 Map 的读写操作加锁。

---

## 核心概念三：线程切换的实现

### MAIN 模式

`MAIN` 模式要求订阅方法在主线程执行。实现方式：

```java
private final Handler mainHandler = new Handler(Looper.getMainLooper());

private void postToSubscription(Subscription sub, Object event) {
    if (sub.threadMode == ThreadMode.MAIN) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            invokeSubscriber(sub, event);
        } else {
            mainHandler.post(() -> invokeSubscriber(sub, event));
        }
    }
}
```

- 如果当前已经是主线程，直接同步调用。
- 否则，通过 `Handler` 将调用 post 到主线程消息队列。

### ASYNC 模式

`ASYNC` 模式要求订阅方法在后台线程执行。实现方式：

```java
private final ExecutorService asyncExecutor = Executors.newCachedThreadPool();

private void postToSubscription(Subscription sub, Object event) {
    if (sub.threadMode == ThreadMode.ASYNC) {
        asyncExecutor.execute(() -> invokeSubscriber(sub, event));
    }
}
```

- 使用线程池执行任务。`newCachedThreadPool` 适合事件数量不确定的场景，但在高并发下可能创建大量线程。生产环境中更推荐使用有界线程池。

---

## 核心概念四：反射调用的安全与性能

EventBus 的运行时核心开销在于反射调用订阅方法：

```java
method.setAccessible(true);
method.invoke(subscriber, event);
```

- `setAccessible(true)` 在 Android 9+ 上对于公开方法通常没有问题，但对于私有/包私有方法，可能受到 Hidden API 限制。
- `Method.invoke` 的每次调用都涉及参数装箱/拆箱、访问检查、native 分发。虽然 EventBus 缓存了 `Method` 对象，但高频事件场景下（如每秒数百次），反射开销仍然显著。

优化方向（进阶）：

- **编译期索引**：GreenRobot EventBus 3.0+ 提供了 `EventBusAnnotationProcessor`，在编译期生成订阅者索引类（`SubscriberInfoIndex`），运行时通过索引查找订阅方法，完全避免反射。
- **MethodHandle / LambdaMetafactory**：在 Java 7+ 中，可以使用 `MethodHandle` 或生成 Lambda 代理来降低 `invoke` 开销，但 Android 上的兼容性和性能提升有限。

---

## 核心概念五：粘性事件（Sticky Event）

粘性事件是指：在订阅者注册之前就已经发布的事件，新订阅者注册后应自动收到最后一条事件。

实现方式：

```java
private final Map<Class<?>, Object> stickyEvents = new ConcurrentHashMap<>();

public void postSticky(Object event) {
    synchronized (stickyEvents) {
        stickyEvents.put(event.getClass(), event);
    }
    post(event);
}

public void register(Object subscriber) {
    // ... 注册普通订阅
    // 检查是否有粘性事件匹配
    for (Map.Entry<Class<?>, Object> entry : stickyEvents.entrySet()) {
        Class<?> eventType = entry.getKey();
        if (isSubscribedTo(subscriber, eventType)) {
            postToSubscription(..., entry.getValue());
        }
    }
}
```

粘性事件常用于场景如：用户登录状态、网络连接状态、配置信息——这些状态在订阅者注册前就已经确定，新订阅者需要立即获取当前状态。

---

## 源码分析：GreenRobot EventBus 的 `subscribe` 与 `postToSubscription`

GreenRobot EventBus 的 `subscribe` 方法：

1. 通过反射获取订阅者的所有 `Method`。
2. 过滤出带有 `@Subscribe` 注解且只有一个参数的方法。
3. 按事件类型 `parameterTypes[0]` 将 `Subscription` 存入 `subscriptionsByEventType`。
4. 同时维护 `typesBySubscriber`（每个订阅者订阅了哪些事件类型），以便 `unregister` 时快速清理。

`postToSubscription` 方法：

1. 根据 `threadMode` 决定执行路径。
2. `POSTING`：直接 `invokeSubscriber`。
3. `MAIN`：如果是主线程直接调用，否则通过 `Handler` post。
4. `ASYNC`：通过 `AsyncPoster`（内部使用线程池）异步执行。

---

## 源码分析：`SubscriberMethodFinder` 的索引构建逻辑

GreenRobot EventBus 3.0 引入了编译期索引优化：

- 使用 APT 生成 `MyEventBusIndex` 类，其中包含每个订阅者类的订阅方法元数据。
- 运行时，`SubscriberMethodFinder` 优先检查是否配置了索引。如果有索引，直接从索引中读取 `SubscriberMethod` 列表，完全跳过反射。
- 如果没有索引，回退到反射扫描。

索引类的生成逻辑：

```java
public class MyEventBusIndex implements SubscriberInfoIndex {
    private static final SubscriberInfo SUBSCRIBER_INFO = new SimpleSubscriberInfo(...);
    ...
}
```

这种设计将运行时反射开销降到了最低，是大型应用中 EventBus 性能优化的关键手段。

---

## 最佳实践

1. 使用 `CopyOnWriteArrayList` 存储订阅列表，避免 `register`/`unregister` 与 `post` 并发时的 `ConcurrentModificationException`。
2. 反射调用前设置 `method.setAccessible(true)`，减少访问检查开销。
3. `unregister()` 时必须精确移除当前对象的所有订阅方法，不能误删其他订阅者。
4. 事件类型匹配使用 `==`（精确类型）还是 `isAssignableFrom`（继承事件）取决于设计。GreenRobot EventBus 默认使用精确匹配，但可以通过配置支持继承事件。
5. 在 `Activity.onDestroy()` 或 `Fragment.onDestroy()` 中务必调用 `EventBus.getDefault().unregister(this)`，防止内存泄漏。
6. `ASYNC` 线程池应使用有界队列和 CallerRunsPolicy，避免高并发下创建过多线程。
7. 粘性事件应谨慎使用，只在真正需要“注册时补发最新状态”的场景下启用。粘性事件长期驻留内存，可能成为泄漏源。

---

## 常见坑点

1. **使用 `ArrayList` 导致并发修改崩溃**：`post` 遍历订阅列表时，另一个线程调用 `unregister` 修改了列表，抛出 `ConcurrentModificationException`。
2. **反射调用时未 `setAccessible(true)`**：在 Android 9+ 上，私有方法的反射调用可能被系统拒绝。
3. **线程池未做关闭处理**：`Activity` 销毁后，`ASYNC` 线程池中的任务仍在执行，可能持有 Activity 引用。
4. **事件类型匹配使用 `==` 而非 `equals`**：如果发布的是子类事件，而订阅的是父类参数，精确匹配会导致事件无法分发。应使用 `eventType.isAssignableFrom(subscribedType)` 或相反。
5. **粘性事件未清理**：长期积累的粘性事件会占用内存，且新订阅者注册时会触发不必要的回调。应提供 `removeStickyEvent` API。
6. **在主线程执行耗时操作**：`POSTING` 模式下，如果发布线程是主线程且订阅方法耗时，会直接阻塞主线程。应明确区分 `POSTING` 和 `ASYNC` 的使用场景。
7. **Handler 内存泄漏**：如果 `EventBus` 内部使用匿名内部类 `Handler`，且生命周期长于 Activity，可能间接泄漏 Activity。应确保 `EventBus` 的生命周期与 Application 一致，或使用 `WeakReference`。

---

## 知识延伸

- **RxBus**：基于 RxJava 的 EventBus 实现，利用 `Subject`（如 `PublishSubject`）作为事件流的总线。优点是天然支持背压、线程切换、组合操作；缺点是引入 RxJava 依赖，包体积较大。
- **Kotlin Flow 替代 EventBus**：`SharedFlow` 和 `StateFlow` 可以作为类型安全、生命周期感知的事件总线。`StateFlow` 天然支持粘性事件（保留最新值），`SharedFlow` 支持配置缓存和重放策略。对于 Kotlin 优先的项目，Flow 是 EventBus 的现代替代方案。
- **编译期索引 vs 运行时反射**：GreenRobot EventBus 的编译期索引思路与 ButterKnife、Dagger 类似，都是“用编译期代码生成替代运行时反射”。这是 Android 框架设计的黄金法则：能编译期做的事，绝不拖到运行时。
- **事件总线的架构边界**：EventBus 适合同一进程内、同一应用内的组件通信。跨进程通信应使用 `BroadcastReceiver`、`AIDL`、`Messenger` 或 `ContentProvider`。过度使用 EventBus 可能导致事件流难以追踪，形成“面条代码”。
