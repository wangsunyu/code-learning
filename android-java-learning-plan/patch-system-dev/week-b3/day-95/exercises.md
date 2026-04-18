# day-95 周末项目：在真实项目中新增一个 Mock 业务

## 项目目标

在 `aiuiassistant2.0` 的 `speechbusiness` 模块中，完整新增一个 `demo` 业务，从创建文件到编译验证，全流程实操。

## 任务分解

### 任务 1：创建配置文件（必做）

1. 在 `speechbusiness/src/main/assets/subsystem/` 下创建 `demo.properties`。
2. 文件内容至少包含：
   - `handler.demo=...DemoHandler`
   - `feature.demo_enabled=true`
   - 至少 1 个自定义业务参数

**验收标准**：
- [ ] 文件路径正确，能被 `AssetManager.list()` 扫描到。
- [ ] 配置项语法正确，无中文乱码（properties 文件建议用 UTF-8）。

### 任务 2：创建 DemoFilter（必做）

1. 在 `speechbusiness/src/main/java/.../filter/` 下创建 `DemoFilter.java`。
2. 实现 `RecognizeFilter` 接口（或项目中的 Filter 接口）。
3. 匹配逻辑：匹配包含 "demo"、"示例"、"测试" 的指令。
4. 添加日志，输出匹配结果。

**验收标准**：
- [ ] 类能编译通过，无语法错误。
- [ ] 日志输出正确，能看到 `DemoFilter` 的匹配过程。

### 任务 3：创建 DemoHandler（必做）

1. 在 `speechbusiness/src/main/java/.../handler/` 下创建 `DemoHandler.java`。
2. 继承 `ResultHandler`（或项目中的 Handler 基类）。
3. 实现所有抽象方法，在 `onHandleFilterResultLegal()` 中：
   - 构造回复文本
   - 将 `tts_text`、`display_text`、`biz_type` 写入 `HandleBlackboard`
4. 添加日志，输出处理过程。

**验收标准**：
- [ ] 类能编译通过，无语法错误。
- [ ] 模板方法调用顺序正确（onInit → onFilterResult → onHandleFilterResultLegal → onFinally）。

### 任务 4：注册到配置和工厂（必做）

1. 在 `speech.properties`（或对应 Flavor 的配置文件）中添加：
   ```properties
   handler.demo=com.iflytek.aiui.assistant.speech.handler.DemoHandler
   ```
2. 如果 Filter 需要代码注册，修改 `FilterChain`（或对应类），添加 `new DemoFilter()`。

**验收标准**：
- [ ] 配置文件中存在 `handler.demo` 配置项。
- [ ] Filter 被正确加入匹配链（代码注册或配置注册）。

### 任务 5：编译验证（必做）

1. 执行 `./gradlew :speechbusiness:assembleDebug`，确保编译通过。
2. 执行 `./gradlew assembleChery_mega_e0yfl_8295Debug`，确保完整 APK 编译通过。

**验收标准**：
- [ ] 编译命令执行成功，`BUILD SUCCESSFUL`。
- [ ] 无与 `DemoFilter`、`DemoHandler` 相关的编译错误。

### 任务 6：运行验证（必做）

1. 安装 APK 到设备/模拟器。
2. 触发语音指令（说唤醒词 + "来个 demo"）。
3. 观察 Logcat，确认：
   - `DemoFilter.onFilter()` 被调用且返回 `true`
   - `DemoHandler` 的各方法被顺序调用
   - TTS 播报内容与预期一致

**验收标准**：
- [ ] Logcat 中能看到 `DemoFilter` 和 `DemoHandler` 的日志。
- [ ] 语音助手能正确响应测试指令。
- [ ] 提供 Logcat 截图或文字记录。

## 选做题

### 任务 7：新增一个"笑话"业务（进阶）

在 Demo 业务的基础上，再新增一个 "joke" 业务：

1. 创建 `JokeFilter` 和 `JokeHandler`（参考 day-93 的设计）。
2. 在配置中注册。
3. 验证：说"讲个笑话"，语音助手返回一条笑话。

**验收标准**：
- [ ] `JokeFilter` 和 `JokeHandler` 编译通过。
- [ ] 语音指令"讲个笑话"能触发 JokeHandler。
- [ ] 提供 Logcat 记录。

### 任务 8：编写新增业务操作手册（进阶）

根据今日实操经验，编写一份《在 aiuiassistant2.0 中新增业务的标准操作流程》（SOP），包含：

1. 文件创建清单（哪些文件、放在哪个目录）
2. 配置修改清单（哪些 key、写在哪个文件）
3. 编译验证步骤
4. 运行时验证步骤
5. 常见错误排查表

**验收标准**：
- [ ] 操作手册结构清晰，步骤可执行。
- [ ] 包含至少 3 个常见错误的排查方法。
- [ ] 手册字数不少于 500 字。
