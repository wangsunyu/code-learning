# 第一天课后习题

## 习题 1：脱糖侦探（源码分析 + 编码题）

你正在维护一个面向 API 26（Android 8.0）的 SDK 模块。模块中使用了 `java.time.ZonedDateTime`、`java.util.Optional<String>` 和一个 Java `record`（名为 `AuditEvent`）。

要求：
1. 创建一个最小化的 Android Library 模块，包含上述三种特性。
2. 分别编译两次：一次开启 `coreLibraryDesugaringEnabled true`，一次关闭。
3. 使用 Android Studio 的 APK Analyzer 或 `javap -c` 对比 DEX 内容。
4. 写一段分析（不少于 5 条结论），说明哪些类被重写、出现在哪个 DEX 中、关闭脱糖后是否会在 API 26 设备上崩溃。

---

## 习题 2：互调用边界（源码阅读 + 编码题）

你接到了一个 Kotlin 团队提供的库，其中包含以下声明：

```kotlin
sealed class Result<out T> {
    data class Success<T>(val data: T) : Result<T>()
    data class Error(val ex: Throwable) : Result<Nothing>()
}

inline fun <T> Result<T>.fold(
    onSuccess: (T) -> Unit,
    onError: (Throwable) -> Unit
) { ... }
```

场景：你的团队全部使用 Java 17 编写业务代码，需要消费 `Result<String>`。

要求：
1. 写出完整的 Java 代码来安全地消费该返回值，并处理两种状态。
2. 解释为什么 `fold` 在 Java 中不可见；如果 Kotlin 团队拒绝修改库，你应该提出什么替代方案？
3. 讨论如果 Kotlin 团队将 `Result` 改为 `value class`，会对 Java 调用端产生什么影响。

---

## 习题 3：Stream vs 手写循环（设计分析题）

你负责优化一个列表过滤 + 映射 + 求和的热点方法。当前实现使用 `IntStream.range(0, n).map(i -> i * 2).sum()`。

要求：
1. 设计一个公平的微基准测试（需考虑 JIT 预热、排除 GC 干扰），对比 Stream 实现与等价的手写 `for` 循环在 `n = 10`、`1000`、`100_000` 时的耗时差异。
2. 给出测试结果表格，并解释：为什么 `n` 越大，差距反而可能缩小？
3. 从 ART AOT 编译的角度分析：Stream 管道中的大量合成类和方法内联边界，是否会影响 AOT 后的峰值性能？

---

## 习题 4：R8 + 默认方法 + 动态代理（场景思考题）

你定义了一个接口 `Logger`，其中包含默认方法 `log(String msg)`。你在代码中使用 `Proxy.newProxyInstance` 创建了一个动态代理，拦截 `log` 方法并将日志发送到远程埋点系统。

场景：在 release 构建中启用了 R8 压缩和混淆，结果运行时抛出 `NoSuchMethodError`。

要求：
1. 分析 R8 为什么会破坏这个调用链。
2. 写出最少且最精确的 ProGuard/R8 keep 规则，确保默认方法在代理场景下存活。
3. 讨论：如果该接口有 50 个实现类，但只有一个类需要被代理，规则是否可以进一步精简？如何权衡包体积与规则复杂度？

---

## 习题 5：Records + 反射 + SQLite（编码题）

你需要写一个通用工具 `RecordMapper`，将任意 Java `Record` 转换为 Android 的 `ContentValues`（用于 SQLite 插入）。

要求：
1. 使用 `RecordComponent` 反射读取字段名和值，不使用任何 JSON 或序列化库。
2. 支持嵌套 Record（最多递归 3 层），嵌套 Record 序列化为 JSON 字符串存入 `ContentValues`。
3. 对 `Optional<T>` 类型做特殊处理：unwrap 后存入，若为空则跳过该字段。
4. 对 `Instant` 类型转换为 epoch milli 存入。
5. 编写单元测试，验证一个三层嵌套的 `UserRecord` 能正确映射。

---

## 习题 6：Kotlin 可空性迁移（场景思考题）

你的项目正在从纯 Java 迁移到 Kotlin，计划逐步替换模块。当前 Java 代码大量调用一个 Kotlin `data class` 的字段：

```kotlin
data class UserProfile(val name: String?, val age: Int)
```

在 Java 侧，有数十处直接调用 `userProfile.getName().toUpperCase()`，迁移后频繁出现 NPE。

要求：
1. 分析 NPE 的来源：是 Kotlin 编译器没有生成空安全注解，还是 Java 侧忽略了注解？
2. 给出三种工程化解决方案，按实施成本从低到高排序，并说明各自的副作用。
3. 如果你只能修改 Kotlin 侧代码，如何在不破坏现有 Java 调用端的前提下，最大程度减少 NPE？

---

## 习题 7：`var` 与复杂泛型（源码阅读题）

阅读以下代码片段：

```java
var list = new ArrayList<>();
list.add("hello");
```

要求：
1. 解释这段代码是否能通过编译；如果不能，错误原因是什么？
2. 对比 `var list = new ArrayList<String>();` 与 `ArrayList<String> list = new ArrayList<>();`，从字节码层面说明是否有差异。
3. 在 Android 工程中，如果大量使用 `var` 配合 `Map.of()` 或 `List.copyOf()`，是否会对 R8 压缩产生负面影响？为什么？
