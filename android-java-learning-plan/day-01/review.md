# Day 01 习题讲解与评分标准

## 评分维度（练习 1：BMI 计算器）

| 维度 | 权重 | 说明 |
|------|------|------|
| 功能正确性 | 40% | 计算、等级判断、异常处理是否正确 |
| 代码规范性 | 30% | 命名、格式、是否使用合适的数据类型 |
| 边界处理 | 20% | 是否处理了除零、负数、异常输入 |
| 用户体验 | 10% | 提示语是否清晰、输出格式是否友好 |

---

## 练习 1 参考答案

```java
import java.util.Scanner;

public class BmiCalculator {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.print("请输入身高（米）: ");
        double height = scanner.nextDouble();

        System.out.print("请输入体重（千克）: ");
        double weight = scanner.nextDouble();

        if (height <= 0 || weight <= 0) {
            System.out.println("输入数据无效");
        } else {
            double bmi = weight / (height * height);
            String level;

            if (bmi < 18.5) {
                level = "偏瘦";
            } else if (bmi < 24) {
                level = "正常";
            } else if (bmi < 28) {
                level = "偏胖";
            } else {
                level = "肥胖";
            }

            System.out.printf("您的 BMI 为: %.2f，等级: %s%n", bmi, level);
        }

        scanner.close();
    }
}
```

---

## 逐点评分要点

### 功能正确性（40 分）

- **BMI 计算正确**（15 分）：使用 `double` 类型，公式为 `weight / (height * height)`。
- **等级判断正确**（15 分）：四个区间的边界值处理无误（注意 `< 24` 和 `< 28`，不是 `<=`）。
- **输出保留两位小数**（10 分）：使用 `System.out.printf("%.2f", bmi)` 或 `String.format`。

### 代码规范性（30 分）

- **使用 `double` 而非 `int`**（10 分）：身高和体重都可能是小数。
- **命名规范**（10 分）：类名大驼峰（`BmiCalculator`），变量名小驼峰（`height`、`weight`）。
- **关闭 `Scanner`**（10 分）：养成 `scanner.close()` 的习惯（虽然命令行程序中不是必须的）。

### 边界处理（20 分）

- **零或负数输入**（10 分）：必须有 `if (height <= 0 || weight <= 0)` 的判断。
- **无额外崩溃风险**（10 分）：例如除以零已在前置判断中避免。

### 用户体验（10 分）

- 提示语清晰，输出格式整洁即可得满分。

---

## 练习 2 参考答案

```java
public class MultiplicationTable {
    public static void main(String[] args) {
        for (int i = 1; i <= 9; i++) {
            for (int j = 1; j <= i; j++) {
                System.out.printf("%dx%d=%-2d ", j, i, j * i);
            }
            System.out.println();
        }
    }
}
```

---

## 常见错误提醒

1. **用 `int` 存身高体重**：导致 `1.75` 变成 `1`，BMI 完全错误。
2. **`==` 判断字符串**：虽然本题没有字符串比较，但如果扩展成判断"是否继续计算"，`if (input == "y")` 会失败。
3. **边界条件写错**：`bmi <= 18.5` 和 `bmi < 18.5` 含义不同，注意题目要求。
4. **Scanner 未关闭**：命令行程序不严重，但养成好习惯。
