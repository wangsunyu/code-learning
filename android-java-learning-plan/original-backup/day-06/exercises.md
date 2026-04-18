# 第六天课后习题

## 习题 1：手写线程安全单例（编码题）

你正在设计一个全局图片加载管理器 `ImageLoaderManager`，需要在整个应用生命周期内唯一存在，且支持延迟初始化。

要求：
1. 使用双重检查锁定（DCL）+ `volatile` 实现线程安全的单例。
2. 构造器中必须接收 `Context`，但只能持有 `ApplicationContext`，禁止持有 `Activity`。
3. 编写单元测试或主线程代码，验证多线程并发获取时只创建一个实例。
4. 讨论：如果该单例需要支持在 `Application.onCreate()` 之外被首次访问，DCL 是否是最佳选择？Kotlin 的 `by lazy` 与此有何异同？

---

## 习题 2：Builder 模式实战（编码题）

你需要为网络请求模块设计一个 `NetworkRequest` 类，参数较多且部分有默认值。

字段要求：
- `url` (String)
- `method` (String，默认 "GET")
- `headers` (Map<String, String>)
- `body` (byte[])
- `timeoutMs` (int，默认 10000)
- `retryCount` (int，默认 0)

要求：
1. 使用 Builder 模式实现 `NetworkRequest`，支持链式调用。
2. 在 `build()` 中校验 `url` 非空且 `method` 只能是 "GET" 或 "POST"。
3. 讨论：如果后续需要支持 `HttpRequest.Builder` 继承 `NetworkRequest.Builder`，当前设计会遇到什么问题？如何修改？
4. 对比 Java Builder 与 Kotlin 的命名参数 + 默认参数，从代码量和可读性角度分析各自的优劣。

---

## 习题 3：源码阅读 — LiveData 观察者（源码阅读题）

打开 `androidx/lifecycle/LiveData.java`。

要求：
1. `observe()` 方法在什么情况下会抛出 `IllegalArgumentException`？请给出两种具体场景。
2. `setValue()` 与 `postValue()` 的核心区别是什么？从线程安全和值覆盖风险两个角度分析。
3. `considerNotify()` 中如何判断观察者是否处于活跃状态？这个“活跃状态”对应生命周期的哪个阶段？
4. 如果你在一个后台线程中连续调用 5 次 `postValue()`，中间没有主线程消息处理，最终观察者会收到几次通知？为什么？

---

## 习题 4：模拟 OkHttp Interceptor 链（编码题）

你正在实现一个简化版的网络请求框架，需要支持责任链式的拦截器。

要求：
1. 定义 `Interceptor` 接口（`Response intercept(Chain chain)`）和 `Chain` 接口（`Request request()`、`Response proceed(Request request)`）。
2. 实现 `RealInterceptorChain`，使用递归方式将请求依次传递给下一个拦截器。
3. 实现两个具体拦截器：
   - `LoggingInterceptor`：在 `proceed` 前后打印请求 URL 和响应码。
   - `RetryInterceptor`：如果响应码 >= 500，最多重试 2 次。
4. 编写单元测试，验证请求按顺序经过拦截器，且重试逻辑生效。
5. 讨论：如果 `RetryInterceptor` 在重试时重新创建 `Request` 对象，责任链的 `index` 应该如何处理？

---

## 习题 5：RecyclerView 多类型 Adapter（设计分析题）

你正在实现一个支持多种 ViewType 的 `MultiTypeAdapter`，希望彻底消除 Adapter 中的 `switch-case`。

要求：
1. 设计 `ItemDelegate<T, VH>` 接口，包含 `isForViewType(T item, int position)`、`onCreateViewHolder(ViewGroup parent)`、`onBindViewHolder(VH holder, T item, int position)`。
2. 实现 `MultiTypeAdapter`，内部维护 `List<ItemDelegate>`，在 `getItemViewType` 中通过 `isForViewType` 匹配。
3. 编写单元测试或演示代码，验证两种不同 ViewType 的 item 能正确显示。
4. 讨论：如果列表中有 10 种 ViewType，每次 `getItemViewType` 都要遍历所有 Delegate，时间复杂度是否为问题？如何优化？

---

## 习题 6：单例与多进程（场景思考题）

你的应用配置了 `android:process=":remote"` 的 Service。

要求：
1. 解释为什么主进程和 `:remote` 进程中各自会有一份 `ImageLoaderManager` 单例实例。
2. 如果你需要在两个进程间共享图片缓存命中率统计，单例是否可行？应该使用什么机制？
3. 讨论：ContentProvider 的 `android:multiprocess="true"` 是否能解决多进程单例问题？为什么？

---

## 习题 7：设计模式综合运用（设计分析题）

你正在设计一个图片浏览应用，需求如下：

- 图片列表使用 RecyclerView 展示，支持普通图片和广告卡片两种布局。
- 点击普通图片进入全屏浏览，全屏模式下支持左右滑动切换。
- 网络层需要支持日志、缓存、重试三种拦截器。
- 全局图片加载器必须是单例，且支持生命周期感知（避免泄漏）。

要求：
1. 画出（文字描述即可）该应用中五大设计模式的应用位置。
2. 说明每种模式解决了什么具体问题。
3. 讨论：如果未来需要支持第三种布局（视频卡片），你的 Adapter 设计是否需要修改？修改成本有多高？
