# 第五十六天习题逐题讲解与评分标准

## 评分标准（共 6 题，满分 100 分）

| 维度 | 权重 | 说明 |
|------|------|------|
| 知识脑图 | 20% | 8 个一级节点覆盖完整，二级节点不少于 5 个，有关联线和个人案例标注 |
| 面试题作答 | 25% | 5 道题结构清晰，有源码依据和个人经验，不照搬文档 |
| 成长计划 | 20% | 每月目标具体可执行，验收标准量化，有风险应对方案 |
| 项目复盘 | 15% | 复盘真诚，能指出具体的技术盲区和改进方向 |
| 源码阅读计划 | 10% | 3 个文件的阅读目标明确，重点方法清单完整，输出物具体 |
| 技术输出 | 10% | 博客/视频结构完整，包含原理、源码、实战、总结，有配图 |

---

## 习题 1：知识体系脑图

### 参考答案骨架

**一级节点与二级节点示例**：

- **Java 基础**
  - JVM 内存模型（堆、栈、方法区）
  - GC 算法（G1、CMS、ZGC）
  - 并发编程（volatile、synchronized、AQS、线程池）
  - IO/NIO（BIO、NIO、AIO）
  - 反射与注解（APT、动态代理）
  - 设计模式（单例、Builder、Observer、责任链）

- **Android Framework**
  - 四大组件生命周期
  - Context 体系
  - Window/DecorView
  - Binder IPC
  - Zygote 与进程启动
  - AMS/WMS/PMS

- **UI 与自定义 View**
  - Measure/Layout/Draw
  - 事件分发机制
  - 属性动画
  - RecyclerView 缓存与优化
  - 自定义 View（Canvas/Paint/Path）
  - 性能优化（Overdraw、层级扁平化）

- **网络与存储**
  - OkHttp（拦截器、连接池、缓存）
  - Retrofit（动态代理、CallAdapter）
  - Glide（生命周期、三级缓存）
  - Room（Entity、Dao、Migration）
  - SQLite 优化
  - DataStore（Preferences/Proto）

- **架构组件**
  - MVVM/MVP/MVI
  - ViewModel + LiveData
  - Navigation
  - Repository 模式
  - Paging 3
  - Hilt/DI

- **性能优化**
  - 启动优化（冷启动、Splash、Baseline Profiles）
  - 内存优化（泄漏排查、Bitmap、LruCache）
  - 渲染优化（Systrace、ConstraintLayout）
  - 电量优化（Doze、JobScheduler）
  - APK 瘦身（R8、WebP、shrinkResources）
  - 工具链（Profiler、LeakCanary、Macrobenchmark）

- **测试与工程化**
  - 单元测试（JUnit/Mockito）
  - 集成测试（Room/Espresso）
  - CI/CD（GitHub Actions）
  - Lint/静态分析
  - 覆盖率（JaCoCo）
  - 版本管理与发布

- **高级主题**
  - JNI/NDK
  - 热修复（Tinker/Sophix）
  - 插件化（RePlugin）
  - Flutter/Compose
  - 安全与隐私合规
  - AOSP 源码阅读

**关联线示例**：
- `Handler` -> `Looper` -> `MessageQueue` -> `ActivityThread`
- `Binder` -> `AIDL` -> `AMS` -> `Zygote`
- `OkHttp` -> `Retrofit` -> `Repository` -> `ViewModel`

**个人案例标注示例**：
- 在 `RecyclerView` 节点旁标注："Day 50 新闻客户端 Feed 列表使用 DiffUtil + Paging 3 实现，优化了大数据量下的刷新性能。"
- 在 `Room Migration` 节点旁标注："Day 51 中处理了从 v1 到 v3 的数据库复杂迁移，学会了使用 MigrationTestHelper 验证。"
- 在 `CI/CD` 节点旁标注："Day 54 为项目搭建了 GitHub Actions 流水线，实现了 PR 检查、Release 构建和 artifact 自动上传。"

