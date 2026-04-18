# day-91 作业：渠道差异注入机制

## 必做题

### 1. 在项目中定位 sysAdapter 类（定位）

在 `aiuiassistant2.0` 项目中：

1. 找到 `adapter_chery_e0yfl` 模块（或 `sysadapter` 模块下的 E0YFL 相关代码）。
2. 列出该模块下所有继承 `BaseWakeupFilter` 的类（或实现 `IWakeupFilter` 接口的类）。
3. 找到 `CheryE0yflWakeupFilter`（或类似名称的类），阅读其代码，回答：
   - 它重写了父类的哪些方法？
   - 与通用实现相比，差异点是什么？（至少列出 2 个）

**验收标准**：
- [ ] 提供类的完整包名和文件路径。
- [ ] 列出至少 2 个与通用实现的差异点，并说明差异原因（如车厂要求、硬件限制）。
- [ ] 截图或文字记录代码片段。

### 2. 绘制渠道差异分布图（设计）

根据 `33-chery-mega-e0yfl-8295-case-study.md` 和你从源码中找到的信息，绘制一张图：

- 横轴：功能模块（唤醒、识别、语义、TTS、HMI 交互）
- 纵轴：三层架构（sysAdapter / sysPlatform / sysDomain）
- 内容：在每个格子里填入对应的类名或文件名

示例：

| 功能/层级 | sysDomain (main) | sysPlatform (8295) | sysAdapter (E0YFL) |
|-----------|------------------|-------------------|-------------------|
| 唤醒 | BaseWakeupFilter | AudioHalWrapper8295 | CheryE0yflWakeupFilter |
| ... | ... | ... | ... |

**验收标准**：
- [ ] 至少覆盖 3 个功能模块。
- [ ] 每个格子填入真实项目中存在的类名（允许使用你找到的最接近的类名）。
- [ ] 对每一行的差异点写一句话说明。

### 3. SourceSet 合并验证（实践）

在 `aiuiassistant2.0` 项目中（或你自己创建的一个最小 Demo）：

1. 在 `src/main/java/` 下创建一个类 `HelloProvider.java`：
   ```java
   public class HelloProvider {
       public String sayHello() { return "Hello from main"; }
   }
   ```
2. 在 `src/chery_mega_e0yfl_8295/java/` 下创建同名类 `HelloProvider.java`：
   ```java
   public class HelloProvider {
       public String sayHello() { return "Hello from E0YFL"; }
   }
   ```
3. 编写一个单元测试或 Activity，调用 `new HelloProvider().sayHello()`。
4. 分别编译 `assembleDebug`（默认 Flavor）和 `assembleChery_mega_e0yfl_8295Debug`，观察输出。

**验收标准**：
- [ ] 默认 Flavor 编译输出 `"Hello from main"`。
- [ ] E0YFL Flavor 编译输出 `"Hello from E0YFL"`。
- [ ] 用文字说明 Gradle SourceSet 合并的优先级规则。

## 选做题

### 4. 新增一个 Mock 车厂适配层（进阶）

假设要新增一个车厂 `mock_auto`，需要：

1. 在项目中新增一个模块 `adapter_mock_auto`（或 SourceSet `src/mock_auto/`）。
2. 创建一个 `MockAutoWakeupFilter`，继承 `BaseWakeupFilter`：
   - 唤醒词改为 `"你好 Mock"`
   - 置信度阈值改为 `0.90f`
3. 修改 `build.gradle`，新增 `mock_auto` ProductFlavor。
4. 编译 `assembleMock_autoDebug`，验证 `HelloProvider` 的行为。

**验收标准**：
- [ ] 新增模块/Flavor 编译通过。
- [ ] `MockAutoWakeupFilter` 的唤醒词和阈值与通用实现不同。
- [ ] 说明新增一个车厂需要修改哪些 Gradle 配置和目录结构。
