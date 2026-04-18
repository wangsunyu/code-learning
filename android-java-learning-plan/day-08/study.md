# Day 08：泛型基础与类型擦除

## 学习目标

1. 理解为什么需要泛型，掌握泛型类、泛型方法的定义和使用。
2. 了解 Java 类型擦除的基本概念（不深究字节码）。
3. 能在 Android 开发中正确使用泛型集合。

## 前置知识

- Day 01 ~ Day 07 的全部内容。

---

## 1. 为什么需要泛型

没有泛型时，集合可以存放任意类型，取出时需要强制类型转换：

```java
List list = new ArrayList();
list.add("hello");
list.add(123);        // 编译通过，运行时才可能出问题
String s = (String) list.get(0);  // 需要强制转换
```

泛型让集合在编译期就确定元素类型：

```java
List<String> list = new ArrayList<>();
list.add("hello");
// list.add(123);  // 编译错误！
String s = list.get(0);  // 不需要强制转换
```

### 对比速查

| 概念 | Java | Swift | TypeScript |
|------|------|-------|------------|
| 泛型语法 | `List<String>` | `[String]` | `string[]` |
| 泛型类 | `class Box<T>` | `class Box<T>` | `class Box<T>` |
| 类型推断 | `new ArrayList<>()` | 自动推断 | 自动推断 |

---

## 2. 泛型类

```java
public class Box<T> {
    private T value;

    public void set(T value) {
        this.value = value;
    }

    public T get() {
        return value;
    }
}
```

```java
Box<String> stringBox = new Box<>();
stringBox.set("hello");
String s = stringBox.get();

Box<Integer> intBox = new Box<>();
intBox.set(100);
int i = intBox.get();
```

---

## 3. 泛型方法

方法级别的泛型，不依赖类的泛型参数：

```java
public class Util {
    public static <T> void printArray(T[] array) {
        for (T item : array) {
            System.out.println(item);
        }
    }
}
```

```java
String[] names = {"Alice", "Bob"};
Util.printArray(names);

Integer[] nums = {1, 2, 3};
Util.printArray(nums);
```

---

## 4. 通配符

### 4.1 `? extends T`（上界通配符）

可以读取 `T` 或其子类，但不能写入（除了 `null`）。

```java
List<? extends Number> list = new ArrayList<Integer>();
Number n = list.get(0);  // 可以读
// list.add(100);        // 编译错误！不知道具体是什么类型
```

### 4.2 `? super T`（下界通配符）

可以写入 `T` 或其子类，但读取时只能当作 `Object`。

```java
List<? super Integer> list = new ArrayList<Number>();
list.add(100);           // 可以写 Integer
// Integer i = list.get(0);  // 编译错误！可能是 Number 或 Object
```

### PECS 原则

- **Producer Extends**：如果你只需要从集合中读取（生产者），用 `? extends T`。
- **Consumer Super**：如果你只需要向集合中写入（消费者），用 `? super T`。

Android 开发中，日常写 `List<String>` 就足够了，上界/下界通配符主要在阅读框架源码时遇到。

---

## 5. 类型擦除（Type Erasure）

Java 的泛型在编译后会被擦除，运行时看不到泛型信息：

```java
List<String> strList = new ArrayList<>();
List<Integer> intList = new ArrayList<>();
System.out.println(strList.getClass() == intList.getClass());  // true
```

编译后两者都是 `ArrayList`，类型参数被擦除为 `Object`（或有上界时擦除为上界）。

**对初学者的意义**：
- 不能在运行时通过反射获取泛型类型（除非用 Gson 的 `TypeToken` 技巧）。
- 不能创建泛型数组：`new T[10]` 会编译错误。

---

## 6. 完整示例：泛型工具类

文件路径：`examples/GenericUtils.java`

```java
public class GenericUtils {

    // 泛型方法：交换数组中两个元素的位置
    public static <T> void swap(T[] array, int i, int j) {
        T temp = array[i];
        array[i] = array[j];
        array[j] = temp;
    }

    // 泛型方法：获取数组中最大值（要求元素可比较）
    public static <T extends Comparable<T>> T max(T[] array) {
        if (array == null || array.length == 0) {
            return null;
        }
        T max = array[0];
        for (int i = 1; i < array.length; i++) {
            if (array[i].compareTo(max) > 0) {
                max = array[i];
            }
        }
        return max;
    }

    public static void main(String[] args) {
        String[] names = {"Charlie", "Alice", "Bob"};
        String maxName = max(names);
        System.out.println("最大值: " + maxName);

        Integer[] nums = {3, 1, 4, 1, 5};
        Integer maxNum = max(nums);
        System.out.println("最大值: " + maxNum);
    }
}
```

---

## 7. 常见坑点

1. **裸类型（Raw Type）**：`List list = new ArrayList();` 失去了类型安全，不要用。
2. **泛型数组不能创建**：`new ArrayList<String>[10]` 编译错误。用 `List<ArrayList<String>>` 代替。
3. **运行时类型检查失效**：`list instanceof ArrayList<String>` 不能写，只能写 `list instanceof ArrayList`。
4. **`? extends T` 不能写入**：试图 `add` 元素会编译失败。
5. **泛型与基本类型**：`List<int>` 不行，必须用 `List<Integer>`。

---

## 8. 今日作业

见 `exercises.md`。
