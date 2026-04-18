# Day 64 习题讲解与评分标准

## 评分维度（练习 1：资源合并优先级实验）

| 维度 | 权重 | 说明 |
|------|------|------|
| 项目结构 | 25% | 正确创建 main / standard / pro / debug 四个 SourceSet 的资源文件 |
| 实验记录 | 35% | 完整记录 4 个 Variant 的 app_name 结果，分析正确 |
| 优先级理解 | 25% | 能清晰解释为什么某个 Variant 得到该结果 |
| 编译运行 | 15% | 至少成功运行 2 个 Variant 并截图验证 |

---

## 参考答案

### 预期实验结果

| Variant | app_name 最终值 | 来源 |
|---------|----------------|------|
| standardDebug | MyApp Debug | src/debug/res/values/strings.xml（BuildType 优先级最高） |
| standardRelease | MyApp Standard | src/standard/res/values/strings.xml（Flavor 覆盖 main） |
| proDebug | MyApp Debug | src/debug/res/values/strings.xml（BuildType 优先级最高） |
| proRelease | MyApp Pro | src/pro/res/values/strings.xml（Flavor 覆盖 main） |

### 关键结论

- **BuildType 资源优先级高于 Flavor**：`debug/strings.xml` 会覆盖 `standard/strings.xml` 和 `pro/strings.xml`。
- **Flavor 资源优先级高于 main**：`standard/strings.xml` 和 `pro/strings.xml` 会覆盖 `main/strings.xml`。
- **BuildType 和 Flavor 不冲突时各自生效**：`standardRelease` 没有 release 专属资源，所以用 standard 的值。

---

## 练习 2 参考答案

### PaymentGateway.java（main 中）

```java
package com.example.myapp;

public interface PaymentGateway {
    String pay(double amount);
}
```

### PaymentFactory.java（main 中）

```java
package com.example.myapp;

public class PaymentFactory {
    public static PaymentGateway create() {
        if ("pro".equals(BuildConfig.FLAVOR)) {
            return new ProPaymentGateway();
        }
        return new StandardPaymentGateway();
    }
}
```

### StandardPaymentGateway.java（src/standard/java/...）

```java
package com.example.myapp;

public class StandardPaymentGateway implements PaymentGateway {
    @Override
    public String pay(double amount) {
        return "支付宝支付 " + amount + " 元";
    }
}
```

### ProPaymentGateway.java（src/pro/java/...）

```java
package com.example.myapp;

public class ProPaymentGateway implements PaymentGateway {
    @Override
    public String pay(double amount) {
        return "支付宝/微信支付 " + amount + " 元";
    }
}
```

### MainActivity.java

```java
package com.example.myapp;

import android.os.Bundle;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        TextView tv = new TextView(this);
        tv.setTextSize(20);
        tv.setText(PaymentFactory.create().pay(100.0));
        setContentView(tv);
    }
}
```

---

## 常见错误提醒

1. **main 中同时放了实现类**：如果在 `main/java/.../StandardPaymentGateway.java` 和 `standard/java/.../StandardPaymentGateway.java` 同时存在，会报 Duplicate class。
2. **Factory 中字符串判断错误**：`BuildConfig.FLAVOR` 的值是 Flavor 名称（小写），注意与代码中的字符串完全匹配。
3. **资源 ID 冲突但类型不同**：如果 `main/res/values/strings.xml` 定义了 `app_name`（string），而 `debug/res/values/colors.xml` 定义了同名 `app_name`（color），这是两个不同的资源，不会冲突。
4. **BuildType 的 SourceSet 忘记创建**：`src/debug/res/values/` 目录需要手动创建，Gradle 不会自动生成空目录。
5. **Clean 后未重新 Sync**：修改 SourceSet 结构后，建议执行 File → Invalidate Caches / Restart，避免 AS 缓存导致资源合并异常。
