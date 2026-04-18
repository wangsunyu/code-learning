# day-93 作业：新增业务的完整流程

## 必做题

### 1. 在项目中找到 Filter/Handler 模板（定位）

在 `aiuiassistant2.0` 项目中：

1. 找到 `RecognizeFilter` 接口（或项目中的 Filter 接口），提供完整路径。
2. 找到 `ResultHandler` 抽象类（或项目中的 Handler 基类），提供完整路径。
3. 找到 2 个已有的 Handler 实现类（如 `NavigationHandler`、`MusicHandler`），对比它们的代码，列出共同点和差异点。

**验收标准**：
- [ ] 提供 Filter 接口和 Handler 基类的完整包名和文件路径。
- [ ] 列出 Handler 基类中 `final` 模板方法和 `abstract` 方法的名称。
- [ ] 对比 2 个 Handler 实现类，列出至少 2 个共同点和 2 个差异点。

### 2. 设计一个 Mock 业务（设计 + 编码）

设计一个"新闻"业务，要求：

1. **NewsFilter**：匹配包含"新闻"、"头条"、"资讯"的指令。
2. **NewsHandler**：继承 `ResultHandler`，实现以下逻辑：
   - `onInit()`：打印日志"初始化新闻查询"。
   - `onFilterResult()`：二次确认指令包含"新闻"相关词。
   - `onHandleFilterResultLegal()`：模拟返回一条新闻标题（可以写死 3 条，随机选择），将结果写入 `HandleBlackboard`。
3. **配置**：在 `speech.properties` 中添加 `handler.news=xxx.xxx.NewsHandler`。

**验收标准**：
- [ ] 提供 `NewsFilter` 和 `NewsHandler` 的完整代码。
- [ ] `NewsFilter` 的匹配逻辑准确，不会误匹配"播放新闻背景音乐"这类指令（提示：需要排除其他业务的强特征词）。
- [ ] `NewsHandler` 正确处理结果并写入 blackboard。
- [ ] 提供配置文件的修改片段。

### 3. 画出新增业务的完整链路图（设计）

画出从"用户说'今天有什么新闻'"到"TTS 播报新闻标题"的完整链路图，包含：

- 语音识别模块
- NLP 模块
- Filter 匹配（列出所有参与匹配的 Filter）
- Handler 处理（列出 NewsHandler 的关键方法调用顺序）
- HandleBlackboard 数据流
- TTS 播报

**验收标准**：
- [ ] 图中至少包含 6 个节点。
- [ ] 标注每个节点的输入和输出。
- [ ] 用箭头标出数据流向。

## 选做题

### 4. 实现 Filter 优先级机制（进阶）

在 MockBusinessDemo 中，当前 Filter 匹配是"取第一个匹配"。请改进为"按优先级匹配"：

1. 给每个 Filter 增加 `getPriority()` 方法，返回整数（越小优先级越高）。
2. 在匹配前，先按优先级排序。
3. 如果多个 Filter 都匹配，只执行优先级最高的那个。
4. 设计一个测试用例："播放新闻"同时匹配 `MusicFilter`（播放）和 `NewsFilter`（新闻），验证优先级机制能正确选择。

**验收标准**：
- [ ] 提供改进后的 `FilterFactory` 代码。
- [ ] 提供测试用例和预期输出说明。
- [ ] 说明在真实项目中，这种优先级机制有什么作用（避免业务冲突）。
