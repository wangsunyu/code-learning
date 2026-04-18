# Day 03 课后练习

## 练习 1：设计一个 `Student` 类（必做）

设计一个学生类，满足以下需求：

1. 字段：`name`（姓名）、`studentId`（学号）、`score`（成绩），全部私有。
2. 构造器：
   - `Student(String name, String studentId, double score)`
   - `Student(String name, String studentId)`（默认成绩为 0）
3. 方法：
   - `getName()`, `getStudentId()`, `getScore()`
   - `setScore(double score)`（成绩必须在 0~100 之间，否则不修改）
   - `getGrade()`：根据成绩返回等级
     - 90~100：`A`
     - 80~89：`B`
     - 70~79：`C`
     - 60~69：`D`
     - <60：`F`
4. 类变量：统计创建了多少个 `Student` 对象。

### 测试要求

在 `main` 方法中：
1. 创建 3 个学生对象。
2. 修改其中一个学生的成绩为非法值（如 150），验证是否被拦截。
3. 打印所有学生的姓名和等级。
4. 打印总学生数。

---

## 练习 2：简单购物车（选做）

设计 `Product` 类和 `ShoppingCart` 类：
- `Product`：包含 `name`、`price`。
- `ShoppingCart`：可以添加商品、计算总价、列出所有商品。
- `ShoppingCart` 使用 `ArrayList` 存储商品。

### 要求

- 商品信息不可被外部直接修改（封装）。
- 购物车能正确计算所有商品的总价。

---

## 提交方式

将 `Student.java`（含测试代码的 `main` 方法）发送给我。
