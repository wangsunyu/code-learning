# Android 系统级开发进阶 — 补丁包计划

> 接在 56 天基础教程之后，补足维护 aiuiassistant2.0 车载语音项目所需的进阶能力。
> **学习节奏**：工作日 2 小时/天，周末 4 小时/天。
> **核心策略**：先打通用基础（阶段 A），再绑定项目实战（阶段 B）。每周一个可运行项目。

---

## 与原教程的关系

```
day-01 ~ day-56：Java + Android 基础（已完成）
  ↓
patch-system-dev/：系统级开发进阶
  ├── 阶段 A（通用进阶）：week-a1 ~ week-a4
  └── 阶段 B（项目绑定）：week-b1 ~ week-b3
```

**阶段 A** 解决"看懂系统级代码"的问题。
**阶段 B** 解决"看懂 aiuiassistant2.0 项目"的问题。

---

## 阶段 A：通用进阶

### Week A1：AIDL / Binder 跨进程通信（5 天 + 周末项目）

| 天数 | 主题 | 核心目标 |
|------|------|----------|
| day-57 | Android 进程模型与 Binder 概述 | 理解 Android 为什么需要 IPC，Binder 是什么 |
| day-58 | AIDL 语法与接口定义 | 能独立编写 `.aidl` 文件，理解 in/out/inout 修饰符 |
| day-59 | Service 绑定与跨进程调用 | 写 Client 端绑定 Service，调用远程方法 |
| day-60 | AIDL 数据类型与定向标签 | 支持自定义 Parcelable、List、Map 跨进程传递 |
| day-61（周末）| **项目：跨进程计数器 App** | Client/Service 双 APK，支持计数、回调、双向通信 |

**与 aiuiassistant2.0 的关联**：项目语音 SDK 通过 AIDL 调用底层 SpeechService 进程。

---

### Week A2：Gradle 多模块 + Flavor 差异化构建（6 天 + 周末项目）

| 天数 | 主题 | 核心目标 |
|------|------|----------|
| day-62 | Gradle 多模块项目结构 | 理解 settings.gradle、模块间依赖、api vs implementation |
| day-63 | ProductFlavor 与 BuildType | 定义多个 Flavor，配置差异化资源与代码 |
| day-64 | SourceSet 与资源合并 | 理解 main/java + flavor/java 的合并优先级 |
| day-65 | Gradle Convention 插件 | 用 buildSrc/build-logic 抽取公共构建逻辑 |
| day-66 | 任务与生命周期 | 自定义 Gradle Task，理解构建生命周期钩子 |
| day-67（周末）| **项目：3 模块 2 Flavor 的 Demo 项目** | app + library-core + library-feature，两个 Flavor 注入差异代码 |

**与 aiuiassistant2.0 的关联**：项目有 100+ 模块、18 个 ProductFlavor，使用自定义 Convention 插件。

---

### Week A3：设计模式实战（6 天 + 周末项目）

| 天数 | 主题 | 核心目标 |
|------|------|----------|
| day-68 | 状态机模式（State Pattern）| 用接口 + 实现类管理状态转换，消除冗长的 if-else |
| day-69 | 模板方法模式（Template Method）| 定义算法骨架，子类实现可变步骤 |
| day-70 | 工厂模式 + 反射 | 通过配置文件 + Class.forName() 动态创建对象 |
| day-71 | 门面模式（Facade）| 用统一门面封装复杂子系统调用 |
| day-72 | 策略模式 + 组合应用 | 将上述模式组合，构建可扩展的业务处理框架 |
| day-73（周末）| **项目：简易语音助手状态机** | 命令行项目，实现 Idle → Recording → Processing → Idle 状态流转，配置驱动 Filter/Handler |

**与 aiuiassistant2.0 的关联**：项目核心架构 = ISpeechState 七态状态机 + Filter/Handler 模板方法 + 反射工厂 + HmiSdkBridge 门面。

---

### Week A4：线程与并发进阶（5 天 + 周末项目）

| 天数 | 主题 | 核心目标 |
|------|------|----------|
| day-74 | HandlerThread 与 Looper 深入 | 理解子线程 Looper 的生命周期，正确停止 HandlerThread |
| day-75 | 线程池与 Executors | 掌握 CachedThreadPool、FixedThreadPool、ScheduledThreadPool 的适用场景 |
| day-76 | 跨线程通信：Handler vs 回调接口 | 主线程 ←→ 子线程的数据传递，内存泄漏防范 |
| day-77 | 原子类与 volatile | 理解可见性、有序性，CAS 原理，AtomicInteger 应用 |
| day-78（周末）| **项目：后台初始化 + 主线程回调 App** | 模拟 SDK 初始化：HandlerThread 执行耗时任务，通过回调接口通知主线程更新 UI |

