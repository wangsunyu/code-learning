# Day 04：继承、多态、抽象类、接口

## 学习目标

1. 掌握 Java 的继承机制和方法重写。
2. 理解抽象类和接口的区别与使用场景。
3. 能利用多态写出可扩展的代码。

## 前置知识

- Day 03 的内容（类、对象、封装、static）。

---

## 1. 继承（Inheritance）

### 1.1 基本语法

Java 使用 `extends` 关键字实现继承。一个类只能继承一个父类（单继承）。

```java
public class Animal {
    protected String name;

    public Animal(String name) {
        this.name = name;
    }

    public void speak() {
        System.out.println(name + " makes a sound");
    }
}

public class Dog extends Animal {
    public Dog(String name) {
        super(name);  // 调用父类构造器
    }

    @Override
    public void speak() {
        System.out.println(name + " says: Woof!");
    }
}
```

### 1.2 方法重写（Override）

子类覆盖父类的方法，要求：
- 方法名、参数列表、返回值相同。
- 访问权限不能缩小。
- 建议加 `@Override` 注解，帮助编译器检查。

### 1.3 `super` 关键字

- `super(...)`：调用父类构造器，必须放在子类构造器的第一行。
- `super.method()`：调用父类的方法实现。

### 对比速查

| 概念 | Java | Swift | JavaScript |
|------|------|-------|------------|
| 继承 | `class Dog extends Animal` | `class Dog: Animal` | `class Dog extends Animal` |
| 重写 | `@Override` | `override` | 直接覆盖 |
| 调用父类 | `super.speak()` | `super.speak()` | `super.speak()` |
| 单继承 | 是 | 是 | 是（类） |

---

## 2. 多态（Polymorphism）

**父类引用指向子类对象**。

```java
Animal animal1 = new Dog("Buddy");
Animal animal2 = new Cat("Kitty");

animal1.speak();  // Buddy says: Woof!
animal2.speak();  // Kitty says: Meow!
```

编译时看左边（Animal 有没有 speak 方法），运行时看右边（实际调用 Dog/Cat 的 speak）。

这在 Android 中非常常见：比如 `View view = new Button(context);`，`view` 是 View 类型引用，但实际是 Button 对象。

---

## 3. 抽象类（Abstract Class）

不能被实例化，只能被继承。可以包含抽象方法（没有方法体）和具体方法。

```java
public abstract class Shape {
    protected String color;

    public Shape(String color) {
        this.color = color;
    }

    // 抽象方法：子类必须实现
    public abstract double getArea();

    // 具体方法
    public void printColor() {
        System.out.println("Color: " + color);
    }
}

public class Circle extends Shape {
    private double radius;

    public Circle(String color, double radius) {
        super(color);
        this.radius = radius;
    }

    @Override
    public double getArea() {
        return Math.PI * radius * radius;
    }
}
```

---

## 4. 接口（Interface）

Java 8 之前，接口中只能有抽象方法。Java 8 之后，接口可以有 `default` 默认方法和 `static` 方法。

```java
public interface Drawable {
    void draw();  // 隐式 public abstract

    default void printInfo() {
        System.out.println("This is drawable");
    }
}

public class Rectangle extends Shape implements Drawable {
    private double width;
    private double height;

    public Rectangle(String color, double width, double height) {
        super(color);
        this.width = width;
        this.height = height;
    }

    @Override
    public double getArea() {
        return width * height;
    }

    @Override
    public void draw() {
        System.out.println("Drawing a rectangle");
    }
}
```

### 抽象类 vs 接口

| 特性 | 抽象类 | 接口 |
|------|--------|------|
| 实例化 | 不能 | 不能 |
| 构造器 | 可以有 | 不能有 |
| 字段 | 可以有实例字段 | 只能是 `public static final` 常量 |
| 方法 | 抽象 + 具体 | Java 8+ 可以有 default/static |
| 继承 | 单继承（一个类只能 extends 一个） | 多实现（一个类可以 implements 多个） |
| 设计意图 | "是什么"（is-a） | "能做什么"（can-do） |

**Android 中的典型接口**：`OnClickListener`、`Runnable`、`Comparator`。

---

## 5. 完整示例：图形绘制系统

这个示例展示了继承、抽象类、接口和多态的综合运用。

文件路径：`examples/ShapeDemo.java`

```java
public class ShapeDemo {
    public static void main(String[] args) {
        Shape[] shapes = {
            new Circle("Red", 5),
            new Rectangle("Blue", 4, 6),
            new Triangle("Green", 3, 4)
        };

        for (Shape shape : shapes) {
            System.out.println("Area: " + shape.getArea());
            shape.printColor();

            if (shape instanceof Drawable) {
                ((Drawable) shape).draw();
            }
            System.out.println();
        }
    }
}

abstract class Shape {
    protected String color;

    public Shape(String color) {
        this.color = color;
    }

    public abstract double getArea();

    public void printColor() {
        System.out.println("Color: " + color);
    }
}

interface Drawable {
    void draw();
}

class Circle extends Shape {
    private double radius;

    public Circle(String color, double radius) {
        super(color);
        this.radius = radius;
    }

    @Override
    public double getArea() {
        return Math.PI * radius * radius;
    }
}

class Rectangle extends Shape implements Drawable {
    private double width;
    private double height;

    public Rectangle(String color, double width, double height) {
        super(color);
        this.width = width;
        this.height = height;
    }

    @Override
    public double getArea() {
        return width * height;
    }

    @Override
    public void draw() {
        System.out.println("Drawing a rectangle");
    }
}

class Triangle extends Shape implements Drawable {
    private double base;
    private double height;

    public Triangle(String color, double base, double height) {
        super(color);
        this.base = base;
        this.height = height;
    }

    @Override
    public double getArea() {
        return 0.5 * base * height;
    }

    @Override
    public void draw() {
        System.out.println("Drawing a triangle");
    }
}
```

---

## 6. 常见坑点

1. **抽象类被直接 `new`**：`new Shape()` 会编译错误。
2. **子类构造器没有调用 `super(...)`**：如果父类没有无参构造器，子类必须显式调用父类构造器。
3. **`@Override` 写错方法签名**：比如参数类型不一致，编译器会报错。
4. **接口方法默认是 `public`**：实现时不能写成 `private` 或默认访问权限。
5. **`instanceof` 后没有强制类型转换**：访问子类特有方法前需要 `(ChildType) parentRef`。

---

## 7. 今日作业

见 `exercises.md`。
