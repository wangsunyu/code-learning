# Day 05 课后练习

## 练习 1：用户注册校验器（必做）

编写一个 `UserValidator` 类，对用户注册信息进行校验，不通过时抛出合适的异常。

### 需求

1. 校验规则：
   - 用户名：不能为空，长度 3~20 位
   - 密码：不能为空，长度至少 6 位
   - 邮箱：必须包含 `@` 和 `.`
   - 年龄：必须大于等于 0
2. 自定义异常 `ValidationException`（继承 `RuntimeException`）。
3. 方法签名：`public static void validate(String username, String password, String email, int age)`
4. 在 `main` 中测试至少 4 种错误情况，用 `try-catch` 捕获并打印错误信息。

---

## 练习 2：订单状态枚举（选做）

定义枚举 `OrderStatus`：
- `PENDING`（待支付）
- `PAID`（已支付）
- `SHIPPED`（已发货）
- `COMPLETED`（已完成）
- `CANCELLED`（已取消）

要求：
- 每个状态有一个中文描述（通过构造器实现）。
- 提供一个 `canCancel()` 方法：只有 `PENDING` 和 `PAID` 状态可以取消。

---

## 提交方式

将练习 1 的 `UserValidator.java` 发送给我。
