# Day 03：面向对象基础 — 类、对象、构造器、访问修饰符、`static`

## 学习目标

1. 掌握 Java 中类的定义、对象的创建和使用。
2. 理解构造器的作用和重载。
3. 理解 `static` 关键字的含义和使用场景。
4. 掌握四种访问修饰符的权限范围。

## 前置知识

- Day 01 ~ Day 02 的内容。

---

## 1. 类与对象

### 1.1 定义一个类

```java
public class Dog {
    String name;      // 实例字段（属性）
    int age;

    void bark() {     // 实例方法
        System.out.println(name + " says: Woof!");
    }
}
```

### 1.2 创建对象

```java
Dog myDog = new Dog();
myDog.name = "Buddy";
myDog.age = 3;
myDog.bark();  // Buddy says: Woof!
```

### 对比速查

| 概念 | Java | Swift | JavaScript |
|------|------|-------|------------|
| 类定义 | `class Dog {}` | `class Dog {}` | `class Dog {}` |
| 创建对象 | `new Dog()` | `Dog()` | `new Dog()` |
| 字段 | 直接声明在类中 | 直接声明在类中 | 在 `constructor` 中声明 |

---

## 2. 构造器（Constructor）

构造器是创建对象时自动调用的特殊方法，**没有返回值**。

### 2.1 基本构造器

```java
public class Dog {
    String name;
    int age;

    // 构造器
    public Dog(String name, int age) {
        this.name = name;  // this 指当前对象
        this.age = age;
    }
}
```

```java
Dog dog = new Dog("Buddy", 3);
```

### 2.2 构造器重载

```java
public class Dog {
    String name;
    int age;

    public Dog(String name, int age) {
        this.name = name;
        this.age = age;
    }

    public Dog(String name) {
        this(name, 0);  // 调用另一个构造器
    }

    public Dog() {
        this("Unknown");  // 调用另一个构造器
    }
}
```

### 2.3 默认构造器

如果你**没有写任何构造器**，Java 会自动提供一个无参构造器。但一旦你写了带参数的构造器，**默认无参构造器就消失了**。如果需要，必须手动写出来。

```java
public class Cat {
    public Cat(String name) {}  // 写了这个后，new Cat() 会编译报错！
}
```

---

## 3. 访问修饰符

控制类、方法、字段能被谁访问。

| 修饰符 | 同类 | 同包 | 子类 | 任意类 |
|--------|------|------|------|--------|
| `public` | ✅ | ✅ | ✅ | ✅ |
| `protected` | ✅ | ✅ | ✅ | ❌ |
| 默认（package-private） | ✅ | ✅ | ❌ | ❌ |
| `private` | ✅ | ❌ | ❌ | ❌ |

### Android 开发建议

- **字段**：通常设为 `private`，通过 getter/setter 访问（封装）。
- **方法**：对外暴露的用 `public`，内部辅助的用 `private`。
- **常量**：`public static final`。

```java
public class BankAccount {
    private double balance;  // 私有字段

    public BankAccount(double initialBalance) {
        this.balance = initialBalance;
    }

    public void deposit(double amount) {
        if (amount > 0) {
            this.balance += amount;
        }
    }

    public double getBalance() {
        return balance;
    }
}
```

---

## 4. `static` 关键字

### 4.1 `static` 字段（类变量）

属于类，不属于某个对象。所有对象共享同一份数据。

```java
public class User {
    static int userCount = 0;  // 类变量
    String name;

    public User(String name) {
        this.name = name;
        userCount++;
    }
}
```

```java
new User("Alice");
new User("Bob");
System.out.println(User.userCount);  // 2
```

### 4.2 `static` 方法（类方法）

不需要创建对象就能调用。`static` 方法中**不能访问非 static 的字段和方法**。

```java
public class MathUtil {
    public static int max(int a, int b) {
        return a > b ? a : b;
    }
}
```

```java
int m = MathUtil.max(3, 5);  // 不需要 new MathUtil()
```

### 4.3 `static` 导入

可以直接导入类的静态成员：

```java
import static java.lang.Math.max;

int m = max(3, 5);  // 省略 Math.
```

### 对比速查

| 概念 | Java | Swift | JavaScript |
|------|------|-------|------------|
| 类属性 | `static` | `static` | 直接挂在类上 |
| 类方法 | `static` | `static` / `class` | 直接挂在类上 |
| 常量 | `static final` | `static let` | `static` / `const` |

---

## 5. 完整示例：银行账户类

这个示例展示了封装、构造器重载、`static` 计数器。

文件路径：`examples/BankAccountDemo.java`

```java
public class BankAccountDemo {
    public static void main(String[] args) {
        BankAccount acc1 = new BankAccount("Alice", 1000);
        BankAccount acc2 = new BankAccount("Bob");

        acc1.deposit(500);
        acc2.deposit(200);

        System.out.println(acc1.getOwner() + " 余额: " + acc1.getBalance());
        System.out.println(acc2.getOwner() + " 余额: " + acc2.getBalance());
        System.out.println("总账户数: " + BankAccount.getAccountCount());
    }
}

class BankAccount {
    private static int accountCount = 0;

    private String owner;
    private double balance;

    public BankAccount(String owner, double initialBalance) {
        this.owner = owner;
        this.balance = initialBalance;
        accountCount++;
    }

    public BankAccount(String owner) {
        this(owner, 0);
    }

    public void deposit(double amount) {
        if (amount > 0) {
            balance += amount;
        }
    }

    public boolean withdraw(double amount) {
        if (amount > 0 && balance >= amount) {
            balance -= amount;
            return true;
        }
        return false;
    }

    public String getOwner() {
        return owner;
    }

    public double getBalance() {
        return balance;
    }

    public static int getAccountCount() {
        return accountCount;
    }
}
```

---

## 6. 常见坑点

1. **忘记写默认构造器**：写了带参构造器后，`new ClassName()` 会编译失败。
2. **`static` 方法中使用 `this`**：`this` 代表当前对象，static 方法中没有对象上下文，不能用 `this`。
3. **把应该私有的字段设为 public**：破坏了封装，外部可以直接修改内部状态。
4. **构造器写返回值**：构造器没有返回值类型，写了 `void` 它就变成普通方法。
5. **`==` 比较对象**：比较的是引用地址，不是内容。比较对象内容用 `equals()`。

---

## 7. 今日作业

见 `exercises.md`。
