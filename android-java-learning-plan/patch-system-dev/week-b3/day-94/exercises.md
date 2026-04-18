# day-94 作业：二次交互与多轮对话

## 必做题

### 1. 在项目中找到 ManualSelectHandler（定位）

在 `aiuiassistant2.0` 项目中：

1. 找到 `ManualSelectHandler` 类（或项目中处理列表选择的 Handler），提供完整路径。
2. 阅读其 `onFilterResult()` 方法，回答：它是如何判断当前是否处于"列表选择上下文"的？
3. 找到它从 `HandleBlackboard` 中读取的 key 名称（如 `select_item_list`、`interaction_mode` 等），列出至少 2 个。

**验收标准**：
- [ ] 提供 `ManualSelectHandler` 的完整包名和文件路径。
- [ ] 用文字说明 `onFilterResult()` 的判断逻辑（不少于 50 字）。
- [ ] 列出至少 2 个从 blackboard 读取的 key 及其作用。

### 2. 画出多轮对话状态转换图（设计）

根据 `25-mvw-wakeup-mechanism.md` 和源码，画出以下场景的状态转换图：

**场景**：用户说"播放周杰伦的歌" → 助手播报列表 → 用户说"第二个" → 助手播报结果。

要求：
- 包含所有涉及的状态（Idle、Listening、Processing、Speaking、Continue）。
- 标注每个状态转换的触发条件（如"识别完成"、"TTS 播报完成"、"用户说选择指令"）。
- 标注 `HandleBlackboard` 中数据的变化（如何时写入 `song_list`，何时清除 `interaction_mode`）。

**验收标准**：
- [ ] 图中包含至少 5 个状态节点。
- [ ] 每个转换箭头标注触发条件。
- [ ] 标注 blackboard 数据的变化时机。

### 3. 实现"取消选择"功能（实践）

在 day-94 的 `MultiTurnDialogDemo` 中（或你自己创建的类似 Demo）：

1. 修改 `ManualSelectFilter`，使其也能匹配"取消"、"退出"、"不选了"等指令。
2. 修改 `ManualSelectHandler`，当检测到"取消"指令时：
   - 将 `interaction_mode` 重置为 `"normal"`。
   - 将 `tts_text` 设置为 `"已取消选择"`。
   - 清除 `song_list`。
3. 验证：在 CONTINUE 状态下输入"取消"，系统能正确退出选择模式并回到 IDLE。

**验收标准**：
- [ ] 提供修改后的 `ManualSelectFilter` 和 `ManualSelectHandler` 代码。
- [ ] 提供测试输出，证明"取消"指令能正确退出选择模式。
- [ ] 说明在真实项目中，这种"取消"功能对用户体验有什么意义。

## 选做题

### 4. 实现信息补全多轮对话（进阶）

设计一个新的多轮对话场景：**导航信息补全**。

```
用户: "导航"
助手: "请问您要去哪里？"
用户: "天安门"
助手: "正在为您规划到天安门的路线"
```

实现要求：

1. 新增 `NavigationIncompleteHandler`：当检测到"导航"指令但没有目的地时，设置 `interaction_mode = "info_completion"`，并提示用户补充信息。
2. 新增 `InfoCompletionFilter`：在 `info_completion` 模式下，匹配任意文本作为补全信息。
3. 新增 `InfoCompletionHandler`：将用户输入作为目的地，执行导航逻辑。
4. 修改状态机：播报提示后进入 `ContinueState`，等待用户补充。

**验收标准**：
- [ ] 提供新增的 Filter 和 Handler 代码。
- [ ] 提供修改后的状态机逻辑。
- [ ] 提供测试输出，证明"导航 → 天安门"的完整多轮流程。
- [ ] 说明这种"信息补全"模式与"列表选择"模式在实现上的异同。
