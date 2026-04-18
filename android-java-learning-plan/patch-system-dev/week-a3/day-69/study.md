# day-69：模板方法模式（Template Method Pattern）

## 学习目标

1. 能用抽象类定义算法骨架，用具体子类实现可变步骤，消除重复代码。
2. 理解"钩子方法（Hook Method）"的作用，能在骨架中预留扩展点。
3. 能在 aiuiassistant2.0 的 `ResultHandler` 体系中定位模板方法、抽象方法和钩子方法。

## 前置知识

- Java 抽象类与抽象方法（day-04）
- 方法重写 `@Override`（day-04）
- `final` 关键字修饰方法（day-04）

---

## 核心概念讲解

### 1. 定义和用法

**模板方法模式（Template Method Pattern）** 是一种行为型设计模式，它在抽象类中定义一个算法的骨架，将某些步骤延迟到子类中实现。模板方法使得子类可以在不改变算法结构的情况下，重新定义算法的某些特定步骤。

说人话：**把"做某件事的固定流程"写在父类里，把"每一步具体怎么做"留给子类填。**

#### 经典结构

```
AbstractClass（抽象类）
    ├── templateMethod()    → 模板方法，定义算法骨架（通常声明为 final）
    │   ├── step1()         → 具体方法（共用逻辑）
    │   ├── step2()         → 抽象方法（子类必须实现）
    │   ├── step3()         → 钩子方法（子类可选重写）
    │   └── step4()         → 具体方法（共用逻辑）
    │
    ├── ConcreteClassA      → 实现 step2，可能重写 step3
    └── ConcreteClassB      → 实现 step2，可能重写 step3
```

#### 生活例子

泡茶的固定流程：
1. 烧水
2. 泡茶（绿茶 / 红茶 / 乌龙茶，泡法不同）
3. 倒入杯中
4. 加调料（可选：加糖 / 加柠檬 / 不加）

用模板方法模式：
- 父类 `Beverage` 定义 `prepareRecipe()`（模板方法），顺序固定。
- 子类 `GreenTea` 实现 `brew()` 方法（泡绿茶）。
- 子类 `BlackTea` 实现 `brew()` 方法（泡红茶）。
- `addCondiments()` 是钩子方法，`LemonTea` 可以重写它加柠檬。

---

### 2. Swift / JS 对比

#### 对比 1：模板方法的实现方式

| 特性 | Java（抽象类） | Swift（协议扩展 + 类） | JavaScript（类 + 方法重写） |
|------|--------------|---------------------|------------------------|
| 骨架定义 | `abstract class` 中的 `final` 方法 | `protocol` 扩展中的默认实现方法 | 父类中的普通方法 |
| 强制实现 | `abstract` 方法，子类不实现则编译报错 | `protocol` 中的方法要求，类必须实现 | 无强制，运行时报错或行为异常 |
| 可选扩展 | 普通方法 + 钩子方法（空实现或默认实现） | `protocol extension` 提供默认实现 | 父类提供默认实现，子类可选重写 |
| 防止骨架被改 | `final` 修饰模板方法 | `final` 修饰方法（在类中） | 无原生 `final`，需约定或冻结对象 |

**关键差异**：
- Java 用 `abstract class` 是最自然的模板方法载体，Swift 更常用 `protocol + extension` 组合。
- Java 的 `final` 关键字能强制模板方法不被子类篡改，Swift 也有 `final` 但通常用于类本身。
- JS 没有抽象类和 `final`，全靠约定和运行时检查，大型项目中容易出错。

#### 对比 2：钩子方法的写法

```java
// Java：抽象类中提供默认空实现，子类可选重写
public abstract class ResultHandler {
    // 模板方法
    public final void handle(Result result) {
        onInit();
        boolean legal = onFilterResult(result);
        if (legal) {
            onHandleFilterResultLegal(result);
        }
        onFinally();
    }

    protected abstract void onInit();
    protected abstract boolean onFilterResult(Result result);
    protected abstract void onHandleFilterResultLegal(Result result);

    // 钩子方法：默认空实现
    protected void onFinally() {}
}
```

