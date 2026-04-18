# Day 09：内部类、匿名内部类、Lambda 表达式

## 学习目标

1. 理解内部类、匿名内部类的定义和使用。
2. 掌握 Lambda 表达式的基本语法。
3. 了解匿名内部类的内存泄漏风险（为 Android Handler 内存泄漏做铺垫）。

## 前置知识

- Day 01 ~ Day 08 的全部内容。

---

## 1. 内部类（Inner Class）

定义在另一个类内部的类，可以访问外部类的私有成员。

```java
public class Outer {
    private String message = "Hello";

    // 成员内部类
    public class Inner {
        public void print() {
            System.out.println(message);  // 可以访问外部类私有字段
        }
    }
}
```

```java
Outer outer = new Outer();
Outer.Inner inner = outer.new Inner();
inner.print();
```

### 1.1 静态内部类

用 `static` 修饰的内部类，不持有外部类的引用。

```java
public class Outer {
    private static String staticMessage = "Static Hello";

    public static class StaticInner {
        public void print() {
            System.out.println(staticMessage);  // 只能访问静态成员
        }
    }
}
```

```java
Outer.StaticInner inner = new Outer.StaticInner();
inner.print();
```

**Android 开发建议**：如果内部类不需要访问外部类的实例成员，**务必声明为 `static`**，否则可能造成内存泄漏。

---

## 2. 匿名内部类（Anonymous Inner Class）

没有名字的内部类，通常用于实现接口或继承抽象类的临时对象。

```java
// 假设有一个接口
interface OnClickListener {
    void onClick();
}

// 使用匿名内部类实现
OnClickListener listener = new OnClickListener() {
    @Override
    public void onClick() {
        System.out.println("Clicked!");
    }
};
listener.onClick();
```

### 与 Swift/JS 对比

| 概念 | Java | Swift | JavaScript |
|------|------|-------|------------|
| 闭包/匿名函数 | 匿名内部类 / Lambda | 闭包 `{ $0 + $1 }` | 箭头函数 `() => {}` |
| 接口实现 | `new Interface() { ... }` | 直接传闭包 | 直接传函数 |

---

## 3. Lambda 表达式

Java 8 引入的简洁语法，用于实现函数式接口（只有一个抽象方法的接口）。

### 3.1 基本语法

```java
(parameters) -> { body }
```

上面的匿名内部类可以写成 Lambda：

```java
OnClickListener listener = () -> {
    System.out.println("Clicked!");
};
```

更简洁的写法（单行可以省略大括号和 return）：

```java
OnClickListener listener = () -> System.out.println("Clicked!");
```

### 3.2 带参数的 Lambda

```java
interface OnItemClickListener {
    void onItemClick(int position, String name);
}

OnItemClickListener listener = (position, name) -> {
    System.out.println("点击了第 " + position + " 项: " + name);
};
```

### 3.3 常见函数式接口

| 接口 | 方法签名 | 用途 |
|------|----------|------|
| `Runnable` | `void run()` | 无参无返回值 |
| `Callable<T>` | `T call()` | 无参有返回值 |
| `Comparator<T>` | `int compare(T, T)` | 比较两个对象 |
| `Consumer<T>` | `void accept(T)` | 接收一个参数，无返回值 |
| `Function<T, R>` | `R apply(T)` | 接收一个参数，返回一个结果 |
| `Predicate<T>` | `boolean test(T)` | 判断条件 |

```java
// Consumer 示例
import java.util.function.Consumer;
Consumer<String> printer = s -> System.out.println(s);
printer.accept("Hello");

// Predicate 示例
import java.util.function.Predicate;
Predicate<Integer> isEven = n -> n % 2 == 0;
System.out.println(isEven.test(4));  // true
```

---

## 4. 内存泄漏风险

匿名内部类（非 static）会隐式持有外部类的引用。如果在 Android 中，一个匿名内部类的生命周期比外部 Activity 更长，就会导致 Activity 无法被回收，造成内存泄漏。

```java
// 危险：匿名内部类持有外部 Activity 的引用
new Thread(new Runnable() {
    @Override
    public void run() {
        // 如果这是一个耗时操作，而 Activity 已经销毁...
        // 外部 Activity 无法被 GC 回收！
    }
}).start();
```

**解决方案**：
1. 使用静态内部类 + `WeakReference`。
2. 在 Activity 销毁时取消任务。
3. 使用 Lambda 时注意，Lambda 如果捕获了外部变量，也会持有引用。

```java
// 安全的写法：使用静态内部类
public class SafeTask {
    static class MyRunnable implements Runnable {
        private WeakReference<Activity> weakActivity;

        MyRunnable(Activity activity) {
            this.weakActivity = new WeakReference<>(activity);
        }

        @Override
        public void run() {
            Activity activity = weakActivity.get();
            if (activity != null) {
                // 安全地操作 Activity
            }
        }
    }
}
```

---

## 5. 完整示例：用 Lambda 实现事件监听器

文件路径：`examples/LambdaDemo.java`

```java
import java.util.ArrayList;
import java.util.List;

public class LambdaDemo {

    interface OnItemClickListener {
        void onItemClick(int position, String item);
    }

    static class ListView {
        private List<String> items = new ArrayList<>();
        private OnItemClickListener listener;

        public void addItem(String item) {
            items.add(item);
        }

        public void setOnItemClickListener(OnItemClickListener listener) {
            this.listener = listener;
        }

        public void clickItem(int position) {
            if (position >= 0 && position < items.size() && listener != null) {
                listener.onItemClick(position, items.get(position));
            }
        }
    }

    public static void main(String[] args) {
        ListView listView = new ListView();
        listView.addItem("Apple");
        listView.addItem("Banana");
        listView.addItem("Cherry");

        // 使用 Lambda 设置监听器
        listView.setOnItemClickListener((position, item) -> {
            System.out.println("点击了第 " + position + " 项: " + item);
        });

        listView.clickItem(0);
        listView.clickItem(2);
    }
}
```

---

## 6. 常见坑点

1. **Lambda 只能用于函数式接口**：接口必须有且只有一个抽象方法，否则不能写成 Lambda。
2. **匿名内部类中的 `this`**：指的是匿名类本身，不是外部类。要访问外部类用 `OuterClass.this`。
3. **Lambda 中使用的局部变量必须是 `final` 或 effectively final**：不能修改。
4. **非静态内部类持有外部引用**：在 Android 中容易导致内存泄漏。
5. **方法引用写法**：`String::compareTo` 等价于 `(a, b) -> a.compareTo(b)`。

---

## 7. 今日作业

见 `exercises.md`。
