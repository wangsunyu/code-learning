# 第七天习题逐题讲解与评分标准

## 评分标准（共 7 题，满分 100 分）

| 维度 | 权重 | 说明 |
|------|------|------|
| 核心编码能力 | 30% | EventBus 的数据结构、线程切换、粘性事件实现是否正确 |
| 源码阅读能力 | 20% | 对 GreenRobot EventBus 的索引、缓存、线程安全策略的理解是否准确 |
| 内存安全与泄漏排查 | 20% | 能否准确分析泄漏链、给出多种修复方案、评估生命周期感知设计 |
| 架构与迁移思维 | 20% | 事件继承匹配设计是否合理、Flow 替代方案是否务实 |
| 性能与工程化 | 10% | 线程池选型、反射缓存、并发安全是否有基本判断 |

---

## 习题 1：核心数据结构设计与线程安全

### 参考答案

```java
public class SimpleEventBus {
    private final Map<Class<?>, List<Subscription>> subscriptionsByEventType = new ConcurrentHashMap<>();

    public void register(Object subscriber) {
        Class<?> clazz = subscriber.getClass();
        for (Method method : clazz.getDeclaredMethods()) {
            Subscribe annotation = method.getAnnotation(Subscribe.class);
            if (annotation != null) {
                Class<?>[] params = method.getParameterTypes();
                if (params.length != 1) {
                    throw new IllegalArgumentException("@Subscribe must have exactly 1 parameter");
                }
                method.setAccessible(true);
                Class<?> eventType = params[0];
                subscriptionsByEventType
                    .computeIfAbsent(eventType, k -> new CopyOnWriteArrayList<>())
                    .add(new Subscription(subscriber, method, annotation.threadMode()));
            }
        }
    }

    public void unregister(Object subscriber) {
        for (List<Subscription> subs : subscriptionsByEventType.values()) {
            subs.removeIf(s -> s.subscriber == subscriber);
        }
    }
}
```

### 核心思路分析

- `CopyOnWriteArrayList` 的写操作（add/remove）会复制底层数组，读操作（遍历）无需加锁。这非常适合 EventBus 的 "读多写少" 场景：事件发布时频繁遍历订阅列表，而注册/注销相对较少。
- `ArrayList` 在并发遍历和修改时会抛出 `ConcurrentModificationException`。
- `Collections.synchronizedList` 虽然线程安全，但遍历仍需外部同步，性能不如 `CopyOnWriteArrayList`。

### 常见错误提醒

- 使用 `ArrayList` 导致并发修改崩溃。
- `unregister` 使用 `equals` 而不是 `==` 比较 subscriber 对象。虽然 `equals` 通常也能工作，但 `==` 更精确（避免用户重写了 `equals` 导致的误删）。
- 没有过滤静态方法，导致注册了不可用的静态订阅方法。

---

## 习题 2：线程切换实现

### 参考答案

```java
public class SimpleEventBus {
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService asyncExecutor = Executors.newCachedThreadPool();

    private void postToSubscription(Subscription sub, Object event) {
        switch (sub.threadMode) {
            case POSTING:
                invokeSubscriber(sub, event);
                break;
            case MAIN:
                if (Looper.myLooper() == Looper.getMainLooper()) {
                    invokeSubscriber(sub, event);
                } else {
                    mainHandler.post(() -> invokeSubscriber(sub, event));
                }
                break;
            case ASYNC:
                asyncExecutor.execute(() -> invokeSubscriber(sub, event));
                break;
        }
    }

    private void invokeSubscriber(Subscription sub, Object event) {
        try {
            sub.method.invoke(sub.subscriber, event);
        } catch (IllegalAccessException | InvocationTargetException e) {
            e.printStackTrace();
        }
    }
}
```

### 核心思路分析

- `MAIN` 模式需要判断当前线程，避免不必要的 `Handler.post`。
- `ASYNC` 模式将反射调用提交到线程池，避免阻塞发布线程。

**线程池改进**：

```java
new ThreadPoolExecutor(
    2, 4, 60L, TimeUnit.SECONDS,
    new ArrayBlockingQueue<>(100),
    r -> new Thread(r, "EventBus-Async-" + threadCount.incrementAndGet()),
    new ThreadPoolExecutor.CallerRunsPolicy()
);
```

有界队列 + `CallerRunsPolicy` 可以在事件洪峰时自然降速，防止创建过多线程导致 OOM。

### 常见错误提醒

- 在子线程中直接创建 `Handler` 而没有 `Looper.prepare()`，导致 `RuntimeException`。
- `ASYNC` 模式使用 `newCachedThreadPool()` 但没有关闭，应用退出时线程池中的线程仍在运行。
- `invokeSubscriber` 中没有捕获异常，导致一个订阅者的异常会中断后续订阅者的分发。

---

## 习题 3：粘性事件

### 参考答案

