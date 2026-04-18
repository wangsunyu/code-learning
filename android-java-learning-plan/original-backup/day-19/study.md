# 第十九天：Retrofit 动态代理机制、Gson 反射解析、protobuf/flatbuffers 性能对比

## 学习目标

1. 深入理解 Retrofit 如何通过 JDK 动态代理将接口方法转换为 HTTP 请求，掌握 `ServiceMethod` 缓存、`CallAdapter` 适配与 `Converter` 转换的完整链路。
2. 掌握 Gson 的反射解析流程（`TypeAdapter`、`ReflectiveTypeAdapterFactory`），能够手写自定义 `TypeAdapter` 以规避反射开销。
3. 对比 protobuf / flatbuffers 的序列化机制、体积、性能与适用场景，建立高性能网络数据层的选型方法论。
4. 能够在实际项目中设计并落地 Retrofit + protobuf 的接口层，处理 schema 演进与前后兼容问题。

## 核心概念

### 一、Retrofit 动态代理机制

Retrofit 的核心是 `Proxy.newProxyInstance()`。当调用 `GitHubService.listRepos("octocat")` 时，内部发生以下步骤：

1. `InvocationHandler.invoke()` 拦截方法调用。
2. 从 `ServiceMethod` 缓存中查找或创建该方法对应的解析器。`Retrofit.loadServiceMethod(Method)` 使用 `ConcurrentHashMap` 缓存 `ServiceMethod`，避免每次反射解析注解。
3. `HttpServiceMethod.parseAnnotations()` 解析方法上的 `@GET`、`@Path`、`@Query` 等注解，生成 `RequestFactory`。
4. 通过 `CallAdapter` 将 `okhttp3.Call` 适配为 `Call<T>` 或 Kotlin `suspend` 协程返回值。
5. 通过 `Converter`（如 `GsonConverterFactory`）将响应体反序列化为 Java/Kotlin 对象。

`loadServiceMethod()` 中使用了双重检查锁定（DCL）而不是直接 `synchronized`，原因是在高并发场景下，DCL 可以避免每次调用都进入同步块，提升性能。

`HttpServiceMethod.parseAnnotations()` 区分 `Call<T>` 与 `suspend` 返回值的方式：
- 检查 `method.getGenericReturnType()` 是否为 `Call` 的 `ParameterizedType`。
- 若是 Kotlin `suspend`，则生成 `SuspendForResponse`（内部使用 `Continuation` 挂起协程）。
- `CallAdapted` 则是通过 `CallAdapter` 将 `OkHttpCall` 适配为 `Call<T>` 的包装类。

### 二、Gson 反射解析

Gson 的默认反序列化入口是 `ReflectiveTypeAdapterFactory`：
- 利用反射遍历目标类的所有字段（包括 `private`），生成 `BoundField` 列表。
- 解析 JSON 时通过 `Field.set()` 逐个赋值，字段查找基于字符串 key 的 `LinkedTreeMap`。
- 泛型类型通过 `TypeToken` 捕获，避免擦除。

反射解析的瓶颈在于：
- 运行时反射赋值（`Field.set()`）。
- Boxing/Unboxing（基本类型与包装类型之间的转换）。
- HashMap 字段查找（每个 JSON key 都要在 `LinkedTreeMap` 中查找对应字段）。

自定义 `TypeAdapter` 可以完全规避反射，直接操作 `JsonReader` / `JsonWriter`，是大数据量场景下的首选优化手段。

### 三、Protobuf vs FlatBuffers

- **Protobuf**：Google 二进制序列化协议，编解码时需要构建完整的内存对象树（Builder 模式），解析速度快于 JSON，但仍有内存分配开销。适合通用 RPC、配置存储、移动网络数据传输。
- **FlatBuffers**：Google 零拷贝序列化库，数据以线性缓冲区存储，解析时无需反序列化对象树，直接通过偏移量访问字段。适合游戏、AR/VR、高频数据交换等对延迟极度敏感的场景。
- **选型建议**：Protobuf 适合通用 RPC 与配置存储；FlatBuffers 适合对延迟极度敏感、需要直接访问原始字节的大规模数据场景。

Protobuf 的体积优势来源：
- 无字段名，仅使用 tag number 标识字段。
- 二进制 Varint 编码，小整数占用极少字节。
- 无 JSON 的括号、引号、逗号等冗余字符。

## 源码分析

### Retrofit 动态代理入口（逐行解读）

```java
// Retrofit.java
@SuppressWarnings("unchecked")
public <T> T create(final Class<T> service) {
    return (T) Proxy.newProxyInstance(
        service.getClassLoader(),
        new Class<?>[] { service },
        new InvocationHandler() {
            @Override
            public Object invoke(Object proxy, Method method, Object[] args) {
                ServiceMethod<?> serviceMethod = loadServiceMethod(method);
                OkHttpCall<?> okHttpCall = new OkHttpCall<>(serviceMethod, args);
                return serviceMethod.adapt(okHttpCall);
            }
        }
    );
}
```
- `Proxy.newProxyInstance()` 为接口 `service` 生成运行时代理类。
- 代理类拦截所有方法调用，进入 `InvocationHandler.invoke()`。
- `loadServiceMethod(method)` 从 `ConcurrentHashMap` 缓存中获取或创建 `ServiceMethod`。
- `OkHttpCall` 是 Retrofit 对 `okhttp3.Call` 的包装，负责最终的网络请求执行。
- `serviceMethod.adapt(okHttpCall)` 通过 `CallAdapter` 将 `OkHttpCall` 转换为目标返回类型（如 `Call<T>` 或 `suspend` 返回值）。

