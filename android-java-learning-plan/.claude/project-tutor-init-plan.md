# /project-tutor Skill 初始化计划

> 目标：为 aiuiassistant2.0 + android-java-learning-plan 建立跨会话持久化的答疑系统。
> 创建时间：2026-04-18
> **所有文件存储位置**：`/Users/wsy/Desktop/code/自由项目/学习/安卓学习/android-java-learning-plan/`

---

## 总体架构

```
用户提问
  |
  v
[Skill 入口] /project-tutor
  |
  +--> [加载记忆] 读取 learn-kb/progress/user-progress.md
  |
  +--> [分析问题] 判断需要哪类知识
  |
  +--> [读取知识库]
  |       +--> 项目代码知识 (learn-kb/00-* ~ 05-*)
  |       +--> 教材知识点索引 (learn-kb/10-course-index.md)
  |
  +--> [动态补全] 如需深入代码，读取 aiuiassistant2.0 具体源码文件
  |
  +--> [关联教材] 找到对应 day-XX 讲义，引用相关内容
  |
  +--> [生成回答]
  |
  +--> [沉淀更新]
          +--> 更新 learn-kb/progress/user-progress.md（进度/盲区/掌握度）
          +--> 可选更新 learn-kb/04-faq.md（新增发现）
```

---

## 检查清单（做好一个核对一个）

### Step 1: 设计 Skill 框架 ✅
- [x] 定义 Skill 元数据（name, description, trigger）
- [x] 定义知识库目录结构（learn-kb/）
- [x] 定义进度文件格式（learn-kb/progress/user-progress.md）
- [x] 定义答疑工作流 5 阶段（加载→定位→读取→回答→沉淀）
- [x] 定义教材关联规则（何时引用、如何引用）

### Step 2: 提取项目核心知识库 ✅
- [x] 00-architecture-overview.md — 架构总览
- [x] 01-module-index.md — 模块速查表
- [x] 02-callchain-index.md — 调用链索引
- [x] 03-concept-map.md — 概念关联图
- [x] 04-faq.md — 初始 FAQ
- [x] 05-build-cheatsheet.md — Gradle 构建与渠道速查

### Step 3: 建立教材知识点索引 ✅
- [x] 10-course-index.md — 主题到教材章节的映射表
- [x] 11-course-to-project-mapping.md — 教材概念到项目代码的对照

### Step 4: 初始化进度文件 ✅
- [x] learn-kb/progress/user-progress.md — 学习进度 + 薄弱点 + 上次焦点

### Step 5: 编写并部署 Skill 文件 ✅
- [x] 编写 .claude/skills/project-tutor.md
- [x] 包含完整的知识库加载逻辑
- [x] 包含教材引用规则
- [x] 包含进度文件读写指令

### Step 6: 审查修复 ✅（2026-04-18）
- [x] 多代理并行审查（完整性、可执行性、遗漏补充）
- [x] 修复 CRITICAL 问题：ISpeechState 状态数量统一为 7 个实现类 + 3 个教材扩展中间状态
- [x] 修复 CRITICAL 问题：Skill 触发条件收窄，去掉宽泛的"Android 系统级开发"
- [x] 修复 HIGH 问题：SDKLoader 描述修正为 HandlerThread（非 new Thread）
- [x] 修复 HIGH 问题：补充链路 2 缺失的 3 个中间状态
- [x] 修复 HIGH 问题：补充观察者模式、代理模式到概念图
- [x] 修复 HIGH 问题：FAQ 补充 VPR/OTA/多模态唤醒/Gradle Convention
- [x] 修复 HIGH 问题：放宽源码读取限制（3 文件/300 行，调用链追踪可至 5 文件）
- [x] 修复 HIGH 问题：掌握度评分改为客观标准（0-5 有明确判定依据）
- [x] 修复 HIGH 问题：Skill 教材关联规则补充遗漏主题（Room、OkHttp、Jetpack 等）
- [x] 修复 MEDIUM 问题：统一配置驱动路径为 `SpeechHMI/src/main/assets/subsystem/`
- [x] 修复 MEDIUM 问题：统一 01-module-index.md 层级划分（业务库 1 + 工具库 4）
- [x] 修复 MEDIUM 问题：修正 repos:peta 注释
- [x] 修复 MEDIUM 问题：统一 Skill 上下文限制为 3 知识库 + 3 源码
- [x] 修复 MEDIUM 问题：统一进度文件格式为 Markdown 表格（与实际文件一致）
- [x] 修复 MEDIUM 问题：补充 05-build-cheatsheet.md（Git 提交规范、日志规范、Lint 规则、gradle.properties 开关）
- [x] 修复 LOW 问题：默认学习阶段改为"未开始"
- [x] 修复 LOW 问题：增加与其他 Skill 的边界说明
- [x] 修复 LOW 问题：增加知识库版本过期提示机制
- [x] 修正 00-architecture-overview.md 锚点链接
- [x] 修正 11-course-to-project-mapping.md 状态数量（6→7）
- [x] 补充 progress/user-progress.md 概念列表（+7 个新概念）

