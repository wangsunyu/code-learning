# day-89 作业：AIDL 三层模式对照源码

## 必做题

### 1. 在项目中定位 AIDL 三层文件（定位题）

在 `aiuiassistant2.0` 项目中找到以下文件，记录完整路径：

1. 任意一个 AIDL 接口定义文件（如 `ITtsService.aidl` 或类似文件）。
2. 该 AIDL 对应的 Stub 基础实现类（如 `TtsServiceStub` 或类似文件）。
3. 该 AIDL 对应的业务实现类（如 `TtsServiceImpl` 或类似文件）。
4. 这三个模块的 `build.gradle` 文件。
5. 生成的 Java 代码文件（在 `build/generated/aidl_source_output_dir/` 下）。

对每个文件，回答：
- AIDL 文件中定义了几个方法？几个回调接口？
- Stub 基础实现类中实现了哪些通用逻辑（如回调管理、线程切换）？
- 业务实现类中调用了哪些外部 SDK 或库？

**验收标准**：
- [ ] 5 个文件/目录全部找到，路径正确。
- [ ] 回答 3 个问题，每个不少于 20 字。

---

### 2. 绘制 AIDL 三层模式的模块依赖图（设计题）

使用任意工具（draw.io、PlantUML、纸笔拍照）绘制以下依赖图：

**要求**：
1. 画出 `lib_tts_aidl` / `lib_tts_base` / `lib_tts` 三个模块。
2. 画出 Client 模块（如 `speechbusiness`）。
3. 用箭头标注依赖方向（如 `lib_tts_base` → `lib_tts_aidl`）。
4. 在每个模块框内列出该模块包含的核心文件（至少 2 个）。
5. 用文字说明：如果修改 `lib_tts_aidl` 中的 AIDL 接口，哪些模块需要重新编译？

**验收标准**：
- [ ] 图中包含 4 个模块（3 层 + Client）。
- [ ] 依赖方向正确，没有反向依赖。
- [ ] 文字说明准确，包含重新编译的模块列表。

---

### 3. 分析 "Client 只依赖 aidl 层" 的好处（分析题）

结合 aiuiassistant2.0 的实际代码，回答以下问题：

1. 为什么 Client 模块（如 `speechbusiness`）不应该直接依赖 `lib_tts`（实现层）？列举至少 2 个原因。
2. 如果 Client 直接依赖了 `lib_tts`，当 `lib_tts` 内部修改（如升级 TTS SDK 版本）时，会对 Client 产生什么影响？
3. 在项目中搜索 `build.gradle`，验证 `speechbusiness` 模块是否真的只依赖了 aidl 层（或接口层），没有依赖实现层。

**验收标准**：
- [ ] 每个问题回答不少于 50 字。
- [ ] 第 3 题需要提供 `build.gradle` 中的依赖声明截图或文字摘录。

---

## 选做题

### 4. 对比 TTS 和 Speech 的 AIDL 三层结构（进阶）

在 `aiuiassistant2.0` 项目中：

1. 找到 TTS 相关的 AIDL 三层文件（`lib_tts_aidl` / `lib_tts_base` / `lib_tts`）。
2. 找到 Speech（语音识别）相关的 AIDL 三层文件（可能是 `lib_speech_aidl` / `lib_speech_base` / `lib_speech`）。
3. 对比两者的结构差异：
   - 接口定义层：各定义了几个方法？
   - 基础实现层：各实现了哪些通用逻辑？
   - 业务实现层：各依赖了哪些外部 SDK？
4. 分析：为什么 TTS 和 Speech 要分成独立的三层，而不是共用一套？

**验收标准**：
- [ ] 列出 TTS 和 Speech 各层的核心文件。
- [ ] 对比表格至少包含 3 个维度（方法数、通用逻辑、外部 SDK）。
- [ ] 分析不少于 100 字。
