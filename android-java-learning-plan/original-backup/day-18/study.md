# 第十八天：OkHttp 拦截器链架构、连接池管理、缓存策略源码分析

## 学习目标

1. 深入理解 OkHttp 的拦截器链（Interceptor Chain）设计模式与职责划分，能够手写自定义拦截器并正确定位其在链中的位置。
2. 掌握连接池（ConnectionPool）的复用、清理与 HTTP/2 多路复用机制，能够根据业务场景调优连接池参数。
3. 通过源码分析 Cache 策略的磁盘存储结构、条件请求（Conditional Request）实现与缓存失效逻辑。
4. 建立基于 OkHttp 的高性能网络层最佳实践，能够排查网络层的性能瓶颈与异常问题。

## 核心概念

### 一、拦截器链架构

OkHttp 的请求处理采用经典的责任链模式（Chain of Responsibility），将一次完整的网络请求拆分为 5 个内置拦截器，按顺序执行：

1. **RetryAndFollowUpInterceptor**：处理重试、重定向、超时恢复。当服务器返回 3xx 重定向或连接断开时，该拦截器会重新构建请求并再次调用 `chain.proceed()`。
2. **BridgeInterceptor**：补全请求头（`Content-Type`、`Content-Length`、`Cookie`、`User-Agent` 等），处理 Gzip 解压与响应头转换。它是应用层协议与 HTTP 协议之间的桥梁。
3. **CacheInterceptor**：根据 `CacheStrategy` 决定使用缓存、请求网络或发起条件请求（`If-Modified-Since` / `If-None-Match`）。收到 304 响应时，将网络响应头与缓存响应头合并后返回。
4. **ConnectInterceptor**：从 `ConnectionPool` 获取或创建 `RealConnection`，完成 TCP + TLS 握手。它是网络层与传输层的分界点。
5. **CallServerInterceptor**：向服务器发送请求体并读取响应体。这是链的最后一个节点，直接与服务端交互。

自定义拦截器分为两类：
- **Application Interceptor**（第 1 层，通过 `addInterceptor()` 添加）：不观察重试和重定向，适合处理公共头、签名、日志打印。
- **Network Interceptor**（第 5 层之后，通过 `addNetworkInterceptor()` 添加）：可观察原始网络流量（包括重定向后的真实请求），适合网络调试与流量分析。

### 二、ConnectionPool 管理

`ConnectionPool` 是 OkHttp 连接复用的核心，默认参数：
- **最大空闲连接数**：5 个。
- **保活时间**：5 分钟。
- **HTTP/2 多路复用**：同一 `RealConnection` 可承载多个并发 `Stream`（通过 `Http2Connection` 的流 ID 分配）。

`RealConnectionPool` 使用 `ConcurrentLinkedQueue<RealConnection>`（或 `ArrayDeque`，视版本而定）存储连接，并通过 `ScheduledExecutorService`（`cleanupQueue`）周期性清理超时连接。当连接上的所有 `Stream` 结束后，若未达到最大空闲数，则进入保活队列；否则立即移除。

`ExchangeFinder.findConnection()` 中的三次尝试：
1. **复用当前 Call 已分配的 Connection**：若当前请求已绑定连接，直接复用。
2. **遍历 ConnectionPool 寻找可复用连接**：地址匹配（host + port + proxy + ConnectionSpec）、未达并发上限、未被标记为 `noNewExchanges`。
3. **新建 RealConnection**：若池内无可用连接，新建 `RealConnection` 并加入池，执行 TCP + TLS 握手。

### 三、Cache 策略与磁盘结构

OkHttp Cache 基于 LRU 磁盘缓存（`DiskLruCache`），每个响应存储为 2 个文件：
- **Entry 元数据**：请求头、响应头、缓存策略摘要（如 `Cache-Control`、`ETag`、`Last-Modified`）。
- **Entry 响应体**：实际的响应数据。

`CacheStrategy` 根据以下头部决定缓存行为：
- **`Cache-Control: max-age`**：缓存有效时长。
- **`Expires`**：缓存过期时间。
- **`Last-Modified`** 与 **`If-Modified-Since`**：基于修改时间的条件请求。
- **`ETag`** 与 **`If-None-Match`**：基于内容标识的条件请求。

三种缓存决策：
- **Network**：直接请求网络（缓存不存在或已过期且需要验证）。
- **Cache**：直接返回缓存（`max-age` 未过期且不要求验证）。
- **Conditional**：携带验证头发起请求，服务器返回 304 时更新缓存头并返回缓存体。

## 源码分析

### 拦截器链核心逻辑（逐行解读）

```java
// RealCall.java
Response getResponseWithInterceptorChain() throws IOException {
    List<Interceptor> interceptors = new ArrayList<>();
    interceptors.addAll(client.interceptors());        // Application Interceptors
    interceptors.add(new RetryAndFollowUpInterceptor(client));
    interceptors.add(new BridgeInterceptor(client.cookieJar()));
    interceptors.add(new CacheInterceptor(client.cache()));
    interceptors.add(new ConnectInterceptor(client));
    interceptors.addAll(client.networkInterceptors()); // Network Interceptors
    interceptors.add(new CallServerInterceptor(forWebSocket));

    Interceptor.Chain chain = new RealInterceptorChain(...);
    return chain.proceed(originalRequest);
}
```
- `client.interceptors()` 获取用户自定义的 Application 拦截器，放在最前面。
- 5 个内置拦截器按固定顺序加入。
- `client.networkInterceptors()` 放在 `ConnectInterceptor` 之后、`CallServerInterceptor` 之前，确保能观察到实际网络流量。
- `RealInterceptorChain` 的 `proceed()` 方法会创建新的 `RealInterceptorChain(this, index + 1, ...)`，将 `index` 递增后传递给下一个拦截器。

