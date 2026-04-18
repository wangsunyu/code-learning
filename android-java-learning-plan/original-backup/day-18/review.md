# 第十八天 作业批改标准

## 评分维度（满分 100）

| 维度 | 权重 | 评分标准 |
|------|------|----------|
| 源码阅读 | 20% | 准确描述 `index + 1` 传递、`findConnection` 的三次尝试、`Deque<RealConnection>` 与 `cleanupQueue` 的协作机制。 |
| 签名拦截器 | 20% | 代码能正确读取参数/FormBody 并计算 MD5，不破坏请求体；对 MultipartBody 至少提供兼容处理（如跳过或读取摘要）。 |
| 缓存策略 | 20% | 能区分 `Cache-Control` 与拦截器改写方案的适用边界；离线缓存设计合理；正确回答默认缓存行为。 |
| 性能分析 | 20% | 连接池参数调整有据可依，HTTP/2 利弊分析到位，提及 ConnectionSpec、Session Resumption、TLS 1.3 等加分。 |
| 场景思考 | 20% | 拦截器定位合理，能区分 Application 与 Network Interceptor 的适用边界，日志设计符合金融类 App 的安全要求。 |

## 逐题讲解

### 练习 1：源码阅读

**参考答案：**

1. `RealInterceptorChain.proceed()` 创建新的 `RealInterceptorChain(this, index + 1, ...)`，将 `index` 递增后传递给下一个拦截器。若拦截器不调用 `proceed()`，责任链中断，后续拦截器（包括网络请求）不会执行。适合利用这一特性的场景：本地缓存拦截器在命中缓存时直接返回缓存响应，无需继续向下传递。
2. `findConnection()` 的三次尝试：
   - 第一次：尝试复用当前 `Call` 已分配的 `Connection`（若该 Call 之前已建立连接）。
   - 第二次：遍历 `ConnectionPool` 寻找可复用的空闲连接（地址匹配、未达并发上限、未被标记 `noNewExchanges`）。
   - 第三次：若池内无可用连接，新建 `RealConnection` 并加入池，执行 TCP + TLS 握手。
3. `ConnectionPool` 使用 `ConcurrentLinkedQueue`（或 `ArrayDeque`）存储连接，通过 `cleanupQueue`（`ScheduledExecutorService`）在连接空闲时调度清理任务。`connectionBecameIdle()` 返回 true 表示连接已被立即移除（如池满或禁用保活）；返回 false 表示连接进入空闲保活队列，等待 `cleanupTask` 在超时后清理。

**核心思路分析：**
本题考查对 OkHttp 核心调度机制的理解。`index + 1` 是责任链模式的关键，理解这一点才能正确编写自定义拦截器。`findConnection()` 的三次尝试体现了 OkHttp 对连接复用的极致追求。

**常见错误提醒：**
- 误以为 `index` 是全局递增的，实际上每次 `proceed()` 都会创建新的 Chain 实例。
- 将 `cleanupRunnable` 说成是遍历所有连接后立即清理，实际上是通过 `ScheduledExecutorService` 延迟调度。

### 练习 2：编码实践

**参考答案骨架：**

```java
public class SignInterceptor implements Interceptor {
    private final String secretKey;

    public SignInterceptor(String secretKey) {
        this.secretKey = secretKey;
    }

    @NonNull
    @Override
    public Response intercept(@NonNull Chain chain) throws IOException {
        Request request = chain.request();
        long timestamp = System.currentTimeMillis() / 1000;
        String sign = computeSign(request, timestamp);
        Request newRequest = request.newBuilder()
            .header("X-Timestamp", String.valueOf(timestamp))
            .header("X-Sign", sign)
            .build();
        return chain.proceed(newRequest);
    }

    private String computeSign(Request request, long timestamp) {
        Map<String, String> params = new TreeMap<>();
        if (request.url().querySize() > 0) {
            for (int i = 0; i < request.url().querySize(); i++) {
                params.put(request.url().queryParameterName(i), request.url().queryParameterValue(i));
            }
        }
        if (request.body() instanceof FormBody) {
            FormBody formBody = (FormBody) request.body();
            for (int i = 0; i < formBody.size(); i++) {
                params.put(formBody.name(i), formBody.value(i));
            }
        } else if (request.body() instanceof MultipartBody) {
            MultipartBody multipart = (MultipartBody) request.body();
            for (int i = 0; i < multipart.size(); i++) {
                MultipartBody.Part part = multipart.part(i);
                // 只读取 Headers 中的摘要信息，不消费流
                String name = part.headers().get("Content-Disposition");
                if (name != null) {
                    params.put("part_" + i, name);
                }
            }
        }
        params.put("timestamp", String.valueOf(timestamp));
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : params.entrySet()) {
            sb.append(e.getKey()).append("=").append(e.getValue()).append("&");
        }
        sb.append("secretKey=").append(secretKey);
        return md5(sb.toString());
    }

    private String md5(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] digest = md.digest(input.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
```

