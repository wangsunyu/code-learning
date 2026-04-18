# 第四十九天 作业批改标准

## 评分维度（满分 100）

| 维度 | 权重 | 评分标准 |
|------|------|----------|
| Workflow 完整性 | 25% | PR/Merge/Nightly 三个场景覆盖完整，阶段划分合理，触发条件正确。 |
| 构建速度优化 | 20% | 缓存配置正确（wrapper + caches + build-cache），禁用 Daemon，并行化任务。 |
| 质量门禁配置 | 20% | Lint 阻断、JaCoCo 覆盖率、SonarQube/Codecov 集成逻辑清晰。 |
| 安全与密钥管理 | 20% | 无任何硬编码密钥，正确使用 Secrets 注入 Firebase Token 和签名密码。 |
| 文档与可维护性 | 15% | Workflow 注释完整，步骤命名清晰，错误处理到位。 |

---

## 逐题讲解

### 练习 1：编码题 — 编写完整的多环境 GitHub Actions Workflow

#### 参考答案骨架

**pr-check.yml（Pull Request 快速检查）**

```yaml
name: PR Check
on:
  pull_request:
    branches: [main]

jobs:
  pr-check:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          java-version: '17'
          distribution: 'temurin'
      - uses: actions/cache@v4
        with:
          path: |
            ~/.gradle/caches
            ~/.gradle/wrapper
          key: ${{ runner.os }}-gradle-${{ hashFiles('**/*.gradle*', '**/gradle-wrapper.properties') }}
      - name: Lint
        run: ./gradlew --no-daemon lintDebug
      - name: Unit Tests
        run: ./gradlew --no-daemon testDebugUnitTest
      - name: Assemble Debug
        run: ./gradlew --no-daemon assembleDebug
      - uses: actions/upload-artifact@v4
        with:
          name: debug-apk
          path: app/build/outputs/apk/debug/*.apk
```

**merge-ci.yml（合并到 main 后的完整流水线）**

```yaml
name: Merge CI
on:
  push:
    branches: [main]

jobs:
  build-and-distribute:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          java-version: '17'
          distribution: 'temurin'
      - uses: actions/cache@v4
        with:
          path: |
            ~/.gradle/caches
            ~/.gradle/wrapper
          key: ${{ runner.os }}-gradle-${{ hashFiles('**/*.gradle*', '**/gradle-wrapper.properties') }}
      - name: Lint
        run: ./gradlew --no-daemon lintDebug
      - name: Unit Tests
        run: ./gradlew --no-daemon testDebugUnitTest
      - name: Coverage Report
        run: ./gradlew --no-daemon jacocoDebugReport
      - name: Upload Coverage to Codecov
        uses: codecov/codecov-action@v3
        with:
          files: app/build/reports/jacoco/jacocoDebugReport/jacocoDebugReport.xml
      - name: Assemble Debug
        run: ./gradlew --no-daemon assembleDebug
      - name: Upload to Firebase App Distribution
        uses: wzieba/Firebase-Distribution-Github-Action@v1
        with:
          appId: ${{ secrets.FIREBASE_APP_ID }}
          serviceCredentialsFileContent: ${{ secrets.FIREBASE_SERVICE_ACCOUNT }}
          groups: testers
          file: app/build/outputs/apk/debug/app-debug.apk
```

**nightly.yml（夜间全量测试）**

```yaml
name: Nightly Build
on:
  schedule:
    - cron: '0 2 * * *'

jobs:
  instrumentation-test:
    runs-on: macos-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          java-version: '17'
          distribution: 'temurin'
      - uses: actions/cache@v4
        with:
          path: |
            ~/.gradle/caches
            ~/.gradle/wrapper
          key: ${{ runner.os }}-gradle-${{ hashFiles('**/*.gradle*', '**/gradle-wrapper.properties') }}
      - name: Run Instrumentation Tests
        uses: reactivecircus/android-emulator-runner@v2
        with:
          api-level: 29
          script: ./gradlew --no-daemon connectedDebugAndroidTest
      - uses: actions/upload-artifact@v4
        with:
          name: instrumentation-reports
          path: app/build/reports/androidTests/
```

#### 核心思路分析
- PR 流水线追求"快速失败"，只运行 Lint + Unit Test + Debug Build，避免模拟器测试。
- Merge 流水线在 PR 基础上增加覆盖率上报和 Firebase 分发，确保 main 分支的构建始终可用。
- Nightly 流水线使用 `macos-latest` 运行模拟器（硬件加速支持更好），全量 instrumentation 测试不影响日常开发效率。

#### 常见错误提醒
- 忘记在 `./gradlew` 后加 `--no-daemon`，导致 CI 中残留 Daemon 进程，构建不稳定。
- 缓存 key 只包含 `build.gradle`，未包含 `gradle-wrapper.properties`，导致 Gradle 版本升级后缓存失效。
- 将 Firebase 的 `serviceCredentialsFileContent` 直接写在 workflow 文件中，存在严重泄露风险。

