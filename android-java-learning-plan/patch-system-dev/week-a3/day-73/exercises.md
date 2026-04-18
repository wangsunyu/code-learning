# day-73 周末项目练习：简易语音助手状态机

本项目练习与 `study.md` 中的项目说明一致，此处提供明确的任务分解和验收标准。

## 任务分解

### 任务 1：搭建项目骨架（必做）

按照 `study.md` 中的项目结构，创建所有包和空类文件。确保目录结构正确。

### 任务 2：实现状态机（必做）

1. 实现 `SpeechState` 接口和 4 个状态类（`IdleState`、`RecordingState`、`ProcessingState`、`ErrorState`）。
2. 实现 `SpeechContext`，管理当前状态，对外暴露 `start()`、`stop(String text)`、`error(String msg)` 方法。
3. 在 `Main.java` 中测试状态流转：`start` → `stop` → `complete` → 回到 `IDLE`。

### 任务 3：实现 Filter + Handler 链（必做）

1. 实现 `RecognizeFilter` 接口，包含 `boolean match(String text)` 方法。
2. 实现 3 个 Filter：`NavigationFilter`（匹配"导航"）、`MusicFilter`（匹配"播放"）、`WeatherFilter`（匹配"天气"）。
3. 实现 `ResultHandler` 抽象类（模板方法模式）。
4. 实现 3 个 Handler，分别处理导航、音乐、天气。
5. 实现 `FilterFactory` 和 `HandlerFactory`，从 `properties` 文件加载配置，通过反射创建实例。

### 任务 4：实现门面 + 策略（必做）

1. 实现 `VoiceFacade`，封装 Filter 匹配、Handler 处理、Strategy 展示的调用流程。
2. 实现 `DisplayStrategy` 接口和两个策略类。
3. 实现 `StrategyFactory`，从配置加载策略。
4. 在 `VoiceFacade` 中支持运行时切换策略。

### 任务 5：实现命令行交互（必做）

1. 实现 `CommandParser`，解析用户输入的命令。
2. 在 `Main.java` 中实现交互循环：读取命令 → 执行 → 输出结果 → 等待下一条命令。
3. 支持命令：`start`、`stop <文本>`、`mode <dialog|out>`、`quit`。

### 任务 6：验证扩展性（必做）

1. 新增 `NewsFilter`：匹配"新闻"。
2. 新增 `NewsHandler`：打印 `"[News] 查询新闻: " + text`。`
3. 修改 `filters.properties` 和 `handlers.properties`，添加 news 配置。
4. **不修改任何工厂代码**，运行程序，输入 `stop 今天有什么新闻`，验证是否能正确匹配和处理。

---

## 验收标准

### 基础功能

- [ ] 编译通过，无错误。
- [ ] `start` 命令使状态从 `IDLE` → `RECORDING`。
- [ ] `stop 导航到xxx` 使状态从 `RECORDING` → `PROCESSING` → `IDLE`，并输出导航处理结果。
- [ ] `stop 播放xxx` 正确匹配音乐业务。
- [ ] `stop 今天天气` 正确匹配天气业务。
- [ ] `mode out` 后，结果以 `OutMode` 形式展示。
- [ ] `mode dialog` 后，结果以 `DialogMode` 形式展示。
- [ ] `quit` 正常退出程序。

### 扩展性验证

- [ ] 新增 `NewsFilter` + `NewsHandler` + 配置后，不修改工厂代码即可工作。
- [ ] 输入 `stop 今天有什么新闻`，输出包含 `[News] 查询新闻: ...`。

### 设计模式检查

- [ ] 代码中明确使用了状态模式（接口 + 实现类）。
- [ ] 代码中明确使用了模板方法模式（抽象类 + final 模板方法）。
- [ ] 代码中明确使用了工厂 + 反射（properties + Class.forName）。
- [ ] 代码中明确使用了门面模式（封装多子系统调用）。
- [ ] 代码中明确使用了策略模式（运行时切换展示方式）。
