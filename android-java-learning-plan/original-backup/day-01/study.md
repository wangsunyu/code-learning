# 第一天：Java 8~17 新特性速通 + Android 兼容性矩阵 + Kotlin 互调用边界

## 学习目标

1. 掌握 Android 工程中可以落地的 Java 8~17 语言特性，明确哪些特性由编译器支持、哪些依赖 D8/R8 脱糖（desugaring）。
2. 深入理解 `coreLibraryDesugaringEnabled` 的生效范围与限制，能够独立排查脱糖失败导致的运行时崩溃。
3. 建立 Kotlin 与 Java 双向互调用的边界意识，能在混合工程中写出零 NPE、零签名不匹配的代码。
4. 对比 Records、`Optional`、`var`、默认方法、不可变集合在服务端 JVM 与 Android ART 上的差异。

---

## 核心概念一：语言层级 vs 运行时层级

Android Studio 可以将 `sourceCompatibility` 与 `targetCompatibility` 设置为 Java 17（甚至 21），但设备端并不是 HotSpot JVM。真正让高版本 API 跑在低版本系统上的机制是 **D8/R8 编译器脱糖** 与 **核心库脱糖（core library desugaring）**。

- **语言特性脱糖**：由 `javac` 或 D8 在字节码层重写。例如 lambda 表达式被编译为 invokedynamic + 合成类；`switch` 字符串在旧版本上被重写为连续的 `if-else`。
- **核心库脱糖**：由 `desugar_jdk_libs` 提供。`java.time`、`java.util.stream`、`java.util.Optional`、`java.util.function` 等包被整体迁移到 `com.android.tools.desugar_jdk_libs` 命名空间下，打包进 APK DEX。

关键结论：在 APK Analyzer 中查看 DEX，你会看到 `j$.time.Instant`、`j$.util.stream.Stream` 等类。这说明运行时并不存在原生 `java.time`，而是脱糖库在运行时通过类替换（retracing）完成桥接。

---

## 核心概念二：Records（Java 16）

`record` 是一种透明的不可变数据载体。编译器会为其生成：

- `private final` 的组件字段
- 与组件同名的访问器方法（不是 `getXxx`，而是 `name()`）
- 规范的 `equals`、`hashCode`、`toString`
- 一个隐式的 `canonical constructor`

在 Android 上，records 脱糖非常干净，但有两个限制：

1. **反射必须使用 `RecordComponent`**：不能假设字段名与组件名一致（虽然通常一致，但规范要求通过 `getRecordComponents()` 读取）。
2. **不能配合 setter 框架使用**：Hibernate、某些 JSON 库默认依赖无参构造 + setter，records 没有 setter，需要自定义 `Converter` 或 `Serializer`。

源码层面，编译后的 record class 带有 `Record` 超类和 `java.lang.Record` 属性；D8 会将其转换为普通 final class，因此 API 24 以下也能运行。

---

## 核心概念三：默认方法（Default Methods）

Java 8 引入默认方法是为了在接口演化时不破坏实现类。在 Android 上，ART 在 API 24 之前并不原生支持接口中的默认方法。D8 的脱糖策略是：

- 将默认方法体提取为接口上的一个 **合成静态方法**（命名类似 `-$default$methodName`）。
- 在实现类的调用点，D8 将 `invokeinterface` 重定向为对该静态方法的 `invokestatic`。

这意味着：如果你用反射扫描接口方法，或者使用 `InvocationHandler` 做动态代理，默认方法在脱糖后可能出现 `NoSuchMethodError`。R8 在压缩阶段还可能内联默认方法，进一步导致代理失效。

---

## 核心概念四：`Optional<T>` 的正确用法

`Optional` 是一个单态容器，用于表达“方法可能无返回值”。在 Android 上，脱糖后完全可用，但有三条铁律：

1. **仅用于返回值**，不要出现在字段、方法参数、DTO 或数据库实体中。
2. **不要序列化**：`Optional` 没有实现 `Serializable`，Gson 默认会把它当作普通对象反射处理，结果不可预期。
3. **在流式 API 中注意装箱成本**：`OptionalInt`、`OptionalLong` 可以避免 `Integer` 装箱。

---

## 核心概念五：`var` 局部变量类型推断（Java 10）

`var` 是纯粹的语法糖：编译器在编译期推断类型并写入字节码。它不能用于字段、方法签名、lambda 参数（除非全部显式标注）。在 Android 工程中，合理使用 `var` 可以显著减少样板代码，但要避免以下场景：

- 推断类型为原始泛型或匿名类，导致后续代码可读性下降。
- 链式调用过长时，中间变量全部用 `var`，调试困难。

---

## 源码分析：Stream 脱糖实现逐行解读

打开 `java.util.stream.Stream` 的脱糖源码（位于 `desugar_jdk_libs` 中），核心入口是 `Collection.stream()`：

```java
// Collection.java (desugared)
default Stream<E> stream() {
    return StreamSupport.stream(spliterator(), false);
}
```

逐行分析：

