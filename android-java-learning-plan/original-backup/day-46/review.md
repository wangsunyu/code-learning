# 第四十六日习题逐题讲解与评分标准

## 评分标准（总分 100 分）

| 评分维度 | 权重 | 说明 |
|---------|------|------|
| 自定义 Lint 规则正确性 | 30% | Detector 匹配准确、LintFix 可用、SPI 注册完整、Gradle 配置正确 |
| SonarQube 配置完整性 | 20% | 路径正确、环境变量回退、任务依赖配置无误 |
| Lint 源码分析深度 | 20% | Driver 调度、UAST 空列表、跨语言复用的解释符合源码逻辑 |
| Code Review 清单质量 | 20% | 条目具体可执行、覆盖 4+ 风险领域、推广策略合理 |
| Lint 落地策略 | 10% | baseline 使用正确、零新增策略可行、分阶段消减计划清晰 |

## 习题一参考答案

### 自定义 Detector

```kotlin
package com.example.day46

import com.android.tools.lint.client.api.UElementHandler
import com.android.tools.lint.detector.api.Category
import com.android.tools.lint.detector.api.Detector
import com.android.tools.lint.detector.api.Implementation
import com.android.tools.lint.detector.api.Issue
import com.android.tools.lint.detector.api.JavaContext
import com.android.tools.lint.detector.api.LintFix
import com.android.tools.lint.detector.api.Scope
import com.android.tools.lint.detector.api.Severity
import org.jetbrains.uast.UCallExpression

class DirectLogUsageDetector : Detector(), Detector.UastScanner {

    override fun getApplicableUastTypes() = listOf(UCallExpression::class.java)

    override fun createUastHandler(context: JavaContext): UElementHandler {
        return object : UElementHandler() {
            override fun visitCallExpression(node: UCallExpression) {
                val method = node.resolve() ?: return
                val containingClass = method.containingClass?.qualifiedName ?: return
                if (containingClass != "android.util.Log") return

                val msg = node.valueArguments.getOrNull(1)?.asSourceString() ?: ""
                val fix = LintFix.create()
                    .replace()
                    .text(node.asSourceString())
                    .with("Timber.${node.methodName}(\"$msg\")")
                    .build()

                context.report(
                    ISSUE,
                    node,
                    context.getLocation(node),
                    "禁止直接使用 android.util.Log，请使用 Timber。",
                    fix
                )
            }
        }
    }

    companion object {
        val ISSUE = Issue.create(
            id = "DirectLogUsage",
            briefDescription = "直接使用 android.util.Log",
            explanation = "统一使用 Timber 管理日志输出，便于在 release 构建中全局关闭日志。",
            category = Category.CORRECTNESS,
            priority = 5,
            severity = Severity.WARNING,
            implementation = Implementation(
                DirectLogUsageDetector::class.java,
                Scope.JAVA_FILE_SCOPE
            )
        )
    }
}
```

### IssueRegistry 与 SPI

```kotlin
package com.example.day46

import com.android.tools.lint.client.api.IssueRegistry
import com.android.tools.lint.detector.api.CURRENT_API

class MyIssueRegistry : IssueRegistry() {
    override val issues = listOf(DirectLogUsageDetector.ISSUE)
    override val api: Int = CURRENT_API
}
```

`src/main/resources/META-INF/services/com.android.tools.lint.client.api.IssueRegistry`：
```
com.example.day46.MyIssueRegistry
```

### lint-rules 模块 build.gradle.kts

```kotlin
plugins {
    `java-library`
    kotlin("jvm") version "1.9.20"
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

dependencies {
    compileOnly("com.android.tools.lint:lint-api:31.2.0")
    compileOnly("com.android.tools.lint:lint-checks:31.2.0")
    testImplementation("com.android.tools.lint:lint:31.2.0")
    testImplementation("com.android.tools.lint:lint-tests:31.2.0")
    testImplementation("junit:junit:4.13.2")
}
```

