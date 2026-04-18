# 第六天习题逐题讲解与评分标准

## 评分标准（共 7 题，满分 100 分）

| 维度 | 权重 | 说明 |
|------|------|------|
| 单例与 Builder 编码 | 25% | DCL 是否正确、Context 处理是否安全、Builder 校验是否完整 |
| 源码阅读能力 | 20% | LiveData 的线程安全、活跃状态、postValue 覆盖分析是否准确 |
| 责任链实现 | 20% | 递归链是否正确、拦截器顺序是否可控、重试逻辑是否合理 |
| 多类型 Adapter 设计 | 20% | Delegate 模式是否解耦、性能优化思路是否到位 |
| 架构综合运用 | 15% | 多进程问题分析、模式组合设计是否合理 |

---

## 习题 1：手写线程安全单例

### 参考答案

```java
public class ImageLoaderManager {
    private static volatile ImageLoaderManager sInstance;
    private final Context mAppContext;

    private ImageLoaderManager(Context context) {
        mAppContext = context.getApplicationContext();
    }

    public static ImageLoaderManager getInstance(Context context) {
        if (sInstance == null) {
            synchronized (ImageLoaderManager.class) {
                if (sInstance == null) {
                    sInstance = new ImageLoaderManager(context);
                }
            }
        }
        return sInstance;
    }
}
```

### 核心思路分析

- `volatile` 防止指令重排序，确保其他线程不会拿到半初始化的对象。
- `context.getApplicationContext()` 保证不持有 Activity，避免内存泄漏。
- DCL 在首次初始化后无锁，性能优于 `synchronized` 静态方法。

**DCL vs Kotlin `by lazy`**：

- Kotlin `by lazy(LazyThreadSafetyMode.SYNCHRONIZED)` 底层也是 DCL + `volatile`，与 Java DCL 等价。
- `by lazy` 更简洁，但默认是 SYNCHRONIZED 模式，不适合需要传递构造参数的场景（如需要 Context）。

### 常见错误提醒

- 忘记加 `volatile`，导致潜在的半初始化问题。
- 直接保存传入的 `Activity` 作为 `mAppContext`。
- 使用 `synchronized` 包裹整个 `getInstance` 方法，导致每次调用都有锁开销。

---

## 习题 2：Builder 模式实战

### 参考答案

```java
public class NetworkRequest {
    private final String url;
    private final String method;
    private final Map<String, String> headers;
    private final byte[] body;
    private final int timeoutMs;
    private final int retryCount;

    private NetworkRequest(Builder builder) {
        this.url = builder.url;
        this.method = builder.method;
        this.headers = new HashMap<>(builder.headers);
        this.body = builder.body;
        this.timeoutMs = builder.timeoutMs;
        this.retryCount = builder.retryCount;
    }

    public static class Builder {
        private String url;
        private String method = "GET";
        private Map<String, String> headers = new HashMap<>();
        private byte[] body;
        private int timeoutMs = 10000;
        private int retryCount = 0;

        public Builder url(String url) { this.url = url; return this; }
        public Builder method(String method) { this.method = method; return this; }
        public Builder addHeader(String key, String value) { this.headers.put(key, value); return this; }
        public Builder body(byte[] body) { this.body = body; return this; }
        public Builder timeoutMs(int timeoutMs) { this.timeoutMs = timeoutMs; return this; }
        public Builder retryCount(int retryCount) { this.retryCount = retryCount; return this; }

        public NetworkRequest build() {
            if (url == null || url.isEmpty()) {
                throw new IllegalArgumentException("URL is required");
            }
            if (!"GET".equals(method) && !"POST".equals(method)) {
                throw new IllegalArgumentException("Unsupported method: " + method);
            }
            return new NetworkRequest(this);
        }
    }
}
```

### 核心思路分析

- Builder 返回 `this` 实现链式调用。
- `build()` 中的参数校验在对象创建前拦截非法状态。
- 如果需要支持继承，当前设计会遇到类型擦除问题：子类 Builder 的 `build()` 返回子类类型时，父类 Builder 的方法返回类型是父类 Builder，导致链式调用断裂。

**解决方案**：使用泛型自引用（F-bounded polymorphism）：

```java
public abstract class Request<T extends Request<T>> {
    public abstract static class Builder<T extends Builder<T>> {
        protected abstract T self();
        // 每个 setter 返回 self()
    }
}
```

### 常见错误提醒

- `build()` 中没有做参数校验，导致运行时出现非法对象。
- `headers` 直接引用 Builder 中的 `HashMap`，导致外部修改 Builder 后影响已构建的 `NetworkRequest`。
- 没有考虑继承场景下的类型安全问题。

