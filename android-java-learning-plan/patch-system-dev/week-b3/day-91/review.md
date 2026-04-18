# day-91 作业答案与评分标准

## 评分标准

| 题目 | 分值 | 评分要点 |
|------|------|----------|
| 1. 定位 sysAdapter 类 | 30 分 | 路径正确 (10)、差异点分析准确 (15)、代码片段完整 (5) |
| 2. 渠道差异分布图 | 30 分 | 模块覆盖完整 (10)、类名真实 (10)、差异说明清晰 (10) |
| 3. SourceSet 合并验证 | 40 分 | 实验步骤完整 (15)、输出正确 (15)、规则说明准确 (10) |
| **总分** | **100 分** | 80 分及格，95 分优秀 |

---

## 1. 定位 sysAdapter 类（参考答案）

### 典型类路径

```
adapter_chery_e0yfl/src/main/java/com/iflytek/aiui/assistant/adapter/chery/e0yfl/filter/CheryE0yflWakeupFilter.java
```

### 常见重写方法

| 方法 | 通用实现 (BaseWakeupFilter) | E0YFL 实现 (CheryE0yflWakeupFilter) | 差异原因 |
|------|---------------------------|-----------------------------------|---------|
| `getWakeupWords()` | `["你好小助手", "小助手你好"]` | `["你好小奇", "小奇你好", "嗨小奇"]` | 车厂品牌要求 |
| `getConfidenceThreshold()` | `0.75f` | `0.85f` | E0YFL 车内噪音大，需要更高阈值减少误唤醒 |
| `onFilter()` | 精确匹配 | 包含匹配 (`contains`) | 支持方言和变体唤醒词 |

---

## 2. 渠道差异分布图（参考答案模板）

| 功能/层级 | sysDomain (main) | sysPlatform (8295) | sysAdapter (E0YFL) |
|-----------|------------------|-------------------|-------------------|
| 唤醒 | `BaseWakeupFilter` | `AudioHalWrapper8295` | `CheryE0yflWakeupFilter` |
| 识别 | `BaseRecognizer` | `Qcom8295AudioRecorder` | `CheryE0yflRecognizer`（如有） |
| TTS | `BaseTtsHandler` | `Qcom8295TtsPlayer` | `CheryE0yflTtsHandler` |
| HMI 交互 | `HmiSdkBridge` | — | `CheryE0yflHmiProtocol` |
| 语义 | `NlpProcessor` | — | `CheryE0yflNlpPostProcessor` |

---

## 3. SourceSet 合并验证（参考答案）

### 核心结论

Gradle SourceSet 合并优先级（高优先级覆盖低优先级）：

```
BuildType > Flavor > 多 Flavor 组合 > main
```

对于 `chery_mega_e0yfl_8295` Flavor：
- `src/chery_mega_e0yfl_8295/java/` 中的类会覆盖 `src/main/java/` 中的同名类。
- 这是 Android Gradle Plugin 的默认行为，无需额外配置。

### 验证代码

```java
// 测试类
public class SourceSetTest {
    public static void main(String[] args) {
        HelloProvider provider = new HelloProvider();
        System.out.println(provider.sayHello());
    }
}
```

预期输出：
- `./gradlew assembleDebug` → `Hello from main`
- `./gradlew assembleChery_mega_e0yfl_8295Debug` → `Hello from E0YFL`

---

## 常见错误分析

### 错误 A：混淆 `src/chery/` 和 `src/chery_mega_e0yfl_8295/`

**现象**：在错误的 SourceSet 目录下创建覆盖类，导致合并不生效。

**纠正**：Flavor 的 SourceSet 目录名必须与 `productFlavors { chery_mega_e0yfl_8295 { ... } }` 中的名称完全一致，包括大小写。

### 错误 B：以为 SourceSet 合并是运行时行为

**现象**：认为可以在运行时动态切换 main 和 Flavor 的实现。

**纠正**：SourceSet 合并是**编译期**行为。Gradle 在编译前就把所有源码合并到一个目录中，同名类按优先级覆盖。运行时只有一个类存在。

### 错误 C：在 Flavor 中修改方法签名

**现象**：Flavor 中的覆盖类修改了方法的参数或返回值类型。

**纠正**：覆盖类必须与原始类的方法签名完全兼容，否则会导致编译错误（如果原始类还在）或运行时 `NoSuchMethodError`（如果原始类被完全替换）。
