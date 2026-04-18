# 第一天习题逐题讲解与评分标准

## 评分标准（共 7 题，满分 100 分）

| 维度 | 权重 | 说明 |
|------|------|------|
| 源码分析深度 | 25% | 能否准确引用 DEX 结构、脱糖类命名空间、字节码属性 |
| 编码正确性 | 25% | 代码是否可编译、可运行，边界条件是否处理 |
| 互调用边界意识 | 20% | 是否正确识别 Kotlin `inline`、可空性、value class 对 Java 的影响 |
| 工程化思维 | 20% | 规则是否精准、方案是否可落地、是否考虑包体积与维护成本 |
| 性能与运行时洞察 | 10% | 对 AOT、R8、JIT 预热等因素是否有基本判断 |

---

## 习题 1：脱糖侦探

### 参考答案核心步骤

1. 创建 Library 模块，在 `build.gradle` 中配置：
   ```groovy
   android {
       compileOptions {
           sourceCompatibility JavaVersion.VERSION_17
           targetCompatibility JavaVersion.VERSION_17
           coreLibraryDesugaringEnabled true // 与 false 对比
       }
   }
   dependencies {
       coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.0.4")
   }
   ```

2. 使用 APK Analyzer 查看 DEX，开启脱糖后会发现：
   - `j$.time.ZonedDateTime` 及其依赖类（`j$.time.ZoneId`、`j$.time.ZoneOffset` 等）出现在 DEX 中。
   - `j$.util.Optional` 及其 `map`、`filter`、`orElse` 方法出现在 DEX 中。
   - `AuditEvent` 被编译为普通 final class，带有 `Record` 超类（若设备 API < 33，D8 会将其脱糖为不含 `Record` 超类的普通类）。

3. 关闭脱糖后，在 API 26 设备上运行会直接抛出 `NoClassDefFoundError`（`java.time` 在 API 26 才部分引入，且 `ZonedDateTime` 在 API 26 并不存在）。

### 核心思路分析

- 脱糖不是魔法，它是把高版本 API 的实现类打包进你的 APK，并在编译期重写调用点到这些类。
- `java.time` 在 API 26 仅有 `Instant`、`Duration`、`LocalDate` 等少数类，没有 `ZonedDateTime`。因此即使 target API = 26，没有脱糖也会崩溃。
- `record` 的语言特性由 `javac` 处理，D8 负责将其转换为旧设备可识别的字节码（去掉 `Record` 超类、生成访问器等）。

### 常见错误提醒

- 只对比 APK 大小，没有深入 DEX 类列表。
- 误以为 `java.time` 在 API 26 完全可用，导致分析结论错误。
- 没有提到 `j$` 前缀命名空间，说明对脱糖实现不了解。

---

## 习题 2：互调用边界

### 参考答案

```java
Result<String> result = fetchResult();
if (result instanceof Result.Success<?> s) {
    String data = (String) s.getData();
    // 处理成功
} else if (result instanceof Result.Error e) {
    Throwable ex = e.getEx();
    // 处理失败
}
```

- `fold` 是 Kotlin `inline` 函数，编译后不会在字节码中生成可调用方法，因此 Java 完全看不到它。
- 替代方案：要求 Kotlin 团队提供一个非内联的 `foldJvm` 包装方法，或者使用 `when` 风格的 `instanceof` 判断。
- 如果 `Result` 改为 `value class`（Kotlin 1.5+），JVM 后端默认会将其包装为 `Result<T>` 实例（除非使用 `@JvmInline` 且类型为内联值）。对于 `sealed class`，`value class` 不适用，因为 `value class` 不能继承其他类。如果强行改为 `@JvmInline value class Result<T>(val value: Any?)`，Java 侧会看到裸的 `Object` 类型，类型安全完全丧失。

### 核心思路分析

- Kotlin `inline` 的本质是编译期内联，没有 ABI 入口。Java 作为另一种源语言，无法触发 Kotlin 编译器的内联逻辑。
- `sealed class` 在 Java 中就是普通抽象类，只是构造器可见性受限。Java 17 的模式匹配 `instanceof` 可以优雅地处理它。

### 常见错误提醒

- 试图在 Java 中直接调用 `result.fold(...)`，编译报错后不知道原因。
- 误以为 `value class` 对 Java 调用端完全透明；实际上 `@JvmInline` 的 mangling 会导致方法签名变化。
- 没有提出让 Kotlin 侧提供非内联包装函数的工程化建议。

---

## 习题 3：Stream vs 手写循环

### 参考答案

测试框架可以使用 JMH（服务端）或 Android 的 `androidx.benchmark:benchmark-junit4`（设备端）。关键控制变量：

- 预热至少 10 轮，排除 JIT/AOT 干扰。
- 每次测量前手动触发 `System.gc()` 并 sleep，减少 GC 噪音。
- 分别测试 `n = 10, 1000, 100_000`。

典型结果（相对值，设备不同会有差异）：