### Step 7: 验证闭环 ✅（2026-04-18，多代理并行测试）
- [x] 提一个测试问题，验证能否加载知识库并回答 — **知识库回答质量测试：6/6 PASS (100%)**
  - 架构理解、代码定位、调用链追踪、概念解释、调试排错、构建问题全部通过
- [x] 验证回答后进度文件是否正确更新 — **教材关联测试：6/6 PASS (100%)**
  - 补丁包教材关联、设计模式关联、原教程关联、路径准确性、代码映射、Week B 绑定全部通过
- [x] 关闭会话后重新打开，验证记忆是否持久 — **进度持久化与进化测试：7/7 PASS (100%)**
  - 进度文件格式、第一次交互更新、重复提问薄弱点、FAQ 动态增长、Skill 沉淀规则、跨会话持久化、进化能力全部通过

**测试发现的小问题（已修复）**：
- Skill 文档描述概念数量为 19，实际 18，已修正描述

**持续进化机制验证**：
- FAQ 初始 15 条（> 最低 12 条要求）✅
- weak_points 支持追加累积 ✅
- completed_readings 支持代码阅读记录 ✅
- 长期可基于薄弱点主动推荐学习内容 ✅
- 写入冲突处理机制（先读后写、追加非覆盖）✅

---

## 目录结构（最终归档版）

```
android-java-learning-plan/
├── .claude/
│   ├── project-tutor-init-plan.md      # 本计划文件（全步骤已完成）
│   └── skills/
│       └── project-tutor.md            # Skill 定义（v1.0 已部署）
├── learn-kb/                           # 知识库（v1.0 生产可用）
│   ├── 00-architecture-overview.md     # 98行  架构总览
│   ├── 01-module-index.md              # 153行 模块速查
│   ├── 02-callchain-index.md           # 247行 调用链索引+HMI消息列表
│   ├── 02b-sequence-diagrams.md        # 83行  3个UML时序图
│   ├── 03-concept-map.md               # 176行 11种设计模式+配置驱动运行时
│   ├── 04-faq.md                       # 155行 15条FAQ（已标签化）
│   ├── 05-build-cheatsheet.md          # 257行 构建命令+排错+日志
│   ├── 06-aidl-deep-dive.md            # 280行 AIDL技术细节
│   ├── 10-course-index.md              # 136行 教材索引
│   ├── 11-course-to-project-mapping.md # 124行 教材到代码映射
│   ├── archive/                        # 归档目录
│   │   ├── README.md                   # 归档索引
│   │   └── test-reports/               # 测试报告归档
│   │       ├── TEST_REPORT_300_ROUNDS.md
│   │       └── TEST_REPORT_1000_ROUNDS.md
│   └── progress/
│       └── user-progress.md            # 进度跟踪（持续更新）
└── [原有课程目录 day-01 ~ patch-system-dev/]
```

---

## 归档记录

### Step 8: 本地归档 ✅（2026-04-18）
- [x] 创建归档目录 `learn-kb/archive/`
- [x] 归档测试报告（300轮 + 1000轮）到 `archive/test-reports/`
- [x] 创建归档索引 `archive/README.md`
- [x] 更新计划文件目录结构
- [x] 所有任务标记完成

### 最终状态
- **知识库版本**：v1.0（生产可用）
- **综合评分**：8.5/10
- **完全回答率**：87.6%（1000轮测试）
- **知识库文件数**：12个核心文件 + 2个测试报告 + 1个归档索引 = 15个文件
- **知识库总行数**：2014行
- **FAQ数量**：15条（7个标签分类）
- **Skill状态**：已部署到 `.claude/skills/project-tutor.md`

---

## 进度文件格式（user-progress.md）

```yaml
# 学习进度跟踪
# 更新时间：由 Skill 自动维护

current_phase: "Day 79 项目架构精读"    # 当前学习阶段
last_session_date: ""                    # 上次会话日期
last_session_focus: ""                   # 上次会话焦点主题

# 概念掌握度（0-5，5为完全掌握）
concept_mastery:
  aidl_binder: 0
  gradle_flavor: 0
  state_machine: 0
  filter_handler: 0
  handlerthread: 0
  threadpool: 0
  aidl_3layer: 0
  hmi_sdk_bridge: 0
  config_driven: 0

# 理解薄弱点（每次答疑后发现）
weak_points: []

# 已完成的代码阅读任务
completed_readings: []

# 累积 FAQ 贡献次数
faq_contributions: 0
```

---

## 上下文管理策略

1. **每次只处理一个 Step**，完成后立即核对并保存。
2. **代码读取限制**：每次最多读取 3 个文件或 200 行代码，超出则记录为"待补充"。
3. **知识库文件大小**：单个 .md 不超过 500 行，超出则拆分。
4. **中间状态保存**：每完成一个知识库文件立即写入磁盘，不等到全部完成。
5. **目标项目路径常量**：`/Users/wsy/Desktop/code/车载项目/code/aiuiassistant2.0`

---

## 继续指令

- "继续 Step X" — 执行下一步
- "从 Step X 开始" — 重做某一步
- "检查当前进度" — 查看哪些已打勾
