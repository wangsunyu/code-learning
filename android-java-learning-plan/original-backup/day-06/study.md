# 第六天：Android 源码中的设计模式（单例/Builder/适配器/观察者/责任链）

## 学习目标

1. 识别 Android Framework 和主流库中五大经典设计模式的源码实现细节。
2. 理解每种模式解决的问题、适用边界，以及在实际工程中的扩展方式。
3. 具备在代码审查和架构设计中正确运用这些模式的能力。
4. 通过手写简化版实现，加深对模式本质的理解，而不是停留在 UML 图层面。

---

## 核心概念一：单例模式（Singleton）

单例模式确保一个类只有一个实例，并提供一个全局访问点。Android 中最典型的单例包括 `Application` 实例和系统服务管理器（`WindowManager`、`ActivityManager`）。

**Android Framework 中的实现**：

`ContextImpl.java` 中获取系统服务：

```java
@Override
public Object getSystemService(String name) {
    return SystemServiceRegistry.getSystemService(this, name);
}
```

`SystemServiceRegistry` 使用静态 `HashMap` 缓存服务实例，本质上是 **注册表 + 单例的混合模式**。注意：Android 源码中的单例通常不是简单的 DCL（双重检查锁定），而是结合了 Service Manager 的进程级单例（通过 Binder 代理）。

**关键洞察**：

- `Application` 实例由 AMS（ActivityManagerService）创建，整个应用生命周期内唯一。
- 系统服务（如 `WindowManager`）在客户端进程中是 Binder 代理对象，虽然每个进程只有一个代理实例，但真正的服务实现运行在 system_server 进程中。
- 单例在 Android 中的最大风险是 **持有 Activity 引用**。如果单例缓存了 `Activity` 或 `View`，会导致整个 Activity 图无法被 GC 回收。

---

## 核心概念二：建造者模式（Builder）

Builder 模式在 Android 中无处不在：`AlertDialog.Builder`、`NotificationCompat.Builder`、`OkHttpClient.Builder`。它的核心价值在于：

1. **规避 Java 没有默认参数和命名参数的缺陷**。
2. **链式调用提升可读性**。
3. **将复杂对象的构造与表示分离**，构造过程可以逐步进行，并在 `build()` 时做统一校验。

**源码对比**：

`AlertDialog` 的 `P` 内部类（PhoneWindow 的 AlertController）通过 Builder 传入参数后统一组装视图树。Builder 并不直接创建 `AlertDialog`，而是将参数传递给 `AlertController`，由后者完成复杂的视图 inflation 和布局。

`OkHttpClient.Builder` 更进一步：它允许通过 `build()` 创建不可变的 `OkHttpClient` 实例，同时支持 `newBuilder()` 基于现有实例做派生修改。这种设计既保证了线程安全，又提供了灵活性。

---

## 核心概念三：适配器模式（Adapter）

`RecyclerView.Adapter` 是对象适配器的教科书级实现。它将数据集合（Model）适配为 `ViewHolder`（View），解耦了数据结构与视图呈现。

**进阶组合**：

- `ListAdapter` + `DiffUtil`：在适配器模式的基础上增加了差异计算策略（Strategy Pattern），只刷新变化的 item，避免全量 `notifyDataSetChanged`。
- `MultiTypeAdapter`（代理模式/Delegate 模式）：将不同 `ViewType` 的创建和绑定逻辑拆分到独立的 `ItemDelegate` 中，Adapter 本身不再包含任何 `switch-case`。

源码层面的关键接口：

```java
public abstract class RecyclerView.Adapter<VH extends RecyclerView.ViewHolder> {
    public abstract VH onCreateViewHolder(ViewGroup parent, int viewType);
    public abstract void onBindViewHolder(VH holder, int position);
    public abstract int getItemCount();
}
```

`ViewType` 是适配器模式中的类型标识，允许同一个 Adapter 管理多种视图形态。

---

## 核心概念四：观察者模式（Observer）