**与 aiuiassistant2.0 的关联**：项目 App 启动时用 HandlerThread 执行 33 步 SDK 初始化，通过回调注册 MessageListener。

---

## 阶段 B：项目绑定实战

> 从本周开始，每天直接围绕 aiuiassistant2.0 的文档和源码展开学习。
> 前置条件：已完成阶段 A 的 4 周通用进阶。

### Week B1：项目架构精读（6 天 + 周末项目）

| 天数 | 主题 | 核心目标 |
|------|------|----------|
| day-79 | 项目整体架构与模块地图 | 通读 `01-project-overview.md` 和 `02-module-map.md`，画出架构分层图 |
| day-80 | Gradle 构建系统与 Flavor 机制 | 通读 `50-gradle-build-overview.md` 和 `30-flavor-and-variant-mechanism.md` |
| day-81 | App 启动链路（上）| 精读 `20-app-startup-chain.md`，理解 AutoFlyApp → SpeechSdk.initSdk() 的前 15 步 |
| day-82 | App 启动链路（下）| 理解 SDKLoader.initDelayedTask() 的后 18 步，HandlerThread 初始化模型 |
| day-83 | HMI-SDK 通信机制 | 精读 `22-android-basics-hmi-sdk-communication.md` 和 `26-hmisdkbridge-and-hmimsghandler.md` |
| day-84（周末）| **项目：成功构建 E0YFL Debug APK** | 执行 `./gradlew assembleChery_mega_e0yfl_8295Debug`，验证输出 |

---

### Week B2：语音交互链路精读（6 天 + 周末项目）

| 天数 | 主题 | 核心目标 |
|------|------|----------|
| day-85 | 语音交互主流程（上）| 精读 `21-voice-main-flow.md`，理解唤醒 → 录音 → 识别的 3 个阶段 |
| day-86 | 语音交互主流程（下）| 理解语义分发 → 结果展示的 3 个阶段，HandleBlackboard 数据流 |
| day-87 | ISpeechState 七态对比 | 精读 `27-ispeechstate-impl-comparison.md`，画出状态转换图 |
| day-88 | Filter 工厂 + 模板方法 | 精读 `22-state-and-handle-chain.md`，理解配置驱动新增业务的机制 |
| day-89 | AIDL 三层模式对照源码 | 精读 `41-aidl-base-impl-pattern.md`，在项目中找到 lib_tts_aidl / lib_tts_base / lib_tts 的实际文件 |
| day-90（周末）| **项目：追踪一条完整语音交互日志** | 在代码中添加日志，从点击麦克风到显示结果，标注每一步的调用类和方法 |

---

### Week B3：渠道适配与配置驱动（5 天 + 周末项目）