### 核心思路分析

- 脑图不仅是知识点的罗列，更重要的是体现知识点之间的联系。关联线帮助你理解 Android 知识体系的网状结构，而不是孤立的点。
- 个人案例标注是检验知识是否真正内化的关键。只有能在实际项目中应用的知识，才是真正掌握的知识。

### 常见错误提醒

- 脑图节点过于简单，只有一级节点，缺乏二级展开。
- 未标注个人案例，导致脑图流于形式，无法体现实际掌握程度。
- 关联线随意画，没有体现真实的调用关系或逻辑依赖。

---

## 习题 2：面试模拟

### 答题框架示例（以"Activity 的启动流程"为例）

**原理**：
Activity 的启动涉及应用进程、系统服务和 Framework 的三方协作。用户调用 `startActivity()` 后，请求经过 Instrumentation 传递到 AMS，AMS 负责权限检查、任务栈管理和进程创建，最终通过 Binder 回调到应用进程的 ActivityThread，由 ActivityThread 完成 Activity 对象的创建和生命周期回调的分发。

**源码**：
- `Activity.startActivity()` -> `Instrumentation.execStartActivity()` -> `AMS.startActivity()`。
- AMS 通过 `ActivityStarter` 和 `ActivityStack` 计算启动模式、任务栈和过渡动画。
- 若目标进程不存在，AMS 调用 `ZygoteProcess.start()` fork 新进程。
- 新进程的 `ActivityThread.main()` 中创建 Looper，然后通过 `ApplicationThread` 这个 Binder stub 接收 AMS 的调度指令。
- `ActivityThread.handleLaunchActivity()` 中通过反射创建 Activity 实例，依次调用 `attach()`、`onCreate()`、`onStart()`、`onResume()`。

**最佳实践/个人经验**：
在 Day 50~55 的新闻客户端项目中，我们采用单 Activity + Jetpack Navigation 的架构。理解 Activity 启动流程后，我特别注意了 SplashActivity 到 MainActivity 的过渡优化：通过设置 `windowBackground` 主题减少白屏时间，并将非关键初始化延迟到 MainActivity 的首帧渲染之后，实测冷启动时间从 2.1s 降到了 1.3s。

### 核心思路分析

- 面试题回答的框架应该是：原理（What）-> 源码/实现（How）-> 最佳实践/个人经验（Why/So What）。
- 结合项目经验能让面试官感受到你不仅懂理论，还能落地。

### 常见错误提醒

- 答案只有原理，没有源码依据，显得空洞。
- 照搬网上博客，缺乏个人理解和项目经验的结合。
- 某道题写得过长（超过 500 字），导致时间分配不均。

---

## 习题 3：成长计划书

### 参考答案骨架

**第 1 个月：AOSP 源码入门 + 面试题整理**
- 目标：精读 `ActivityThread.java`、`Handler.java`、`ViewRootImpl.java`。
- 行动：每天阅读 1 小时源码，配合 Gityuan 博客做笔记；整理高频面试题 100 问的口述答案。
- 验收：输出 3 篇源码阅读笔记（每篇不少于 1000 字），完成 50 道面试题的口述练习。

**第 2 个月：性能优化专项 + 项目实战**
- 目标：系统学习启动优化、内存优化、渲染优化。
- 行动：阅读《Android 开发艺术探索》性能相关章节；为个人项目添加 Macrobenchmark 测试和 Baseline Profiles。
- 验收：个人项目的冷启动时间优化 20% 以上，输出 1 篇性能优化实战博客。

**第 3 个月：架构设计 + 技术输出**
- 目标：深入学习 MVI、Compose、Kotlin Coroutines/Flow。
- 行动：将个人项目从 MVVM 重构为 MVI + Compose；参加一次线上技术分享或直播。
- 验收：完成重构并开源到 GitHub，获得 30+ stars；完成 1 次技术分享。