Android 中观察者模式的应用极为广泛：

- `OnClickListener`：View 的事件监听。
- `LiveData`：生命周期感知的观察者。
- `ContentObserver`：Uri 数据变化监听。
- `BroadcastReceiver`：跨进程观察者，基于 Binder。

**`LiveData` 源码核心**：

```java
@MainThread
public void observe(@NonNull LifecycleOwner owner, @NonNull Observer<? super T> observer) {
    LifecycleBoundObserver wrapper = new LifecycleBoundObserver(owner, observer);
    ObserverWrapper existing = mObservers.putIfAbsent(observer, wrapper);
    ...
    owner.getLifecycle().addObserver(wrapper);
}
```

`LifecycleBoundObserver` 实现了 `LifecycleEventObserver`，当生命周期变化时触发 `activeStateChanged()`，进而回调 `onChanged()`。这就是 LiveData 能够自动避免内存泄漏的核心机制：观察者的生命周期与宿主绑定，宿主销毁时自动移除观察。

---

## 核心概念五：责任链模式（Chain of Responsibility）

`OkHttp` 的 Interceptor 链是责任链模式的典范：

```java
Response response = chain.proceed(request);
```

每个 Interceptor 都可以决定是否将请求传递给下一个节点，或者在返回时修改 Response。这种设计使得缓存、重试、日志、签名等功能可以优雅地解耦。

**`RealInterceptorChain` 的递归实现**：

```java
public Response proceed(Request request) {
    if (index >= interceptors.size()) {
        throw new AssertionError();
    }
    RealInterceptorChain next = new RealInterceptorChain(
        interceptors, exchange, request, index + 1);
    Interceptor interceptor = interceptors.get(index);
    Response response = interceptor.intercept(next);
    ...
    return response;
}
```

关键设计点：

- 每个 interceptor 持有 `chain` 的引用，可以选择在 `proceed` 前后执行前置/后置逻辑。
- 如果某个 interceptor 不调用 `chain.proceed()`，请求链就此中断（如缓存命中时直接返回缓存响应）。

---

## 源码分析：SystemServiceRegistry 的单例注册表

`SystemServiceRegistry` 在类加载时初始化所有系统服务的创建器：

```java
static {
    registerService(Context.WINDOW_SERVICE, WindowManager.class,
        new CachedServiceFetcher<WindowManager>() {
            @Override
            public WindowManager createService(ContextImpl ctx) {
                return new WindowManagerImpl(ctx);
            }
        });
    ...
}
```

- `registerService` 将服务名、接口类和创建器存入静态 `HashMap`。
- `getSystemService` 根据服务名查找 `ServiceFetcher`，如果是 `CachedServiceFetcher`，则在首次创建后缓存实例。

这种设计的好处是：系统服务的创建是延迟的（首次使用时才创建），且创建逻辑与使用逻辑完全解耦。

---

## 源码分析：AlertDialog 的 Builder 与 AlertController

`AlertDialog.Builder` 的 `build()` 方法：

```java
public AlertDialog create() {
    final AlertDialog dialog = new AlertDialog(P, mContext, false);
    P.apply(dialog.mAlert);
    ...
    return dialog;
}
```

- `P` 是 `AlertController.AlertParams`，一个纯数据对象，存储了 Builder 收集的所有参数。
- `P.apply(dialog.mAlert)` 将参数应用到 `AlertController` 上，由 `AlertController` 负责具体的视图创建和布局。

这就是 Builder 模式的本质：Builder 负责参数收集，Director（`AlertController`）负责对象组装。

---

## 源码分析：OkHttp RealInterceptorChain

逐行解读 `RealInterceptorChain.proceed`：