```java
private final Map<Class<?>, Object> stickyEvents = new ConcurrentHashMap<>();

public void postSticky(Object event) {
    synchronized (stickyEvents) {
        stickyEvents.put(event.getClass(), event);
    }
    post(event);
}

public void removeStickyEvent(Class<?> eventType) {
    synchronized (stickyEvents) {
        stickyEvents.remove(eventType);
    }
}

public void register(Object subscriber) {
    // ... 普通注册逻辑 ...
    // 粘性事件补发
    for (Map.Entry<Class<?>, Object> entry : stickyEvents.entrySet()) {
        Class<?> eventType = entry.getKey();
        if (isSubscribedTo(subscriber, eventType)) {
            List<Subscription> subs = subscriptionsByEventType.get(eventType);
            if (subs != null) {
                for (Subscription sub : subs) {
                    if (sub.subscriber == subscriber) {
                        postToSubscription(sub, entry.getValue());
                    }
                }
            }
        }
    }
}
```

### 核心思路分析

- `stickyEvents` 只保留每种事件类型的最后一个事件。新订阅者注册时，遍历 `stickyEvents`，找到匹配的事件类型并补发。
- 粘性事件长期驻留内存，如果事件对象很大（如包含 Bitmap 或大数据列表），会成为内存泄漏源。应提供 `removeStickyEvent` 和 `removeAllStickyEvents` 供业务层主动清理。
- 可以进一步限制：只允许特定类型的事件成为粘性事件（通过注解或白名单），防止滥用。

### 常见错误提醒

- 粘性事件补发时遍历了所有订阅者，而不是只补发给新注册的订阅者，导致已注册的订阅者重复收到事件。
- 没有提供 `removeStickyEvent` API，导致粘性事件无限累积。
- `stickyEvents` 没有加锁，在 `postSticky` 和 `register` 并发时可能出现数据竞争。

---

## 习题 4：源码对比 — GreenRobot EventBus

### 参考答案

1. **`subscriptionsByEventType`**：事件类型到订阅列表的映射，用于事件发布时快速查找订阅者。
   **`typesBySubscriber`**：订阅者到事件类型列表的映射，用于 `unregister` 时快速清理。

2. **反射扫描与缓存**：
   - `SubscriberMethodFinder.findUsingReflection` 遍历订阅者的所有方法，检查 `@Subscribe` 注解和参数个数。
   - 反射结果会被缓存到 `METHOD_CACHE`（`Map<Class<?>, List<SubscriberMethod>>`）中，避免对同一个类重复反射。

3. **编译期索引消除反射**：
   - 使用 APT 生成 `MyEventBusIndex`，其中包含每个订阅者类的 `SubscriberMethod` 元数据（方法名、参数类型、线程模式、优先级等）。
   - 运行时，如果 `EventBusBuilder` 配置了 `addIndex(myIndex)`，`SubscriberMethodFinder` 会直接从索引中读取，无需反射。

4. **手写实现与 GreenRobot EventBus 的差异**：
   - **线程安全**：GreenRobot 使用 `synchronized` 块保护 `subscriptionsByEventType` 的修改，而不是 `CopyOnWriteArrayList`。它在 `post` 时会对订阅列表做快照（`List<Subscription> subscriptions`），避免并发修改。
   - **反射缓存**：GreenRobot 缓存了 `SubscriberMethod`，而手写实现通常只缓存了 `Subscription`（在 Map 中）。
   - **异常处理**：GreenRobot 提供了 `SubscriberExceptionEvent`，允许全局捕获订阅方法异常，而不是简单打印堆栈。
   - **线程池管理**：GreenRobot 的 `AsyncPoster` 内部使用 `ExecutorService`，与手写实现类似，但提供了更灵活的配置接口。

### 常见错误提醒

- 认为 GreenRobot EventBus 完全不使用反射，忽略了无索引时的反射回退路径。
- 没有区分 `subscriptionsByEventType` 和 `typesBySubscriber` 的作用。
- 没有提到 GreenRobot 的 "订阅列表快照" 机制，误以为它使用 `CopyOnWriteArrayList`。

---

## 习题 5：内存泄漏排查

### 参考答案

**泄漏根本原因**：

`Activity` 作为订阅者注册到了 `EventBus` 中。`EventBus` 的 `subscriptionsByEventType` 持有 `Subscription`，而 `Subscription` 又持有 `subscriber`（即 Activity）的强引用。如果用户忘记调用 `unregister()`，或者 `unregister()` 没有正确清理，Activity 就无法被 GC 回收。

**修复方案**：

1. **强制要求 `unregister()`**：在文档和代码审查中强调生命周期管理。优点：零框架改动；缺点：依赖开发者自律，容易遗漏。
2. **使用 `WeakReference` 包装 subscriber**：
   ```java
   class Subscription {
       final WeakReference<Object> subscriberRef;
       ...
   }
   ```
   优点：即使忘记 unregister，Activity 也能被 GC；缺点：订阅方法可能在对象被回收后无法执行，且 `WeakReference.get()` 后若被 GC 会导致事件丢失。
3. **Lifecycle-aware 自动注销**：
   提供 `EventBus.getDefault().register(this, lifecycleOwner)`，在内部注册 `LifecycleObserver`，当 `ON_DESTROY` 事件触发时自动调用 `unregister()`。

**即使已调用 `unregister()`，为什么仍可能泄漏？**