### 应用模块引入

```kotlin
dependencies {
    lintChecks(project(":lint-rules"))
}
```

### 常见错误提醒
- SPI 文件路径写错（如缺少 `META-INF/services/` 目录），导致规则被静默忽略。
- `LintFix` 的替换文本未正确处理引号，导致自动修复后代码语法错误。
- `getApplicableUastTypes()` 返回了 `UFile::class.java`，导致性能下降。

## 习题二参考答案

### SonarQube Gradle 配置

```kotlin
import org.sonarqube.gradle.SonarQubeTask

sonarqube {
    properties {
        property("sonar.projectKey", "com.example.news")
        property("sonar.host.url", System.getenv("SONAR_HOST_URL") ?: "http://localhost:9000")
        property("sonar.token", System.getenv("SONAR_TOKEN") ?: "")

        property("sonar.sources", "src/main/java,src/main/res")
        property("sonar.tests", "src/test/java,src/androidTest/java")
        property("sonar.java.binaries", "build/intermediates/javac/debug/classes")
        property("sonar.android.lint.report", "build/reports/lint-results-debug.xml")
        property(
            "sonar.coverage.jacoco.xmlReportPaths",
            "build/reports/jacoco/jacocoDebugReport/jacocoDebugReport.xml"
        )
    }
}

tasks.withType<SonarQubeTask>().configureEach {
    dependsOn("lintDebug", "jacocoDebugReport")
}
```

### 常见错误提醒
- `sonar.java.binaries` 指向了 `build/intermediates/classes`（旧版 AGP 路径），在新版 AGP 中应为 `javac/debug/classes`。
- 忘记配置 `dependsOn`，导致 SonarQube 分析时 Lint 报告和覆盖率报告尚未生成。
- `sonar.android.lint.report` 使用了绝对路径，而 SonarQube 期望相对路径，导致导入失败。

## 习题三参考答案

### Lint Driver 的调度机制
Lint Driver 在分析项目前，会读取每个 Detector 的以下方法：
- `applicableFiles()`：声明感兴趣的文件类型（如 Java 文件、XML 文件）。
- `applicableUastTypes()`：声明感兴趣的 UAST 节点类型（如 `UCallExpression`、`UClass`）。
- `applicableElements()` / `applicableAttributes()`（XmlScanner）：声明感兴趣的 XML 标签或属性。

Driver 根据这些信息构建 dispatch map，只将相关文件和节点传递给对应的 Detector。

### getApplicableUastTypes() 返回空列表
如果返回空列表，该 Detector 不会接收到任何 UAST 节点回调。但它仍然可以通过实现其他扫描器接口（如 `XmlScanner`）来分析 XML 文件，或通过 `applicableFiles()` 配合 `visitFile()` 进行文件级分析。

### 为何使用 UAST
- **跨语言复用**：UAST 统一了 Java 和 Kotlin 的 AST 表示，一个 Detector 可以同时分析两种语言，无需维护两套 PSI Visitor。
- **性能**：Lint Driver 只需要构建一次 UAST，就可以分发给所有 Detector。如果分别使用 Java-PSI 和 Kotlin-PSI，需要解析两次源码，开销翻倍。

### 常见错误提醒
- 认为 UAST 完全抹平了 Java 和 Kotlin 的所有差异。实际上，某些 Kotlin 特有语法（如属性委托）在 UAST 中的表示仍需要单独验证。
- 混淆 `SourceCodeScanner` 和 `UastScanner`，实际上在较新版本的 Lint API 中两者通常可以互换使用。

## 习题四参考答案

### Code Review 清单

