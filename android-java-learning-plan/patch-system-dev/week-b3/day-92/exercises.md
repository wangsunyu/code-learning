# day-92 作业：配置驱动架构

## 必做题

### 1. 在项目中找到 properties 文件（定位）

在 `aiuiassistant2.0` 项目中：

1. 找到 `assets/subsystem/` 目录（或 `assets/common/`）。
2. 列出至少 3 个 `.properties` 文件，并说明每个文件控制哪个业务模块。
3. 打开其中一个文件，找出 3 个配置项，说明它们的作用。

**验收标准**：
- [ ] 提供文件的完整路径（相对于模块根目录）。
- [ ] 至少列出 3 个配置项的 key 和作用说明。
- [ ] 说明该文件是属于通用配置（common）还是车厂专属配置（subsystem）。

### 2. 追踪 ConfigManager 初始化流程（分析）

在源码中：

1. 找到 `ConfigManager` 类（或项目中的配置管理器类）。
2. 找到 `init()` 方法，画出方法调用链：谁调用了 `ConfigManager.init()`？是在 App 启动的哪一步？
3. 找到一处业务代码调用 `ConfigManager.getXxx()` 读取配置的地方，说明该配置影响了什么业务决策。

**验收标准**：
- [ ] 提供 `ConfigManager` 的完整包名和文件路径。
- [ ] 用文字描述初始化调用链（至少 3 个节点，如 `AutoFlyApp.onCreate` → `SDKLoader.init` → `ConfigManager.init`）。
- [ ] 提供一处业务代码读取配置的代码片段，并说明配置值如何影响行为。

### 3. 修改配置并验证（实践）

在 `aiuiassistant2.0` 项目中（或 day-92 的 Demo 项目中）：

1. 找到一个控制功能开关的布尔配置（如 `feature.xxx=true`）。
2. 将其改为 `false`，重新编译运行。
3. 观察该功能是否被禁用（可以通过日志、UI 表现或代码断点验证）。

**验收标准**：
- [ ] 提供修改前后的配置值对比。
- [ ] 提供验证该功能被禁用/启用的方法（日志截图、UI 截图、断点说明均可）。
- [ ] 说明如果要在另一个车厂（如吉利）中保持该功能开启，应该如何配置。

## 选做题

### 4. 实现配置自检工具（进阶）

编写一个工具类 `ConfigValidator`，在 `ConfigManager` 加载完配置后执行：

1. 定义一个必需配置清单（如 `handler.navigation`、`wakeup.threshold`）。
2. 遍历清单，检查每个 key 是否存在于 `ConfigManager` 中。
3. 对于值为类名（如 `handler.*`）的配置，尝试 `Class.forName()` 验证类是否存在。
4. 如果有缺失或错误的配置，输出错误日志并抛出异常（或记录到日志文件）。

**验收标准**：
- [ ] 提供 `ConfigValidator` 的完整代码。
- [ ] 模拟一个缺失配置和一个错误类名，验证工具能正确检测并报错。
- [ ] 说明该工具应该放在项目的哪个模块中（sysDomain / sysPlatform / sysAdapter）。