### Gson ReflectiveTypeAdapterFactory（逐行解读）

```java
// ReflectiveTypeAdapterFactory.java
@Override
public <T> TypeAdapter<T> create(Gson gson, final TypeToken<T> type) {
    Class<? super T> raw = type.getRawType();
    if (!Object.class.isAssignableFrom(raw)) return null;
    ObjectConstructor<T> constructor = constructorConstructor.get(type);
    return new Adapter<T>(constructor, getBoundFields(gson, type, raw));
}
```
- `type.getRawType()` 获取目标类的 `Class` 对象。
- 若目标类不是 `Object` 的子类（如基本类型、数组），则返回 null，交由其他 `TypeAdapterFactory` 处理。
- `constructorConstructor.get(type)` 获取对象构造器（通常是无参构造器的反射调用）。
- `getBoundFields()` 反射获取所有字段，并为每个字段生成 `TypeAdapter`。解析时按 JSON key 匹配字段并反射赋值。

### Protobuf 编码示例（简化）

```protobuf
message User {
  int32 id = 1;
  string name = 2;
}
```
编码后每个字段以 `field_number << 3 | wire_type` 作为 key（Varint），后接 ZigZag 编码的值。例如 `id = 150` 编码后可能只需 3 个字节，而 JSON 需要 `"id":150` 共 9 个字节。无需字段名，体积远小于 JSON。

## 最佳实践

1. **Retrofit 接口返回值避免嵌套泛型**（如 `Call<Response<List<User>>>`），增加 `TypeToken` 解析复杂度与出错概率。建议通过自定义 Response 类扁平化泛型层级。
2. **Gson 大数据量场景使用自定义 `TypeAdapter`** 替代反射解析，减少运行时开销与内存分配。
3. **网络层优先使用 protobuf**（如 gRPC/OkHttp + protobuf）替代 JSON，尤其在高并发或弱网环境下，可显著降低带宽与解析延迟。
4. **FlatBuffers 适合只读场景**；若需要频繁修改字段值，protobuf 的 Builder 模式更符合工程习惯。
5. **Retrofit 的 `ServiceMethod` 缓存是性能关键**，应避免在运行时动态生成接口方法（如通过反射添加注解），否则缓存失效会导致每次调用都重新解析注解。

## 常见坑点

1. **Retrofit 的 `suspend` 函数在 Java 项目中无法直接调用**，需使用 `Call<T>` 或引入 Kotlin 协程依赖。
2. **Gson 默认忽略 `transient` 字段**，但不会调用构造函数，导致 `final` 字段或初始化块中的默认值丢失。若类依赖构造函数初始化，应使用自定义 `InstanceCreator`。
3. **Protobuf 的 `required` 字段已不推荐使用**，缺失时会导致解析异常，应使用 `optional` 或默认值。
4. **FlatBuffers 的字符串/字节数组访问生命周期与底层 `ByteBuffer` 绑定**，若 Buffer 被回收，访问字符串会抛出异常。必须确保 Buffer 在使用期间不被释放。
5. **混淆 `TypeToken` 与 `Class<T>`**：Gson 解析泛型类型时必须使用 `TypeToken`（如 `new TypeToken<List<User>>(){}`），直接传 `List.class` 会导致类型擦除，反序列化结果为 `List<LinkedTreeMap>`。

## 知识延伸

- **Moshi 作为 Gson 的替代**：Square 出品的 Moshi 使用 Kotlin 代码生成（KAPT/KSP）生成 `JsonAdapter`，在编译期消除反射开销，同时保持与 Gson 相似的 API，是 Kotlin 项目的推荐选择。
- **protobuf 的 schema 演进规则**：新增字段使用新的 tag number，旧客户端会忽略未知字段（前向兼容）；删除字段应将 tag number 标记为 `reserved`，避免新数据被旧客户端误解析（后向兼容）。永远不要修改已有字段的 tag number 或类型。
- **FlatBuffers 的 Direct Access 模式**：FlatBuffers 支持通过生成的访问器类直接读取缓冲区中的字段，无需创建 Java 对象。这一特性使其在 JNI 边界传递时效率极高，适合与 C++ 游戏引擎交互。
- **Retrofit 与协程的深度集成**：Retrofit 2.6+ 原生支持 `suspend` 函数，内部通过 `KotlinExtensions.await()` 将 `Call<T>` 转换为挂起函数。理解这一转换有助于排查协程异常（如 `HttpException` 的捕获位置）。