**第 4-6 个月：高级主题 + 影响力建设**
- 目标：选择一个垂直领域深入研究（如音视频或安全）。
- 行动：阅读 NDK 入门书籍，完成一个简单的音视频播放器 Demo；持续输出博客和开源项目。
- 验收：输出 3 篇以上博客，GitHub 总 stars 达到 100+，建立个人技术博客或公众号。

**风险预估与应对**：
- 风险 1：工作太忙没时间。应对：将学习目标拆分为每天 30 分钟，利用通勤和午休时间阅读源码和文章。
- 风险 2：某个源码文件太难读不下去。应对：先读相关博客建立整体认知，再带着具体问题读源码，不求一次读懂全部。
- 风险 3：技术分享机会少。应对：先从团队内部分享开始，积累经验后再尝试外部平台。

### 核心思路分析

- 成长计划必须具体、可量化、有时间节点。空泛的口号（如"努力学习"）无法指导行动。
- 风险预估体现了计划的成熟度。任何计划都可能遇到意外，提前想好应对方案能提高执行力。

### 常见错误提醒

- 成长计划空泛（如"努力学习"），缺乏具体的学习内容和验收标准。
- 未考虑工作/生活的实际情况，目标过于激进，难以坚持。
- 没有风险预估，显得计划不够务实。

---

## 习题 4：项目复盘

### 参考答案骨架

**1. 最大的收获**：
最大的收获是建立了从需求分析到发布上线的完整工程化思维。在 Day 49~55 中，我不仅学会了如何写代码，还学会了如何搭建 CI/CD 流水线、如何设计质量门禁、如何编写技术文档、如何管理版本号和发布流程。这种端到端的工程能力是我之前作为纯业务开发时较少接触的。特别是 Day 55 的发布检查清单，让我意识到一个成熟的开发者不仅要会写功能，还要能确保功能安全、合规、稳定地交付到用户手中。

**2. 最大的瓶颈/困惑**：
在 Day 51 学习 Room Migration 时，我对 `ALTER TABLE` 的语法和 SQLite 的版本兼容性理解不深，导致写的一个 Migration 在 Android 8.0 设备上运行失败。后来通过阅读 `MigrationTestHelper` 的源码和官方文档，才明白 SQLite 对 `ALTER TABLE` 的支持有限，复杂迁移需要创建新表并迁移数据。这个知识点让我意识到：Android 开发中很多"看似简单"的功能（如数据库升级）背后都有很多平台兼容性陷阱，不能凭直觉写代码。

**3. 下一步最想深入的方向**：
最想深入的是 AOSP Framework 层源码，尤其是 AMS 和 WMS。因为理解这些系统服务后，才能真正解释很多面试题和线上问题的根本原因（如 Activity 启动白屏、窗口泄漏、ANR 等）。此外，Framework 层的知识也是从中高级工程师向专家晋升的必经之路。我计划在未来 3 个月内精读 `ActivityThread.java`、`ActivityManagerService.java` 和 `WindowManagerService.java`。

**4. 如果重新做一遍，会做出哪些不同的技术决策**：
- 在 Day 50 的技术选型中，我会更早引入 Kotlin Coroutines 和 Flow，而不是全程使用 RxJava。虽然 RxJava 很成熟，但 Coroutines 在现代 Android 开发中已成为主流，且与 Jetpack 的集成更自然。
- 在 Day 52 的详情页实现中，我会使用 `SavedStateHandle` + `StateFlow` 替代 `LiveData`，以获得更好的状态一致性和可测试性。
- 在 Day 54 的 CI/CD 搭建中，我会更早引入 Gradle Build Cache 和 Configuration Cache，以进一步缩短 CI 构建时间。

### 核心思路分析

- 复盘的价值在于识别"我知道了什么"和"我还不知道什么"。真诚的复盘能帮助你在下一阶段更有针对性地学习。
- 改进建议应该具体、可落地，而不是空泛的"下次做得更好"。

### 常见错误提醒