---

### 练习 2：源码阅读题 — Gradle Daemon 与 CI 构建稳定性

#### 参考答案
1. **Gradle Daemon 的设计初衷**：Daemon 是一个常驻后台的 JVM 进程，避免了每次构建时重新启动 JVM、加载类、解析 Gradle 脚本的开销。它通过内存缓存（编译类、依赖图、任务图）显著加速本地增量构建。
2. **CI 中建议关闭 Daemon 的原因**：CI Runner 通常是临时虚拟机，构建结束后即销毁，Daemon 的复用价值极低；同时，Daemon 可能因内存泄漏、文件锁未释放、环境变量未刷新等问题导致后续构建失败或结果不一致。
3. **Configuration Cache 与 Build Cache**：
   - Configuration Cache 缓存的是 Gradle 配置阶段的输出（项目结构、任务图），下次构建可直接复用，跳过配置阶段。
   - Build Cache 缓存的是单个任务的输出（如编译后的 class 文件、打包后的 APK），跨项目、跨机器均可复用。
   - CI 中的收益：Configuration Cache 对固定结构的项目加速明显；Build Cache 配合远程缓存服务可大幅提速。
   - 潜在风险：某些插件或自定义任务未声明完整输入输出，可能导致缓存命中但结果错误，需通过 `--scan` 仔细验证。

#### 常见错误提醒
- 混淆 Configuration Cache 和 Build Cache 的作用范围，认为 Build Cache 也能跳过配置阶段。
- 在 CI 中盲目开启 Configuration Cache 但未验证插件兼容性，导致构建结果异常。

---

### 练习 3：设计分析题 — 质量门禁策略设计

#### 参考答案骨架

**门禁指标**：
1. 新增代码行覆盖率 >= 60%
2. 新增代码无阻断（Blocker）和严重（Critical）级别问题
3. 代码重复率 < 3%
4. 技术债务比率（Technical Debt Ratio）< 5%

**渐进式落地计划**：
- 第 1 个月：仅作为参考，不阻断合并，收集基线数据，生成 `lint-baseline.xml` 和 SonarQube 基线。
- 第 2-3 个月：启用"新增代码无阻断/严重问题"和"Lint 零 fatal"门禁，允许历史债务存在。
- 第 4-6 个月：逐步提升覆盖率阈值（从 40% 提升到 60%），对核心模块（如 network、db）要求更高。
- 第 7 个月起：全量代码技术债务比率纳入考核，每季度设定降债目标。

**冲突解决机制**：
- 绕过门禁必须满足以下条件之一：紧急线上修复、第三方 SDK 引入的不可修复警告、SonarQube 误报。
- 审批流程：由 PR 作者在 PR 描述中说明原因，@ 两名资深开发（Senior+）Review 并批准，最后由技术负责人确认。

#### 常见错误提醒
- 一次性设定过高的门禁标准（如覆盖率 80%），导致团队疲于应付，反而降低开发效率。
- 未建立绕过机制，遇到紧急 bugfix 时无法快速合并。

---

### 练习 4：场景思考题 — CI 构建耗时异常排查

#### 参考答案
可能导致构建时间暴涨的 5 个原因及排查方法：

1. **依赖版本冲突导致 Gradle 解析耗时增加**
   - 排查：运行 `./gradlew app:dependencies --configuration debugRuntimeClasspath | grep -i conflict`，查看依赖树中是否存在多个版本的同一库。

2. **某个 Gradle 任务因输入输出声明不当而无法命中缓存**
   - 排查：使用 Gradle Build Scan（`./gradlew --scan`）查看任务执行时间，定位耗时异常的任务。

3. **Lint 规则升级或新增了大量检查项**
   - 排查：对比前后两次构建的 Lint 报告，查看检查的文件数和规则数是否显著增加。

4. **CI Runner 的磁盘 I/O 性能下降或 CPU 被其他任务抢占**
   - 排查：查看 GitHub Actions 的 job 日志，观察每个步骤的耗时分布；若所有步骤均变慢，可能是 Runner 资源问题。

5. **代码中引入了大量生成的代码（如 Protocol Buffers、DataBinding）**
   - 排查：检查 `build/generated` 目录的大小变化，或查看 `kaptDebugKotlin` / `dataBindingGenBaseClassesDebug` 任务的耗时。

#### 常见错误提醒
- 仅关注 Gradle 缓存是否命中，忽略了任务本身因输入变化而必须重新执行。
- 未使用 Build Scan 等工具，仅凭猜测定位问题，效率低下。

---

### 练习 5：项目实战题 — 为新闻客户端配置完整的发布流水线

#### 参考答案骨架

**流水线阶段图**：

```
代码提交 -> PR Check (Lint + Unit Test) -> 合并到 main
    -> Nightly (Instrumentation Test)
    -> Release Tag 触发
        -> Release Build (签名 + ProGuard)
        -> Mapping 归档
        -> AAB 上传 Google Play Internal Testing
        -> 版本号递增 + Git Tag
```