---

## 习题 3：源码阅读 — LiveData 观察者

### 参考答案

1. `observe()` 抛出 `IllegalArgumentException` 的两种场景：
   - 当 `owner` 的生命周期状态已经是 `DESTROYED` 时。
   - 当同一个 `Observer` 实例被重复注册到同一个 `LiveData` 时。

2. `setValue()` 与 `postValue()` 的区别：
   - `setValue()`：必须在主线程调用，直接同步通知所有活跃观察者。没有值覆盖风险。
   - `postValue()`：可以在任何线程调用，内部通过 `Handler` 将值 post 到主线程。如果连续多次调用 `postValue()`，由于 `Handler` 的消息队列合并机制，只有最后一次的值会被保留，中间的值会丢失。

3. `considerNotify()` 中的活跃状态判断：
   - 调用 `observer.shouldBeActive()`，其实现是判断宿主生命周期是否至少为 `STARTED`。因此，只有当 Activity/Fragment 处于 `STARTED` 或 `RESUMED` 状态时，观察者才会收到通知。

4. 连续 5 次 `postValue()` 的结果：
   - 最终观察者只会收到 **1 次** 通知。因为 `postValue()` 使用了一个 `volatile Object mPendingData` 和一个 `Runnable` 向主线程 post 消息。如果前一次 post 的 `Runnable` 尚未执行，后续的 `postValue()` 只会覆盖 `mPendingData`，不会重复 post `Runnable`。

### 常见错误提醒

- 认为 `postValue()` 和 `setValue()` 完全等价，忽略了 `postValue()` 的值覆盖问题。
- 没有提到 `DESTROYED` 状态和重复注册两种抛异常场景。
- 误以为 `considerNotify()` 的活跃状态是 `RESUMED`，实际上是 `STARTED`。

---

## 习题 4：模拟 OkHttp Interceptor 链

### 参考答案

```java
public interface Interceptor {
    Response intercept(Chain chain);

    interface Chain {
        Request request();
        Response proceed(Request request);
    }
}

class RealInterceptorChain implements Interceptor.Chain {
    private final List<Interceptor> interceptors;
    private final Request request;
    private final int index;

    RealInterceptorChain(List<Interceptor> interceptors, Request request, int index) {
        this.interceptors = interceptors;
        this.request = request;
        this.index = index;
    }

    @Override
    public Request request() { return request; }

    @Override
    public Response proceed(Request request) {
        if (index >= interceptors.size()) {
            return new Response(request.url, 200, "OK"); // mock server
        }
        RealInterceptorChain next = new RealInterceptorChain(interceptors, request, index + 1);
        Interceptor interceptor = interceptors.get(index);
        return interceptor.intercept(next);
    }
}
```

### 核心思路分析

- 递归式责任链通过 `index` 控制当前节点，每次 `proceed` 创建 `index + 1` 的新链节点。
- `RetryInterceptor` 在重试时应重新调用 `chain.proceed(request)`。由于 `proceed` 会基于当前 `index` 创建下一个链节点，重试时自然会从当前拦截器的下一个节点继续执行，不会导致无限递归。

### 常见错误提醒

- `RetryInterceptor` 重试时直接调用 `intercept` 而不是 `chain.proceed`，导致跳过下游拦截器。
- 忘记在 `proceed` 中检查 `index >= interceptors.size()`，导致 `ArrayIndexOutOfBoundsException`。
- 拦截器顺序配置错误，导致日志拦截器记录不到重试后的响应。

---

## 习题 5：RecyclerView 多类型 Adapter

### 参考答案

```java
public interface ItemDelegate<T, VH extends RecyclerView.ViewHolder> {
    boolean isForViewType(T item, int position);
    VH onCreateViewHolder(ViewGroup parent);
    void onBindViewHolder(VH holder, T item, int position);
}

public class MultiTypeAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private final List<Object> items = new ArrayList<>();
    private final List<ItemDelegate<?, ?>> delegates = new ArrayList<>();

    public <T, VH extends RecyclerView.ViewHolder> void addDelegate(ItemDelegate<T, VH> delegate) {
        delegates.add(delegate);
    }

    @Override
    public int getItemViewType(int position) {
        Object item = items.get(position);
        for (int i = 0; i < delegates.size(); i++) {
            ItemDelegate delegate = delegates.get(i);
            if (delegate.isForViewType(item, position)) {
                return i;
            }
        }
        throw new IllegalArgumentException("No delegate for position " + position);
    }

    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        return delegates.get(viewType).onCreateViewHolder(parent);
    }

    @Override
    @SuppressWarnings("unchecked")
    public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
        ItemDelegate delegate = delegates.get(getItemViewType(position));
        delegate.onBindViewHolder(holder, items.get(position), position);
    }

    @Override
    public int getItemCount() { return items.size(); }
}
```