| 天数 | 主题 | 核心目标 |
|------|------|----------|
| day-91 | 渠道差异注入机制 | 精读 `33-chery-mega-e0yfl-8295-case-study.md`，理解 sysAdapter / sysPlatform / sysDomain 三层 |
| day-92 | 配置驱动架构 | 精读 `23-configuration-driven-architecture.md`，理解 assets/subsystem/*.properties 的作用 |
| day-93 | 新增业务的完整流程 | 从零设计一个 Mock 业务：写 Filter + Handler + 配置 + 注册到工厂 |
| day-94 | 二次交互与多轮对话 | 理解 ManualSelectHandler 和 SpeechContinueState 的机制 |
| day-95（周末）| **项目：在项目中新增一个 Mock 业务** | 在 `speechbusiness` 中新增一个 `demo.properties` + DemoFilter + DemoHandler，编译验证 |

---

## 内容编写标准

### 1. 文件结构（每天必须包含）

```
day-XX/
├── study.md          # 学习材料（概念 + 完整代码示例）
├── exercises.md      # 课后练习（功能实现题，有明确验收标准）
├── review.md         # 习题参考答案 + 评分标准
└── examples/         # 完整可运行代码
    ├── weekly-demo/  # 周末完整项目
    └── 其他辅助示例
```

### 2. study.md 格式要求

1. **学习目标**：1-3 条，具体可衡量
2. **前置知识**：明确列出需已掌握的内容
3. **核心概念讲解**：
   - 先给**定义和用法**
   - 再给**1-2 个与 Swift/JS 的对比**
   - 最后给**设计意图/原理**
   - 阶段 B 需增加**项目源码对照**小节
4. **完整代码示例**：可直接编译运行的最小项目或类
5. **常见错误**：2-3 个初学者真实会踩的坑
6. **项目源码对照（阶段 B 专用）**：
   - 指出 aiuiassistant2.0 中对应知识点的源码位置
   - 提供代码片段 + 注释说明
7. **今日作业**：指向 exercises.md

### 3. exercises.md 格式要求

1. **练习标题与类型**：标明"必做"或"选做"
2. **需求描述**：编号列表，逐条列出功能要求
3. **提示**：给出关键技术点提示，**不给出完整代码**
4. **验收标准**：明确说明如何验证完成功能
5. **阶段 B 额外要求**：
   - 必须包含"在项目中找到 XXX 代码"的定位题
   - 必须包含"修改 XXX 并验证"的实践题

### 4. review.md 格式要求

1. **评分维度表**：维度、权重、说明
2. **参考答案**：完整可运行代码
3. **常见错误提醒**：3-5 个典型错误
4. **阶段 B 额外要求**：
   - 提供"项目中对应位置"的参考答案
   - 说明如果修改项目代码应该如何验证

### 5. 代码示例标准

- **阶段 A**：提供完整的 Android Studio 项目结构或可直接放入项目的完整代码文件
- **阶段 B**：
  - 需要提供"从项目中摘录的核心代码片段"（带路径和行号）
  - 需要提供"独立可运行的简化版"Demo 代码
  - 两者对照学习
- 必须在 **Android Studio + JDK 17** 环境下可编译运行
- 每个示例附带 `README.md` 说明如何导入/运行

### 6. Swift/JS 对比规范

- 阶段 A 保留原教程的 Swift/JS 对比专栏
- 阶段 B 减少语言对比，增加"与 iOS IPC / 前端模块化"的架构层面对比

### 7. 周末项目标准

- 必须是**完整可运行**的项目
- 提供**类设计图**或**模块结构图**
- 提供**验收 checklist**
- 阶段 B 的周末项目必须能在 aiuiassistant2.0 项目中验证结果
- 评分维度：功能完整性（40%）、代码规范（20%）、设计合理性（20%）、扩展性（20%）

### 8. 阶段 B 特有规范

- **禁止**假设读者已精通项目业务，每天开篇需回顾前置知识
- **必须**提供"如果不懂这个概念，回去看阶段 A 的哪几天"的索引
- **必须**标注项目文档路径，如：`参考文档: analysis-docs/20-callchains/20-app-startup-chain.md`
- **必须**标注对应源码路径，如：`源码位置: speechbusiness/src/main/java/.../SpeechSdk.java`

---

## 与原教程的差异说明

| 维度 | 原教程（day-01~56） | 补丁包（patch-system-dev） |
|------|-------------------|--------------------------|
| 目标 | 独立开发 Android App | 维护大型车载系统级项目 |
| 代码规模 | 单模块、少量类 | 多模块、100+ 模块、18 Flavor |
| 进程模型 | 单进程 | 多进程（AIDL 跨进程） |
| 架构 | Jetpack MVVM | 自定义状态机 + 配置驱动 |
| 网络 | HTTP（OkHttp/Retrofit）| AIDL/Binder IPC |
| 存储 | SQLite/Room/SharedPreferences | HandleBlackboard（内存静态） |
| 构建 | 标准 Android Gradle | 自定义 Convention 插件 |
| 周末项目 | 独立 App | 独立 Demo + 项目验证 |

---

## 执行计划

### 第一步：制定标准
- ✅ 已完成（本文件）

### 第二步：分模块写作
- 开 7 个并行子 agent，每个负责一周内容
- 每篇内容写完后由验证 agent 检查：
  - 代码是否可编译运行
  - 是否遵循编写标准
  - Swift/JS 对比是否完整
  - 阶段 B 是否标注了项目源码位置

### 第三步：汇总验证
- 汇总所有内容到 `patch-system-dev/`
- 生成完整的课程索引
- 验证每个周末项目的可运行性

---

## 验证 Checklist（每篇内容必须通过）

- [ ] study.md 包含学习目标、前置知识、概念讲解、代码示例、常见错误、作业指向
- [ ] 代码示例可在 Android Studio + JDK 17 下编译运行
- [ ] exercises.md 有明确验收标准
- [ ] review.md 有评分维度表和参考答案
- [ ] 阶段 A：包含 Swift/JS 对比
- [ ] 阶段 B：包含项目文档路径和源码位置标注
- [ ] 周末项目：提供验收 checklist，能独立运行
- [ ] 没有 TBD / TODO / 占位符
