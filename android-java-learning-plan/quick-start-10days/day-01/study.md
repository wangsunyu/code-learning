# 第一天：Java 基础语法速通

## 学习目标
1. 快速建立 Java 语法与 C/C++、JavaScript、Python 等语言的差异认知。
2. 掌握 Java 的类型系统、控制流、数组、方法重载与可变参数。
3. 理解值传递与引用传递的本质，避免与其他语言的语义混淆。

## 核心概念

### 1. Java 类型系统速览
Java 是静态强类型语言，一切皆为对象（除 8 种基本类型外）。基本类型直接存储值，包装类型存储对象引用：
- 整数：`byte` (8), `short` (16), `int` (32), `long` (64)
- 浮点：`float` (32), `double` (64)
- 字符：`char` (16-bit Unicode)
- 布尔：`boolean`（JVM 内部以 int 实现）
- 包装类：`Integer`, `Long`, `Double`, `Boolean` 等，支持自动装箱/拆箱（Autoboxing/Unboxing）

**与其他语言的关键差异**：
- C++：`int` 大小依赖平台；Java 中 `int` 固定 32 位。
- JS/Python：数字无上限；Java 中 `long` 最大约 9e18，溢出静默回绕。
- Kotlin：`Int` 可空；Java 中基本类型不可空，包装类可为 `null`。

### 2. 控制流与异常处理
`switch` 在 Java 12+ 支持表达式语法（`->` 和 `yield`），但 Android 开发中需关注 desugar 兼容性。`for-each` 循环底层基于 `Iterable` 接口和 `Iterator`。

异常体系分为：
- **Checked Exception**：编译期强制处理（如 `IOException`）
- **Unchecked Exception**：运行时异常（如 `NullPointerException`, `IllegalArgumentException`）

Android 开发中应优先抛出 `RuntimeException` 子类，避免方法签名被 checked exception 污染。

### 3. 方法重载、重写与可变参数
- **重载（Overload）**：同名不同参，编译期绑定。仅返回值不同不构成重载。
- **重写（Override）**：子类覆盖父类方法，运行时多态。`@Override` 注解强制编译期校验。
- **可变参数（varargs）**：`void foo(String... args)` 底层转为 `String[]`，调用时 `foo("a", "b")` 自动装箱为数组。

### 4. 值传递的真相
Java 只有**值传递**：
- 基本类型：传递的是值的副本，方法内修改不影响外部。
- 引用类型：传递的是对象引用的副本，方法内修改对象内容会影响外部，但重新赋值引用不会影响外部。

这与 C++ 的引用传递、Python 的对象引用语义均有差异，是 Java 面试高频考点。

## 源码分析重点
1. `Integer.java` 中的 `-128~127` 缓存池（`IntegerCache`），`==` 与 `equals()` 的陷阱。
2. `ArrayList.java` 的 `for-each` 迭代器实现，`ConcurrentModificationException` 的触发条件。

## 最佳实践
1. 数值计算优先使用 `int`/`long`，避免无意义的装箱拆箱。
2. 字符串拼接在循环中使用 `StringBuilder`，而非 `+`。
3. 比较对象始终使用 `equals()`，除非明确比较引用地址。
4. 方法参数超过 4 个时考虑封装为对象或 Builder。
5. 异常处理遵循"早抛出、晚捕获"原则，不要在 DAO/工具类中吞掉异常。

## 常见坑点
1. `==` 比较包装类对象时，-128~127 范围内为 `true`，范围外为 `false`。
2. `switch` 不支持 `long`、`float`、`double`，Java 17+ 才支持 `String` 的完全优化。
3. `final` 修饰引用类型时，引用不可变，但对象内容可变。
4. `Arrays.asList()` 返回的列表不支持 `add()`/`remove()`，底层是固定大小的内部类。
5. `System.arraycopy()` 和 `Arrays.copyOf()` 对对象数组是浅拷贝。
