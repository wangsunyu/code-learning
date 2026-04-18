# Day 48：Kotlin 互操作与迁移准备

## 学习目标

1. 理解为什么 Android 开发者需要了解 Kotlin。
2. 掌握在 Java 项目中调用 Kotlin 代码的方法。
3. 了解 Kotlin 与 Java 的核心语法差异，为后续学习做准备。

## 前置知识

- Day 01-14：Java 基础与进阶
- Day 15-47：Android 开发

---

## 1. 为什么需要 Kotlin

Google 在 2019 年宣布 Kotlin 为 Android 开发的首选语言。现在打开任何一篇 Android 技术文章或开源项目，80% 以上的代码都是 Kotlin。

### 但为什么先学 Java？

- **大量遗留代码**：很多公司的老项目仍是 Java 写的，入职后大概率要维护 Java 代码
- **Kotlin 建立在 Java 之上**：理解 Java 后学 Kotlin 会更快
- **互操作需求**：在现有 Java 项目中逐步引入 Kotlin 是常见场景

### Kotlin 的优势

| 特性 | Kotlin | Java |
|------|--------|------|
| 空安全 | 编译期检查（? / !!） | 运行期可能 NPE |
| 代码简洁 | 类型推导、默认参数、扩展函数 | 较冗长 |
| 协程 | 原生支持 | 需用 Thread/Executor |
| 数据类 | `data class` 一行定义 | 需手写 getter/setter/hashCode/equals |
| 函数式编程 | 一等函数、高阶函数 | Java 8+ 才有 Lambda |

---

## 2. 在 Java 项目中调用 Kotlin

### 2.1 添加 Kotlin 支持

在项目的 `build.gradle`（Project 级别）：

```gradle
buildscript {
    dependencies {
        classpath 'org.jetbrains.kotlin:kotlin-gradle-plugin:1.9.22'
    }
}
```

在 app 模块的 `build.gradle`：

```gradle
plugins {
    id 'com.android.application'
    id 'org.jetbrains.kotlin.android'
}

android {
    // ...
}

dependencies {
    implementation 'org.jetbrains.kotlin:kotlin-stdlib:1.9.22'
}
```

### 2.2 在 Java 中调用 Kotlin 类

假设有一个 Kotlin 文件 `StringUtils.kt`：

```kotlin
// StringUtils.kt
object StringUtils {
    @JvmStatic
    fun isEmpty(str: String?): Boolean {
        return str == null || str.isEmpty()
    }

    @JvmStatic
    fun formatHello(name: String): String {
        return "Hello, $name!"
    }
}
```

在 Java 中调用：

```java
// MainActivity.java
public class MainActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // 调用 Kotlin 的 object（单例）
        boolean empty = StringUtils.isEmpty("test");
        String greeting = StringUtils.formatHello("Android");

        TextView tv = findViewById(R.id.tv_hello);
        tv.setText(greeting);
    }
}
```

**关键点**：
- Kotlin 的 `object` 在 Java 中表现为单例，通过 `StringUtils.INSTANCE` 访问（加了 `@JvmStatic` 后可直接用类名调用）
- Kotlin 的可空类型 `String?` 在 Java 中表现为 `@Nullable String`

### 2.3 Kotlin 扩展函数在 Java 中的调用

```kotlin
// Extensions.kt
fun String.addExclamation(): String {
    return this + "!"
}
```

Java 中调用扩展函数：

```java
// 扩展函数在 Java 中变成静态方法，第一个参数是接收者
String result = ExtensionsKt.addExclamation("Hello");
```

---

## 3. Kotlin 与 Java 语法对照

### 3.1 变量与常量

| Java | Kotlin | 说明 |
|------|--------|------|
| `String name = "Tom";` | `val name: String = "Tom"` | 只读变量 |
| `final int MAX = 100;` | `const val MAX = 100` | 编译期常量 |
| `int count = 0;` | `var count = 0` | 可变变量（类型推导） |

### 3.2 函数/方法

| Java | Kotlin |
|------|--------|
| `int add(int a, int b) { return a + b; }` | `fun add(a: Int, b: Int): Int = a + b` |
| `void sayHello(String name) { ... }` | `fun sayHello(name: String) { ... }` |

### 3.3 类与继承

| Java | Kotlin |
|------|--------|
| `public class User { ... }` | `class User { ... }`（默认 public） |
| `extends` / `implements` | `:` 统一表示 |
| `public User(String name) { ... }` | `class User(val name: String)` |

```kotlin
// Kotlin 类定义
class User(val name: String, var age: Int) {
    fun introduce(): String {
        return "I'm $name, $age years old"
    }
}

// 继承
class Admin(name: String, age: Int) : User(name, age) {
    // ...
}
```

### 3.4 空安全

```java
// Java：可能 NPE
String name = getName();
int length = name.length(); // 如果 name 为 null，崩溃
```

```kotlin
// Kotlin：编译期安全
val name: String? = getName()  // ? 表示可空
val length = name?.length ?: 0 // 如果 name 为 null，返回 0
```

### 3.5 Lambda 表达式

```java
// Java
button.setOnClickListener(v -> {
    // 处理点击
});
```

```kotlin
// Kotlin
button.setOnClickListener {
    // 处理点击（it 是默认参数名）
}
```

---

## 4. 逐步迁移策略

在实际项目中，从 Java 迁移到 Kotlin 通常是渐进式的：

### 策略 1：新项目直接 Kotlin

- 创建新项目时直接选择 Kotlin
- 所有新代码用 Kotlin 写

### 策略 2：老项目混合开发

1. **先加 Kotlin 支持**：在现有 Java 项目中配置 Kotlin 插件
2. **新模块用 Kotlin**：新增功能模块时用 Kotlin 编写
3. **逐步替换工具类**：将 Java 的工具类重写为 Kotlin
4. **核心逻辑最后迁移**：业务逻辑最复杂的部分最后迁移

### 策略 3：Android Studio 自动转换

Android Studio 提供了 Java → Kotlin 的自动转换功能：
- 选中 Java 文件 → Code → Convert Java File to Kotlin File
- 转换后需要手动检查和调整（尤其是空安全相关）

---

## 5. Kotlin 学习路线建议

完成本课程后，建议按以下顺序学习 Kotlin：

1. **基础语法**（1-2 天）：变量、函数、类、控制流、Lambda
2. **空安全与类型系统**（1 天）：`?`, `!!`, `?:`, `let`, `run`
3. **集合与函数式编程**（1 天）：`map`, `filter`, `reduce`, 高阶函数
4. **协程基础**（2-3 天）：`suspend`, `launch`, `async/await`, `Flow`
5. **Android Kotlin 实战**（持续）：用 Kotlin 重写之前写的 Java 项目

---

## 6. 常见坑点

1. **Kotlin 的 `!!` 操作符**：强制解空，和 Java 一样可能 NPE。建议用 `?.` 或 `?:` 替代。
2. **Java 调用 Kotlin 默认参数**：Kotlin 的默认参数在 Java 中不生效，需用 `@JvmOverloads` 注解。
3. **Kotlin 的 `Unit` vs Java 的 `void`**：Kotlin 函数默认返回 `Unit`，在 Java 中表现为 `void`。
4. **Kotlin 的数据类在 Java 中使用**：`data class` 自动生成的 `copy()`、`componentN()` 等方法在 Java 中也能用，但体验不如 Kotlin 中好。

---

## 今日作业

见 `exercises.md`。