- 复盘过于敷衍（如"收获很大，没有困惑"），无法体现真实的成长轨迹。
- 改进建议不切实际（如"全部用 Flutter 重写"），忽略了项目的实际约束。
- 只谈技术收获，不谈软技能或工程化思维的进步。

---

## 习题 5：源码阅读计划

### 参考答案骨架

**1. ActivityThread.java**
- 阅读目标：理解 Activity 启动流程中应用进程侧的完整调用链，回答 "从 AMS 回调到 Activity.onCreate() 经历了哪些方法"。
- 重点方法：`main()`、`attach()`、`Looper.prepareMainLooper()`、`handleBindApplication()`、`handleLaunchActivity()`、`performLaunchActivity()`。
- 预计时长：2 周。输出物：一篇博客《ActivityThread 启动 Activity 的完整流程》，包含一张时序图。

**2. ViewRootImpl.java**
- 阅读目标：理解 View 绘制流程的触发机制，回答 "invalidate() 是如何最终触发 performTraversals() 的"。
- 重点方法：`setView()`、`requestLayout()`、`scheduleTraversals()`、`doTraversal()`、`performTraversals()`、`performMeasure()`、`performLayout()`、`performDraw()`。
- 预计时长：2 周。输出物：一篇博客《从 invalidate 到屏幕像素：ViewRootImpl 的绘制之旅》。

**3. Binder.java**
- 阅读目标：理解 Binder 的 Java 层封装和 native 层调用，回答 "Binder 驱动是如何通过 mmap 实现高效跨进程通信的"。
- 重点方法：`Binder()` 构造方法、`transact()`、`onTransact()`、`native_setup()`、`IPCThreadState.transact()`。
- 预计时长：3 周。输出物：一篇博客《Binder 通信原理：从 Java 到 Native 的完整链路》。

### 核心思路分析

- 源码阅读计划应该像项目管理一样有明确的目标、时间节点和交付物。没有输出物的阅读很容易流于表面。
- 选择文件时应遵循"从应用层向系统层深入"的路径，先建立整体认知，再深入细节。

### 常见错误提醒

- 阅读计划过于笼统（如"读 ActivityThread"），没有明确的目标方法和输出物。
- 预计时长不合理（如 3 天读完 AMS），忽略了 AOSP 源码的复杂度和深度。
- 选择的文件过于冷门或过于简单，无法体现学习价值。

---

## 习题 6：技术输出挑战

### 参考答案骨架

**选题示例**：《从 0 到 1 搭建 Android CI/CD 流水线：一个新闻客户端的实战案例》

**文章结构**：
1. **问题背景**：为什么 CI/CD 对 Android 项目至关重要？手动构建和发布的痛点是什么？
2. **原理分析**：GitHub Actions 的事件驱动模型、Gradle 缓存机制、质量门禁的设计思想。
3. **源码追踪**：分析 `actions/cache` 的缓存 key 匹配逻辑、Gradle Daemon 在 CI 中的行为。
4. **实战案例**：详细讲解 Day 49 中为新闻客户端搭建的 PR/Merge/Nightly 三套 workflow，包含完整的 YAML 配置和缓存优化策略。
5. **总结与延伸**：CI/CD 的安全实践（Secrets 管理）、SLSA 供应链安全、自托管 Runner 的适用场景。

**配图**：一张 CI/CD 流水线阶段图（Mermaid 或手绘），展示从代码提交到应用上架的完整流程。

**发布平台**：掘金（技术氛围好，便于与 Android 开发者交流）。

### 核心思路分析

- 技术博客的价值在于"解决一个具体问题"，而不是泛泛而谈。选题越小、越具体，越容易写出深度。
- 配图（时序图、架构图、流程图）能显著提升文章的可读性和专业感。

### 常见错误提醒

- 博客只有代码粘贴，缺乏原理分析和结构组织。
- 选题过于宽泛（如"Android 性能优化"），难以在 1500 字内讲清楚。
- 没有配图，纯文字描述复杂流程，读者难以理解。