| n | Stream (ns) | For-loop (ns) | 倍数 |
|---|-------------|---------------|------|
| 10 | 800 | 150 | 5.3x |
| 1000 | 12,000 | 4,500 | 2.7x |
| 100_000 | 850,000 | 620,000 | 1.4x |

### 核心思路分析

- **差距随 n 增大而缩小**：Stream 的固定开销（构建 Pipeline、分配中间节点、方法分派）在 n 较小时占主导；当 n 很大时，遍历本身成为主导，fuse-and-loop 优化开始显现威力。
- **ART AOT 角度**：Stream 管道涉及多个合成类和方法调用边界（`map` 的 lambda、`Spliterator` 的 `tryAdvance`）。AOT 编译器（dex2oat）虽然会做内联，但跨多个类的虚方法调用仍然可能超出内联预算，导致峰值性能略低于手写循环。

### 常见错误提醒

- 没有预热，导致测得的是解释执行时间，不能代表真实性能。
- 在微基准中打印日志或分配额外对象，引入无关噪音。
- 结论过于绝对（如“Stream 永远比 for 慢”或“Stream 和 for 一样快”），没有区分数据规模和场景。

---

## 习题 4：R8 + 默认方法 + 动态代理

### 参考答案

R8 在压缩阶段会分析默认方法是否被直接调用。如果它发现某个默认方法只在接口内部被引用，而没有任何实现类或外部调用点保留它，就可能将其内联到实现类中，甚至直接删除接口方法声明。当动态代理通过反射调用该默认方法时，方法已不存在，抛出 `NoSuchMethodError`。

最小 keep 规则：

```proguard
-keep interface com.example.Logger { *; }
-keepclassmembers interface com.example.Logger {
    public default ** *(**);
}
```

如果只有一个实现类需要代理，可以进一步精简：

```proguard
-keep interface com.example.Logger {
    public default void log(java.lang.String);
}
```

但这仍然需要保留接口本身。权衡：规则越精确，R8 删除的冗余代码越多，APK 越小；但规则过于细碎会增加维护成本。推荐在接口级别统一保留默认方法，因为接口数量通常远小于实现类数量。

### 核心思路分析

- R8 的优化假设是：如果方法没有被直接调用，就可以内联或删除。动态代理的反射调用不在 R8 的静态分析范围内。
- `-keepclassmembers` 保留成员但不保留类名；对于接口代理，类名也必须保留，因此需要 `-keep`。

### 常见错误提醒

- 只写 `-keepclassmembers` 而不写 `-keep`，导致接口名被混淆，代理时 `Class.forName` 失败。
- 规则写得太宽泛（如 `-keep interface ** { *; }`），导致 R8 保留大量无用代码。
- 没有解释为什么默认方法会被内联，只说“R8 很激进”。

---

## 习题 5：Records + 反射 + SQLite

### 参考答案核心代码

```java
public class RecordMapper {
    public static ContentValues toContentValues(Record record) {
        return toContentValues(record, 0);
    }

    private static ContentValues toContentValues(Record record, int depth) {
        if (depth > 3) throw new IllegalArgumentException("Max depth exceeded");
        ContentValues cv = new ContentValues();
        for (RecordComponent rc : record.getClass().getRecordComponents()) {
            Object value = rc.getAccessor().invoke(record);
            String name = rc.getName();
            if (value instanceof Optional<?> opt) {
                value = opt.orElse(null);
                if (value == null) continue;
            }
            if (value instanceof Instant inst) {
                cv.put(name, inst.toEpochMilli());
            } else if (value instanceof Record nested) {
                cv.put(name, nestedRecordToJson(nested, depth + 1));
            } else if (value != null) {
                cv.put(name, value.toString());
            }
        }
        return cv;
    }

    private static String nestedRecordToJson(Record record, int depth) {
        // 简化实现：手动拼接 JSON
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        boolean first = true;
        for (RecordComponent rc : record.getClass().getRecordComponents()) {
            if (!first) sb.append(",");
            first = false;
            sb.append("\"").append(rc.getName()).append("\":\"").append(rc.getAccessor().invoke(record)).append("\"");
        }
        sb.append("}");
        return sb.toString();
    }
}
```

### 核心思路分析

- `RecordComponent.getAccessor()` 返回的是编译器生成的方法句柄，调用开销低于普通反射字段读写。
- `Optional` 不应该直接存入数据库，必须 unwrap。如果为空，最佳策略是跳过该字段（不放入 `ContentValues`），让 SQLite 使用默认值或 NULL。
- 嵌套 Record 的 JSON 化可以手动拼接，也可以用 `StringBuilder` 递归处理。限制深度是为了防止循环引用或恶意深层嵌套导致栈溢出。

### 常见错误提醒

