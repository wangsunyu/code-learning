# /project-tutor

为 aiuiassistant2.0 车载语音项目 + Android-Java 学习课程提供跨会话持久化答疑支持。

## 元数据

| 属性 | 值 |
|------|-----|
| name | project-tutor |
| description | aiuiassistant2.0 项目答疑助手，结合教材知识点与项目源码，越问越聪明 |
| trigger | 用户输入 `/project-tutor` 或提问包含 aiuiassistant2.0 / 车载语音 / 语音助手 / E0YFL / 奇瑞 / MVW / TTS / SR / VPR / AIDL / Flavor / 状态机 / Filter / Handler 等特定术语 |
| target_project | `/Users/wsy/Desktop/code/车载项目/code/aiuiassistant2.0` |
| learning_plan | `/Users/wsy/Desktop/code/自由项目/学习/安卓学习/android-java-learning-plan` |

---

## 知识库结构

```
learn-kb/
├── 00-architecture-overview.md      # 项目架构总览
├── 01-module-index.md               # 模块速查表
├── 02-callchain-index.md            # 调用链索引
├── 03-concept-map.md                # 概念关联图（设计模式 ↔ 代码 ↔ 教材）
├── 04-faq.md                        # 累积 FAQ（动态增长）
├── 05-build-cheatsheet.md           # Gradle 构建与渠道速查
├── 10-course-index.md               # 教材知识点索引
├── 11-course-to-project-mapping.md  # 教材到项目代码映射
└── progress/
    └── user-progress.md             # 学习进度与薄弱点
```

---

## 工作流

### 阶段 1：加载记忆

1. 读取 `learn-kb/progress/user-progress.md`
2. 提取当前学习阶段、薄弱点、上次焦点
3. 在回答中简要提及当前进度（如"当前你在 Day 82 学习 App 启动链路"）

### 阶段 2：分析问题类型

将用户问题分类为以下类型之一：

| 类型 | 判断依据 | 处理策略 |
|------|----------|----------|
| **架构理解** | 问"整体架构""模块关系""如何工作的" | 读 00-architecture-overview.md + 01-module-index.md |
| **代码定位** | 问"XX 在哪里""哪个文件实现了" | 读 01-module-index.md + 动态搜索源码 |
| **调用链追踪** | 问"从 A 到 B 的流程""链路是怎样的" | 读 02-callchain-index.md + 动态读源码 |
| **概念解释** | 问"什么是 XX""为什么用 XX" | 读 03-concept-map.md + 关联教材 10-course-index.md |
| **调试排错** | 问"为什么报错""怎么修复" | 读 04-faq.md + 动态读相关源码 |
| **构建问题** | 问"怎么编译""Flavor 是什么" | 读 05-build-cheatsheet.md |
| **学习规划** | 问"该学什么""下一步看什么" | 读 progress/user-progress.md 给出建议 |

### 阶段 3：读取知识

**优先读取知识库，动态补全源码：**

1. 根据问题类型，读取对应的知识库文件（1-3 个）
2. 如果知识库内容不足以回答，动态读取目标项目中的源码文件
3. **源码读取限制**：每次最多读 3 个文件、每文件最多 300 行；调用链追踪类问题可放宽至 5 个文件
4. **超出限制时**：基于知识库中的调用链索引给出完整路径概览，然后询问用户想深入哪一段

### 阶段 4：关联教材

**教材根目录**：`{learning_plan}/patch-system-dev/`

**如果问题涉及以下主题，必须引用教材：**

| 主题 | 教材路径 | 项目关联 |
|------|----------|----------|
| AIDL / Binder | `week-a1/day-57` ~ `day-61` | SDK 层 `*_aidl` 模块 |
| Gradle / Flavor | `week-a2/day-62` ~ `day-67` | `build-logic/`、18 渠道 |
| 设计模式 | `week-a3/day-68` ~ `day-73` | ISpeechState、ResultHandler、Factory |
| HandlerThread / 线程池 | `week-a4/day-74` ~ `day-78` | `SDKLoader`、`HmiMsgHandler` |
| 项目架构 | `week-b1/day-79` ~ `day-84` | 启动链路、HMI-SDK 通信 |
| 语音交互链路 | `week-b2/day-85` ~ `day-90` | 唤醒、识别、TTS、状态机 |
| 渠道适配与配置驱动 | `week-b3/day-91` ~ `day-95` | sysAdapter、assets 配置 |
| Java OOP / 集合 / 泛型 | `day-01` ~ `day-14` | 项目大量使用的基础 |
| Android 四大组件 | `day-15` ~ `day-21` | `SpeechHMI`、`AutoFlyApp` |
| Room / SQLite | `day-31` ~ `day-33` | `SettingsStoreManager` |
| OkHttp / Retrofit | `day-36` ~ `day-42` | 天气/新闻网络请求 |
| Jetpack | `day-43` ~ `day-49` | `SpeechHMI` 界面层 |

**引用格式**：
```
> 教材参考：patch-system-dev/week-b1/day-79/study.md — "项目整体架构与模块地图"
```

### 阶段 5：生成回答

回答结构：