1. `if (index >= interceptors.size())`：防御性检查，防止无限递归。
2. `RealInterceptorChain next = new RealInterceptorChain(..., index + 1)`：创建下一个链节点，index 递增。
3. `Interceptor interceptor = interceptors.get(index)`：获取当前节点对应的拦截器。
4. `Response response = interceptor.intercept(next)`：调用拦截器，传入下一个链节点。
5. 拦截器内部通常会调用 `next.proceed(request)`，从而进入下一个拦截器，形成递归调用链。
6. 最后一个拦截器是 `CallServerInterceptor`，它不再调用 `proceed`，而是直接发起网络请求。

这种递归式责任链的优点是代码简洁、职责清晰；缺点是如果拦截器过多，递归深度可能导致栈溢出（但在实际工程中，OkHttp 的默认拦截器数量远未达到栈极限）。

---

## 最佳实践

1. 单例避免持有 Activity 引用，始终使用 `ApplicationContext`。如果单例需要与 UI 交互，应使用 `WeakReference` 或生命周期感知组件。
2. Builder 模式适用于 4 个以上构造参数的对象。参数少于 3 个时，直接构造器更简洁。
3. `RecyclerView.Adapter` 配合 `DiffUtil` 使用，避免全量刷新。对于多类型列表，使用 Delegate 模式替代 `switch-case`。
4. Interceptor 职责单一，避免一个拦截器做太多事。日志、缓存、重试、签名应分别实现为独立的拦截器。
5. 使用 `LiveData` 时，始终在 `onDestroy()` 之前移除观察者（虽然 LiveData 有生命周期感知，但手动移除仍是良好习惯）。
6. 自定义 Builder 时，在 `build()` 中做参数校验（如非空检查、范围检查），尽早暴露错误。
7. 单例模式在多进程应用中失效（每个进程有独立的 JVM）。如果需要在多进程间共享状态，应使用 `ContentProvider`、`SharedPreferences`（已废弃）或 `MMKV` 等跨进程存储方案。

---

## 常见坑点

1. **单例模式在多进程应用中失效**：每个进程独立加载类，单例实例不共享。使用 `android:process` 时尤其要注意。
2. **Builder 模式忘记在 `build()` 中做参数校验**：导致运行时出现非法状态，调试困难。
3. **LiveData 在 `onDestroy` 前未移除观察者**：虽然 LiveData 有自动清理机制，但在某些自定义生命周期或 Fragment 嵌套场景中，仍可能泄漏。
4. **RecyclerView Adapter 中直接修改数据集而不通知**：会导致 `IndexOutOfBoundsException` 或视图与数据不一致。
5. **Interceptor 链中忘记 `return chain.proceed(request)`**：导致请求链中断，后续拦截器和网络请求都不会执行。
6. **滥用单例作为全局状态容器**：单例应该用于管理无状态服务或共享资源，而不是作为业务逻辑的临时数据中转站。
7. **Builder 返回 this 时类型擦除导致子类链式调用断裂**：如果 Builder 需要被继承，应使用泛型自引用（`Builder<T extends Builder<T>>`）或抽象方法。

---

## 知识延伸

- **MVI 与单向数据流**：在现代 Android 架构中，观察者模式被扩展为单向数据流（StateFlow、Compose 的 `remember` + `collectAsState`）。`ViewModel` 作为状态生产者，UI 作为状态消费者，本质上是观察者模式的大规模应用。
- **责任链与装饰器模式的区别**：装饰器模式是静态地包装对象，每个装饰器都增强同一接口的行为；责任链模式是动态地传递请求，每个节点可以选择处理或传递。OkHttp 的 Interceptor 更接近责任链，但某些场景下也可以看作装饰器。
- **Jetpack Compose 的重组机制**：Compose 使用观察者模式（`State`/`MutableState`）追踪依赖关系，当状态变化时，只有读取了该状态的 Composable 才会重组。这与传统 View 的 `invalidate()` 有本质不同。
- **AOSP 中的其他模式**：`Activity` 的生命周期回调是模板方法模式（`onCreate`、`onResume` 由子类实现）；`View` 的绘制流程是策略模式（`Canvas` 和 `Paint` 的组合）；`Binder` 的代理/存根是代理模式。
