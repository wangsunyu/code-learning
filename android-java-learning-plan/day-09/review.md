# Day 09 习题讲解与评分标准

## 评分维度（练习 1：Lambda 排序器）

| 维度 | 权重 | 说明 |
|------|------|------|
| 功能正确性 | 50% | 三种排序是否正确 |
| Lambda 语法 | 30% | 是否正确使用 Lambda / 方法引用 |
| 代码规范 | 20% | 命名、输出格式 |

---

## 练习 1 参考答案

```java
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

class Student {
    String name;
    int age;
    double score;

    Student(String name, int age, double score) {
        this.name = name;
        this.age = age;
        this.score = score;
    }

    @Override
    public String toString() {
        return name + "(" + age + ", " + score + ")";
    }
}

public class StudentSorter {
    public static void main(String[] args) {
        List<Student> students = new ArrayList<>();
        students.add(new Student("Alice", 20, 85.5));
        students.add(new Student("Bob", 22, 92.0));
        students.add(new Student("Charlie", 19, 78.0));
        students.add(new Student("David", 21, 88.5));
        students.add(new Student("Eve", 20, 95.0));

        // 按成绩从高到低
        students.sort((a, b) -> Double.compare(b.score, a.score));
        System.out.println("按成绩排序: " + students);

        // 按年龄从小到大
        students.sort(Comparator.comparingInt(s -> s.age));
        System.out.println("按年龄排序: " + students);

        // 按姓名排序
        students.sort(Comparator.comparing(s -> s.name));
        System.out.println("按姓名排序: " + students);
    }
}
```

---

## 练习 2 参考答案

```java
@FunctionalInterface
interface Calculator {
    double operate(double a, double b);
}

public class CalculatorDemo {
    public static void main(String[] args) {
        Calculator add = (a, b) -> a + b;
        Calculator subtract = (a, b) -> a - b;
        Calculator multiply = (a, b) -> a * b;
        Calculator divide = (a, b) -> b != 0 ? a / b : 0;

        System.out.println("10 + 5 = " + add.operate(10, 5));
        System.out.println("10 - 5 = " + subtract.operate(10, 5));
        System.out.println("10 * 5 = " + multiply.operate(10, 5));
        System.out.println("10 / 5 = " + divide.operate(10, 5));
    }
}
```

---

## 常见错误提醒

1. **`Double.compare(b, a)` 写反了**：成绩从高到低应该是 `b - a` 的 compare。
2. **`Comparator.comparingInt` 和 `Comparator.comparing` 混淆**：`int` 字段用 `comparingInt`，避免自动装箱。
3. **Lambda 中访问了非 final 局部变量**：如果 Lambda 外部有变量修改，会编译错误。
4. **排序后原列表被修改**：`sort()` 是原地排序，如果需要保留原顺序，先 `new ArrayList<>(list)`。
5. **函数式接口没有 `@FunctionalInterface`**：虽然不是必须的，但加上后编译器会帮忙检查是否只有一个抽象方法。
