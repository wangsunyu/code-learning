# 第十八天 课后练习

## 1. 源码阅读：拦截器链与 ConnectionPool

阅读 OkHttp 源码（建议版本 4.x），回答以下问题：

- `RealInterceptorChain` 的 `proceed()` 方法中，`index` 参数是如何递增的？如果某个拦截器没有调用 `chain.proceed(request)` 会发生什么？请举一个适合利用这一特性的实际场景。
- `ConnectInterceptor` 是如何从 `ExchangeFinder` 获取 `RealConnection` 的？简述 `findConnection()` 中的三次尝试（复用、池内新建、全新连接），并说明每次尝试的触发条件。
- `ConnectionPool` 的清理任务 `cleanupRunnable` 使用什么数据结构管理连接？它是如何在连接变为空闲时触发清理的？`connectionBecameIdle()` 返回 true 和 false 分别意味着什么？

## 2. 编码实践：自定义签名拦截器

编写一个 `SignInterceptor`（Application Interceptor），为每个 GET/POST 请求附加时间戳和 MD5 签名：

- 从请求参数/Body 中提取所有 key-value，按 key 排序后拼接成字符串。
- 在字符串末尾追加 `secretKey`，计算 MD5 作为 `sign`。
- 将 `timestamp` 和 `sign` 添加到请求头 `X-Timestamp` 和 `X-Sign` 中。
- 要求：不破坏原有请求体，支持 `FormBody` 和 `MultipartBody` 的只读读取（不消费流）。
- 额外要求：对 `MultipartBody` 至少提供兼容处理（如跳过或读取摘要），不可因 Body 类型不支持而崩溃。

## 3. 缓存策略设计

假设后端 API 返回以下响应头：
```
Cache-Control: public, max-age=60
ETag: "abc123"
```

设计一个 OkHttp Cache 配置，满足：

- 对特定接口（如 `/api/news/list`）在离线时也能返回缓存（强制缓存 7 天）。
- 对实时性要求高的接口（如 `/api/stock/price`）禁用缓存。
- 说明如何通过 `Cache-Control` 与 `OkHttp` 的 `Cache` 配合实现上述需求；如果不能仅靠后端头实现，如何在拦截器中手动改写请求头？
- 讨论：如果后端未返回任何缓存头，OkHttp 默认会缓存吗？什么情况下会默认缓存？

## 4. 性能分析：连接池调优

你的应用是一个高频短连接的图片上传服务，用户反馈上传多张图片时偶发卡顿。通过 Profiler 发现大量 `TCP + TLS` 握手耗时。请给出优化方案：

- 如何调整 `ConnectionPool` 参数？请给出具体的代码示例。
- 是否应启用 HTTP/2？HTTP/2 在此场景下的收益与风险是什么？
- 如果后端不支持 HTTP/2，还有什么手段可以减少握手开销？请至少提及 TLS 1.3、Session Resumption、ConnectionSpec 调优中的两种。

## 5. 场景思考题：拦截器定位与日志设计

你正在为一个金融类 App 设计网络层，需求如下：

- 所有请求必须附加设备指纹和签名，且签名必须在请求最终发送前计算（包含所有动态添加的头部）。
- 需要记录每个请求的真实网络耗时（不包含重试和本地缓存命中时间）。
- 需要对敏感请求体进行加密，但日志中不可打印加密后的二进制内容。

请回答：

- 设备指纹和签名应该放在 Application Interceptor 还是 Network Interceptor？为什么？
- 网络耗时统计应该放在哪一层？如何区分缓存命中与真实网络请求？
- 日志拦截器应该放在哪一层？如何过滤掉敏感的二进制请求体？
