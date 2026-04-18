# Day 05：异常处理、枚举、`final` 关键字深入

## 学习目标

1. 掌握 Java 的异常处理机制，能正确选择 Checked 和 Unchecked Exception。
2. 理解枚举的用法和在 Android 中的典型场景。
3. 深入理解 `final` 关键字对类、方法、变量的不同约束。

## 前置知识

- Day 01 ~ Day 04 的内容。

---

## 1. 异常处理

### 1.1 异常体系

Java 中所有异常都继承自 `Throwable`，分为两大类：
- **Checked Exception**：编译期强制处理（如 `IOException`、`SQLException`）。
- **Unchecked Exception**：运行时异常（如 `NullPointerException`、`IllegalArgumentException`），继承自 `RuntimeException`。

### 1.2 try-catch-finally

```java
try {
    int result = 10 / 0;
} catch (ArithmeticException e) {
    System.out.println("除零错误: " + e.getMessage());
} finally {
    System.out.println("无论是否异常，都会执行");
}
```

### 1.3 throws

方法自己不处理，抛给调用方：

```java
public void readFile(String path) throws IOException {
    // ...
}
```

### 1.4 Android 开发中的异常策略

**建议优先使用 Unchecked Exception（RuntimeException 子类）**：
- Android 框架层大量方法不声明 Checked Exception。
- 使用 RuntimeException 可以避免方法签名被污染，调用链更简洁。

```java
public void setAge(int age) {
    if (age < 0) {
        throw new IllegalArgumentException("年龄不能为负数");
    }
    this.age = age;
}
```

### 1.5 自定义异常

```java
public class BusinessException extends RuntimeException {
    public BusinessException(String message) {
        super(message);
    }
}
```

---

## 2. 枚举（Enum）

枚举是一种特殊的类，用于表示一组固定的常量。

```java
public enum OrderStatus {
    PENDING,      // 待支付
    PAID,         // 已支付
    SHIPPED,      // 已发货
    COMPLETED,    // 已完成
    CANCELLED     // 已取消
}
```

### 2.1 带构造器和字段的枚举

```java
public enum Priority {
    LOW(1),
    MEDIUM(2),
    HIGH(3);

    private final int level;

    Priority(int level) {
        this.level = level;
    }

    public int getLevel() {
        return level;
    }
}
```

### 2.2 枚举在 Android 中的典型用途

- 页面状态：`LOADING`、`EMPTY`、`ERROR`、`SUCCESS`
- 网络请求方法：`GET`、`POST`、`PUT`、`DELETE`
- 主题模式：`LIGHT`、`DARK`、`SYSTEM_DEFAULT`

### 对比速查

| 概念 | Java | Swift | JavaScript |
|------|------|-------|------------|
| 枚举 | `enum Color { RED, GREEN }` | `enum Color { case red, green }` | 对象模拟 / `const` |
| 关联值 | 通过构造器实现 | 原生支持 | 不支持原生枚举 |

---

## 3. `final` 关键字

`final` 可以修饰类、方法、变量，含义各不相同。

### 3.1 `final` 类

不能被继承。

```java
public final class String { ... }
```

Android 中典型的 `final` 类：`String`、`Math`、`System`。

### 3.2 `final` 方法

不能被重写。

```java
public class Parent {
    public final void doNotOverride() { ... }
}
```

### 3.3 `final` 变量

- **基本类型**：值不能改变。
- **引用类型**：引用不能重新赋值，但对象内容可以修改。

```java
final int MAX_SIZE = 100;
// MAX_SIZE = 200;  // 编译错误！

final StringBuilder sb = new StringBuilder("hello");
sb.append(" world");  // 合法，对象内容可变
// sb = new StringBuilder();  // 编译错误！
```

### 3.4 `final` 参数

方法参数加 `final`，防止在方法内被重新赋值。

```java
public void process(final String input) {
    // input = "new";  // 编译错误！
}
```

### 对比速查

| 概念 | Java | Swift | JavaScript |
|------|------|-------|------------|
| 不可变引用 | `final` | `let` | `const` |
| 不可变对象 | 没有原生支持（对象内容仍可变） | `let` + struct 值语义 | `Object.freeze()` |
| 不可继承类 | `final class` | 默认 `final`，需 `open` 才可继承 | 不支持 |

---

## 4. 完整示例：文件读写工具类

这个示例展示了异常处理、`final` 关键字和枚举的综合运用。

文件路径：`examples/FileUtils.java`

```java
import java.io.*;

public class FileUtils {

    public enum Result {
        SUCCESS,
        FILE_NOT_FOUND,
        IO_ERROR
    }

    public static Result writeToFile(String path, String content) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(path))) {
            writer.write(content);
            return Result.SUCCESS;
        } catch (FileNotFoundException e) {
            System.err.println("文件未找到: " + e.getMessage());
            return Result.FILE_NOT_FOUND;
        } catch (IOException e) {
            System.err.println("IO 错误: " + e.getMessage());
            return Result.IO_ERROR;
        }
    }

    public static String readFromFile(String path) {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new FileReader(path))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append("\n");
            }
            return sb.toString();
        } catch (IOException e) {
            throw new RuntimeException("读取文件失败: " + path, e);
        }
    }

    public static void main(String[] args) {
        final String path = "test.txt";
        final String content = "Hello, Android!\nThis is a test file.";

        Result writeResult = writeToFile(path, content);
        System.out.println("写入结果: " + writeResult);

        if (writeResult == Result.SUCCESS) {
            String readContent = readFromFile(path);
            System.out.println("读取内容:\n" + readContent);
        }
    }
}
```

### try-with-resources

上面的 `try (BufferedWriter writer = ...)` 是 Java 7 引入的语法，会自动关闭实现了 `AutoCloseable` 接口的资源，避免资源泄漏。

---

## 5. 常见坑点

1. **Checked Exception 滥用**：在 Android 业务层中到处 throws `IOException`，导致调用链签名臃肿。
2. **吞掉异常**：`catch` 块中什么都不做，隐藏了真正的错误。
3. **枚举比较用 `==` 或 `equals`**：两者都可以，但 `==` 更推荐，因为枚举是单例。
4. **`final` 引用类型的对象内容可变**：`final List<String> list = new ArrayList<>(); list.add("x");` 是合法的。
5. **忘记 `finally` 或 try-with-resources**：导致文件、网络连接没有关闭，造成资源泄漏。

---

## 6. 今日作业

见 `exercises.md`。