1. **生命周期泄漏**：检查匿名内部类或回调是否持有 Activity/Fragment 引用。Why：配置变更时 Activity 重建，泄漏会导致 OOM 和崩溃。
2. **主线程安全**：所有磁盘 I/O、网络请求、复杂计算必须离开主线程。Why：主线程阻塞超过 16ms 会导致用户感知的卡顿。
3. **空安全边界**：Java 代码在接收外部数据时必须校验 null；Kotlin 代码避免滥用 `!!`。Why：NPE 是 Android 应用崩溃的首要原因。
4. **资源关闭**：Cursor、FileInputStream、WakeLock、RxJava Subscription 必须在 finally 或 try-with-resources 中关闭。Why：资源耗尽会导致 ANR 和低配机崩溃。
5. **权限前置检查**：调用受保护 API 前必须检查并请求运行时权限，且处理 `onRequestPermissionsResult`。Why：Android 6+ 上缺少权限会直接抛出 SecurityException。
6. **ViewModel 状态恢复**：配置变更后 Fragment/Activity 重建，状态应从 ViewModel 或 savedState 恢复。Why：状态丢失会导致用户体验中断和数据不一致。
7. **Fragment 事务安全**：避免在 `onSaveInstanceState` 之后提交事务；必要时使用 `commitAllowingStateLoss` 并注释原因。Why：状态丢失异常是后台切前台常见崩溃。
8. **反射/R8 安全**：通过反射访问的类（Room、Gson、Parcelable）必须有明确的 keep 规则或 `@Keep` 注解。Why：R8 会删除未直接引用的类和方法，导致 release 崩溃。
9. **触摸目标尺寸**：所有可点击元素的触摸目标至少 48dp，图片必须有 `contentDescription`。Why： accessibility 失败会排除部分用户，并在某些市场被商店拒绝。
10. **新增逻辑有测试**：新增业务逻辑必须伴随单元测试；新增 UI 流至少有一个 Espresso/Compose UI 测试。Why：未经测试的代码在大型项目中退化极快。

### 推广与执行策略
- **首次发布**：在团队周会上逐条讲解清单，结合近期线上事故说明 Why。
- **工具化**：将清单中的部分条目转化为自定义 Lint 规则（如主线程安全、资源关闭），实现自动化检查。
- **PR Template**：在 GitHub/GitLab 的 PR 模板中嵌入清单链接，要求提交者在创建 PR 时自检。
- **月度回顾**：每月抽取 1-2 个典型案例，在团队内部分享 "Review 中发现的高风险问题"。

### 常见错误提醒
- 清单条目过于抽象（如“代码要优雅”），reviewer 无法落地检查。
- 清单超过 15 条，导致 reviewer 疲劳，最终流于形式。

## 习题五参考答案

### 分阶段落地策略

**1. 处理历史警告**
运行 `./gradlew lintDebug` 生成 `lint-baseline.xml`，将现有的 800+ 条警告全部记录到 baseline 中。然后在 `build.gradle` 中配置：

```groovy
android {
    lintOptions {
        baseline file("lint-baseline.xml")
        warningsAsErrors true
    }
}
```

这样，CI 只会对 **新增** 的警告报错，历史警告被 baseline 屏蔽。

**2. 确保零新增**
- 在 CI 中强制执行 `warningsAsErrors true`。
- 每次 PR 必须通过 Lint 检查才能合并。
- 在 PR 描述中要求作者说明是否引入了新的 Lint 警告。

**3. 逐步消减 baseline**
- 第 1 个月：将 baseline 中按严重级别分类，优先修复 `ERROR` 和 `WARNING` 级别的问题，目标消减 30%。
- 第 2 个月：按模块分配修复任务，每个业务模块负责清理自己引入的 baseline 条目，目标再消减 40%。
- 第 3 个月：清理剩余的 `INFORMATIONAL` 级别问题，并删除 baseline 文件，实现真正的零警告。

### 常见错误提醒
- 生成 baseline 后不再维护，导致 baseline 文件越来越庞大，新警告隐藏在旧警告中。
- 一次性要求团队修复所有 800+ 警告，导致开发者抵触情绪强烈，项目进度受阻。
