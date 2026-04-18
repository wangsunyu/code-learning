# 第三天习题逐题讲解与评分标准

## 评分标准（共 7 题，满分 100 分）

| 维度 | 权重 | 说明 |
|------|------|------|
| 泛型与字节码理解 | 20% | 能否准确解释擦除、Signature 属性、SuperTypeToken 原理 |
| APT 编码能力 | 25% | 处理器是否正确分组、校验、生成代码；运行时绑定器是否健壮 |
| 反射源码阅读能力 | 20% | 对 Method.invoke、native 检查、setAccessible 的描述是否准确 |
| 工程化与规则编写 | 20% | ProGuard 规则是否精准、迁移评估是否务实 |
| 性能分析 | 15% | 反射基准设计是否公平，AOT 优化绕过的解释是否正确 |

---

## 习题 1：运行时恢复泛型类型

### 参考答案

```java
public abstract class SuperTypeToken<T> {
    private final Type type;
    protected SuperTypeToken() {
        ParameterizedType superClass = (ParameterizedType) getClass().getGenericSuperclass();
        this.type = superClass.getActualTypeArguments()[0];
    }
    public Type getType() { return type; }
}
```

### 核心思路分析

- 普通 `new SuperTypeToken<List<String>>()` 创建的是直接实例，其 `Class` 对象就是 `SuperTypeToken.class`，`getGenericSuperclass()` 返回的是带有类型变量 `T` 的声明，而不是 `List<String>`。
- 匿名内部类 `new SuperTypeToken<List<String>>() {}` 会让编译器生成一个新的类（如 `SuperTypeToken$1`），并在其 `Signature` 属性中记录父类的实际类型参数 `List<String>`。
- `javap -v` 查看匿名类时，`Signature` 属性的值类似于 `LSuperTypeToken<Ljava/util/List<Ljava/lang/String;>;>;`。
- JVM 在链接和方法解析时**完全不读取** `Signature`，它只使用 `descriptor`。`Signature` 仅服务于反射和调试器。

### 常见错误提醒

- 认为普通实例化也能获取泛型参数，没有理解匿名子类是触发 `Signature` 保留的关键。
- 误以为 `Signature` 影响 JVM 链接或运行时类型检查。
- 没有使用 `javap -v` 验证，而是仅凭猜测描述字节码内容。

---

## 习题 2：反射调用性能基准

### 参考答案

性能排序（从快到慢）：

1. 直接调用
2. 缓存 `Method` + `setAccessible(true)`
3. 缓存 `Method` 但不做 `setAccessible(true)`
4. 不缓存 `Method`

### 核心思路分析

- **不缓存 `Method`**：每次都要执行 `Class.getDeclaredMethod`，涉及字符串匹配、权限遍历、native 调用，开销最大。
- **缓存 `Method` 但不 `setAccessible(true)`**：每次 `invoke` 都要在 native 层执行访问检查（caller class 是否有权访问目标方法），以及可能的 `SecurityManager` 检查。
- **`setAccessible(true)`**：绕过了访问检查，减少了 native 层的权限校验开销。但 `invoke` 仍然需要参数装箱/拆箱、方法分派。
- **直接调用**：ART AOT 编译器可以内联目标方法、消除虚方法分派、优化寄存器分配。峰值性能最优。

**ART AOT 角度**：

反射调用通过 `Method.invoke` 进入 native `invoke0`，ART 无法预知目标方法地址，因此不能做方法内联（inlining）和去虚化（devirtualization）。即使缓存了 `Method`，调用路径仍然是一个固定的 native stub，无法享受 AOT 的峰值优化。

### 常见错误提醒

- 基准测试没有预热，测得的是解释执行时间。
- 认为 `setAccessible(true)` 能将反射性能提升到与直接调用接近，忽略了装箱和 native 分派的开销。
- 没有解释 ART AOT 编译器为什么对反射路径无能为力。

---

## 习题 3：手写 BindView 注解处理器

### 参考答案

**注解定义**：

```java
@Retention(RetentionPolicy.SOURCE)
@Target(ElementType.FIELD)
public @interface BindView {
    int value();
}
```

**处理器核心逻辑**：

