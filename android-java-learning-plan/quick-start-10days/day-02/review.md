# 第二天作业批改标准

## 评分维度
| 维度 | 权重 |
|------|------|
| OOP 概念 | 35% |
| 代码设计 | 35% |
| 源码意识 | 30% |

## 逐题讲解

### 练习 1
输出顺序为：**147235869**
- 静态块：父类(1) → B(4) → C(7)
- 实例化：父类构造代码块(2) + 构造器(3) → B构造代码块(5) + 构造器(6) → C构造代码块(8) + 构造器(9)

### 练习 2
```java
abstract class Shape {
    abstract double area();
}
class Rectangle extends Shape {
    double w, h;
    Rectangle(double w, double h) { this.w = w; this.h = h; }
    @Override double area() { return w * h; }
}
// Circle, Triangle 类似...

double printTotalArea(List<Shape> shapes) {
    return shapes.stream().mapToDouble(Shape::area).sum();
}
```

### 练习 3
接口代表"能力"，Duck 既能飞又能游，Airplane 只能飞。如果用抽象类，Duck 和 Airplane 必须继承同一个飞行父类，但 Java 单继承限制下无法同时继承游泳父类。

### 练习 4
```java
@Override
public boolean equals(Object o) {
    if (this == o) return true;
    if (!(o instanceof Book)) return false;
    Book book = (Book) o;
    return Objects.equals(isbn, book.isbn);
}

@Override
public int hashCode() {
    return Objects.hash(isbn);
}
```

### 练习 5
**问题**：匿名内部类 `Handler` 隐式持有 `MainActivity` 引用，若消息延迟处理，Activity 销毁后仍被引用导致内存泄漏。
**修复**：使用静态内部类 + `WeakReference`：
```java
private static class SafeHandler extends Handler {
    private final WeakReference<MainActivity> ref;
    SafeHandler(MainActivity activity) { ref = new WeakReference<>(activity); }
    @Override public void handleMessage(Message msg) {
        MainActivity activity = ref.get();
        if (activity != null && !activity.isFinishing()) {
            // 更新 UI
        }
    }
}
```