```swift
// Swift：协议扩展提供默认实现
protocol ResultHandler {
    func onInit()
    func onFilterResult(_ result: Result) -> Bool
    func onHandleFilterResultLegal(_ result: Result)
    func onFinally() // 可选实现
}

extension ResultHandler {
    func onFinally() {} // 默认空实现

    func handle(_ result: Result) {
        onInit()
        let legal = onFilterResult(result)
        if legal {
            onHandleFilterResultLegal(result)
        }
        onFinally()
    }
}
```

```javascript
// JavaScript：父类提供默认实现
class ResultHandler {
    handle(result) {
        this.onInit();
        const legal = this.onFilterResult(result);
        if (legal) {
            this.onHandleFilterResultLegal(result);
        }
        this.onFinally();
    }

    onInit() { throw new Error("必须实现 onInit"); }
    onFilterResult(result) { throw new Error("必须实现 onFilterResult"); }
    onHandleFilterResultLegal(result) { throw new Error("必须实现 onHandleFilterResultLegal"); }
    onFinally() {} // 默认空实现，子类可选重写
}
```

---

### 3. 设计意图与原理

**意图**：在父类中定义算法的不变部分，将可变部分留给子类实现，避免代码重复。

**什么时候用**：
- 多个类有相同的算法骨架，只有个别步骤不同。
- 需要控制子类扩展的范围（只允许修改特定步骤，不允许改变整体流程）。

**好处**：
1. **代码复用**：共用逻辑集中在父类，不用在每个子类里复制粘贴。
2. **流程可控**：模板方法声明为 `final`，防止子类破坏算法结构。
3. **扩展点清晰**：通过抽象方法和钩子方法明确告知子类"哪里可以改"。

**代价**：
- 继承是强耦合，子类与父类绑定紧密。
- 如果骨架需要频繁变动，所有子类都可能受影响。

> 在 Java 中，如果担心继承耦合过强，可以结合"策略模式"用组合替代部分继承，day-72 会讲到组合应用。

---

### 4. 项目中的应用：aiuiassistant2.0 的 ResultHandler

aiuiassistant2.0 的结果处理链大量使用模板方法模式。核心抽象类 `ResultHandler` 定义了处理识别结果的固定流程：

```java
// 源码位置: speechbusiness/src/main/java/.../handle/ResultHandler.java
public abstract class ResultHandler {

    /**
     * 模板方法：定义处理结果的固定流程，子类不允许重写。
     */
    public final void handle(Result result) {
        onInit();                           // 步骤 1：初始化
        boolean legal = onFilterResult(result); // 步骤 2：过滤结果
        if (legal) {
            onHandleFilterResultLegal(result);  // 步骤 3：处理合法结果
        }
        onFinally();                        // 步骤 4：收尾（钩子）
    }

    /** 抽象方法：子类必须实现，做初始化准备 */
    protected abstract void onInit();

    /** 抽象方法：子类必须实现，判断结果是否匹配本 Handler */
    protected abstract boolean onFilterResult(Result result);

    /** 抽象方法：子类必须实现，处理匹配上的结果 */
    protected abstract void onHandleFilterResultLegal(Result result);

    /** 钩子方法：子类可选重写，做资源清理等收尾工作 */
    protected void onFinally() {
        // 默认空实现
    }
}
```

**具体子类示例**：

```java
// 源码位置: speechbusiness/src/main/java/.../handle/NavigationResultHandler.java
public class NavigationResultHandler extends ResultHandler {

    @Override
    protected void onInit() {
        Log.d("NavHandler", "初始化导航服务");
    }

    @Override
    protected boolean onFilterResult(Result result) {
        return "navigation".equals(result.getDomain());
    }

    @Override
    protected void onHandleFilterResultLegal(Result result) {
        // 调用导航 SDK，规划路线
        NavSdk.planRoute(result.getDestination());
    }

    @Override
    protected void onFinally() {
        // 释放导航相关资源
        Log.d("NavHandler", "导航处理完成，清理资源");
    }
}
```

