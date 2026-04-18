# 第四十六天：代码质量 — 自定义 Lint 规则、SonarQube、Code Review 清单

## 学习目标

1. 掌握从零编写自定义 Android Lint 规则的完整流程，理解 Detector、Issue、IssueRegistry 的三层架构。
2. 深入理解 UAST（Universal AST）与 PSI 的关系，能够编写同时支持 Java 和 Kotlin 的单一 Detector。
3. 掌握 SonarQube（或 SonarCloud）在 Android 项目中的集成方法，能够配置源码路径、二进制路径、Lint 报告导入与质量门。
4. 建立一套可落地、可执行的 Android Code Review 清单，将主观判断转化为团队共识。
5. 通过源码分析解释 Lint Driver 的调度机制、SPI 服务发现机制以及 SonarQube 的 Java 分析器原理。

## 核心概念

### 一、Android Lint 架构全景

Lint 是 Android 官方提供的静态分析框架，支持分析多种文件类型：Java/Kotlin 源码、XML 资源文件、Gradle 构建脚本、字节码。一个完整的自定义 Lint 规则由三部分组成：

- **Detector**：负责扫描特定类型的文件，发现违规代码。
- **Issue**：定义规则的元数据，包括 ID、描述、严重级别、分类、修复建议等。
- **IssueRegistry**：将自定义 Issue 注册到 Lint 运行器中，供 AGP 调用。

#### 1.1 Detector 的多种扫描器接口

根据目标文件类型，Detector 可以实现不同的扫描器接口：

- `SourceCodeScanner` / `UastScanner`：扫描 Java/Kotlin 源码。
- `XmlScanner`：扫描 XML 资源文件和 Manifest。
- `ClassScanner`：扫描编译后的字节码（`.class` 文件）。
- `GradleScanner`：扫描 `build.gradle` 脚本。

对于 Java/Kotlin 源码分析，推荐实现 `SourceCodeScanner`（或 `UastScanner`），并通过 `getApplicableUastTypes()` 声明感兴趣的 AST 节点类型，以提升分析效率。

### 二、UAST 与 PSI：一套代码分析两种语言

UAST（Universal AST）是 IntelliJ 平台提出的通用抽象语法树，它统一了 Java 和 Kotlin 的 AST 表示。UAST 的底层实现依赖 PSI（Program Structure Interface）：Java 代码对应 Java-PSI，Kotlin 代码对应 Kotlin-PSI。

Lint 的 `UElementHandler` 接收的是 UAST 节点，例如：
- `UCallExpression`：方法调用表达式
- `UClass`：类声明
- `UField`：字段声明
- `UBinaryExpression`：二元运算表达式

这意味着，一个针对 `UCallExpression` 编写的 Detector，无需任何修改即可同时分析 Java 和 Kotlin 代码。这是 UAST 相比直接使用 Java-PSI 或 Kotlin-PSI 的最大优势。

### 三、自定义 Lint 的打包与集成

自定义 Lint 规则通常打包为一个独立的 Java/Kotlin 模块（`lint-rules`）。在应用模块中通过以下方式引入：

```kotlin
dependencies {
    lintChecks(project(":lint-rules"))
    // 或 lintPublish(project(":lint-rules"))，用于发布 AAR 时附带规则
}
```

`IssueRegistry` 必须通过 Java SPI（Service Provider Interface）注册。需要在 `lint-rules` 模块的 `resources/META-INF/services/com.android.tools.lint.client.api.IssueRegistry` 文件中写入 Registry 的全限定类名：

```
com.example.lint.MyIssueRegistry
```

如果 SPI 文件缺失或类名写错，自定义规则会被 AGP 静默忽略，这是最常见的“我的 Lint 规则为什么不运行”问题。

### 四、SonarQube 集成与质量门

SonarQube 是一个企业级代码质量管理平台，它聚合了多种静态分析结果：
- 自身的 Java/Kotlin 分析器（基于 SpotBugs 规则和语义分析）
- Android Lint 报告
- JaCoCo 测试覆盖率报告
- 自定义插件（如 Detekt、ktlint）

