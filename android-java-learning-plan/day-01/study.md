# Day 01：Java 类型系统、变量、运算符、控制流

## 学习目标

1. 理解 Java 的静态类型体系，能区分基本类型和引用类型。
2. 掌握变量声明、运算符、控制流（if / for / while / switch）的写法。
3. 能独立写出一个完整的命令行 Java 程序（如计算器）。

## 前置知识

- 会任意一门编程语言（Swift / JavaScript / TypeScript / Objective-C 均可）。
- 已经安装 JDK 17+，能在命令行运行 `javac` 和 `java`。

---

## 1. Java 程序的基本结构

```java
public class HelloWorld {
    public static void main(String[] args) {
        System.out.println("Hello, Android!");
    }
}
```

- `public class HelloWorld`：类名必须与文件名一致（`HelloWorld.java`）。
- `public static void main(String[] args)`：程序入口，和 C 的 `main` 类似。
- `System.out.println(...)`：打印输出，类似 Objective-C 的 `NSLog()`、JS 的 `console.log()`。

### 对比速查

| 概念 | Java | Objective-C | JavaScript |
|------|------|-------------|------------|
| 入口函数 | `public static void main(String[] args)` | `int main(int argc, char * argv[])` | 不需要 |
| 打印 | `System.out.println(x)` | `NSLog(@"%@", x)` | `console.log(x)` |
| 语句结束 | 必须有 `;` | 必须有 `;` | 必须有 `;` |
| 字符串 | `""`（双引号） | `@""` | `""` 或 `''` |

---

## 2. 变量与类型

Java 是**静态强类型**语言，每个变量声明时必须指定类型，且类型不可变。

```java
int age = 25;           // 整数
double price = 19.99;  // 浮点数
char grade = 'A';      // 单个字符
boolean isVip = true;  // 布尔值
String name = "Tom";   // 字符串（注意 S 大写）
```

### 2.1 基本类型（Primitive Types）

| 类型 | 大小 | 说明 |
|------|------|------|
| `byte` | 8 bit | -128 ~ 127 |
| `short` | 16 bit | 很少用 |
| `int` | 32 bit | 最常用整数 |
| `long` | 64 bit | 超大整数，字面量加 `L` |
| `float` | 32 bit | 单精度浮点，字面量加 `f` |
| `double` | 64 bit | 最常用浮点 |
| `char` | 16 bit | 单个 Unicode 字符 |
| `boolean` | 1 bit | `true` / `false` |

```java
long bigNumber = 9_000_000_000L;  // L 不能省
float rate = 0.85f;               // f 不能省
```

### 2.2 包装类型（Wrapper Classes）

每个基本类型都有对应的"包装类"，可以把基本类型变成对象：

```java
Integer count = 100;      // int 的包装类
Double weight = 65.5;     // double 的包装类
Boolean enabled = true;   // boolean 的包装类
```

Java 会自动在基本类型和包装类型之间转换，这叫**自动装箱/拆箱**（Autoboxing/Unboxing）：

```java
Integer a = 10;   // 自动装箱：int -> Integer
int b = a;        // 自动拆箱：Integer -> int
```

**陷阱**：包装类型可以为 `null`，拆箱时会抛出 `NullPointerException`：

```java
Integer x = null;
int y = x;  // 运行时崩溃：NullPointerException
```

### 对比速查

| 概念 | Java | Objective-C | JavaScript |
|------|------|-------------|------------|
| 整数 | `int` / `long` | `NSInteger` / `NSNumber` | `Number` |
| 浮点 | `double` | `NSNumber` / `double` | `Number` |
| 布尔 | `boolean`（小写） | `BOOL` / `NSNumber` | `boolean` |
| 字符串 | `String`（大写） | `NSString` | `string` |
| 变量声明 | `int x = 10;` | `int x = 10;` | `let x = 10;` |
| 常量 | `final int x = 10;` | `const int x = 10;` | `const x = 10;` |

---

## 3. 运算符

和大多数语言基本一致，注意以下几个 Java 特有的/易错的点：

### 3.1 整数除法

```java
int a = 7;
int b = 2;
System.out.println(a / b);  // 输出 3，不是 3.5！
```

两个 `int` 相除结果还是 `int`，小数部分直接截断。要得到小数，必须至少一个数是浮点：

