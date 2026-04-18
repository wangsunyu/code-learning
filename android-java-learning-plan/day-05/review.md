# Day 05 习题讲解与评分标准

## 评分维度（练习 1：用户注册校验器）

| 维度 | 权重 | 说明 |
|------|------|------|
| 功能正确性 | 40% | 各条校验规则是否正确实现 |
| 异常处理 | 30% | 自定义异常、错误信息、try-catch 是否规范 |
| 测试覆盖 | 20% | 是否覆盖了多种错误场景 |
| 代码规范 | 10% | 命名、格式、注释 |

---

## 练习 1 参考答案

```java
public class UserValidator {

    public static class ValidationException extends RuntimeException {
        public ValidationException(String message) {
            super(message);
        }
    }

    public static void validate(String username, String password, String email, int age) {
        if (username == null || username.isEmpty() || username.length() < 3 || username.length() > 20) {
            throw new ValidationException("用户名长度必须在 3~20 位之间");
        }
        if (password == null || password.isEmpty() || password.length() < 6) {
            throw new ValidationException("密码长度至少 6 位");
        }
        if (email == null || !email.contains("@") || !email.contains(".")) {
            throw new ValidationException("邮箱格式不正确");
        }
        if (age < 0) {
            throw new ValidationException("年龄不能为负数");
        }
    }

    public static void main(String[] args) {
        String[][] testCases = {
            {"ab", "123456", "test@example.com", "20"},
            {"username", "12345", "test@example.com", "20"},
            {"username", "123456", "testexample.com", "20"},
            {"username", "123456", "test@example.com", "-1"}
        };

        for (String[] tc : testCases) {
            try {
                validate(tc[0], tc[1], tc[2], Integer.parseInt(tc[3]));
                System.out.println("校验通过");
            } catch (ValidationException e) {
                System.out.println("校验失败: " + e.getMessage());
            }
        }
    }
}
```

---

## 练习 2 参考答案

```java
public enum OrderStatus {
    PENDING("待支付"),
    PAID("已支付"),
    SHIPPED("已发货"),
    COMPLETED("已完成"),
    CANCELLED("已取消");

    private final String description;

    OrderStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }

    public boolean canCancel() {
        return this == PENDING || this == PAID;
    }
}

class OrderStatusDemo {
    public static void main(String[] args) {
        for (OrderStatus status : OrderStatus.values()) {
            System.out.println(status.getDescription() + " 可取消: " + status.canCancel());
        }
    }
}
```

---

## 常见错误提醒

1. **自定义异常继承 `Exception` 而非 `RuntimeException`**：导致调用方必须显式 `try-catch` 或在方法签名上 `throws`。
2. **校验条件写漏**：比如只写了 `username.length() < 3`，没写 `> 20`。
3. **`email.contains("@")` 和 `contains(".")` 顺序反了**：不影响结果，但逻辑上应先检查 `@`。
4. **`catch` 中打印 `e.toString()`**：输出太长，通常 `e.getMessage()` 更友好。
5. **枚举构造器权限写错**：枚举构造器默认且必须是 `private`，不能写 `public`。