**核心思路分析：**
签名拦截器的核心要求是“不破坏请求体”。`FormBody` 可以安全读取，但 `MultipartBody` 的 `body()` 是流式数据，直接 `writeTo()` 会消费流。因此，对 `MultipartBody` 应采取保守策略，只读取 Headers 或跳过签名。

**常见错误提醒：**
- 在 `Network Interceptor` 中做签名，导致重试请求被重复签名或签名参数不一致。
- 直接 `request.body().writeTo(someBuffer)` 消费了请求体，导致后续发送时 body 为空。
- 未处理 `MultipartBody`，导致签名计算时崩溃。

### 练习 3：缓存策略设计

**参考答案要点：**

1. 对 `/api/news/list`：在 Application Interceptor 中检测网络可用性，若离线则强制添加 `Cache-Control: max-stale=604800`（7 天），允许使用过期缓存。
2. 对 `/api/stock/price`：在 Interceptor 中添加 `Cache-Control: no-cache` 或 `Pragma: no-cache`，覆盖后端可能返回的缓存头。也可使用 `CacheControl.FORCE_NETWORK`。
3. 如果后端未返回任何缓存头，OkHttp 默认会缓存吗？
   - 会，但条件非常严格：只有 GET 请求、响应码为 200/203/300/301/410、且没有 `Cache-Control: no-store` 时才会缓存。
   - 如果没有 `Cache-Control` 头，OkHttp 会根据 `Expires` 或启发式策略（如 `Last-Modified` 的时间差）推断缓存有效期。

**核心思路分析：**
OkHttp 的缓存行为由 `CacheInterceptor` 和 `CacheStrategy` 共同决定。拦截器可以覆盖后端的缓存头，实现更灵活的策略。理解默认缓存行为有助于排查“为什么这个请求没有缓存”的问题。

**常见错误提醒：**
- 误以为 OkHttp 默认开启磁盘缓存，未配置 `Cache` 对象。
- 在 Interceptor 中做耗时同步操作（如大量 MD5 计算）未考虑对网络线程池的影响。
- 混淆 `CacheControl.FORCE_NETWORK` 与 `FORCE_CACHE` 的适用场景。

### 练习 4：性能分析

**参考答案要点：**

1. 调大 `ConnectionPool`：
   ```java
   ConnectionPool pool = new ConnectionPool(20, 10, TimeUnit.MINUTES);
   OkHttpClient client = new OkHttpClient.Builder()
       .connectionPool(pool)
       .build();
   ```
2. 启用 HTTP/2：多路复用可在一个连接上并发上传多张图片，减少握手；风险是队头阻塞（HOL）与流控窗口限制，大文件上传可能阻塞小请求。
3. 替代方案：
   - 启用 TLS 1.3：1-RTT 握手，减少握手延迟。
   - Session Resumption：0-RTT 恢复，几乎消除握手开销。
   - ConnectionSpec 调优：限制 CipherSuite 数量，减少协商开销。

**核心思路分析：**
图片上传服务的瓶颈通常是 TCP + TLS 握手。连接池调优是最直接的优化手段，HTTP/2 是进阶方案，TLS 1.3 是协议层优化。三者可以叠加使用。

**常见错误提醒：**
- 只调大 `maxIdleConnections` 却未调大 `keepAliveDuration`，导致连接在高峰期被频繁创建和销毁。
- 认为 HTTP/2 一定比 HTTP/1.1 快，忽略了流控窗口和队头阻塞的影响。

### 练习 5：场景思考题

**参考答案要点：**

1. 设备指纹和签名应放在 **Application Interceptor**。原因：签名需要在请求最终发送前计算，且不应受重试影响；Application Interceptor 位于责任链最前端，能覆盖所有请求的统一处理。
2. 网络耗时统计应放在 **Network Interceptor**。原因：Network Interceptor 能观察到真实的网络流量，可以准确记录从发送请求到收到响应的时间。缓存命中时不会经过 Network Interceptor，因此天然区分了缓存命中与真实网络请求。
3. 日志拦截器建议放在 **Application Interceptor**。原因：Application Interceptor 能观察到完整的请求和响应，且不会看到加密后的二进制流量（如果加密在 BridgeInterceptor 或 Network Interceptor 中完成）。若需要记录原始网络流量，可在 Network Interceptor 中增加一层，但需过滤敏感内容。

**核心思路分析：**
本题考查拦截器定位的实际应用。Application Interceptor 适合业务逻辑（签名、公共头），Network Interceptor 适合网络层观测（耗时、流量分析）。金融类 App 对安全和日志有严格要求，必须分层处理。

**常见错误提醒：**
- 将签名放在 Network Interceptor，导致重定向请求被重复签名。
- 在 Application Interceptor 中统计网络耗时，将缓存命中时间也计入，导致数据失真。
- 日志中打印了加密后的二进制请求体，违反安全规范。
