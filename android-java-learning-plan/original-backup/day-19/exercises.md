# 第十九天 课后练习

## 1. 源码阅读：Retrofit 的 ServiceMethod 缓存与 CallAdapter

阅读 Retrofit 源码（建议 2.9+），回答以下问题：

- `Retrofit.loadServiceMethod(Method)` 中使用了什么并发数据结构来缓存 `ServiceMethod`？为什么采用双重检查锁定（DCL）而不是直接 `synchronized`？请从性能角度分析。
- `HttpServiceMethod.parseAnnotations()` 是如何区分 `Call<T>` 返回值与 Kotlin `suspend` 返回值的？简述 `SuspendForResponse` 与 `CallAdapted` 的差异，并说明 `Continuation` 在其中的作用。
- `GsonConverterFactory` 中的 `responseBodyConverter` 返回的 `Converter` 是如何获取泛型类型 `T` 的？它是否会在运行时产生反射开销？如果有，开销发生在什么时候？

## 2. 编码实践：自定义 Gson TypeAdapter

为以下数据类编写一个自定义 `TypeAdapter<User>`，要求不使用反射：

```kotlin
data class User(val id: Int, val name: String, val tags: List<String>)
```

- 使用 `JsonReader` / `JsonWriter` 手动读写 JSON。
- 处理 `tags` 为 `null` 或空数组的情况。
- 在 `GsonBuilder` 中注册该 TypeAdapter，并编写单元测试验证序列化与反序列化结果。
- 额外要求：处理 JSON 中多出未知字段的情况（不抛异常，直接跳过）。

## 3. 性能对比实验

设计一个基准测试，对比以下三种方式序列化/反序列化 10000 个 `User` 对象的耗时与内存占用：

- Gson 默认反射解析
- Gson + 自定义 TypeAdapter
- protobuf（使用 `protobuf-java` 或 `protobuf-lite`）

记录结果并分析：

- 为什么自定义 TypeAdapter 比反射快？请结合 `ReflectiveTypeAdapterFactory` 的实现说明。
- protobuf 的体积优势来自哪里？请结合 Varint 编码与字段标识机制说明。
- 在什么情况下 Gson 的反射开销会成为瓶颈？请给出至少两个具体场景。

## 4. 设计题：Retrofit + protobuf 的接口层

你的团队决定将部分核心接口从 JSON 迁移到 protobuf（`application/x-protobuf`）。设计一个 `ProtoConverterFactory`，要求：

- 继承 `Converter.Factory`，实现 `requestBodyConverter` 与 `responseBodyConverter`。
- 支持 `MessageLite`（protobuf Java Lite 运行时）。
- 在 Retrofit 接口中定义一个返回 `Call<UserProto>` 的方法，并说明如何与现有 JSON 接口共存（即同一个 Retrofit 实例同时支持 JSON 和 protobuf）。
- 讨论：protobuf 的 schema 演进（新增/删除字段）对客户端兼容性的影响。如果服务端新增了一个 `required` 字段，旧客户端会发生什么？

## 5. 场景思考题：序列化方案选型

你正在设计一个实时对战手游的战报同步系统，战报数据包含以下特点：

- 数据量大：单场战斗可能产生数千条事件记录。
- 延迟敏感：战报需要在战斗结束后立即上传并展示。
- 客户端需要快速读取战报中的任意字段（如伤害值、技能 ID），但几乎不需要修改战报内容。
- 服务端使用 C++ 开发，客户端使用 Kotlin（Android）和 Swift（iOS）。

请回答：

- JSON、protobuf、FlatBuffers 三种方案中，你推荐哪一种？为什么？
- 如果团队已经大量使用 Gson，迁移到 FlatBuffers 的主要成本是什么？
- 如果战报数据需要支持“回放”功能（即按时间顺序逐条解析事件），FlatBuffers 的线性存储结构是否仍然适用？
