# day-95 周末项目答案与评分标准

## 评分标准

| 维度 | 权重 | 说明 |
|------|------|------|
| 功能完整性 | 40% | DemoFilter、DemoHandler、配置、注册、编译、运行验证均完成 |
| 代码规范 | 20% | 命名规范、有注释、无编译警告、符合项目编码规范 |
| 设计合理性 | 20% | Filter 匹配逻辑准确、Handler 处理流程正确、不破坏现有业务 |
| 扩展性 | 20% | 新增业务未修改工厂核心逻辑、仅通过配置和新增类实现 |

| 任务 | 分值 | 评分要点 |
|------|------|----------|
| 1. 配置文件 | 10 分 | 路径正确 (5)、内容完整 (5) |
| 2. DemoFilter | 15 分 | 编译通过 (5)、匹配逻辑正确 (5)、日志完整 (5) |
| 3. DemoHandler | 15 分 | 编译通过 (5)、模板方法实现正确 (5)、blackboard 写入正确 (5) |
| 4. 注册配置和工厂 | 10 分 | 配置正确 (5)、Filter 注册正确 (5) |
| 5. 编译验证 | 15 分 | speechbusiness 编译通过 (8)、完整 APK 编译通过 (7) |
| 6. 运行验证 | 35 分 | Logcat 有 DemoFilter 日志 (10)、有 DemoHandler 日志 (10)、TTS 响应正确 (15) |
| **总分** | **100 分** | 80 分及格，95 分优秀 |

---

## 参考答案

### 文件清单

新增的文件（以 `speechbusiness` 模块为例）：

```
speechbusiness/src/main/assets/subsystem/demo.properties          # 新建
speechbusiness/src/main/java/.../filter/DemoFilter.java           # 新建
speechbusiness/src/main/java/.../handler/DemoHandler.java         # 新建
speechbusiness/src/main/assets/subsystem/chery_mega_e0yfl_8295/speech.properties  # 修改（添加 handler.demo）
speechbusiness/src/main/java/.../filter/FilterChain.java          # 修改（添加 new DemoFilter()，如需要）
```

### 编译命令

```bash
# 编译 speechbusiness 模块
./gradlew :speechbusiness:assembleDebug

# 编译完整 E0YFL Debug APK
./gradlew assembleChery_mega_e0yfl_8295Debug
```

### 运行时验证命令

```bash
# 清除日志
adb logcat -c

# 过滤查看 Demo 相关日志
adb logcat -s DemoFilter DemoHandler

# 同时查看 ConfigManager 加载日志
adb logcat -s ConfigManager DemoFilter DemoHandler
```

### 预期 Logcat 输出

```
D/ConfigManager: 加载配置: subsystem/demo.properties
D/ConfigManager: 加载配置: subsystem/speech.properties

# 用户说唤醒词 + "来个demo"
D/DemoFilter: onFilter: text=来个demo, match=true
D/DemoHandler: onInit: 初始化 Demo 业务处理
D/DemoHandler: onFilterResult: match=true
I/DemoHandler: onHandleFilterResultLegal: 处理 Demo 业务
I/DemoHandler: response: 这是 Demo 业务的响应。您说的是：来个demo
D/DemoHandler: onFinally: Demo 业务处理完成
```

---

## 常见错误分析

### 错误 A：编译时找不到 `RecognizeFilter` 或 `ResultHandler`

**现象**：`DemoFilter.java` 编译报错 `cannot find symbol class RecognizeFilter`。

**原因**：包名 import 错误，或该接口/类不在 `speechbusiness` 模块中。

**纠正**：
1. 在项目中搜索 `interface RecognizeFilter` 或 `abstract class ResultHandler`，确认实际包名。
2. 确保 `DemoFilter` 和 `DemoHandler` 的包路径正确。

### 错误 B：运行时 `ClassNotFoundException`

**现象**：Logcat 中出现 `ClassNotFoundException: com.iflytek.aiui.assistant.speech.handler.DemoHandler`。

