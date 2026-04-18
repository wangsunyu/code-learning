# Day 02：方法、数组、字符串

## 学习目标

1. 掌握 Java 方法的定义、重载、参数传递机制。
2. 理解数组的声明、初始化、遍历和常用操作。
3. 理解 `String` 的不可变性，正确使用 `StringBuilder`。

## 前置知识

- Day 01 的内容（变量、类型、控制流）。

---

## 1. 方法（Method）

### 1.1 基本定义

```java
public int add(int a, int b) {
    return a + b;
}
```

- `public`：访问修饰符（后面详细讲）。
- `int`：返回值类型，没有返回值写 `void`。
- `add`：方法名。
- `(int a, int b)`：参数列表。

### 1.2 方法重载（Overloading）

同一个类中，方法名相同但参数列表不同（类型、个数、顺序）。

```java
public class Calculator {
    public int add(int a, int b) {
        return a + b;
    }

    public double add(double a, double b) {
        return a + b;
    }

    public int add(int a, int b, int c) {
        return a + b + c;
    }
}
```

**注意**：仅返回值不同不能构成重载。

### 1.3 值传递

Java 中只有**值传递**：
- 基本类型：传递的是值的副本，方法内修改不影响外部。
- 引用类型：传递的是引用的副本，方法内修改对象内容会影响外部，但重新赋值引用不会。

```java
public void modify(int x, int[] arr) {
    x = 100;           // 不影响外部
    arr[0] = 100;      // 会影响外部
    arr = new int[]{99}; // 不会影响外部
}
```

### 对比速查

| 概念 | Java | Swift | JavaScript |
|------|------|-------|------------|
| 方法定义 | `int foo() {}` | `func foo() -> Int {}` | `function foo() {}` |
| 重载 | 支持 | 支持（参数标签区分） | 不支持（后者覆盖前者） |
| 参数传递 | 都是值传递 | 值传递/引用传递 | 对象引用传递 |

---

## 2. 数组（Array）

### 2.1 声明与初始化

```java
// 方式1：指定长度
int[] nums = new int[3];  // 默认值为 0, 0, 0

// 方式2：直接赋值
int[] nums2 = {1, 2, 3};

// 方式3：new + 赋值
int[] nums3 = new int[]{1, 2, 3};
```

**注意**：数组长度固定，一旦创建不能改变。和 Swift `Array`、JS `Array` 不同，Java 数组不是动态扩容的。

### 2.2 遍历

```java
int[] nums = {10, 20, 30};

// 方式1：for 循环
for (int i = 0; i < nums.length; i++) {
    System.out.println(nums[i]);
}

// 方式2：增强 for
for (int num : nums) {
    System.out.println(num);
}
```

### 2.3 二维数组

```java
int[][] matrix = {
    {1, 2, 3},
    {4, 5, 6}
};
System.out.println(matrix.length);      // 2
System.out.println(matrix[0].length);   // 3
```

### 2.4 常用工具类

```java
import java.util.Arrays;

int[] a = {3, 1, 2};
Arrays.sort(a);              // 排序
System.out.println(Arrays.toString(a)); // [1, 2, 3]
int[] b = Arrays.copyOf(a, a.length);   // 复制
```

---

## 3. 字符串（String）

### 3.1 不可变性

`String` 一旦创建就不能修改。任何"修改"操作都会创建新对象：

```java
String s = "hello";
s = s + " world";  // 创建了新的 String 对象，原 "hello" 不变
```

### 3.2 字符串常量池

用双引号直接声明的字符串会进入常量池，相同内容只存一份：

```java
String a = "hello";
String b = "hello";
System.out.println(a == b);  // true（常量池复用）

String c = new String("hello");
System.out.println(a == c);  // false（new 创建了堆中新对象）
```

**Android 开发铁律**：比较字符串内容永远用 `equals()`。

### 3.3 StringBuilder

在循环中拼接字符串时，用 `StringBuilder` 替代 `+`：

```java
StringBuilder sb = new StringBuilder();
for (int i = 0; i < 100; i++) {
    sb.append("item").append(i).append("\n");
}
String result = sb.toString();
```

**为什么**：`+` 拼接在循环中会创建大量临时 `String` 对象，导致 GC 压力和性能下降。

### 3.4 常用方法

```java
String s = "  Hello World  ";
s.trim();           // "Hello World"
s.toLowerCase();    // "  hello world  "
s.substring(2, 7);  // "Hello"
s.contains("World"); // true
s.startsWith("He");  // false（前面有空格）
s.split(" ");        // ["", "", "Hello", "World", "", ""]
s.indexOf("World");  // 8
s.replace("World", "Android"); // "  Hello Android  "
```

---

## 4. 完整示例：通讯录搜索程序

这个示例展示了方法、数组、字符串的综合运用。

文件路径：`examples/ContactSearch.java`

```java
public class ContactSearch {

    public static void main(String[] args) {
        String[] contacts = {
            "Alice,13800138000",
            "Bob,13900139000",
            "Charlie,13700137000",
            "Amy,13600136000"
        };

        String keyword = "Al";
        String[] results = searchContacts(contacts, keyword);

        System.out.println("搜索 \"" + keyword + "\" 的结果：");
        for (String result : results) {
            System.out.println(result);
        }
    }

    // 按姓名关键字搜索通讯录
    public static String[] searchContacts(String[] contacts, String keyword) {
        String[] temp = new String[contacts.length];
        int count = 0;

        String lowerKeyword = keyword.toLowerCase();
        for (String contact : contacts) {
            String name = contact.split(",")[0];
            if (name.toLowerCase().contains(lowerKeyword)) {
                temp[count++] = contact;
            }
        }

        // 裁剪数组到实际大小
        String[] results = new String[count];
        System.arraycopy(temp, 0, results, 0, count);
        return results;
    }
}
```

---

## 5. 常见坑点

1. **数组越界**：`arr[arr.length]` 会抛出 `ArrayIndexOutOfBoundsException`。
2. **`==` 比较字符串**：永远用 `equals()`。
3. **循环中用 `+` 拼接字符串**：应该用 `StringBuilder`。
4. **`split` 产生空字符串**：如果原字符串以分隔符开头/结尾/连续出现，会产生空字符串元素。
5. **`StringBuilder` 不是线程安全的**：多线程环境下应使用 `StringBuffer`（但 Android 单线程场景下用 `StringBuilder` 即可）。

---

## 6. 今日作业

见 `exercises.md`。
