# 第十九天 作业批改标准

## 评分维度（满分 100）

| 维度 | 权重 | 评分标准 |
|------|------|----------|
| 源码阅读 | 20% | 准确描述 `ConcurrentHashMap` + DCL 的缓存机制；区分 `SuspendForResponse`（协程挂起）与 `CallAdapted`（CallAdapter 适配）；指出 `TypeToken` 的反射开销发生时机。 |
| 自定义 TypeAdapter | 20% | 代码手动读写 JSON，无反射；正确处理 null/空数组/未知字段；单元测试覆盖边界。 |
| 性能实验 | 20% | 实验数据清晰，结论与底层机制（反射、HashMap、Varint 编码）对应。 |
| Proto 设计 | 20% | ConverterFactory 实现正确，能说明 schema 演进的前向/后向兼容规则；正确分析 `required` 字段的风险。 |
| 场景思考 | 20% | 选型理由充分，能结合 FlatBuffers 的零拷贝特性与战报业务特点；迁移成本分析到位。 |

## 逐题讲解

### 练习 1：源码阅读

**参考答案：**

1. `Retrofit` 使用 `ConcurrentHashMap<ServiceMethod<?, ?>>` 缓存 `ServiceMethod`。DCL 避免每次 `loadServiceMethod` 都进入 `synchronized` 块，提升高并发性能。`ConcurrentHashMap` 的 `get()` 是无锁的，只有在缓存未命中时才进入同步创建逻辑。
2. `HttpServiceMethod.parseAnnotations()` 检查 `method.getGenericReturnType()` 是否为 `Call` 的 `ParameterizedType`；若是 Kotlin `suspend`，则生成 `SuspendForResponse`（内部使用 `Continuation` 挂起协程）。`CallAdapted` 是通过 `CallAdapter` 将 `OkHttpCall` 适配为 `Call<T>` 的包装类；`SuspendForResponse` 则是将 `OkHttpCall` 转换为协程挂起点的特殊适配器。
3. `GsonConverterFactory` 通过 `TypeToken.get(type)` 获取泛型类型，运行时创建 `TypeAdapter` 时会触发一次反射（字段遍历），后续同一类型的解析复用缓存的 `TypeAdapter`。因此反射开销主要发生在首次创建 `TypeAdapter` 时。

**核心思路分析：**
本题考查 Retrofit 和 Gson 的核心源码。`ServiceMethod` 缓存是 Retrofit 性能的关键，理解 DCL 的设计意图有助于编写高性能网络层。`SuspendForResponse` 是 Retrofit 与 Kotlin 协程集成的桥梁，理解其内部机制有助于排查协程相关的网络异常。

**常见错误提醒：**
- 误以为 Retrofit 的 `create()` 每次都会反射解析注解，忽略 `ServiceMethod` 的缓存机制。
- 混淆 `SuspendForResponse` 与 `CallAdapted` 的适用场景，认为所有 `suspend` 函数都会经过 `CallAdapter`。
- 认为 Gson 每次反序列化都会反射，实际上 `TypeAdapter` 创建后会缓存。

### 练习 2：编码实践

**参考答案骨架：**

```kotlin
class UserTypeAdapter : TypeAdapter<User>() {
    override fun write(out: JsonWriter, value: User) {
        out.beginObject()
        out.name("id").value(value.id)
        out.name("name").value(value.name)
        out.name("tags")
        out.beginArray()
        value.tags?.forEach { out.value(it) }
        out.endArray()
        out.endObject()
    }

    override fun read(reader: JsonReader): User {
        var id = 0
        var name = ""
        var tags: List<String>? = null
        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "id" -> id = reader.nextInt()
                "name" -> name = reader.nextString()
                "tags" -> {
                    val list = mutableListOf<String>()
                    reader.beginArray()
                    while (reader.hasNext()) {
                        list.add(reader.nextString())
                    }
                    reader.endArray()
                    tags = list
                }
                else -> reader.skipValue()
            }
        }
        reader.endObject()
        return User(id, name, tags ?: emptyList())
    }
}

// 注册与测试
val gson = GsonBuilder()
    .registerTypeAdapter(User::class.java, UserTypeAdapter())
    .create()
```

**核心思路分析：**
自定义 `TypeAdapter` 的核心是手动控制 JSON 流的读写，完全避免 `ReflectiveTypeAdapterFactory` 的字段遍历和 `Field.set()`。`reader.skipValue()` 是处理未知字段的关键，确保 JSON schema 演进时不会抛异常。

**常见错误提醒：**
- Gson 自定义 TypeAdapter 中未处理 `null` 或字段缺失，导致 `JsonReader` 状态异常。
- 未处理未知字段，导致服务端新增字段时客户端崩溃。
- 忘记在 `GsonBuilder` 中注册 TypeAdapter，导致仍然走反射路径。

### 练习 3：性能对比实验

**参考答案要点：**

1. 自定义 TypeAdapter 比反射快的原因：
   - 避免 `ReflectiveTypeAdapterFactory` 的字段遍历和 `Field.set()`。
   - 避免 `LinkedTreeMap` 的字段查找开销。
   - 直接操作 `JsonReader` / `JsonWriter`，减少中间对象分配。
2. protobuf 体积优势来源：
   - 无字段名，仅使用 tag number 标识字段。
   - 二进制 Varint 编码，小整数占用极少字节。
   - 无 JSON 的括号、引号、逗号等冗余字符。