### 核心思路分析

- `getItemViewType` 返回 delegate 的索引，因此 `onCreateViewHolder` 和 `onBindViewHolder` 可以直接通过 `viewType` 定位到对应的 delegate。
- 时间复杂度：如果 delegate 数量很多（如 10+），每次 `getItemViewType` 遍历所有 delegate 的 `isForViewType` 可能成为瓶颈。优化方案：
  - 使用 `Map<Class<?>, ItemDelegate>` 直接根据 item 类型查找 delegate，将复杂度降为 O(1)。
  - 或者要求 item 实现一个 `getViewType()` 接口，直接返回 viewType。

### 常见错误提醒

- `onBindViewHolder` 中没有根据 `holder.getItemViewType()` 或 `getItemViewType(position)` 获取 delegate，而是硬编码了某个 delegate。
- `isForViewType` 实现不互斥，导致多个 delegate 同时匹配，引发不可预期的 viewType。
- 没有处理 `ViewHolder` 的泛型类型安全，导致编译器 unchecked warning。

---

## 习题 6：单例与多进程

### 参考答案

1. **为什么多进程会有多份单例**：
   Android 中每个进程有独立的 Dalvik/ART 运行时和地址空间，类加载器也是独立的。当 `:remote` Service 启动时，系统会 fork 一个新的进程并重新加载应用代码，因此 `ImageLoaderManager` 的静态字段 `sInstance` 会在新进程中重新初始化为 `null`，形成第二个单例实例。

2. **跨进程共享缓存命中率**：
   单例不可行。应使用以下机制之一：
   - `ContentProvider` + SQLite：跨进程查询和写入统计数据。
   - `AIDL` / `Messenger`：主进程和 `:remote` 进程通过 Binder IPC 通信，由主进程统一维护统计。
   - `MMKV`（`MULTI_PROCESS_MODE`）：基于 mmap 的跨进程键值存储，适合高频读写的小数据。

3. **`android:multiprocess="true"`**：
   不能解决单例问题。`multiprocess="true"` 的含义是：如果多个进程请求启动该 ContentProvider，系统会在每个进程中创建一个 ContentProvider 实例。它并没有让多个进程共享同一个实例，反而加剧了多实例问题。

### 常见错误提醒

- 认为单例在 Android 中是进程唯一的，忽略了多进程的影响。
- 建议使用 `SharedPreferences` 跨进程共享数据，但 `SharedPreferences` 不支持可靠的多进程模式（`MODE_MULTI_PROCESS` 已在 API 23 废弃）。
- 混淆 `multiprocess="true"` 与跨进程共享实例的概念。

---

## 习题 7：设计模式综合运用

### 参考答案

**五大设计模式的应用位置**：

1. **单例模式**：`ImageLoaderManager` 全局唯一实例，管理图片缓存和请求队列。
2. **Builder 模式**：`ImageRequest`（或 `DisplayImageOptions`）使用 Builder 配置图片加载参数（占位图、错误图、裁剪模式等）。
3. **适配器模式**：`RecyclerView.Adapter` 将图片数据列表适配为 `ImageViewHolder` 和 `AdViewHolder`。
4. **观察者模式**：`LiveData` 或自定义监听器，在图片加载完成后通知 UI 更新；全屏浏览的 ViewPager 页面切换监听也是观察者模式。
5. **责任链模式**：网络层的 `OkHttp` Interceptor 链，依次处理日志、缓存、重试、签名。

**解决的问题**：

- 单例：避免重复创建昂贵的资源管理器。
- Builder：简化复杂对象的构造，支持链式配置。
- 适配器：解耦数据结构与视图呈现，支持多种布局。
- 观察者：实现数据到 UI 的自动同步，避免手动回调泄漏。
- 责任链：将横切关注点（日志、缓存、重试）从核心网络请求中解耦。

**扩展第三种布局（视频卡片）**：

如果使用了 Delegate 模式，只需要新增一个 `VideoItemDelegate` 并注册到 `MultiTypeAdapter` 中，Adapter 本身不需要任何修改。修改成本极低，符合开闭原则。

### 常见错误提醒

- 只列出了模式名称，没有结合具体场景说明应用位置。
- 认为增加新布局需要修改 Adapter 的 `switch-case`，说明没有使用 Delegate 模式。
- 将责任链与装饰器模式混淆，没有解释 OkHttp Interceptor 的传递/中断特性。