> 实际项目中，`ResultHandler` 的模板方法可能更复杂，包含前置条件检查、黑名单过滤、二次交互确认等步骤。但核心思想一致：**流程固定，步骤可变**。

---

## 完整代码示例

下面是一个命令行可运行的"数据处理器"示例，模拟 aiuiassistant2.0 中 `ResultHandler` 的工作方式。

### 文件结构

```
examples/
├── DataProcessorApp.java           # 主程序入口
├── processor/
│   ├── DataProcessor.java          # 抽象模板类
│   ├── UserDataProcessor.java      # 具体实现：用户数据处理
│   └── LogDataProcessor.java       # 具体实现：日志数据处理
└── README.md
```

### 1. `processor/DataProcessor.java`

```java
package processor;

/**
 * 数据处理器抽象类：定义数据处理的模板方法。
 * 对应 aiuiassistant2.0 中的 ResultHandler。
 */
public abstract class DataProcessor {

    /**
     * 模板方法：定义处理数据的固定流程。
     * 声明为 final，防止子类篡改流程。
     */
    public final void process(String rawData) {
        // 步骤 1：初始化
        onInit();

        // 步骤 2：验证数据合法性
        boolean valid = onValidate(rawData);
        if (!valid) {
            System.out.println("[Template] 数据验证失败，跳过处理");
            onFinally();
            return;
        }

        // 步骤 3：转换数据
        String transformed = onTransform(rawData);

        // 步骤 4：保存数据
        onSave(transformed);

        // 步骤 5：收尾（钩子方法）
        onFinally();
    }

    /** 抽象方法：初始化资源，子类必须实现 */
    protected abstract void onInit();

    /** 抽象方法：验证数据，子类必须实现 */
    protected abstract boolean onValidate(String rawData);

    /** 抽象方法：转换数据格式，子类必须实现 */
    protected abstract String onTransform(String rawData);

    /** 抽象方法：保存数据，子类必须实现 */
    protected abstract void onSave(String data);

    /** 钩子方法：收尾工作，子类可选重写，默认空实现 */
    protected void onFinally() {
        System.out.println("[Template] 默认收尾：无额外操作");
    }
}
```

### 2. `processor/UserDataProcessor.java`

```java
package processor;

/**
 * 用户数据处理器：处理用户注册/登录相关的数据。
 */
public class UserDataProcessor extends DataProcessor {

    @Override
    protected void onInit() {
        System.out.println("[UserProcessor] 初始化用户数据库连接");
    }

    @Override
    protected boolean onValidate(String rawData) {
        boolean valid = rawData != null && rawData.contains("user_id");
        System.out.println("[UserProcessor] 验证数据: " + valid);
        return valid;
    }

    @Override
    protected String onTransform(String rawData) {
        // 模拟：给数据加上时间戳前缀
        String transformed = "[USER]" + System.currentTimeMillis() + "|" + rawData;
        System.out.println("[UserProcessor] 转换数据: " + transformed);
        return transformed;
    }

    @Override
    protected void onSave(String data) {
        System.out.println("[UserProcessor] 保存到 user_table: " + data);
    }

    @Override
    protected void onFinally() {
        System.out.println("[UserProcessor] 收尾：关闭用户数据库连接");
    }
}
```

### 3. `processor/LogDataProcessor.java`

```java
package processor;

/**
 * 日志数据处理器：处理系统日志，不实现 onFinally（使用默认空实现）。
 */
public class LogDataProcessor extends DataProcessor {

    @Override
    protected void onInit() {
        System.out.println("[LogProcessor] 初始化日志缓冲区");
    }

    @Override
    protected boolean onValidate(String rawData) {
        // 日志数据只要不为空就合法
        boolean valid = rawData != null && !rawData.isEmpty();
        System.out.println("[LogProcessor] 验证数据: " + valid);
        return valid;
    }

    @Override
    protected String onTransform(String rawData) {
        // 模拟：添加日志级别标记
        String transformed = "[INFO] " + rawData;
        System.out.println("[LogProcessor] 转换数据: " + transformed);
        return transformed;
    }

    @Override
    protected void onSave(String data) {
        System.out.println("[LogProcessor] 写入日志文件: " + data);
    }

    // 注意：没有重写 onFinally()，使用父类的默认空实现
}
```