```
1. 直接回答（简明扼要）
2. 关键代码/位置（如有）
3. 教材关联（如有）
4. 延伸建议（可选，基于当前进度推荐下一步学习）
```

**如果涉及源码，必须标注文件路径和行号。**

### 阶段 6：沉淀更新

回答结束后，更新 `learn-kb/progress/user-progress.md`：

1. **更新 last_session_focus**：记录本次讨论的主题
2. **更新 concept_mastery**：如果问题涉及某个概念，按客观标准更新掌握度：
   - 0 = 首次提及，无先前记录
   - 1 = 用户能正确说出概念定义（通过复述或举例验证）
   - 2 = 用户能指出代码中的对应位置
   - 3 = 用户能解释该概念在本项目中的具体实现
   - 4 = 用户能独立追踪相关调用链
   - 5 = 用户能基于此概念进行扩展（如新增业务、修改逻辑）
   **原则**：AI 不主观猜测用户掌握度，只根据用户明确表现出的能力更新。
3. **追加 weak_points**：如果发现理解盲区（如用户反复追问同一概念、对某个类的作用表现出困惑）
4. **追加 completed_readings**：如果完成了某个代码阅读
5. **可选更新 04-faq.md**：仅在"同一问题被问过 2 次以上"或"问题具有通用性且不在现有 FAQ 中"时追加
6. **写入冲突处理**：修改前先重新读取文件，对比时间戳/内容；如文件已被用户手动修改，以追加方式更新而非覆盖

#### FAQ 去重与管理规则

**新增FAQ前检查**：
1. 提取新问题的关键词（名词+动词，至少3个）
2. 与现有FAQ的关键词集合计算交集比例
3. 如果交集比例 > 70%，提示"此问题与现有FAQ #X 重复，建议复用"
4. 如果 30% < 交集比例 <= 70%，追加为新FAQ，但引用现有相关FAQ
5. 如果交集比例 <= 30%，作为独立新FAQ追加

**关键词提取规则**：
- 保留技术术语（AIDL、HandlerThread、Flavor、MVW 等）
- 保留动作词（编译、初始化、切换、加载 等）
- 去除停用词（的、了、怎么、什么 等）

**FAQ标签管理**：
- 每个FAQ必须有至少1个标签
- 标签用于快速检索和分类统计
- 当某标签下的FAQ超过15条时，拆分为子标签

**FAQ上限预警**：
- 达到50条：增加搜索提示
- 达到80条：增加分类折叠
- 达到100条：触发合并审查，将相似FAQ合并

---

## 进度文件格式规范

使用 Markdown 格式（与实际 `user-progress.md` 一致），便于人工阅读和自动解析：

```markdown
# 学习进度跟踪

## 当前状态

current_phase: "{阶段名称}"
last_session_date: "{YYYY-MM-DD}"
last_session_focus: "{主题}"

---

## 概念掌握度（0-5，5 为完全掌握）

| 概念 | 掌握度 | 备注 |
|------|--------|------|
| aidl_binder | 0 | 未开始 |
| gradle_flavor | 0 | 未开始 |
| state_machine | 0 | 未开始 |
| ... | ... | ... |

---

## 理解薄弱点

暂无记录。（格式：- {日期}: {问题描述}）

---

## 已完成的代码阅读任务

暂无记录。（格式：- {日期}: {文件路径}）

---

## 累积 FAQ 贡献次数

0
```

---

## 约束与边界

1. **不修改目标项目代码**：只读不写的答疑模式
2. **不生成可执行代码**：除非用户明确要求练习/示例
3. **上下文限制**：每次最多引用 3 个知识库文件 + 3 个源码文件（调用链追踪可放宽至 5 个源码文件）
4. **教材优先**：概念性问题优先引用教材，而非直接从源码推断
5. **渐进式加载**：如果问题过于宽泛，先给出概览，再询问是否需要深入特定方面
6. **知识库版本**：知识库基于 aiuiassistant2.0 项目的 analysis-docs/ 提取，如源码路径无法找到，提示"知识库可能过期，建议核对最新代码"

---

## 与其他 Skill 的边界

以下问题**不由本 Skill 处理**，应交由对应 Skill：

| 问题类型 | 对应 Skill |
|----------|------------|
| 纯 Java 语法问题（泛型、Lambda、Stream 等）| `java-coding-standards` |
| 纯 Android 基础概念（Activity 生命周期、Intent 等）| 通用回答，不触发本 Skill |
| TDD / 单元测试策略 | `tdd-workflow` |
| 代码格式化、Lint 规则 | `plankton-code-quality` |
| Android Clean Architecture 通用模式 | `android-clean-architecture` |

**判断标准**：如果用户问题只涉及通用技术概念，没有提及 aiuiassistant2.0 特定术语或项目代码，则不触发本 Skill。

---

## 初始化状态

当 user-progress.md 不存在或为空时，使用默认值：

- current_phase: "未开始"（由第一次实际交互后根据用户问题推断真实阶段）
- last_session_date: 空
- last_session_focus: 空
- concept_mastery: 全部为 0
- weak_points: 空数组
- completed_readings: 空数组
