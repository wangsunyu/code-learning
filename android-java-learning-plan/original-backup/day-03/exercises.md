# 第三天课后习题

## 习题 1：运行时恢复泛型类型（编码题）

你正在封装一个网络响应解析工具，需要在运行时获取泛型参数的实际类型。你决定参考 Gson 的 `TypeToken` 实现一个 `SuperTypeToken<T>`。

要求：
1. 实现 `SuperTypeToken<T>`，使得 `new SuperTypeToken<List<String>>() {}.getType()` 返回 `ParameterizedType`，且其 `actualTypeArguments[0]` 为 `String`。
2. 解释为什么必须使用匿名内部类，普通 `new SuperTypeToken<List<String>>()` 为什么无法获取类型参数。
3. 用 `javap -v` 查看匿名内部类的字节码，指出 `Signature` 属性的具体值，并说明 JVM 在链接时是否会读取该属性。

---

## 习题 2：反射调用性能基准（设计分析题）

你需要评估反射在 Android 设备上的实际开销，以便决定是否在热路径上使用。

要求：
1. 设计一个公平的微基准测试，比较以下四种方式调用同一方法 1,000,000 次的耗时：
   - 直接调用
   - `Method.invoke` 不缓存 `Method`
   - `Method.invoke` 缓存 `Method` 但不做 `setAccessible(true)`
   - `Method.invoke` 缓存 `Method` 并 `setAccessible(true)`
2. 给出预期的性能排序（从快到慢），并解释每一步额外开销的来源。
3. 从 ART AOT 编译的角度解释：为什么即使缓存了 `Method`，反射路径的峰值性能仍然远低于直接调用？

---

## 习题 3：手写 BindView 注解处理器（编码题）

你决定不依赖 ButterKnife，而是手写一个最小化的 `@BindView` 处理器来理解 APT。

要求：
1. 定义注解 `@BindView(int value)`，保留策略为 `SOURCE`，目标为 `FIELD`。
2. 编写 `BindViewProcessor`，继承 `AbstractProcessor`：
   - 扫描所有 `@BindView` 字段，按宿主类（Enclosing Class）分组。
   - 校验字段不能是 `private` 或 `static`。
   - 为每个宿主类生成一个 `*ViewBinding` 类，构造器签名为 `(HostClass target, View source)`。
   - 构造器内生成 `target.field = source.findViewById(id);`。
3. 编写运行时绑定器 `Binder.java`，通过 `Class.forName` 查找生成的类并实例化。
4. 讨论：如果宿主类是 `Fragment` 而不是 `Activity`，构造器的第二个参数应该传什么？为什么？

---

## 习题 4：APT 与泛型参数（源码阅读 + 编码题）

你扩展了习题 3 的处理器，需要支持泛型参数字段，例如：

```java
class MyActivity<T extends View> {
    @BindView(R.id.container)
    T container;
}
```

要求：
1. 在 APT 中使用 `TypeMirror` 和 `TypeVariable` 解析字段的声明类型。
2. 获取泛型参数的擦除上界（erased bound），确保生成的代码中 `findViewById` 的结果被安全地强制转换为该上界类型。
3. 生成的构造器中应包含 `@SuppressWarnings("unchecked")` 以消除编译器警告。
4. 解释为什么 APT 能读取 `T extends View` 的完整信息，而运行时反射只能看到 `Object`（或 `View`，如果上界被保留）。

---

## 习题 5：阅读 AOSP 源码 — Method.invoke（源码阅读题）

打开 AOSP 源码 `libcore/ojluni/src/main/java/java/lang/reflect/Method.java`，定位 `invoke` 方法。

要求：
1. 用中文描述 `invoke` 方法在 Java 层做的前三件事（按代码顺序）。
2. 追踪到 native 层的 `invoke0`（`java_lang_reflect_Method.cc`），说明 native 层主要完成了哪两类检查。
3. 解释 `setAccessible(true)` 为什么能提升性能：它绕过了哪一层检查？
4. 在 Android 9+ 上，如果目标方法是 blacklist 成员，`setAccessible(true)` 后调用 `invoke` 会发生什么？从源码层面说明原因。

---

## 习题 6：R8 与 Signature 属性（场景思考题）

你的框架依赖 `getGenericReturnType()` 来解析接口方法的泛型返回类型。在 release 构建（R8 minifyEnabled=true）后，部分用户反馈解析失败，返回的是擦除后的 `Object`。

要求：
1. 分析 R8 为什么会移除 `Signature` 属性。
2. 写出最精确的 ProGuard/R8 规则，仅保留必要的 `Signature` 属性，同时不过度膨胀 DEX。
3. 讨论：如果框架只需要解析某个特定包下所有接口方法的泛型签名，规则是否可以进一步细化？如何写？

---

## 习题 7：从 APT 到 KSP 的迁移评估（设计分析题）

你的团队正在考虑将现有的 APT 处理器迁移到 KSP（Kotlin Symbol Processing），因为项目已经全面 Kotlin 化。

要求：
1. 列出 APT（kapt）与 KSP 在以下维度的差异：编译速度、Kotlin 特有语法支持、与 Java 混合项目的兼容性、工具链复杂度。
2. 分析：如果你的处理器需要同时处理 Kotlin `data class` 和 Java `record`，KSP 是否比 APT 更合适？为什么？
3. 给出一个迁移路线图，按风险从低到高排序，并说明每个阶段需要改动的代码量。