### 4. `DataProcessorApp.java`

```java
import processor.DataProcessor;
import processor.UserDataProcessor;
import processor.LogDataProcessor;

/**
 * 主程序：演示模板方法模式。
 *
 * 编译与运行：
 *   javac -d . DataProcessorApp.java processor/*.java
 *   java DataProcessorApp
 */
public class DataProcessorApp {

    public static void main(String[] args) {
        // 场景 1：处理用户数据
        System.out.println("=== 场景 1：用户数据处理 ===");
        DataProcessor userProcessor = new UserDataProcessor();
        userProcessor.process("user_id=12345&name=张三");

        System.out.println();

        // 场景 2：处理日志数据
        System.out.println("=== 场景 2：日志数据处理 ===");
        DataProcessor logProcessor = new LogDataProcessor();
        logProcessor.process("系统启动完成");

        System.out.println();

        // 场景 3：处理非法数据（验证失败路径）
        System.out.println("=== 场景 3：非法数据处理 ===");
        DataProcessor userProcessor2 = new UserDataProcessor();
        userProcessor2.process("非法数据，没有 user_id");
    }
}
```

### 编译与运行

```bash
cd examples
javac -d . DataProcessorApp.java processor/*.java
java DataProcessorApp
```

**预期输出**：

```
=== 场景 1：用户数据处理 ===
[UserProcessor] 初始化用户数据库连接
[UserProcessor] 验证数据: true
[UserProcessor] 转换数据: [USER]1713423456789|user_id=12345&name=张三
[UserProcessor] 保存到 user_table: [USER]1713423456789|user_id=12345&name=张三
[UserProcessor] 收尾：关闭用户数据库连接

=== 场景 2：日志数据处理 ===
[LogProcessor] 初始化日志缓冲区
[LogProcessor] 验证数据: true
[LogProcessor] 转换数据: [INFO] 系统启动完成
[LogProcessor] 写入日志文件: [INFO] 系统启动完成
[Template] 默认收尾：无额外操作

=== 场景 3：非法数据处理 ===
[UserProcessor] 初始化用户数据库连接
[UserProcessor] 验证数据: false
[Template] 数据验证失败，跳过处理
[UserProcessor] 收尾：关闭用户数据库连接
```

---

## 常见错误

### 错误 1：模板方法没有声明 `final`，子类意外重写了整个流程

```java
// ❌ 错误：子类重写了 templateMethod，破坏了固定流程
public class BadProcessor extends DataProcessor {
    @Override
    public void process(String rawData) {  // 父类没加 final，被成功重写！
        System.out.println("我跳过了所有步骤，直接打印");
    }
}
```

**原因**：模板方法模式的精髓是"流程固定"。如果子类能重写 `process()`，就退化成普通继承，失去了模板方法的意义。

**解决**：父类的模板方法必须加 `final`。

### 错误 2：在抽象方法中调用了本应在模板方法中控制的流程

```java
// ❌ 错误：子类在 onInit 中自己调用了 onSave
public class BadProcessor extends DataProcessor {
    @Override
    protected void onInit() {
        onSave("提前保存");  // 错了！流程应该由模板方法控制
    }
}
```

**原因**：抽象方法的职责是"实现某个步骤的具体逻辑"，不是"控制流程"。流程控制权必须牢牢掌握在模板方法手中。

### 错误 3：把"必须实现"的方法做成了普通方法（非 abstract），导致子类忘记实现

```java
// ❌ 错误：父类提供了默认实现，但逻辑是空的或抛异常
public abstract class DataProcessor {
    protected void onInit() {
        throw new UnsupportedOperationException("子类必须实现");
    }
}
```

**原因**：虽然运行时会报错，但编译期不会检查。如果子类作者没仔细看文档，很容易漏掉。应该用 `abstract` 强制编译期检查。

**解决**：必须子类实现的方法，声明为 `abstract`。

---

## 今日作业

请完成 [exercises.md](exercises.md) 中的练习题。