```java
@SupportedAnnotationTypes("com.example.day03.BindView")
@SupportedSourceVersion(SourceVersion.RELEASE_17)
public class BindViewProcessor extends AbstractProcessor {
    @Override
    public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment roundEnv) {
        Map<TypeElement, List<VariableElement>> grouped =
            roundEnv.getElementsAnnotatedWith(BindView.class).stream()
                .filter(e -> e.getKind() == ElementKind.FIELD)
                .map(e -> (VariableElement) e)
                .collect(Collectors.groupingBy(e -> (TypeElement) e.getEnclosingElement()));

        for (Map.Entry<TypeElement, List<VariableElement>> entry : grouped.entrySet()) {
            TypeElement enclosing = entry.getKey();
            List<VariableElement> fields = entry.getValue();
            if (!validate(fields)) return true;
            try {
                generateBindingClass(enclosing, fields);
            } catch (IOException e) {
                processingEnv.getMessager().printMessage(Diagnostic.Kind.ERROR,
                    "Failed to generate binding: " + e.getMessage(), enclosing);
            }
        }
        return true;
    }

    private boolean validate(List<VariableElement> fields) {
        boolean valid = true;
        for (VariableElement f : fields) {
            if (f.getModifiers().contains(Modifier.PRIVATE) || f.getModifiers().contains(Modifier.STATIC)) {
                processingEnv.getMessager().printMessage(Diagnostic.Kind.ERROR,
                    "@BindView fields must not be private or static", f);
                valid = false;
            }
        }
        return valid;
    }

    private void generateBindingClass(TypeElement enclosing, List<VariableElement> fields) throws IOException {
        String pkg = processingEnv.getElementUtils().getPackageOf(enclosing).getQualifiedName().toString();
        String targetClass = enclosing.getSimpleName().toString();
        String bindingClass = targetClass + "_ViewBinding";

        JavaFileObject file = processingEnv.getFiler().createSourceFile(
            pkg.isEmpty() ? bindingClass : pkg + "." + bindingClass, enclosing);

        try (PrintWriter out = new PrintWriter(file.openWriter())) {
            if (!pkg.isEmpty()) {
                out.println("package " + pkg + ";");
                out.println();
            }
            out.println("import android.view.View;");
            out.println();
            out.println("public final class " + bindingClass + " {");
            out.println("    public " + bindingClass + "(" + targetClass + " target, View source) {");
            for (VariableElement f : fields) {
                String fieldName = f.getSimpleName().toString();
                int id = f.getAnnotation(BindView.class).value();
                out.println("        target." + fieldName + " = source.findViewById(" + id + ");");
            }
            out.println("    }");
            out.println("}");
        }
    }
}
```

**运行时绑定器**：

```java
public class Binder {
    public static void bind(Activity target) {
        try {
            String clsName = target.getClass().getName() + "_ViewBinding";
            Class<?> bindingClass = Class.forName(clsName);
            bindingClass.getConstructor(target.getClass(), View.class)
                        .newInstance(target, target.getWindow().getDecorView());
        } catch (Exception e) {
            throw new RuntimeException("Unable to bind views for " + target.getClass().getName(), e);
        }
    }
}
```

**Fragment 场景**：

如果宿主是 `Fragment`，构造器的第二个参数应该传 `fragment.getView()`（即 Fragment 的根 View），而不是 `fragment.getActivity().getWindow().getDecorView()`。因为 Fragment 的视图树是 DecorView 的子树，使用 DecorView 会导致 `findViewById` 可能找到其他 Fragment 的同名控件。

### 常见错误提醒

- 分组时错误地使用 `getEnclosingElement()` 而没有过滤 `ElementKind.CLASS`。
- 生成的构造器中使用了 `target.getWindow().getDecorView()`，没有考虑 Fragment 场景。
- 没有校验字段修饰符，导致生成的代码无法访问 `private` 字段。
- 处理器没有返回 `true`，导致其他处理器也可能处理该注解，产生冲突。

---

## 习题 4：APT 与泛型参数

### 参考答案

在 APT 中解析泛型参数字段：

```java
TypeMirror fieldType = variableElement.asType();
if (fieldType.getKind() == TypeKind.TYPEVAR) {
    TypeVariable typeVar = (TypeVariable) fieldType;
    TypeMirror upperBound = typeVar.getUpperBound(); // 例如 View
    TypeMirror erased = processingEnv.getTypeUtils().erasure(upperBound);
    String erasedType = erased.toString(); // "android.view.View"
}
```

生成的构造器代码：

```java
out.println("    @SuppressWarnings(\"unchecked\")");
out.println("    public " + bindingClass + "(" + targetClass + " target, View source) {");
for (VariableElement f : fields) {
    String fieldName = f.getSimpleName().toString();
    int id = f.getAnnotation(BindView.class).value();
    TypeMirror ft = f.asType();
    String castType = processingEnv.getTypeUtils().erasure(ft).toString();
    out.println("        target." + fieldName + " = (" + castType + ") source.findViewById(" + id + ");");
}
out.println("    }");
```

### 核心思路分析

- APT 在编译期运行，此时泛型信息尚未擦除。`TypeVariable.getUpperBound()` 可以直接读取 `T extends View` 中的 `View`。
- 运行时反射中，`Field.getGenericType()` 也能读取 `TypeVariable`，但无法解析其具体绑定（因为绑定取决于类的实例化方式）。如果类没有实例化泛型参数（如 `MyActivity<T>` 本身也是泛型类），运行时只能看到 `T` 的上界。
- 生成的代码中需要 `@SuppressWarnings("unchecked")`，因为 `findViewById` 返回 `View`，而字段类型在擦除后可能是 `T`（即 `Object`），编译器会报 unchecked cast 警告。

### 常见错误提醒

- 直接使用 `fieldType.toString()` 作为 cast 类型，没有处理 `TypeVariable`。
- 忘记添加 `@SuppressWarnings`，导致生成的代码编译警告过多。
- 混淆了 APT 的 `TypeMirror` 与运行时的 `java.lang.reflect.Type`。

