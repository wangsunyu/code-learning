# Day 04 习题讲解与评分标准

## 评分维度（练习 1：员工管理系统）

| 维度 | 权重 | 说明 |
|------|------|------|
| 功能正确性 | 40% | 继承、抽象方法、多态调用是否正确 |
| 代码结构 | 30% | 类的拆分是否合理，职责是否清晰 |
| 边界处理 | 20% | 构造器、方法覆盖是否正确 |
| 代码规范 | 10% | 命名、`@Override`、格式 |

---

## 练习 1 参考答案

```java
public class EmployeeDemo {
    public static void main(String[] args) {
        Employee[] employees = {
            new SalariedEmployee("Alice", "E001", 15000),
            new HourlyEmployee("Bob", "E002", 100, 160),
            new CommissionEmployee("Charlie", "E003", 5000, 100000, 0.1)
        };

        for (Employee emp : employees) {
            emp.printInfo();
            System.out.println("工资: " + emp.calculateSalary());
            System.out.println();
        }
    }
}

abstract class Employee {
    protected String name;
    protected String id;

    public Employee(String name, String id) {
        this.name = name;
        this.id = id;
    }

    public abstract double calculateSalary();

    public void printInfo() {
        System.out.println("姓名: " + name + ", 工号: " + id);
    }
}

class SalariedEmployee extends Employee {
    private double monthlySalary;

    public SalariedEmployee(String name, String id, double monthlySalary) {
        super(name, id);
        this.monthlySalary = monthlySalary;
    }

    @Override
    public double calculateSalary() {
        return monthlySalary;
    }
}

class HourlyEmployee extends Employee {
    private double hourlyRate;
    private double hoursWorked;

    public HourlyEmployee(String name, String id, double hourlyRate, double hoursWorked) {
        super(name, id);
        this.hourlyRate = hourlyRate;
        this.hoursWorked = hoursWorked;
    }

    @Override
    public double calculateSalary() {
        return hourlyRate * hoursWorked;
    }
}

class CommissionEmployee extends Employee {
    private double baseSalary;
    private double salesAmount;
    private double commissionRate;

    public CommissionEmployee(String name, String id, double baseSalary, double salesAmount, double commissionRate) {
        super(name, id);
        this.baseSalary = baseSalary;
        this.salesAmount = salesAmount;
        this.commissionRate = commissionRate;
    }

    @Override
    public double calculateSalary() {
        return baseSalary + salesAmount * commissionRate;
    }
}
```

---

## 练习 2 参考答案

```java
interface PaymentMethod {
    void pay(double amount);
    String getPaymentName();
}

class Alipay implements PaymentMethod {
    @Override
    public void pay(double amount) {
        System.out.println("使用" + getPaymentName() + "支付 " + amount + " 元");
    }

    @Override
    public String getPaymentName() {
        return "支付宝";
    }
}

class WeChatPay implements PaymentMethod {
    @Override
    public void pay(double amount) {
        System.out.println("使用" + getPaymentName() + "支付 " + amount + " 元");
    }

    @Override
    public String getPaymentName() {
        return "微信支付";
    }
}

class CreditCard implements PaymentMethod {
    @Override
    public void pay(double amount) {
        System.out.println("使用" + getPaymentName() + "支付 " + amount + " 元");
    }

    @Override
    public String getPaymentName() {
        return "信用卡";
    }
}

public class PaymentDemo {
    public static void main(String[] args) {
        PaymentMethod[] methods = {
            new Alipay(),
            new WeChatPay(),
            new CreditCard()
        };

        for (PaymentMethod method : methods) {
            method.pay(199.99);
        }
    }
}
```

---

## 常见错误提醒

1. **抽象类没有 `abstract` 关键字**：或者抽象方法没有方法体却忘了写 `abstract`。
2. **子类没有实现所有抽象方法**：子类也必须声明为 `abstract`，否则编译错误。
3. **`super(name, id)` 没放在构造器第一行**：编译报错。
4. **用 `Employee` 创建对象**：`new Employee(...)` 在抽象类上会编译失败。
5. **接口方法实现时权限写错**：接口方法默认是 `public`，实现时不能降低权限。