- 使用 `record.getClass().getDeclaredFields()` 而不是 `getRecordComponents()`，虽然通常也能工作，但不符合规范，且可能读取到合成字段。
- 没有处理 `Optional.empty()`，导致把空 `Optional` 的字符串表示 `"Optional.empty"` 存入了数据库。
- 递归没有深度限制，遇到循环引用会 `StackOverflowError`。

---

## 习题 6：Kotlin 可空性迁移

### 参考答案

NPE 来源分析：

1. Kotlin 编译器默认会生成 `@Nullable` / `@NotNull` 注解（通过 `kotlin-stdlib` 的 `org.jetbrains.annotations`），但 Java 编译器不会强制检查这些注解。如果团队没有启用 NullAway、Checker Framework 或 IDE 检查，Java 开发者很容易忽略它们。
2. `String?` 在 Kotlin 侧明确可为空，但 Java 侧把它当作普通 `String` 使用，直接调用 `.toUpperCase()` 就会 NPE。

三种工程化方案（按成本从低到高）：

1. **开启 Kotlin 编译器的严格 JSR-305 模式**（`-Xjsr305=strict`），让 Java 编译器将缺失注解视为可空。成本最低，只需改构建脚本；副作用是可能引入大量编译警告，需要逐步修复。
2. **在 Java 侧引入 NullAway**。成本中等，需要配置 Bazel/Gradle 插件，并对现有代码分批加 `@Nullable`/`@NonNull` 注解；副作用是初期编译失败率很高，需要投入人力清理。
3. **将 Kotlin 的 `String?` 改为 `String`**，并在 Kotlin 侧用空字符串 `""` 替代 `null`。成本高，可能破坏 Kotlin 侧的空安全语义；副作用是丢失了“缺失值”的表达能力，可能引入更多业务逻辑 bug。

如果只修改 Kotlin 侧代码：

- 最佳策略是给 `name` 加默认值：`data class UserProfile(val name: String? = null, val age: Int = 0)`，但这不能阻止 NPE。
- 更安全的做法是在 Kotlin 侧提供一个 **Java 友好的包装属性或方法**：
  ```kotlin
  data class UserProfile(val name: String?, val age: Int) {
      @JvmName("getNameOrEmpty")
      fun getNameOrEmpty(): String = name ?: ""
  }
  ```
  这样 Java 代码可以逐步迁移到 `getNameOrEmpty()`，而 Kotlin 代码继续使用安全的 `name`。

### 核心思路分析

- 可空性迁移的核心是“渐进式”：不能指望一次重构解决所有问题。通过编译器标志、静态分析工具和兼容 API 三层手段，可以逐步收紧边界。
- `@JvmName` 是 Kotlin 提供的互调用利器，可以在不改变 Kotlin 语义的前提下，为 Java 提供另一个方法名。

### 常见错误提醒

- 建议“把所有 Kotlin 可空类型改成非空”，这在已有业务中往往不可行，且会扭曲 Kotlin 的空安全设计。
- 没有提到 `-Xjsr305=strict`，说明对 Kotlin-Java 互调用工具链不熟悉。
- 忽略 `@JvmName` 的存在，导致提出的兼容方案过于笨重。

---

## 习题 7：`var` 与复杂泛型

### 参考答案

代码片段：

```java
var list = new ArrayList<>();
list.add("hello");
```

**不能通过编译**。`new ArrayList<>()` 使用了菱形运算符，但没有目标类型推断上下文（左侧是 `var`）。编译器无法推断类型参数，会报错：`Cannot infer type arguments for ArrayList<>`。

对比：

- `var list = new ArrayList<String>();`：合法，`list` 的类型推断为 `ArrayList<String>`。
- `ArrayList<String> list = new ArrayList<>();`：合法，菱形运算符从左侧目标类型推断出 `String`。

从字节码层面看，上述两种合法写法生成的字节码完全一致：局部变量表的类型签名都是 `Ljava/util/ArrayList;`，泛型信息仅在 `LocalVariableTypeTable` 属性中保留，供调试器和反射使用，不影响运行时行为。

关于 R8 压缩：`var` 本身不会增加任何字节码或运行时开销，因此不会对 R8 产生负面影响。但需要注意：`var` 可能诱使开发者写出更长的链式调用（如 `var map = Map.of(...).entrySet().stream().collect(...)`），导致中间对象和合成类增多，间接增加 DEX 体积。这是代码风格问题，不是 `var` 本身的问题。

### 核心思路分析

- `var` 只是语法糖，编译器在编译期就将其替换为具体类型。字节码中不存在 `var` 关键字。
- 菱形推断依赖“目标类型”（target type）。`var` 没有提供目标类型，因此与裸菱形运算符冲突。

### 常见错误提醒

- 认为 `var` 会在运行时做动态类型推断，混淆了 Java 的 `var` 与 JavaScript 的 `var`。
- 认为 `var` 会影响 R8 混淆，实际上 R8 看到的字节码与显式类型声明完全一致。
- 没有解释清楚为什么 `new ArrayList<>()` 在 `var` 上下文中失败。