---

## 习题 5：阅读 AOSP 源码 — Method.invoke

### 参考答案

**Java 层 `invoke` 的前三件事**（按代码顺序）：

1. 检查 `override` 标志（由 `setAccessible` 设置）。
2. 对传入的参数数组做快速路径检查（是否为 `null` 或空数组）。
3. 调用 native 方法 `invoke0`。

**Native 层 `invoke0` 的两类检查**：

1. **访问权限检查**：验证调用者类（caller class）是否有权访问目标方法。如果 `override == true`（即 `setAccessible(true)`），则跳过此检查。
2. **参数合法性检查**：验证参数数量和类型是否匹配目标方法的签名，必要时进行装箱/拆箱转换。

**`setAccessible(true)` 提升性能的原因**：

它绕过了 native 层的访问权限检查。虽然 `invoke0` 仍然需要参数转换和方法分派，但权限检查涉及类加载器层级比较和安全管理器回调，是一笔不可忽视的开销。

**Android 9+ blacklist 成员的行为**：

即使调用了 `setAccessible(true)`，native 层的 `invoke0` 会额外检查目标成员是否在 blacklist 中。如果是，ART 会直接拒绝访问，表现为抛出 `NoSuchFieldException`/`NoSuchMethodException`，或在某些情况下静默返回 `null`/失败。

### 常见错误提醒

- 认为 `setAccessible(true)` 能突破一切限制，不了解 API 28+ 的 native 层黑名单校验。
- 将 Java 层的 `AccessibleObject.override` 与 native 层的访问检查混为一谈。
- 没有提到参数装箱/拆箱也是反射开销的一部分。

---

## 习题 6：R8 与 Signature 属性

### 参考答案

R8 在压缩阶段会分析哪些属性被实际使用。如果它通过静态分析发现没有任何代码调用 `getGenericReturnType()`、`getGenericParameterTypes()` 等反射 API，就会认为 `Signature` 属性是死代码，将其移除以减小 DEX 体积。

最精确的保留规则：

```proguard
-keepattributes Signature
```

如果只需要保留特定包下接口的 `Signature`，可以结合 `-keep` 和 `-keepattributes`：

```proguard
-keep interface com.example.framework.api.** { *; }
-keepattributes Signature
```

注意：`-keepattributes Signature` 是全局属性保留，无法针对单个类精确控制。但可以通过 `-keep` 确保相关类不被混淆和删除，同时配合 `-keepattributes Signature` 保证属性不被剥离。

如果要进一步细化，可以使用 `-keepclassmembers` 仅保留特定类的成员，但 `Signature` 是类级别的属性，R8 目前不支持按类粒度保留属性。

### 常见错误提醒

- 只写 `-keep` 而不写 `-keepattributes Signature`，导致类名保留了但泛型签名丢失。
- 使用过于宽泛的 `-keepattributes *`，导致 DEX 体积不必要膨胀。
- 不了解 `Signature` 是类文件属性，而不是方法/字段级别的独立实体。

---

## 习题 7：从 APT 到 KSP 的迁移评估

### 参考答案

**APT（kapt） vs KSP 对比**：

| 维度 | APT (kapt) | KSP |
|------|------------|-----|
| 编译速度 | 慢（需要生成 stub，再跑 javac） | 快（直接处理 Kotlin AST） |
| Kotlin 语法支持 | 有限（通过 stub 丢失部分信息） | 完整（支持 value class、sealed class、suspend fun） |
| Java 混合项目 | 兼容（基于 javac） | 兼容（可处理 Java 源码，但不如 javac 成熟） |
| 工具链复杂度 | 低（标准 javax.annotation.processing） | 中（需要引入 KSP Gradle 插件和依赖） |

**同时处理 Kotlin data class 和 Java record**：

KSP 更适合。因为 Kotlin `data class` 的某些特性（如主构造器参数、默认参数、`value class`）在 kapt 的 Java stub 中可能丢失或变形。而 KSP 直接读取 Kotlin AST，能完整保留这些信息。对于 Java `record`，KSP 也能处理，但不如 APT 成熟（因为 APT 运行在 javac 上，对 Java 语法的支持是原生的）。

**迁移路线图**（从低到高）：

1. **低风险阶段**：先在一个纯 Kotlin 的独立模块（如 `:network:compiler`）中试点 KSP，验证生成的代码与现有 APT 输出一致。（改动量：小）
2. **中风险阶段**：将核心注解处理器迁移到 KSP，同时保留 APT 作为回退方案（双轨运行），确保 CI 和发布流程稳定。（改动量：中）
3. **高风险阶段**：全面移除 kapt，统一使用 KSP。需要更新所有模块的 Gradle 配置、文档、以及第三方依赖的兼容性检查。（改动量：大）

### 常见错误提醒

- 认为 KSP 完全不能处理 Java 源码，实际上 KSP 支持 Java，只是对 Kotlin 语法的支持更优。
- 建议一次性全量迁移，忽略了双轨运行的缓冲价值。
- 没有提到 kapt 生成 stub 的额外编译开销是迁移的主要动力。