**各阶段说明**：
- 输入：Git 仓库代码、签名 keystore（Secrets）、Google Play 服务账号（Secrets）。
- 输出：Release AAB、mapping.txt、版本号更新提交、Git Tag。
- 关键工具：Gradle（构建）、jarsigner/Gradle signingConfigs（签名）、gradle-play-publisher（上传 Google Play）。

**签名与 Mapping 归档**：
- 签名密码从环境变量读取：`storePassword System.getenv("RELEASE_STORE_PASSWORD")`。
- 每次 Release 构建后，将 `app/build/outputs/mapping/release/mapping.txt` 重命名为 `mapping-v{versionName}.txt` 并上传到内部存储或 artifact。

**可复现构建**：
- 固定 Gradle 版本、Android Gradle Plugin 版本、NDK 版本。
- 在 CI 和本地使用相同的 `local.properties` 或环境变量注入签名配置。
- 禁用非确定性优化（如 ProGuard 的 `-dontobfuscate` 在测试环境中使用，Release 中保留混淆但固定 seed）。

#### 常见错误提醒
- 本地手动构建的 APK 与 CI 构建的 APK 签名不一致，导致应用商店拒绝上架。
- mapping.txt 未与版本号绑定归档，线上崩溃后无法还原堆栈。

---

### 练习 6：编码题 — JaCoCo 覆盖率配置与排除规则

#### 参考答案骨架（Kotlin DSL）

```kotlin
plugins {
    jacoco
}

android {
    buildTypes {
        getByName("debug") {
            isTestCoverageEnabled = true
        }
    }
}

tasks.register<JacocoReport>("jacocoDebugReport") {
    dependsOn("testDebugUnitTest")

    reports {
        xml.required.set(true)
        html.required.set(true)
    }

    val fileFilter = listOf(
        "**/R.class",
        "**/R$*.class",
        "**/BuildConfig.*",
        "**/Manifest*.*",
        "**/*Test*.*",
        "android/**/*.*",
        "**/databinding/**/*.*",
        "**/*Binding*.*",
        "**/Dagger*.*",
        "**/Hilt_*.*",
        "**/*_Factory*.*",
        "**/*_MembersInjector*.*",
        "**/Room*.*"
    )

    val debugTree = fileTree("${buildDir}/tmp/kotlin-classes/debug") {
        exclude(fileFilter)
    }
    val javaDebugTree = fileTree("${buildDir}/intermediates/javac/debug") {
        exclude(fileFilter)
    }

    sourceDirectories.setFrom(files("src/main/java", "src/main/kotlin"))
    classDirectories.setFrom(files(debugTree, javaDebugTree))
    executionData.setFrom(fileTree(buildDir) {
        include("jacoco/testDebugUnitTest.exec")
    })
}

tasks.register<JacocoCoverageVerification>("jacocoDebugCoverageVerification") {
    dependsOn("jacocoDebugReport")
    violationRules {
        rule {
            limit {
                counter = "LINE"
                minimum = "0.60".toBigDecimal()
            }
            limit {
                counter = "BRANCH"
                minimum = "0.50".toBigDecimal()
            }
        }
    }
}
```

#### 常见错误提醒
- 未排除 generated 目录，导致 Hilt/Room 生成的代码拉低覆盖率，团队对覆盖率指标失去信心。
- `executionData` 路径配置错误，导致 JaCoCo 找不到 `.exec` 文件，报告为空。

---

### 练习 7：场景思考题 — CI 安全与密钥管理

#### 参考答案
1. **GitHub Secrets 的加密和访问控制**：Secrets 以加密形式存储，只能由具有仓库写权限（Write/Admin/Maintain）的角色在 workflow 中通过 `${{ secrets.XXX }}` 引用。具有 Read 权限的用户无法读取 Secrets 的值，但可以通过修改 workflow 将 Secrets 打印到日志或发送到外部服务器来间接窃取。
2. **专业密钥管理方案**：
   - AWS KMS / Google Cloud KMS：提供硬件安全模块（HSM）支持，支持密钥轮换、细粒度 IAM 控制。
   - HashiCorp Vault：动态生成短期凭证，支持审计日志和访问策略，适合多云环境。
   - 优势：相比 GitHub Secrets，这些方案支持更细粒度的访问控制、密钥轮换、审计追踪，且与云基础设施深度集成。
3. **离职员工的防范措施**：
   - 立即撤销其 GitHub 仓库访问权限。
   - 轮换所有可能被其接触的 Secrets（Firebase Token、签名密码、API Key）。
   - 审查该员工在职期间的所有 workflow 修改记录，确认无恶意代码注入。
   - 对 CI/CD 流水线实施最小权限原则，限制 Secrets 的使用范围。

#### 常见错误提醒
- 认为 GitHub Secrets 绝对安全，忽略了具有写权限的用户可通过修改 workflow 泄露 Secrets。
- 离职后未及时轮换密钥，存在长期安全隐患。
