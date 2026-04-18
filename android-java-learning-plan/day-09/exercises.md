# Day 09 课后练习

## 练习 1：Lambda 排序器（必做）

给定一个 `List<Student>`，使用 Lambda 表达式按不同字段排序。

### Student 类

```java
class Student {
    String name;
    int age;
    double score;

    Student(String name, int age, double score) {
        this.name = name;
        this.age = age;
        this.score = score;
    }
}
```

### 需求

1. 创建 5 个学生对象，放入 `ArrayList`。
2. 分别用 Lambda 实现：
   - 按成绩从高到低排序
   - 按年龄从小到大排序
   - 按姓名字母顺序排序
3. 每次排序后打印列表。

### 提示

- 使用 `list.sort((a, b) -> ...)`
- 或者 `Collections.sort(list, Comparator.comparing(...))`

---

## 练习 2：函数式接口计算器（选做）

定义函数式接口 `Calculator`：
- `double operate(double a, double b)`

用 Lambda 实现四种运算：加、减、乘、除。在 `main` 中测试。

---

## 提交方式

将练习 1 的 Java 源代码发送给我。
