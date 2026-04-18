# day-69 习题参考答案与评分标准

## 评分维度表

| 维度 | 权重 | 说明 |
|------|------|------|
| AudioDataProcessor 正确实现 | 30% | 继承 DataProcessor，5 个抽象方法均正确实现 |
| 验证逻辑正确 | 20% | 非法输入走验证失败分支，不执行转换和保存 |
| 新增钩子方法 | 25% | onBeforeInit 为钩子，默认空实现，UserDataProcessor 重写 |
| 模板方法未被破坏 | 15% | process() 仍为 final，流程顺序正确 |
| 代码规范 | 10% | 命名规范，有适当注释，无编译错误 |

---

## 参考答案：练习 1

### 新增 `AudioDataProcessor.java`

```java
package processor;

public class AudioDataProcessor extends DataProcessor {

    @Override
    protected void onInit() {
        System.out.println("[AudioProcessor] 初始化音频解码器");
    }

    @Override
    protected boolean onValidate(String rawData) {
        boolean valid = rawData != null &&
                (rawData.startsWith("WAV") || rawData.startsWith("MP3"));
        System.out.println("[AudioProcessor] 验证数据: " + valid);
        return valid;
    }

    @Override
    protected String onTransform(String rawData) {
        String transformed = "[AUDIO]" + rawData;
        System.out.println("[AudioProcessor] 转换数据: " + transformed);
        return transformed;
    }

    @Override
    protected void onSave(String data) {
        System.out.println("[AudioProcessor] 保存音频到 /data/audio/xxx: " + data);
    }

    @Override
    protected void onFinally() {
        System.out.println("[AudioProcessor] 释放音频解码器资源");
    }
}
```

### 主程序验证片段

```java
System.out.println("=== 场景：音频数据处理 ===");
DataProcessor audioProcessor = new AudioDataProcessor();
audioProcessor.process("WAV:voice_data_001");
System.out.println();
audioProcessor.process("MP3:music_track_002");
System.out.println();
audioProcessor.process("TXT:text_file_003");
```

---

## 参考答案：练习 2

### 修改 `DataProcessor.java`

```java
public abstract class DataProcessor {

    public final void process(String rawData) {
        onBeforeInit();      // 新增：前置钩子
        onInit();
        boolean valid = onValidate(rawData);
        if (!valid) {
            System.out.println("[Template] 数据验证失败，跳过处理");
            onFinally();
            return;
        }
        String transformed = onTransform(rawData);
        onSave(transformed);
        onFinally();
    }

    /** 新增钩子方法：前置检查，默认空实现 */
    protected void onBeforeInit() {
        // 默认不做任何事
    }

    // ... 其余方法不变
}
```

### 修改 `UserDataProcessor.java`

```java
@Override
protected void onBeforeInit() {
    System.out.println("[UserProcessor] 检查用户权限");
}
```

### `LogDataProcessor.java`

无需修改，继续使用默认空实现。

---

## 参考答案：练习 3（选做）

### `ProcessStep.java`

```java
package processor;

public interface ProcessStep {
    /**
     * 执行处理步骤
     * @param data 当前数据
     * @return true 继续下一步，false 中断流程
     */
    boolean execute(String data);
}
```

### `ValidationStep.java`

```java
package processor;

public class ValidationStep implements ProcessStep {
    @Override
    public boolean execute(String data) {
        boolean valid = data != null && !data.isEmpty();
        System.out.println("[ValidationStep] 验证结果: " + valid);
        return valid;
    }
}
```

### `TransformStep.java`

```java
package processor;

public class TransformStep implements ProcessStep {
    @Override
    public boolean execute(String data) {
        String transformed = "[TRANSFORMED] " + data;
        System.out.println("[TransformStep] 转换结果: " + transformed);
        return true;
    }
}
```

### `SaveStep.java`

```java
package processor;

public class SaveStep implements ProcessStep {
    @Override
    public boolean execute(String data) {
        System.out.println("[SaveStep] 保存数据: " + data);
        return true;
    }
}
```

### `PipelineProcessor.java`

```java
package processor;

import java.util.ArrayList;
import java.util.List;

public class PipelineProcessor {
    private final List<ProcessStep> steps = new ArrayList<>();

    public void addStep(ProcessStep step) {
        steps.add(step);
    }

    public void process(String data) {
        System.out.println("[Pipeline] 开始处理: " + data);
        for (ProcessStep step : steps) {
            boolean continueFlow = step.execute(data);
            if (!continueFlow) {
                System.out.println("[Pipeline] 步骤中断，流程结束");
                return;
            }
        }
        System.out.println("[Pipeline] 处理完成");
    }
}
```

### 优缺点总结

1. **继承版模板方法**：编译期强制约束子类实现特定步骤，流程绝对稳定，但步骤固定、运行时无法调整。
2. **组合版 Pipeline**：运行时动态增删步骤，灵活性高，但失去了编译期检查，容易漏配步骤。
3. **实际项目选择**：aiuiassistant2.0 使用继承版，因为"结果处理的 4 步流程"是业务铁律，不允许运行时改变；如果步骤需要频繁调整，组合版更合适。

---

## 常见错误提醒

1. **AudioDataProcessor 的 onValidate 没有处理 null**
   - 错误写法：`rawData.startsWith("WAV")` 前没判空，传入 null 会抛 NullPointerException。
   - 正确做法：先检查 `rawData != null`。

2. **修改 DataProcessor 时把 process() 的 final 去掉了**
   - 错误现象：子类可以重写 process()，破坏固定流程。
   - 检查方法：在子类中尝试 `@Override public void process(...)`，如果编译通过说明父类没加 final。

3. **onBeforeInit 做成了 abstract 方法**
   - 错误现象：LogDataProcessor 被迫实现一个空方法，破坏"可选扩展"的语义。
   - 正确做法：钩子方法必须有默认实现（空方法体），子类才"可选"重写。

4. **练习 3 中 PipelineProcessor 没有处理步骤中断后的收尾逻辑**
   - 模板方法在验证失败时仍会调用 onFinally()，但组合版 Pipeline 如果某一步返回 false 就直接 return 了。
   - 改进方案：给 ProcessStep 增加 `onError()` 或给 PipelineProcessor 增加 `finallySteps` 列表。
