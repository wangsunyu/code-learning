# Day 03 习题讲解与评分标准

## 评分维度（练习 1：Student 类）

| 维度 | 权重 | 说明 |
|------|------|------|
| 功能正确性 | 40% | 封装、构造器重载、成绩校验、等级计算 |
| 代码结构 | 30% | 类的设计是否合理，职责是否清晰 |
| 边界处理 | 20% | 非法成绩是否被拦截、默认值是否正确 |
| 代码规范 | 10% | 命名、格式、注释 |

---

## 练习 1 参考答案

```java
public class Student {
    private static int studentCount = 0;

    private String name;
    private String studentId;
    private double score;

    public Student(String name, String studentId, double score) {
        this.name = name;
        this.studentId = studentId;
        this.score = score;
        studentCount++;
    }

    public Student(String name, String studentId) {
        this(name, studentId, 0);
    }

    public String getName() {
        return name;
    }

    public String getStudentId() {
        return studentId;
    }

    public double getScore() {
        return score;
    }

    public void setScore(double score) {
        if (score >= 0 && score <= 100) {
            this.score = score;
        } else {
            System.out.println("成绩必须在 0~100 之间，修改失败");
        }
    }

    public String getGrade() {
        if (score >= 90) return "A";
        if (score >= 80) return "B";
        if (score >= 70) return "C";
        if (score >= 60) return "D";
        return "F";
    }

    public static int getStudentCount() {
        return studentCount;
    }

    public static void main(String[] args) {
        Student s1 = new Student("Alice", "2024001", 85);
        Student s2 = new Student("Bob", "2024002", 92);
        Student s3 = new Student("Charlie", "2024003");

        s1.setScore(150);  // 应该被拦截

        System.out.println(s1.getName() + " 等级: " + s1.getGrade());
        System.out.println(s2.getName() + " 等级: " + s2.getGrade());
        System.out.println(s3.getName() + " 等级: " + s3.getGrade());
        System.out.println("总学生数: " + Student.getStudentCount());
    }
}
```

---

## 练习 2 参考答案

```java
import java.util.ArrayList;
import java.util.List;

class Product {
    private String name;
    private double price;

    public Product(String name, double price) {
        this.name = name;
        this.price = price;
    }

    public String getName() { return name; }
    public double getPrice() { return price; }
}

class ShoppingCart {
    private List<Product> items = new ArrayList<>();

    public void addProduct(Product product) {
        items.add(product);
    }

    public double getTotalPrice() {
        double total = 0;
        for (Product p : items) {
            total += p.getPrice();
        }
        return total;
    }

    public void printItems() {
        for (Product p : items) {
            System.out.println(p.getName() + " - ¥" + p.getPrice());
        }
    }
}

public class ShoppingCartDemo {
    public static void main(String[] args) {
        ShoppingCart cart = new ShoppingCart();
        cart.addProduct(new Product("iPhone", 5999));
        cart.addProduct(new Product("AirPods", 1299));

        cart.printItems();
        System.out.println("总价: ¥" + cart.getTotalPrice());
    }
}
```

---

## 常见错误提醒

1. **字段没有设为 `private`**：外部可以直接 `s.score = 150`，破坏了封装。
2. **构造器没有调用 `this(...)`**：重复写了初始化逻辑，代码冗余。
3. **`setScore` 没有边界校验**：或者校验后没有给任何反馈，调用者不知道失败了。
4. **统计总数用实例变量**：每个对象一份，无法统计全局数量。必须用 `static`。
5. **`getGrade` 用 `if-else if` 但最后一个没覆盖**：比如只写到 `>= 60`，没写 `< 60` 的情况。
