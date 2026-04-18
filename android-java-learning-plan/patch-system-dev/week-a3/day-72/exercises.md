# day-72 课后练习：策略模式 + 组合应用

## 练习 1：新增"静默模式"策略（必做）

在 day-72 示例代码的基础上，新增一个 `SilentModeStrategy`，要求如下：

1. 新建 `strategy/SilentModeStrategy.java`，实现 `DisplayStrategy`：
   - `display(String text)`：只打印 `"[SilentMode] 静默处理，不展示: " + text`
   - `getModeName()`：返回 `"SILENTMODE"`
2. 在 `CombinedPatternApp.java` 中测试：
   - 创建 `VoiceSdkFacade`，设置策略为 `SilentModeStrategy`
   - 创建 `VoiceContext`，设置结果文本
   - 触发 `START` → `STOP` 事件
3. 验证输出中不包含对话气泡和按钮，也不包含"直接执行指令"。

### 提示

- 策略模式的优势：新增一种展示方式，不需要修改 `VoiceSdkFacade` 或 `VoiceContext`。
- 对比状态模式：新增状态需要修改状态转换逻辑，新增策略只需要新增类。

### 验收标准

```
========== 场景：静默模式 ==========
[Context] 状态切换: IDLE → RECORDING
[RecordingState] 停止录音，进入处理
[Facade] 使用策略: SILENTMODE
[SilentMode] 静默处理，不展示: 测试文本
[Context] 状态切换: RECORDING → IDLE
```

---

## 练习 2：用工厂模式创建策略（必做）

模仿 day-70 的 `StateFactory`，实现一个 `StrategyFactory`：

1. 新建 `factory/StrategyFactory.java`：
   - 内部维护 `Map<String, DisplayStrategy>` 缓存（策略通常无状态，可复用）。
   - 提供 `DisplayStrategy getStrategy(String mode)` 方法：
     - `"DIALOGMODE"` → 返回 `DialogModeStrategy` 实例
     - `"OUTMODE"` → 返回 `OutModeStrategy` 实例
     - `"SILENTMODE"` → 返回 `SilentModeStrategy` 实例（练习 1 中新增的）
     - 未知模式 → 返回 `DialogModeStrategy` 作为默认策略
2. 修改 `CombinedPatternApp.java`，使用 `StrategyFactory` 获取策略，而不是直接 `new`。
3. 演示：从命令行参数（或模拟的字符串）读取模式名称，动态创建对应策略。

### 提示

- 策略通常是无状态的，所以可以用单例缓存（同一个实例复用）。
- 如果策略需要配置参数（如对话框颜色），则不适合缓存，需要每次新建。

### 验收标准

```java
StrategyFactory factory = new StrategyFactory();
DisplayStrategy strategy = factory.getStrategy("SILENTMODE");
System.out.println(strategy.getModeName()); // 输出 SILENTMODE

DisplayStrategy defaultStrategy = factory.getStrategy("UNKNOWN");
System.out.println(defaultStrategy.getModeName()); // 输出 DIALOGMODE
```

---

## 练习 3（选做）：模板方法 + 策略组合——可配置的结果处理器

综合使用模板方法模式和策略模式，实现一个可配置的结果处理器框架：

1. 新建抽象类 `processor/ResultProcessor.java`（模板方法模式）：
   - `final void process(String result, String mode)`：模板方法
     - 步骤 1：`onBeforeProcess()` 钩子（默认空实现）
     - 步骤 2：通过 `StrategyFactory` 获取对应 `mode` 的策略
     - 步骤 3：调用 `onProcess(result)` 抽象方法处理业务逻辑
     - 步骤 4：调用策略的 `display(result)` 展示结果
     - 步骤 5：`onAfterProcess()` 钩子（默认空实现）
2. 新建两个具体处理器：
   - `NavigationProcessor`：`onProcess` 打印 `"[Nav] 规划路线到: " + result`
   - `MusicProcessor`：`onProcess` 打印 `"[Music] 搜索歌曲: " + result`
3. 在 `CombinedPatternApp.java` 中测试：
   ```java
   ResultProcessor nav = new NavigationProcessor();
   nav.process("天安门", "DIALOGMODE");  // 业务处理 + 对话展示
   nav.process("天安门", "OUTMODE");     // 业务处理 + 直接执行
   ```

### 提示

- 模板方法定义"处理流程"，策略定义"展示方式"，两者正交组合。
- 这是 aiuiassistant2.0 中 `ResultHandler`（模板方法）+ `DialogStrategy`（策略）的实际架构。

### 验收标准

```
[NavigationProcessor] 规划路线到: 天安门
[Facade] 使用策略: DIALOGMODE
[DialogMode] 展示对话气泡: 「天安门」

[NavigationProcessor] 规划路线到: 天安门
[Facade] 使用策略: OUTMODE
[OutMode] 直接执行指令: 天安门
```