```java
System.out.println(a / (double) b);  // 输出 3.5
```

### 3.2 `==` vs `equals()`

- `==`：比较基本类型的**值**，或引用类型的**内存地址**。
- `equals()`：比较对象的内容（需要类正确实现）。

```java
String s1 = new String("hello");
String s2 = new String("hello");
System.out.println(s1 == s2);     // false，两个不同对象
System.out.println(s1.equals(s2)); // true，内容相同
```

**Android 开发铁律**：比较字符串内容永远用 `equals()`，不要用 `==`。

### 3.3 逻辑运算符

```java
boolean a = true;
boolean b = false;
System.out.println(a && b);  // false（短路与）
System.out.println(a || b);  // true（短路或）
System.out.println(!a);      // false
```

---

## 4. 控制流

### 4.1 if / else if / else

```java
int score = 85;
if (score >= 90) {
    System.out.println("A");
} else if (score >= 80) {
    System.out.println("B");
} else if (score >= 60) {
    System.out.println("C");
} else {
    System.out.println("D");
}
```

和 Objective-C/JS 基本相同，注意条件必须用 `()` 包裹。

### 4.2 switch（传统写法）

```java
int day = 3;
switch (day) {
    case 1:
        System.out.println("Monday");
        break;
    case 2:
        System.out.println("Tuesday");
        break;
    case 3:
        System.out.println("Wednesday");
        break;
    default:
        System.out.println("Other");
        break;
}
```

**注意**：`break` 不能漏，否则会"穿透"到下一个 `case`（fallthrough）。

Java 12+ 支持更简洁的箭头语法（Android 中需开启 desugaring）：

```java
switch (day) {
    case 1  -> System.out.println("Monday");
    case 2  -> System.out.println("Tuesday");
    case 3  -> System.out.println("Wednesday");
    default -> System.out.println("Other");
}
```

为了兼容性和初学，本课程主要使用传统 `switch`。

### 4.3 for 循环

```java
// 标准 for
for (int i = 0; i < 5; i++) {
    System.out.println(i);
}

// 遍历数组（增强 for）
int[] numbers = {1, 2, 3, 4, 5};
for (int num : numbers) {
    System.out.println(num);
}
```

增强 for 类似 Objective-C 的 `for (NSNumber *num in numbers)`、JS 的 `for...of`。`

### 4.4 while / do-while

```java
int count = 0;
while (count < 3) {
    System.out.println(count);
    count++;
}
```

---

## 5. 完整示例：命令行计算器

这个示例涵盖了今天学的全部知识点：变量、类型、运算符、控制流、方法调用。

文件路径：`examples/SimpleCalculator.java`

```java
import java.util.Scanner;

public class SimpleCalculator {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.print("请输入第一个数字: ");
        double a = scanner.nextDouble();

        System.out.print("请输入运算符 (+, -, *, /): ");
        String operator = scanner.next();

        System.out.print("请输入第二个数字: ");
        double b = scanner.nextDouble();

        double result = 0;
        boolean valid = true;

        switch (operator) {
            case "+":
                result = a + b;
                break;
            case "-":
                result = a - b;
                break;
            case "*":
                result = a * b;
                break;
            case "/":
                if (b == 0) {
                    System.out.println("错误：除数不能为 0");
                    valid = false;
                } else {
                    result = a / b;
                }
                break;
            default:
                System.out.println("错误：不支持的运算符");
                valid = false;
                break;
        }

        if (valid) {
            System.out.println("结果: " + result);
        }

        scanner.close();
    }
}
```

### 如何运行

```bash
cd examples
javac SimpleCalculator.java
java SimpleCalculator
```

---

## 6. 常见坑点

1. **变量未初始化不能使用**
   ```java
   int x;
   System.out.println(x);  // 编译错误！
   ```
   Java 局部变量不会自动给默认值，必须显式初始化。

2. **`==` 比较字符串会出错**
   永远用 `.equals()` 比较字符串内容。

3. **整数除法截断**
   `5 / 2` 结果是 `2`，不是 `2.5`。

4. **`switch` 忘写 `break`**
   会导致 fallthrough，执行多个 case。

5. **包装类型拆箱 NPE**
   `Integer x = null; int y = x;` 会运行时崩溃。

---

## 7. 今日作业

见 `exercises.md`。
