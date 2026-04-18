# day-86 作业：语音交互主流程（下）

## 必做题

### 1. 在项目中定位关键源码（定位题）

在 `aiuiassistant2.0` 项目中找到以下类和方法，记录它们的完整路径：

1. `HandleBlackboard` 类（或项目中对应的数据黑板实现）。
2. `SpeechDispatchingState` 类（或语义分发相关的状态类）。
3. `RecognizeFilter` 接口定义。
4. `ResultHandler` 抽象类（模板方法）。
5. 任意一个具体的 Filter 实现类（如 `NavigationFilter`）。
6. 任意一个具体的 Handler 实现类（如 `NavigationResultHandler`）。

**验收标准**：
- [ ] 列出 6 个文件/方法的完整包路径。
- [ ] 对每个文件，写出核心方法签名所在行号。
- [ ] 对 `ResultHandler`，标注出哪个方法是 `final` 的模板方法，哪些是 `abstract` 的，哪个是钩子方法。

---

### 2. 新增一个"天气业务"的 Filter + Handler（实践题）

在 day-86 的示例代码基础上，新增天气查询业务：

1. 新建 `filter/WeatherFilter.java`：
   - 当 `HandleBlackboard.getString("domain")` 等于 `"weather"` 时返回 `true`。
2. 新建 `handler/WeatherResultHandler.java`：
   - 继承 `ResultHandler`。
   - `onInit`：打印 `"[WeatherHandler] 初始化天气服务"`。
   - `onFilterResult`：确认 `blackboard` 中包含 `"city"` 字段。
   - `onHandleFilterResultLegal`：打印 `"[WeatherHandler] 查询 XX 天气"`，并将 TTS 文本设为 `"XX 今天晴，25度"`。
   - `onFinally`：打印 `"[WeatherHandler] 天气处理完成"`。
3. 修改 `SpeechProcessingState`：
   - 将 `WeatherFilter` 加入 Filter 列表。
   - 当 `WeatherFilter` 匹配时，创建 `WeatherResultHandler` 并执行。
4. 在 `VoiceFlowPart2.java` 中新增场景：
   - 模拟识别文本为 `"北京天气怎么样"`。
   - 验证 `WeatherFilter` 和 `WeatherResultHandler` 被正确调用。

**验收标准**：
- [ ] 运行新增场景，输出包含 `"[WeatherHandler] 查询 北京 天气"` 和 `"北京 今天晴，25度"`。
- [ ] `WeatherFilter` 和 `WeatherResultHandler` 代码结构正确，符合模板方法模式。
- [ ] 不修改 `ResultHandler.java` 的模板方法骨架。

---

### 3. 分析 HandleBlackboard 的优缺点（分析题）

阅读 `analysis-docs/24-handleblackboard-and-data-flow.md`（或根据项目实际代码），回答以下问题：

1. 为什么 aiuiassistant2.0 选择用**静态 Map** 做跨阶段数据传递，而不是定义一个 `VoiceInteractionData` 类，通过方法参数传递？
2. HandleBlackboard 的 `clear()` 通常在哪个状态类的 `onEnter()` 中被调用？如果忘记调用会有什么后果？
3. 如果未来需求变为"支持两个用户同时语音交互"（如主驾和副驾同时说话），静态 Map 的设计会有什么问题？你会如何改进？

**验收标准**：
- [ ] 每个问题回答不少于 80 字。
- [ ] 第 3 题需要给出具体的改进方案（代码伪代码或文字描述均可）。

---

## 选做题

### 4. 追踪一条真实语音交互的 HandleBlackboard 数据（项目实践）

在 `aiuiassistant2.0` 项目中：

1. 找到 `HandleBlackboard` 的 `putString` 和 `getString` 方法。
2. 在每个方法中添加日志：
   ```java
   Log.d("Blackboard", "putString: key=" + key + ", value=" + value);
   Log.d("Blackboard", "getString: key=" + key + ", value=" + result);
   ```
3. 编译并运行项目，执行一次完整的语音交互（唤醒 → 说指令 → 看结果）。
4. 收集 Logcat 中所有 `"Blackboard"` 标签的日志，整理成表格：

| 阶段 | key | value | 操作（put/get） |
|------|-----|-------|----------------|
| 识别 | recognize_text | 导航去天安门 | put |
| 语义分发 | domain | navigation | put |
| ... | ... | ... | ... |

**验收标准**：
- [ ] 表格包含至少 8 条日志记录。
- [ ] 覆盖识别、语义分发、业务处理、结果展示 4 个阶段。
- [ ] 分析：哪个 key 被 put 的次数最多？哪个 key 被 get 的次数最多？