3. Gson 反射开销成为瓶颈的场景：
   - 大量小对象频繁反序列化（如列表接口返回数千条记录）。
   - 字段数量多、嵌套层级深的复杂对象。
   - 高并发请求导致多个线程同时触发 `TypeAdapter` 创建（缓存未命中时）。

**核心思路分析：**
性能实验的设计应控制变量（相同数据、相同运行环境），使用 `System.nanoTime()` 或 JMH 测量耗时。内存占用可通过 Android Profiler 或 `Runtime.getRuntime().totalMemory()` 估算。

**常见错误提醒：**
- 实验数据缺乏对比基准，无法量化优化效果。
- 未说明测试环境（设备型号、Android 版本、JVM 参数），导致结论不可复现。
- 混淆“序列化体积”与“序列化耗时”，认为体积小一定速度快。

### 练习 4：设计题

**参考答案骨架：**

```kotlin
class ProtoConverterFactory : Converter.Factory() {
    override fun responseBodyConverter(
        type: Type, annotations: Array<out Annotation>, retrofit: Retrofit
    ): Converter<ResponseBody, *>? {
        val clazz = (type as? Class<*>)?.takeIf { MessageLite::class.java.isAssignableFrom(it) } ?: return null
        return Converter<ResponseBody, MessageLite> { value ->
            val parser = clazz.getMethod("parser").invoke(null) as Parser<*>
            parser.parseFrom(value.byteStream()) as MessageLite
        }
    }

    override fun requestBodyConverter(
        type: Type, parameterAnnotations: Array<out Annotation>, methodAnnotations: Array<out Annotation>, retrofit: Retrofit
    ): Converter<*, RequestBody>? {
        val clazz = (type as? Class<*>)?.takeIf { MessageLite::class.java.isAssignableFrom(it) } ?: return null
        return Converter<MessageLite, RequestBody> { value ->
            RequestBody.create(MediaType.parse("application/x-protobuf"), value.toByteArray())
        }
    }
}
```

与 JSON 接口共存：
- 在构建 Retrofit 时同时添加 `GsonConverterFactory` 和 `ProtoConverterFactory`。
- Retrofit 会按顺序询问每个 `Converter.Factory`，第一个能处理该类型的 Factory 胜出。
- 因此 protobuf 接口的返回类型必须是 `MessageLite` 子类，JSON 接口的返回类型是普通 POJO，两者互不冲突。

Schema 演进兼容性：
- 新增字段使用新 tag number，旧客户端忽略未知字段（前向兼容）。
- 删除字段保留 tag number 为 `reserved`，避免新数据被旧客户端误解析（后向兼容）。
- `required` 字段已不推荐使用。如果服务端新增了一个 `required` 字段，旧客户端解析时会抛出异常（字段缺失），导致应用崩溃。

**核心思路分析：**
`ProtoConverterFactory` 的关键是利用 Java 反射获取 `MessageLite` 的 `parser()` 静态方法。与 JSON 共存的核心是 Retrofit 的 `Converter.Factory` 链式匹配机制。Schema 演进是 protobuf 工程实践中的高频考点，`required` 字段的风险必须牢记。

**常见错误提醒：**
- protobuf 中使用 `required` 字段，导致新增字段时旧版本解析失败。
- 混淆了 `application/x-protobuf` 与 `application/json` 的 Content-Type，导致服务器拒绝请求。
- 未在 Retrofit 中正确配置 Factory 顺序，导致 protobuf 接口被 Gson 错误解析。

### 练习 5：场景思考题

**参考答案要点：**

1. 推荐 FlatBuffers。理由：
   - 零拷贝解析，无需反序列化对象树，延迟极低。
   - 数据量大时，FlatBuffers 的内存占用远低于 JSON 和 protobuf。
   - 客户端只需读取特定字段（如伤害值、技能 ID），FlatBuffers 的随机访问特性非常契合。
   - 跨平台支持好（C++、Kotlin、Swift 均有官方库）。
2. 迁移成本：
   - 需要引入 FlatBuffers 编译器（`flatc`），在构建流程中生成访问器代码。
   - 团队需要学习新的 schema 定义语言（`.fbs`）。
   - 现有基于 Gson 的泛型解析逻辑需要重写为 FlatBuffers 的偏移量访问代码。
   - 调试成本增加：FlatBuffers 的二进制数据不可直接阅读，排查问题更困难。
3. 回放功能适用性：
   - FlatBuffers 的线性存储结构仍然适用。可以将事件列表存储为 FlatBuffers 的 `Vector`，回放时按索引顺序访问即可。
   - 若事件列表需要动态增删，FlatBuffers 的不可变性会成为障碍，此时可考虑将战报拆分为多个 FlatBuffers 消息，或在内存中转换为对象树后回放。

**核心思路分析：**
战报系统的特点是“只读、大流量、跨平台、延迟敏感”，这正是 FlatBuffers 的优势领域。迁移成本主要是工程习惯和工具链的切换。回放功能对 FlatBuffers 的不可变性提出了挑战，但可以通过合理的 schema 设计解决。

**常见错误提醒：**
- 推荐 protobuf 而非 FlatBuffers，忽略了战报系统的“只读”和“大流量”特点。
- 认为 FlatBuffers 不适合列表数据，实际上 FlatBuffers 的 `Vector` 非常适合顺序访问。
- 低估迁移成本，未提及团队学习曲线和构建流程改造。