#### 4.1 Gradle 配置要点

```kotlin
sonarqube {
    properties {
        property("sonar.projectKey", "com.example.news")
        property("sonar.host.url", System.getenv("SONAR_HOST_URL") ?: "http://localhost:9000")
        property("sonar.sources", "src/main/java,src/main/res")
        property("sonar.tests", "src/test/java,src/androidTest/java")
        property("sonar.java.binaries", "build/intermediates/javac/debug/classes")
        property("sonar.android.lint.report", "build/reports/lint-results-debug.xml")
        property("sonar.coverage.jacoco.xmlReportPaths",
            "build/reports/jacoco/jacocoDebugReport/jacocoDebugReport.xml")
    }
}
```

`sonar.java.binaries` 指向编译后的 `.class` 文件目录，SonarQube 需要这些文件进行字节码分析。如果路径配置错误，SonarQube 会报 "Class not found" 警告，且部分规则无法生效。

#### 4.2 质量门（Quality Gate）

质量门是 SonarQube 的核心功能，它定义了一组阈值条件：
- 覆盖率不低于 X%
- 新增代码中无严重（Critical）或阻断（Blocker）级别的问题
- 重复代码率不超过 Y%
- 无新增安全热点（Security Hotspot）

在 CI 中配置质量门后，PR 若未通过质量门则禁止合并，从而将代码质量守门员自动化。

### 五、Code Review 清单设计原则

一份好的 Code Review 清单应该：
- **聚焦高风险**：优先覆盖 Android 开发中最容易出 bug 的领域（生命周期、线程、内存泄漏、空安全）。
- **可执行**：每一条都应该是 reviewer 能在 diff 中直接检查的具体事项，而非抽象原则。
- **简短有力**：超过一页的清单会被忽略，建议控制在 10 条以内。
- **附带 "Why"**：每条说明背后的原因，帮助团队形成共识，而不仅仅是机械执行。

## 源码分析

### Lint Driver 的 Detector 调度机制

在 `com.android.tools.lint.client.api.LintDriver` 中，Lint 的执行流程如下：
1. 收集项目中所有待分析的文件（按 scope 分组）。
2. 读取每个 Detector 声明的 `applicableUastTypes()` 和 `applicableFiles()`。
3. 构建一个 "dispatch map"：将文件类型 / AST 节点类型映射到感兴趣的 Detector 列表。
4. 遍历每个文件，将其解析为 UAST，然后只将相关的 AST 节点分发给对应的 Detector。

这种设计的精妙之处在于：如果某个 Detector 只关心 `UCallExpression`，Lint Driver 不会将 `UClass`、`UField` 等其他节点传递给它，从而大幅减少了不必要的回调开销。

### IssueRegistry 的 SPI 加载机制

AGP 在运行 Lint 时，通过 Java 的 `ServiceLoader.load(IssueRegistry::class.java)` 扫描 classpath 上的 SPI 文件。`ServiceLoader` 会读取 `META-INF/services/...IssueRegistry` 中列出的类名，反射实例化后调用 `issues` 属性获取规则列表。

如果 SPI 文件缺失、类名拼写错误、或 `lint-rules` 模块未被正确引入到 classpath，`ServiceLoader` 将找不到 Registry，自定义规则就会被静默跳过。

### SonarQube Java 分析器原理

在 `org.sonar.java.model.JParser` 中，SonarQube 使用 Eclipse JDT 解析器将 Java 源码解析为 Sonar 自己的 AST。然后，一系列规则（如 `S2259` 空指针检查）以 Visitor 模式遍历 AST，进行语义分析。

Android Lint 报告通过 `sonar.android.lint.report` 导入后，SonarQube 会按文件路径和行号将 Lint 问题映射为 SonarQube Issue。如果 Lint 报告中的路径是绝对路径，而 SonarQube 项目基路径是相对路径，映射会失败，导致 Lint 问题在 SonarQube 中不可见。

## 最佳实践