- `ASYNC` 模式下，线程池中可能还有未执行完的任务，这些任务的 Runnable 闭包中持有 `Subscription`，而 `Subscription` 持有 Activity 引用。即使 `unregister()` 从 Map 中移除了 `Subscription`，已提交到线程池的任务仍然可能持有它。
- `MAIN` 模式下，`Handler` 的消息队列中可能还有未处理的 `post` 消息，这些消息的 `Runnable` 也持有 Activity 引用。

**解决方案**：在 `unregister()` 中，不仅要移除 Map 中的订阅，还要取消所有已提交但未执行的异步任务和 Handler 消息。

### 常见错误提醒

- 只提到忘记 `unregister`，没有分析 `ASYNC` 任务和 `Handler` 消息的延迟持有问题。
- 认为 `WeakReference` 是万能药，忽略了事件丢失的风险。
- 没有给出 Lifecycle-aware 的具体实现思路。

---

## 习题 6：事件继承与类型匹配

### 参考答案

修改 `post` 方法，在查找订阅列表时，不仅查找 `event.getClass()`，还查找其所有父类和接口：

```java
public void post(Object event) {
    Class<?> eventClass = event.getClass();
    List<Class<?>> eventTypes = lookupAllEventTypes(eventClass);
    for (Class<?> clazz : eventTypes) {
        List<Subscription> subs = subscriptionsByEventType.get(clazz);
        if (subs != null) {
            for (Subscription sub : subs) {
                postToSubscription(sub, event);
            }
        }
    }
}

private List<Class<?>> lookupAllEventTypes(Class<?> eventClass) {
    List<Class<?>> eventTypes = new ArrayList<>();
    Class<?> clazz = eventClass;
    while (clazz != null) {
        eventTypes.add(clazz);
        clazz = clazz.getSuperclass();
    }
    return eventTypes;
}
```

**性能开销**：

每次 `post` 都通过反射遍历父类，会有一定的开销。优化方案：在注册时预先计算并缓存每个事件类型的所有父类映射关系（如 `eventTypesCache`）。

**API 设计**：

可以在 `@Subscribe` 中增加一个参数：

```java
@Subscribe(threadMode = ThreadMode.MAIN, sticky = false, inherit = true)
public void onBaseEvent(BaseEvent event) { }
```

`inherit = false` 时只精确匹配，`inherit = true` 时支持继承匹配。

### 常见错误提醒

- 只修改了匹配逻辑，但没有考虑 `unregister` 和 `subscriptionsByEventType` 的键是否需要同步调整。
- 没有提到性能优化（缓存父类列表）。
- 继承匹配时没有过滤 `Object.class`，导致所有事件都匹配到 `Object` 参数的订阅方法。

---

## 习题 7：从 EventBus 到 Kotlin Flow

### 参考答案

**`MutableSharedFlow` 实现**：

```kotlin
class FlowEventBus {
    private val _events = MutableSharedFlow<Any>()
    val events = _events.asSharedFlow()

    suspend fun post(event: Any) {
        _events.emit(event)
    }

    inline fun <reified T> subscribe(scope: CoroutineScope, crossinline onEvent: (T) -> Unit) {
        scope.launch {
            events.filterIsInstance<T>().collect { onEvent(it) }
        }
    }
}
```

**`MutableStateFlow` 实现（粘性事件）**：

```kotlin
class StateEventBus<T> {
    private val _state = MutableStateFlow<T?>(null)
    val state = _state.asStateFlow()

    fun post(event: T) {
        _state.value = event
    }

    fun subscribe(scope: CoroutineScope, onEvent: (T) -> Unit) {
        scope.launch {
            state.filterNotNull().collect { onEvent(it) }
        }
    }
}
```

**对比**：

| 维度 | 手写 EventBus | Kotlin Flow |
|------|---------------|-------------|
| 类型安全 | 弱（运行时反射匹配） | 强（编译期泛型过滤） |
| 生命周期感知 | 需手动 unregister | 与 CoroutineScope 绑定，自动取消 |
| 背压处理 | 无（可能 OOM 或线程池饱和） | 有（SharedFlow 支持缓存策略和挂起） |
| 线程切换 | 手动 Handler/线程池 | `flowOn` / `Dispatchers` 声明式切换 |

**渐进式迁移方案**：

1. **低风险阶段**：在新模块或新功能中使用 Flow，旧模块继续使用 EventBus。两者通过适配器共存。（改动量：小）
2. **中风险阶段**：将高频改动的 EventBus 事件逐步替换为 Flow，保留 EventBus 作为全局事件的兜底。（改动量：中）
3. **高风险阶段**：全面移除 EventBus，统一使用 Flow。需要大规模修改订阅/发布代码，并更新单元测试和文档。（改动量：大）

### 常见错误提醒

- 认为 Flow 可以完全无缝替代 EventBus，忽略了 Java 模块和生命周期管理的差异。
- `SharedFlow` 没有配置 `replay` 或 `extraBufferCapacity`，导致事件在订阅者未准备好时丢失。
- 迁移方案过于激进，建议一次性全量替换，没有考虑双轨运行的缓冲价值。
