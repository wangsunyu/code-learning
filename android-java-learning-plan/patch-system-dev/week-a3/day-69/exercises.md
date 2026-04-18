# day-69 课后练习：模板方法模式

## 练习 1：新增"音频数据处理器"（必做）

在 day-69 示例代码的基础上，新增一个 `AudioDataProcessor`，要求如下：

1. 继承 `DataProcessor`。
2. `onInit`：打印"初始化音频解码器"。
3. `onValidate`：验证数据是否以 `"WAV"` 或 `"MP3"` 开头（模拟音频格式检查）。
4. `onTransform`：将数据转换为 `"[AUDIO]" + rawData`。
5. `onSave`：打印"保存音频到 /data/audio/xxx"。
6. `onFinally`：打印"释放音频解码器资源"。
7. 在主程序中测试以下三种输入：
   - `"WAV:voice_data_001"`（合法）
   - `"MP3:music_track_002"`（合法）
   - `"TXT:text_file_003"`（非法，应验证失败）

### 提示

- 使用 `rawData.startsWith("WAV") || rawData.startsWith("MP3")` 做格式检查。
- 非法数据应走模板方法中的 `if (!valid)` 分支，跳过转换和保存。

### 验收标准

运行主程序，输出应包含：

```
=== 场景：音频数据处理 ===
[AudioProcessor] 初始化音频解码器
[AudioProcessor] 验证数据: true
[AudioProcessor] 转换数据: [AUDIO]WAV:voice_data_001
[AudioProcessor] 保存音频到 /data/audio/xxx
[AudioProcessor] 释放音频解码器资源

[AudioProcessor] 初始化音频解码器
[AudioProcessor] 验证数据: false
[Template] 数据验证失败，跳过处理
[AudioProcessor] 释放音频解码器资源
```

---

## 练习 2：在模板方法中新增"前置检查"钩子（必做）

修改 `DataProcessor` 的模板方法，在 `onInit` 之前新增一个钩子方法 `onBeforeInit()`：

1. `onBeforeInit()` 是钩子方法，父类提供默认空实现。
2. 在 `UserDataProcessor` 中重写 `onBeforeInit()`，打印"检查用户权限"。
3. 在 `LogDataProcessor` 中不重写，保持默认行为。
4. 确保模板方法的 `final` 修饰不被破坏。

### 提示

- 修改抽象类时，注意所有已有子类不受影响（因为钩子有默认实现）。
- 这是模板方法模式的优势之一：在骨架中新增扩展点，不破坏已有代码。

### 验收标准

运行主程序，`UserDataProcessor` 的输出应在初始化之前多一行：

```
[UserProcessor] 检查用户权限
[UserProcessor] 初始化用户数据库连接
...
```

`LogDataProcessor` 的输出不变，没有"检查权限"字样。

---

## 练习 3（选做）：用组合替代继承实现"可插拔的处理步骤"

模板方法模式依赖继承，耦合较强。尝试用**组合**方式重构：

1. 定义接口 `ProcessStep`：包含 `boolean execute(String data)` 方法。
2. 创建 `ValidationStep`、`TransformStep`、`SaveStep` 三个实现类。
3. 创建 `PipelineProcessor`，内部持有 `List<ProcessStep>`。
4. `PipelineProcessor.process(String data)` 按顺序执行每个 step，如果某一步返回 `false` 则中断。
5. 对比"继承版模板方法"和"组合版 Pipeline"的优缺点，写 3 句话总结。

### 提示

- 组合方式更灵活，可以在运行时动态增删步骤，但失去了编译期对"必须实现哪些步骤"的约束。
- 参考 day-72 策略模式，它与组合有密切关系。

### 验收标准

```java
PipelineProcessor pipeline = new PipelineProcessor();
pipeline.addStep(new ValidationStep());
pipeline.addStep(new TransformStep());
pipeline.addStep(new SaveStep());
pipeline.process("test data");
```
