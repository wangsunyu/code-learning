# 第三天：泛型擦除、反射、注解处理器（APT）→ 手写简化版 ButterKnife

## 学习目标

1. 深入理解 Java 泛型擦除的编译器契约，掌握 `Signature` 属性与 `TypeToken` 的运行时恢复原理。
2. 建立 Android 反射的成本意识：ART AOT 优化绕过、`Method.invoke` 开销、以及 API 28+ 的 Hidden API 限制。
3. 掌握 Annotation Processing Tool（APT）的完整生命周期，能够独立编写一个生成 Java 源码的处理器。
4. 通过手写简化版 ButterKnife，理解“编译时代码生成 + 极小运行时反射”的经典 Android 框架设计模式。

---

## 核心概念一：泛型擦除（Type Erasure）

Java 泛型是静态类型系统的特性，编译器在生成字节码时会执行擦除（erasure）：

- 所有类型参数被替换为它们的边界（bound），无界参数替换为 `Object`。
- 编译器在必要位置插入强制类型转换（cast）。
- 为保持多态性，编译器生成桥接方法（bridge methods）。

例如，`List<String>` 和 `List<Integer>` 在运行时共享同一个 `Class` 对象（`java.util.List`）。因此以下代码是非法的：

```java
if (obj instanceof List<String>) { ... } // 编译错误
```

但泛型信息并非完全消失。编译器会在类文件的 `Signature` 属性中保留完整的泛型签名，供反射 API 读取：

```java
Method m = MyClass.class.getMethod("getList");
Type returnType = m.getGenericReturnType(); // 可能返回 ParameterizedType
```

关键洞察：`Signature` 属性对 JVM 链接和运行没有任何影响，它仅服务于反射、调试器和某些字节码分析工具。

---

## 核心概念二：SuperTypeToken 与运行时类型恢复

Gson 的 `TypeToken` 利用了一个巧妙的编译器行为：当你创建匿名子类 `new TypeToken<List<String>>() {}` 时，编译器会为该匿名类生成 `Signature` 属性，其中包含父类的实际类型参数 `List<String>`。

逐行解读 `SuperTypeToken` 的实现：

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

1. `getClass()` 返回匿名子类的 `Class` 对象（如 `SuperTypeToken$1`）。
2. `getGenericSuperclass()` 读取该类的 `Signature` 属性，返回 `ParameterizedType`（如 `SuperTypeToken<List<String>>`）。
3. `getActualTypeArguments()[0]` 提取出 `List<String>`。

这个技巧被 Gson、Jackson、Retrofit 等库广泛使用，用于在运行时恢复泛型参数类型。

---

## 核心概念三：Android 反射的成本与限制

Android 上的反射有三重成本：

1. **AOT 优化绕过**：ART 的 AOT 编译器无法对反射调用做内联和去虚化（devirtualization），导致反射路径的性能通常远低于直接调用。
2. **`Method.invoke` 开销**：每次调用都涉及参数装箱/拆箱、访问权限检查、以及 native 层的 `invoke0` 分发。即使缓存了 `Method` 对象，单次调用开销仍可能是直接调用的 10~100 倍。
3. **Hidden API 限制（API 28+）**：Google 对非 SDK 接口实施了 greylist/blacklist 限制。反射访问 blacklist 成员会直接失败。

最佳实践：

- 反射一次，缓存 `Method`/`Field`/`Constructor` 到 `static final` 字段。
- 热路径上避免反射，优先使用编译时代码生成（APT、KSP）。
- 避免反射访问 `android.*` 内部实现。

---

## 核心概念四：注解处理器（APT）

APT 是 `javac` 的插件机制，通过 `javax.annotation.processing.Processor` 接口在编译期扫描注解、分析源码结构、并生成新的 `.java` 文件。

APT 的核心 API：

- `RoundEnvironment`：当前轮次中被注解标记的元素集合。
- `Element` / `TypeElement` / `VariableElement`：源码中的类、方法、字段的抽象表示。
- `TypeMirror` / `DeclaredType`：编译期的类型系统，可读取泛型信息（尚未擦除）。
- `Filer`：用于创建新的源文件或资源文件。
- `Messager`：向编译器输出错误/警告信息。

APT 与运行时反射的最大区别：

- APT 在编译期运行，可以访问泛型的完整信息（`TypeVariable`、`WildcardType`）。
- 生成的代码是普通 Java 代码，运行时零反射开销。
- 但 APT 不能修改已有类，只能生成新类。

---

## 核心概念五：ButterKnife 架构解析

ButterKnife 是“编译时代码生成 + 运行时绑定”的经典范例：

1. **编译期**：`ButterKnifeProcessor` 扫描 `@BindView` 和 `@OnClick` 注解，按宿主类（Activity/Fragment）分组，使用 JavaPoet 生成 `*Activity_ViewBinding` 类。
2. **运行时**：`ButterKnife.bind(activity)` 通过 `Class.forName(activity.getClass().getName() + "_ViewBinding")` 查找生成的类，并通过反射调用其构造器。
3. **生成的类**：构造器中执行普通的 `findViewById` 和 `setOnClickListener`，没有任何反射。

关键洞察：ButterKnife 的运行时反射仅限于一次 `Class.forName` + `Constructor.newInstance`，真正的 View 查找和事件绑定都是直接调用。这种设计将反射开销降到了最低。

---

## 源码分析：泛型签名的字节码双表示

编译一个包含泛型方法的类，然后用 `javap -v` 查看字节码，你会发现每个方法都有两个描述符：

