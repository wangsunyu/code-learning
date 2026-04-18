# Day 64 课后练习

## 练习 1：资源合并优先级实验（必做）

创建一个包含两个 Flavor（`standard` 和 `pro`）和一个 `debug` BuildType 的项目。

### 需求

1. 在 `main/res/values/strings.xml` 中定义 `app_name = "MyApp"`。
2. 在 `standard/res/values/strings.xml` 中定义 `app_name = "MyApp Standard"`。
3. 在 `pro/res/values/strings.xml` 中定义 `app_name = "MyApp Pro"`。
4. 在 `debug/res/values/strings.xml` 中定义 `app_name = "MyApp Debug"`。
5. 在 `MainActivity` 中显示 `app_name` 的值，并观察不同 Variant 下的结果。

### 提示

- 分别编译 `standardDebug`、`standardRelease`、`proDebug`、`proRelease` 四个 Variant。
- 记录每个 Variant 的 `app_name` 显示值，验证优先级：`BuildType > Flavor > main`。

### 验收标准

- [ ] 能列出 4 个 Variant 各自的 `app_name` 最终值。
- [ ] 结果符合预期优先级规则。
- [ ] 提交实验记录（文字或截图）。

---

## 练习 2：Flavor 专属类 + 工厂模式（选做）

在上题基础上，实现一个 `PaymentGateway` 接口：

1. `main` 中定义接口 `PaymentGateway`，包含方法 `String pay(double amount)`。
2. `standard` Flavor 中实现 `StandardPaymentGateway`，模拟"支付宝支付"。
3. `pro` Flavor 中实现 `ProPaymentGateway`，模拟"支付宝 + 微信支付"。
4. `main` 中写一个 `PaymentFactory`，根据 `BuildConfig.FLAVOR` 返回对应的实现。
5. `MainActivity` 中调用 `PaymentFactory.create().pay(100.0)` 并显示结果。

### 验收标准

- [ ] `standard` 版本显示 "支付宝支付 100.0 元"。
- [ ] `pro` 版本显示 "支付宝/微信支付 100.0 元"。
- [ ] main 中没有 `PaymentGateway` 的具体实现类，避免 Duplicate class。