1. `spliterator()` 返回一个 `Spliterator<E>`，它是并行/串行遍历的抽象。
2. `StreamSupport.stream(spliterator(), false)` 创建一个 `ReferencePipeline.Head` 节点，`false` 表示非并行流。
3. 每次调用 `.map()` 或 `.filter()`，都会创建一个新的 `StatelessOp` 或 `StatefulOp` 节点，链接到管道尾部。
4. 终端操作（如 `.collect()`、`.forEach()`）触发 `evaluate()`，内部调用 `AbstractPipeline.copyInto()`，将所有中间操作折叠为一次遍历（fuse-and-loop）。

关键洞察：Stream 的“惰性求值”本质上是构建了一个链表，在终端操作时一次性消费。对于小集合（元素数 < 100），构建链表的开销往往超过收益；对于大数据或复杂管道，fuse-and-loop 可以媲美手写循环。

---

## 源码分析：Kotlin 互调用边界的字节码真相

当 Kotlin 编译为字节码时，以下映射关系必须牢记：

- `data class` -> 生成 `componentN()`、`copy()`、`toString()`、`equals()`、`hashCode()`。
- `object` -> 生成 `public static final INSTANCE` 字段，构造器私有。
- `sealed class`（1.5 之前）-> 抽象类 + 合成构造器，Java 子类必须与密封类同包。
- `inline fun` -> 在调用处内联，**不会生成任何可调用方法**。Java 完全无法调用 Kotlin 的 `inline` 函数。
- 可空类型 `String?` -> 字节码中附加 `@org.jetbrains.annotations.Nullable` 或 `@NotNull`。

在 Java 侧调用 Kotlin 代码时，建议开启 Kotlin 编译器的 `-Xjsr305=strict` 标志，这样 Java 编译器和 NullAway 等工具可以识别 Kotlin 的空安全注解，减少边界 NPE。

---

## 最佳实践

1. 在 `build.gradle` 中显式开启 `coreLibraryDesugaringEnabled true`，并使用 `java.time.Instant` 替代 `System.currentTimeMillis()` 和 `Date`。
2. `Optional` 仅作为返回值使用；绝不在字段、参数、持久化实体中使用。
3. 优先使用 `List.copyOf`、`Map.of`、`Set.of`（Java 9+）创建不可变集合，脱糖后效率接近手写。
4. 在 Java 调用 Kotlin 时，始终检查 `@Nullable`/`@NotNull` 注解；将缺失注解视为可空，防御式编程。
5. 使用 `var` 减少局部变量噪音，但避免在推断类型为原始泛型或匿名类时使用。
6. 如果项目使用动态代理 + 接口默认方法，务必在 R8 规则中保留接口及其默认方法体。
7. 定期检查 APK Analyzer 中的 DEX，确认脱糖类没有异常膨胀（如重复引入多个版本的 desugar 库）。

---

## 常见坑点

1. **误以为 records 是普通 POJO**：records 不能继承其他类、不能有非 final 实例字段、不能有 setter，强行塞入 Hibernate 会导致映射失败。
2. **默认方法 + R8 压缩**：R8 可能将默认方法内联到实现类中，导致 `Proxy.newProxyInstance` 在运行时找不到方法体，抛出 `NoSuchMethodError`。
3. **Stream 在热路径上的性能陷阱**：对 3 个元素的列表调用 `stream().map().filter().collect()` 比手写 `for` 循环慢 3~5 倍。Stream 赢在可读性和大数据管道，不赢微性能。
4. **Kotlin `inline` 函数对 Java 不可见**：如果你在 Java 中尝试调用 Kotlin 的 `inline` 扩展函数，编译直接报错。需要包装为非内联函数或直接在 Kotlin 侧调用。
5. **混淆 `sourceCompatibility` 与运行时支持**：把 `sourceCompatibility` 设为 17 并不代表设备能跑 `java.net.http.HttpClient`。该 API 不在脱糖列表中，API 33 以下会直接 `NoClassDefFoundError`。
6. **`var` 与 lambda 参数混用**：`var x = (String s) -> s.length()` 是合法的，但 `(var s) -> s.length()` 只有在所有参数都用 `var` 时才合法，混合使用会编译失败。

---

## 知识延伸

- **Java 17 的密封类（sealed classes）**：在 Android 上，密封类需要 API 33+ 的原生支持，低版本依赖 D8 脱糖。与 Kotlin 的 `sealed class` 互操作时，要注意 `permits` 子句的包可见性。
- **Pattern Matching for switch（Java 17/21）**：Android Gradle Plugin 8+ 支持编译期脱糖，但运行时仍需 desugar 库支持。目前在复杂模式匹配场景下，生成的字节码体积较大。
- **Project Loom 虚拟线程**：目前 Android 不支持虚拟线程，也不要期待 ART 在短期内引入。移动端的并发模型仍以 HandlerThread、线程池、Kotlin Coroutines 为主。
- **Kotlin Multiplatform 与 Java 的边界**：在 KMP 共享模块中，为了兼容 Java 调用端，建议避免使用 Kotlin 特有的内联类（`value class`）和上下文接收者（context receivers），因为它们在 JVM ABI 中的表达不稳定。