- `descriptor`：擦除后的类型签名，供 JVM 链接使用。
- `Signature`：完整的泛型签名，供反射使用。

例如：

```java
public List<String> getNames() { ... }
```

`javap -v` 输出：

```
descriptor: ()Ljava/util/List;
Signature: ()Ljava/util/List<Ljava/lang/String;>;
```

JVM 在方法解析、调用、验证时完全忽略 `Signature`，只使用 `descriptor`。这就是为什么擦除后的代码能在任何旧版 JVM 上运行。而 `SuperTypeToken` 之所以能恢复泛型，正是因为它读取了 `Signature` 属性。

---

## 源码分析：ButterKnife Processor 逐行解读

以 `butterknife-compiler` 中的 `ButterKnifeProcessor` 为例：

1. `init(ProcessingEnvironment env)`：初始化处理器，获取 `Filer`、`Messager`、`TypeUtils`、`ElementUtils`。
2. `process(Set<? extends TypeElement> annotations, RoundEnvironment roundEnv)`：
   - 遍历所有被 `@BindView` 标记的 `VariableElement`。
   - 按 `enclosingElement`（宿主类）分组，存入 `Map<TypeElement, List<VariableElement>>`。
   - 对每个宿主类，验证字段修饰符（不能是 `private` 或 `static`）。
   - 使用 JavaPoet 的 `TypeSpec.classBuilder` 构建生成的类。
3. 生成的构造器：
   ```java
   public MainActivity_ViewBinding(MainActivity target, View source) {
       target.title = (TextView) source.findViewById(R.id.title);
       target.button = (Button) source.findViewById(R.id.button);
       source.findViewById(R.id.button).setOnClickListener(new DebouncingOnClickListener() {
           @Override public void doClick(View v) { target.onButtonClick(v); }
       });
   }
   ```

运行时绑定器：

```java
public static void bind(Activity target) {
    String clsName = target.getClass().getName() + "_ViewBinding";
    Class<?> bindingClass = Class.forName(clsName);
    bindingClass.getConstructor(target.getClass(), View.class)
                .newInstance(target, target.getWindow().getDecorView());
}
```

---

## 最佳实践

1. 需要运行时恢复泛型类型时，使用 `SuperTypeToken` 或自定义 `TypeToken`，不要依赖字段的泛型签名（字段签名可能被 ProGuard 移除）。
2. 反射获取的 `Method`/`Field` 必须缓存到 `static final` 中；绝不在循环内反复反射。
3. 将注解处理器放在独立的 `:compiler` 模块中，避免处理库（如 JavaPoet、AutoService）被打包进 APK DEX。
4. 使用 JavaPoet 或 KotlinPoet 生成代码，而不是字符串拼接；代码生成器能自动处理导入、命名冲突和格式化。
5. 在 APT 中，使用 `processingEnv.getTypeUtils().erasure(type)` 获取擦除后的类型，用于生成安全的强制类型转换。
6. API 28+ 避免反射访问 Android SDK 内部类和方法；优先使用公开 API 或系统服务。
7. 如果生成的类需要引用尚未编译的类（多轮编译场景），使用完全限定名（fully qualified name）或延迟到下一轮生成。

---

## 常见坑点

1. **误以为泛型在运行时仍然存在**：`List<String>` 和 `List<Integer>` 的 `Class` 对象完全相同，`instanceof List<String>` 是语法错误。
2. **在 APT 中缓存 `TypeMirror` 跨轮次使用**：`TypeMirror` 只在当前 `RoundEnvironment` 中有效，跨轮次缓存会导致 `IllegalArgumentException`。
3. **生成的类引用了后续轮次才编译的类**：javac 的多轮编译机制会导致 `ClassNotFoundException`，应使用完全限定名或延迟生成。
4. **反射调用私有成员时未处理 API 28+ 限制**：`setAccessible(true)` 对 blacklist 成员无效，可能在某些设备上静默失败。
5. **混淆 `TypeMirror` 与 `Class`**：APT 中不能直接使用 `Class.forName`，必须使用 `TypeMirror` 和 `TypeElement`。
6. **ButterKnife 绑定失败时没有优雅降级**：如果生成的类缺失（如 R8 误删），`Class.forName` 会抛出 `ClassNotFoundException`，应提供明确的错误提示或降级路径。

---

## 知识延伸

- **KSP（Kotlin Symbol Processing）**：Kotlin 的注解处理新方案，比 kapt 更快、更轻量，且能更好地处理 Kotlin 特有的语法（如 `value class`、`sealed class`、`suspend fun`）。对于纯 Kotlin 项目，建议逐步迁移到 KSP。
- **字节码操作库（ASM/Javassist）**：与 APT 不同，ASM 在编译后修改字节码（transform），可以实现 APT 无法做到的功能（如插入方法体、修改已有类）。Android 中的 Transform API（已被 AGP 8 废弃）和 Gradle Plugin 的 `AsmClassVisitorFactory` 是典型应用场景。
- **Java 的 `VarHandle` 与 `MethodHandle`**：在 Java 9+ 中，`VarHandle` 提供了比反射更高效的原子字段访问，`MethodHandle` 提供了更灵活的调用分发。但在 Android 上，这些 API 的可用性和性能优势有限，不建议在热路径上使用。
- **ProGuard/R8 对 `Signature` 属性的影响**：R8 默认会移除未被反射使用的 `Signature` 属性以减小 DEX 体积。如果你的框架依赖 `getGenericReturnType()`，必须在规则中保留 `Signature`：`-keepattributes Signature`。