```java
// RealInterceptorChain.java
@Override public Response proceed(Request request) throws IOException {
    if (index >= interceptors.size()) throw new AssertionError();
    calls++;
    ...
    RealInterceptorChain next = new RealInterceptorChain(interceptors, transmitter, exchange,
        index + 1, request, call, connectTimeout, readTimeout, writeTimeout);
    Interceptor interceptor = interceptors.get(index);
    Response response = interceptor.intercept(next);
    ...
    return response;
}
```
- `index + 1` 确保下一个拦截器拿到的是链中的下一个节点。
- 若某个拦截器没有调用 `chain.proceed(request)`，责任链中断，后续拦截器（包括网络请求）不会执行。这可用于短路逻辑（如本地缓存直接返回）。

### ConnectionPool 复用逻辑（逐行解读）

```java
// RealConnectionPool.java
boolean connectionBecameIdle(RealConnection connection) {
    if (connection.noNewExchanges || maxIdleConnections == 0) {
        connections.remove(connection);
        return true;
    }
    cleanupQueue.schedule(cleanupTask, keepAliveDurationNs);
    return false;
}
```
- `noNewExchanges` 表示该连接不再接受新流（如 HTTP/1.1 的单个请求已完成，或连接被服务器关闭）。
- `maxIdleConnections == 0` 表示连接池被禁用，任何空闲连接都应立即移除。
- 若连接进入空闲状态且池未满，则通过 `cleanupQueue` 调度延迟清理任务，保活时间为 5 分钟。

### Cache 条件请求（逐行解读）

```java
// CacheInterceptor.java
if (networkRequest != null && cacheResponse != null) {
    if (networkResponse.code() == HTTP_NOT_MODIFIED) {
        Response.Builder builder = cacheResponse.newBuilder()
            .headers(combine(cacheResponse.headers(), networkResponse.headers()));
        return builder.build();
    }
}
```
- `networkRequest` 不为 null 表示需要发起网络请求（可能是直接请求，也可能是条件请求）。
- `cacheResponse` 不为 null 表示本地有缓存副本。
- 当服务器返回 304（Not Modified）时，OkHttp 将网络响应头与缓存响应头合并（网络头优先），更新缓存元数据，避免重新下载响应体。

## 最佳实践

1. **统一添加 Application Interceptor 处理公共头**（如 `User-Agent`、`Authorization`、签名），避免在每个接口重复设置。
2. **Network Interceptor 仅用于调试或流量分析**，不要修改请求体大小或编码，否则可能破坏协议一致性。
3. **合理设置 ConnectionPool 参数**：高并发短连接场景可适当增大 `maxIdleConnections`（如 10~20）和 `keepAliveDuration`（如 10 分钟）。
4. **Cache 配置必须与后端 `Cache-Control` 配合**，对动态接口设置 `Cache-Control: no-cache`，对静态资源设置 `max-age=86400`。
5. **离线缓存策略应在 Application Interceptor 中实现**，根据网络可用性动态改写 `Cache-Control` 头（如 `max-stale=7d`）。

## 常见坑点

1. **同步 `OkHttpClient` 调用会阻塞当前线程**，在 Android 主线程直接调用 `execute()` 会抛出 `NetworkOnMainThreadException`。
2. **默认不启用磁盘缓存**，必须通过 `new OkHttpClient.Builder().cache(new Cache(cacheDir, maxSize))` 显式配置。
3. **HTTP/2 的流控窗口可能导致大文件上传阻塞**，需关注 `OkHttp` 的写入超时设置（`writeTimeout`）。
4. **自定义 Interceptor 中错误地修改 `Content-Length`** 会导致 `BridgeInterceptor` 与服务器对不上，引发协议错误。
5. **在 Network Interceptor 中做签名或加解密** 会导致重定向请求被重复处理，应在 Application Interceptor 中完成。

## 知识延伸

- **TLS 1.3 与 Session Resumption**：启用 TLS 1.3 可将握手从 2-RTT 降至 1-RTT，配合 Session Resumption 甚至可实现 0-RTT，显著降低短连接场景下的握手开销。
- **HTTP/3 (QUIC)**：基于 UDP 的 QUIC 协议彻底解决了 TCP 队头阻塞（HOL）问题，OkHttp 目前通过 `okhttp-quic` 模块实验性支持，未来将成为移动网络的主流选择。
- **连接池监控**：可通过 `ConnectionPool.connectionCount()` 和 `ConnectionPool.idleConnectionCount()` 监控连接池状态，结合 APM 工具分析连接泄漏。
- **OkHttp 的事件监听（EventListener）**：相比拦截器，`EventListener` 提供更细粒度的连接生命周期回调（`connectStart`、`secureConnectEnd`、`connectionAcquired` 等），适合性能埋点与网络诊断。
