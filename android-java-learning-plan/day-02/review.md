# Day 02 习题讲解与评分标准

## 评分维度（练习 1：手机号格式化）

| 维度 | 权重 | 说明 |
|------|------|------|
| 功能正确性 | 50% | 格式化、校验是否正确 |
| 代码规范性 | 30% | 方法设计、命名、注释 |
| 测试覆盖 | 20% | 是否覆盖了正常、异常输入 |

---

## 练习 1 参考答案

```java
public class PhoneFormatter {

    public static String format(String phone) {
        if (phone == null || phone.length() != 11) {
            return "格式错误";
        }
        for (int i = 0; i < phone.length(); i++) {
            if (!Character.isDigit(phone.charAt(i))) {
                return "格式错误";
            }
        }
        return phone.substring(0, 3) + "-" + phone.substring(3, 7) + "-" + phone.substring(7);
    }

    public static void main(String[] args) {
        System.out.println(format("13800138000"));  // 138-0013-8000
        System.out.println(format("1380013800"));   // 格式错误
        System.out.println(format("1380013800a"));  // 格式错误
        System.out.println(format(null));           // 格式错误
    }
}
```

---

## 练习 2 参考答案

```java
import java.util.Scanner;

public class PalindromeChecker {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        System.out.print("请输入字符串: ");
        String input = scanner.nextLine();

        String reversed = new StringBuilder(input).reverse().toString();
        System.out.println("反转结果: " + reversed);

        String cleaned = input.trim().toLowerCase();
        String cleanedReversed = new StringBuilder(cleaned).reverse().toString();
        if (cleaned.equals(cleanedReversed)) {
            System.out.println("是回文");
        } else {
            System.out.println("不是回文");
        }

        scanner.close();
    }
}
```

---

## 常见错误提醒

1. **`substring` 边界写错**：`substring(3, 6)` 取的是索引 3、4、5，不包含 6。
2. **没有处理 `null`**：调用 `phone.length()` 前应先判断 `phone != null`。
3. **用 `==` 判断空字符串**：`phone == ""` 不够健壮，应该用 `phone.isEmpty()` 或 `phone.length() == 0`。
4. **字符判断用正则表达式**：虽然可以，但对初学者来说 `Character.isDigit()` 更易读。
