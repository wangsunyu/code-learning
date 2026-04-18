# Day 04 课后练习

## 练习 1：员工管理系统（必做）

设计一个简单的员工管理系统，展示继承和多态的使用。

### 需求

1. 抽象类 `Employee`：
   - 字段：`name`（姓名）、`id`（工号）
   - 抽象方法：`double calculateSalary()`
   - 普通方法：`void printInfo()`，打印姓名和工号

2. 子类 `SalariedEmployee`（固定薪资员工）：
   - 额外字段：`monthlySalary`（月薪）
   - `calculateSalary()` 返回月薪

3. 子类 `HourlyEmployee`（时薪员工）：
   - 额外字段：`hourlyRate`（时薪）、`hoursWorked`（月工作小时）
   - `calculateSalary()` 返回 `hourlyRate * hoursWorked`

4. 子类 `CommissionEmployee`（提成员工）：
   - 额外字段：`baseSalary`（底薪）、`salesAmount`（销售额）、`commissionRate`（提成比例，如 0.1）
   - `calculateSalary()` 返回 `baseSalary + salesAmount * commissionRate`

5. 在 `main` 方法中：
   - 创建 3 种员工对象各一个，放入 `Employee[]` 数组。
   - 遍历数组，调用 `printInfo()` 和 `calculateSalary()`，打印每个人的工资。

---

## 练习 2：支付方式接口（选做）

定义接口 `PaymentMethod`：
- `void pay(double amount)`
- `String getPaymentName()`

实现类：
- `Alipay`：打印 "使用支付宝支付 xxx 元"
- `WeChatPay`：打印 "使用微信支付 xxx 元"
- `CreditCard`：打印 "使用信用卡支付 xxx 元"

在 `main` 中创建支付对象数组，统一调用支付方法。

---

## 提交方式

将练习 1 的 Java 源代码发送给我。
