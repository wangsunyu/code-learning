# day-86 作业答案与评分标准

## 评分维度表

| 维度 | 权重 | 说明 |
|------|------|------|
| 源码定位准确性 | 20% | 6 个文件路径正确，行号准确，模板方法标注正确 |
| WeatherFilter + Handler 实现 | 35% | 新增 Filter/Handler 结构正确，模板方法未被破坏，输出符合预期 |
| HandleBlackboard 分析深度 | 25% | 3 个问题回答有深度，第 3 题改进方案可行 |
| 代码规范 | 10% | 命名规范，有适当注释，无编译错误 |
| Blackboard 日志追踪（选做） | 10% | 表格完整，数据分析合理 |
| **总分** | **100 分** | 80 分及格，95 分优秀 |

---

## 参考答案：练习 1（源码定位）

### 典型路径参考

| # | 类/接口 | 典型路径 |
|---|---------|---------|
| 1 | `HandleBlackboard` | `speechbusiness/src/main/java/.../data/HandleBlackboard.java` |
| 2 | `SpeechDispatchingState` | `speechbusiness/src/main/java/.../state/SpeechDispatchingState.java` |
| 3 | `RecognizeFilter` | `speechbusiness/src/main/java/.../filter/RecognizeFilter.java` |
| 4 | `ResultHandler` | `speechbusiness/src/main/java/.../handle/ResultHandler.java` |
| 5 | `NavigationFilter` | `speechbusiness/src/main/java/.../filter/NavigationFilter.java` |
| 6 | `NavigationResultHandler` | `speechbusiness/src/main/java/.../handle/NavigationResultHandler.java` |

### ResultHandler 方法标注

```java
public abstract class ResultHandler {
    // final 模板方法：定义固定流程，子类不可重写
    public final void handle(HandleBlackboard blackboard) { ... }

    // abstract 抽象方法：子类必须实现
    protected abstract void onInit(HandleBlackboard blackboard);
    protected abstract boolean onFilterResult(HandleBlackboard blackboard);
    protected abstract void onHandleFilterResultLegal(HandleBlackboard blackboard);

    // 钩子方法：子类可选重写，默认空实现
    protected void onFinally(HandleBlackboard blackboard) {}
}
```

---

## 参考答案：练习 2（WeatherFilter + Handler）

### `filter/WeatherFilter.java`

```java
package filter;

import data.HandleBlackboard;

public class WeatherFilter implements RecognizeFilter {
    @Override
    public boolean filter(HandleBlackboard blackboard) {
        String domain = HandleBlackboard.getString("domain");
        return "weather".equals(domain);
    }
}
```

### `handler/WeatherResultHandler.java`

```java
package handler;

import data.HandleBlackboard;

public class WeatherResultHandler extends ResultHandler {

    @Override
    protected void onInit(HandleBlackboard blackboard) {
        System.out.println("[WeatherHandler] 初始化天气服务");
    }

    @Override
    protected boolean onFilterResult(HandleBlackboard blackboard) {
        String city = HandleBlackboard.getString("city");
        return city != null && !city.isEmpty();
    }

    @Override
    protected void onHandleFilterResultLegal(HandleBlackboard blackboard) {
        String city = HandleBlackboard.getString("city");
        System.out.println("[WeatherHandler] 查询 " + city + " 天气");

        String ttsText = city + " 今天晴，25度";
        HandleBlackboard.putString("tts_text", ttsText);
        HandleBlackboard.putString("ui_page", "weather");
    }

    @Override
    protected void onFinally(HandleBlackboard blackboard) {
        System.out.println("[WeatherHandler] 天气处理完成");
    }
}
```

### 修改 `SpeechProcessingState.java`

```java
// 在 Filter 列表中加入 WeatherFilter
filters.add(new WeatherFilter());

// 在 Handler 匹配逻辑中加入
if (matched instanceof NavigationFilter) {
    handler = new NavigationResultHandler();
} else if (matched instanceof MusicFilter) {
    handler = new MusicResultHandler();
} else if (matched instanceof WeatherFilter) {
    handler = new WeatherResultHandler();
}
```

### 新增场景

```java
System.out.println("\n=== 场景 3：天气指令 ===\n");
SpeechContext ctx3 = new SpeechContext();
HandleBlackboard.putString("recognize_text", "北京天气怎么样");
ctx3.setState(new SpeechDispatchingState());
```

---

## 参考答案：练习 3（HandleBlackboard 分析）

### 问题 1：为什么选择静态 Map

1. **灵活性**：语音交互的各个阶段产生的数据类型不固定（String、int、Object、List 等），用一个泛型 Map 可以容纳任何数据，不需要预先定义一个庞大的数据类。
2. **解耦**：状态类之间不直接依赖，通过 Blackboard 间接通信。新增状态时不需要修改其他状态的接口。
3. **历史原因**：项目迭代过程中，数据字段不断增加。如果用数据类，每次新增字段都要修改类定义和所有引用处。Map 的扩展性更好。

代价是**类型不安全**和**可读性下降**。项目中通过 `putString`/`getString` 等类型安全的方法缓解，但无法完全避免 `ClassCastException`。

### 问题 2：clear() 的调用位置和后果

**调用位置**：通常在 `SpeechIdleState.onEnter()` 中调用，因为每次交互结束后都会回到空闲态，下次交互开始前必须清空上次数据。

**忘记调用的后果**：
- 下次交互时，`HandleBlackboard.getString("domain")` 可能读到上次的 `"navigation"`，导致错误的 Filter 匹配。
- 如果上次的 Handler 写入了敏感数据（如用户地址），可能泄露给下一次交互。
- Map 不断增长，长期运行可能导致内存泄漏。

### 问题 3：支持并发交互的改进方案

**问题**：静态 Map 是全局唯一的，两个并发交互会互相覆盖数据。

**改进方案**：将 Blackboard 从"静态单例"改为"每次交互一个实例"，通过 `SpeechContext` 持有。

```java
// 改进后的设计
public class HandleBlackboard {
    private final Map<String, Object> board = new HashMap<>(); // 非静态！

    public void putString(String key, String value) { ... }
    public String getString(String key) { ... }
    // ... 其他方法同理，全部改为实例方法
}

public class SpeechContext {
    private final HandleBlackboard blackboard = new HandleBlackboard(); // 每个 Context 一个

    public HandleBlackboard getHandleBlackboard() {
        return blackboard;
    }
}
```

这样每个语音交互（每个 `SpeechContext`）有自己独立的 Blackboard，互不干扰。Filter 和 Handler 的方法签名需要从 `HandleBlackboard.putString(...)` 改为 `blackboard.putString(...)`。

---

## 常见错误提醒

1. **WeatherFilter 的 domain 判断写成了 `"Weather"`（大小写错误）**
   - NLP 返回的 domain 通常是小写 `"weather"`，大小写敏感。

2. **在 SpeechProcessingState 中忘记将 WeatherFilter 加入列表**
   - 只写了 WeatherFilter 类，但没有在 Filter 列表中注册，导致永远匹配不到。

3. **WeatherResultHandler 的 onFinally 做成了 abstract 方法**
   - 如果父类的 `onFinally` 是空实现（钩子方法），子类可以不重写。但如果父类把它改成了 abstract，所有已有子类都会编译报错。

4. **HandleBlackboard 分析题只回答了"方便"，没有深入分析优缺点**
   - 需要对比"Map vs 数据类"在类型安全、可读性、扩展性、线程安全等方面的差异。