**原因**：
1. 配置文件中类名写错。
2. `speechbusiness` 模块没有被正确打包到 APK 中。
3. ProGuard/R8 混淆导致类名被修改。

**纠正**：
1. 核对配置文件中的类名与 Java 文件中的 `package` + `class` 完全一致。
2. 检查 `build.gradle` 中 `speechbusiness` 是否被 `app` 模块依赖。
3. 在 `proguard-rules.pro` 中保留 Demo 类：`-keep class com.iflytek.aiui.assistant.speech.handler.DemoHandler { *; }`。

### 错误 C：Filter 匹配成功但 Handler 没有被调用

**现象**：`DemoFilter.onFilter()` 返回 `true`，但 `DemoHandler` 的日志没有出现。

**原因**：
1. `HandlerFactory.create("demo")` 返回 `null`（配置中 `handler.demo` 缺失或错误）。
2. `FilterChain` 匹配到 DemoFilter 后，没有继续调用 Handler。

**纠正**：
1. 检查 `speech.properties` 中是否有 `handler.demo=...`。
2. 在 `FilterChain` 或调用方代码中打断点，确认匹配后的处理逻辑。

### 错误 D：TTS 没有播报预期内容

**现象**：`DemoHandler` 执行完成，但语音助手没有说话。

**原因**：
1. `board.putString("tts_text", ...)` 的 key 写错（如写成 `ttstext`）。
2. TTS 引擎没有正确读取 blackboard 中的内容。
3. 当前状态机没有进入 `SpeakingState`。

**纠正**：
1. 核对 blackboard 的 key 名称与项目中 TTS 读取的 key 一致。
2. 在 TTS 引擎的代码中搜索 `"tts_text"`，确认读取逻辑。
3. 检查状态转换是否正确（Processing → Speaking）。

---

## 新增业务 SOP（参考答案模板）

### 在 aiuiassistant2.0 中新增业务的标准操作流程

#### 1. 需求确认

- [ ] 确认业务类型：单轮 / 多轮 / 列表选择
- [ ] 确认是否需要车厂差异：是 → 放在 sysAdapter；否 → 放在 sysDomain

#### 2. 文件创建

| 序号 | 文件 | 路径模板 | 说明 |
|------|------|---------|------|
| 1 | Filter | `speechbusiness/src/main/java/.../filter/XxxFilter.java` | 实现 RecognizeFilter 接口 |
| 2 | Handler | `speechbusiness/src/main/java/.../handler/XxxHandler.java` | 继承 ResultHandler 抽象类 |
| 3 | 配置 | `speechbusiness/src/main/assets/subsystem/xxx.properties` | 可选，业务专属配置 |

#### 3. 配置注册

- [ ] 在 `speech.properties` 中添加 `handler.xxx=完整类名`
- [ ] 如果 Filter 是代码注册的，在 `FilterChain.init()` 中添加 `new XxxFilter()`

#### 4. 编译验证

```bash
./gradlew :speechbusiness:assembleDebug
./gradlew assembleChery_mega_e0yfl_8295Debug
```

#### 5. 运行验证

- [ ] 安装 APK
- [ ] 说唤醒词 + 测试指令
- [ ] 观察 Logcat 中 Filter 和 Handler 的日志
- [ ] 确认 TTS 播报内容与预期一致

#### 6. Code Review 检查项

- [ ] Filter 匹配逻辑不会误匹配其他业务
- [ ] Handler 中没有直接操作 UI（通过 blackboard 传递数据）
- [ ] 新增类有适当的日志输出
- [ ] 配置文件中类名与代码一致

#### 7. 常见错误排查

| 现象 | 排查方向 |
|------|---------|
| 编译报错类找不到 | 检查包名、import、模块依赖 |
| 运行时 ClassNotFoundException | 检查配置类名、ProGuard 规则 |
| Filter 匹配不到 | 检查 Filter 是否注册、优先级是否被抢占 |
| Handler 不执行 | 检查 handler.xxx 配置、Factory 创建逻辑 |
| TTS 不播报 | 检查 blackboard key、状态机转换 |