1. **编写高效的 Detector**：避免订阅 `UFile` 然后手动遍历所有节点。使用 `getApplicableUastTypes()` 精确订阅你关心的节点类型。
2. **为 Lint 规则提供 QuickFix**：一个带有 `LintFix` 的规则可以在 Android Studio 中一键自动修复，大幅提升开发者采纳意愿。
3. **CI 中启用 `warningsAsErrors`**：在 CI 构建中使用 `lintOptions { warningsAsErrors true }`，配合 baseline 文件处理历史遗留问题，确保新增代码零警告。
4. **SonarQube 分支分析**：为每个 PR 配置分支分析（Branch Analysis）和 PR Decoration，让开发者在合并前就能看到质量门结果。
5. **Review 清单定期迭代**：每季度回顾一次清单，根据近期线上事故和代码审计结果增删条目，保持清单的时效性。
6. **将 Lint 规则与团队规范对齐**：如果团队规范要求“禁止使用 `android.util.Log`”，就应该将其落地为自定义 Lint 规则，而不是仅靠口头提醒。
7. **分阶段引入 SonarQube**：不要一次性配置所有规则。先启用高严重级别的规则，逐步降低阈值，避免团队被海量警告淹没。
8. **记录 Review 决策**：对于复杂的设计问题，在 PR 评论中记录 reviewer 和作者的讨论结论，形成团队知识库。

## 常见坑点

1. **SPI 文件缺失或类名错误**：这是自定义 Lint 规则不运行的头号原因。务必检查 `META-INF/services/com.android.tools.lint.client.api.IssueRegistry` 是否存在且内容正确。
2. **Detector scope 配置错误**：如果 Issue 的 `implementation` 使用了 `Scope.RESOURCE_FILE_SCOPE`，但 Detector 是源码扫描器，Lint 会完全跳过该 Detector。
3. **SonarQube 二进制路径错误**：`sonar.java.binaries` 指向了错误的 intermediates 目录（如 `javac/release` 而非 `javac/debug`），导致字节码分析失败。
4. **Lint 规则过于激进**：一个 flag 所有 `System.currentTimeMillis()` 的规则会产生大量噪音，开发者最终会批量 suppress 所有 Lint 警告，适得其反。
5. **Baseline 文件无限膨胀**：如果项目的 Lint baseline 已经数千行，说明团队对历史问题放任不管。应制定计划逐步清理 baseline，而不是让它成为“遮羞布”。
6. **Review 清单流于形式**：如果清单上的条目 reviewer 根本无法在 diff 中检查（如“代码是否优雅”），它就会沦为空话。
7. **忽略 Kotlin 特有的语法**：UAST 虽然统一了 Java 和 Kotlin，但某些 Kotlin 特性（如属性委托、扩展函数）在 UAST 中的表示可能与直觉不同，编写 Detector 时需要在两种语言上分别验证。

## 知识延伸

1. **Lint 规则的单元测试**：`lint-tests` 库提供了 `LintDetectorTest` 基类，可以编写针对自定义规则的单元测试。测试中会模拟一个虚拟项目，运行 Detector，然后断言报告的 issue 数量和位置。这是保证 Lint 规则稳定性的关键。
2. **Detekt 与 Lint 的互补**：Detekt 专注于 Kotlin 代码风格和复杂度分析（如函数长度、嵌套深度、魔法数字），而 Lint 更擅长 Android 框架相关的检查。两者结合使用可以覆盖更全面的代码质量维度。
3. **SonarQube 的增量分析**：SonarQube 支持只分析新增/修改的代码（New Code Definition），这使得大型遗留项目也能快速启用质量门，而无需先修复所有历史问题。
4. **Code Review 的自动化前置**：除了 Lint 和 SonarQube，还可以将 Code Review 清单中的部分条目自动化。例如，使用 Danger、GitHub Actions 或 GitLab CI 自动检查 PR 描述是否完整、是否包含测试、是否更新了文档等。
5. **心理学与 Code Review 文化**：再完美的工具和清单，也需要健康的团队文化支撑。Review 应该聚焦于代码而非个人，使用建设性的语言（如“这里是否可以考虑...”而非“你写错了”），并控制单次 PR 的代码量（建议 < 400 行），以提高 review 质量。
