# 第五十五天：项目收尾 — 文档整理、代码清理与 APK 发布准备

## 学习目标

1. 掌握 Android 项目发布前的完整检查清单，覆盖技术、安全、合规、体验四个维度。
2. 学会编写清晰、专业的技术文档和 README，能够向其他开发者或面试官清晰传达项目价值。
3. 深入理解 APK/AAB 签名机制、ProGuard/R8 混淆规则验证、mapping.txt 归档管理。
4. 掌握版本号管理策略，能够设计自动化的版本递增和 Git Tag 生成流程。
5. 理解应用商店上架流程（Google Play / 国内渠道），以及不同渠道包的管理策略。

---

## 核心概念一：发布前检查清单

### 1.1 技术维度

- [ ] Release 构建通过，无编译错误和 Lint Fatal 错误。
- [ ] ProGuard/R8 规则验证通过：对 Release 包运行 smoke test，确保核心功能未因混淆而崩溃。
- [ ] 内存泄漏检测通过：LeakCanary 在 debug 构建中无报警，Monkey 测试 release 包无 OOM。
- [ ] 关键路径已覆盖单元测试：Feed 加载、搜索、收藏、详情页的核心逻辑有测试保护。
- [ ] 崩溃上报 SDK（Firebase Crashlytics / Bugly）已接入并验证：手动触发一次测试崩溃，确认报告能在后台看到。
- [ ] 第三方 SDK 的 release key 已替换：debug key 和 release key 分离，避免线上数据污染。

### 1.2 安全维度

- [ ] 日志级别调整为 ERROR/WARN，移除敏感信息打印（如用户 token、密码、IMEI）。
- [ ] 网络请求使用 HTTPS，禁止明文 HTTP 传输（Android 9+ 默认禁止）。
- [ ] 本地存储的敏感数据已加密：如用户 token 使用 EncryptedSharedPreferences 存储。
- [ ] 签名 keystore 和密码未入仓：通过环境变量或密钥管理服务注入。

### 1.3 合规维度

- [ ] 隐私政策链接已在应用内展示。
- [ ] 敏感权限（如位置、相机、存储）的使用场景已说明，且符合最小必要原则。
- [ ] 用户同意隐私政策前，未调用任何第三方 SDK 的初始化方法。
- [ ] 应用内未包含未声明的 SDK 或热修复框架（部分应用商店要求提前备案）。

### 1.4 体验维度

- [ ] 低端设备（Android 8.1, 2GB RAM）上的最终验证通过。
- [ ] 深色模式、横竖屏切换、系统字体大小调整后的 UI 适配通过。
- [ ] 推送通知、DeepLink、分享等外部入口功能验证通过。

---

## 核心概念二：代码清理与文档编写

### 2.1 代码清理

- **移除未使用资源**：使用 Lint `UnusedResources` 扫描并删除未引用的图片、布局、字符串、颜色定义。
- **删除 debug 日志和 mock 数据**：`Log.d`、`System.out.println`、测试用的假数据服务器地址。
- **统一代码格式化**：使用 ktlint / google-java-format 统一团队代码风格。
- **清理 TODO 和 FIXME**：已完成的删除，未完成的转为 GitHub Issue 或内部工单。

### 2.2 README 编写规范

一份优秀的 README 应包含以下章节：

1. **项目简介**：一句话概括项目价值，列出核心功能。
2. **技术栈与架构图**：列出主要依赖版本，附上一张架构图或模块说明图。
3. **构建说明**：环境要求（JDK 版本、Android Studio 版本）、签名配置方式、如何运行测试。
4. **模块结构说明**：解释 `app`、`core:*`、`feature:*` 各模块的职责。
5. **截图或 GIF 演示**：展示 Feed 列表、详情页、搜索、收藏等核心页面。
6. **贡献者指南**：链接到 `CONTRIBUTING.md`。
7. **开源协议**：链接到 `LICENSE` 文件。

---

## 核心概念三：签名与分发

### 3.1 APK/AAB 签名

Android 要求所有发布到应用商店的包必须经过数字签名。签名配置应从环境变量读取密码：

```groovy
android {
    signingConfigs {
        release {
            storeFile file(RELEASE_STORE_FILE)
            storePassword System.getenv("RELEASE_STORE_PASSWORD") ?: RELEASE_STORE_PASSWORD
            keyAlias RELEASE_KEY_ALIAS
            keyPassword System.getenv("RELEASE_KEY_PASSWORD") ?: RELEASE_KEY_PASSWORD
        }
    }
    buildTypes {
        release {
            signingConfig signingConfigs.release
            minifyEnabled true
            proguardFiles getDefaultProguardFile('proguard-android-optimize.txt'), 'proguard-rules.pro'
        }
    }
}
```

### 3.2 ProGuard/R8 与 mapping.txt

- **混淆验证**：Release 包必须经过 smoke test，覆盖所有使用反射、Gson/Retrofit 接口、JNI 调用的路径。
- **mapping.txt 归档**：每次 Release 构建后，将 `app/build/outputs/mapping/release/mapping.txt` 重命名为 `mapping-v{versionName}.txt`，上传到内部存储或 artifact 仓库。
- **崩溃还原**：线上崩溃堆栈若经过混淆，必须使用对应版本的 mapping.txt 通过 `retrace` 工具还原。

### 3.3 AAB 与 Google Play

Google Play 要求上传 AAB（Android App Bundle），而非 APK。AAB 的优势：

- **动态交付**：Play 根据用户设备配置（CPU 架构、语言、屏幕密度）只下载所需的 APK 分片，减少安装包大小。
- **动态功能模块**：支持按需下载 Dynamic Feature Modules。

上传 AAB 可使用 `gradle-play-publisher` 插件或 Fastlane 自动化。

---

## 核心概念四：版本号管理

### 4.1 版本号策略

推荐采用语义化版本（Semantic Versioning）：`MAJOR.MINOR.PATCH`。

- **MAJOR**：不兼容的 API 变更或重大产品改版。
- **MINOR**：新增功能，向下兼容。
- **PATCH**：Bug 修复，向下兼容。

`versionCode` 采用单调递增的整数（如时间戳或构建号），`versionName` 采用语义化版本（如 `1.2.3`）。

### 4.2 自动化版本脚本

```bash
#!/bin/bash
# bump_version.sh

VERSION_NAME=$1
VERSION_CODE=$(date +%s)

sed -i '' "s/versionCode .*/versionCode $VERSION_CODE/g" app/build.gradle
sed -i '' "s/versionName .*/versionName \"$VERSION_NAME\"/g" app/build.gradle

git add .
git commit -m "Release $VERSION_NAME"
git tag "v$VERSION_NAME"

echo "## Release $VERSION_NAME" > release_notes.md
echo "- versionCode: $VERSION_CODE" >> release_notes.md
echo "- Date: $(date)" >> release_notes.md
echo "- Changes:" >> release_notes.md
echo "  - " >> release_notes.md
```

---

## 源码分析/实战分析

### APK 签名机制

Android 使用 JAR 签名（v1）和 APK 签名方案 v2/v3。v1 签名基于 `META-INF/CERT.RSA` 和 `MANIFEST.MF`，v2/v3 签名基于整个 APK 文件的哈希，提供更快的安装验证和更强的完整性保护。Release 构建应同时启用 v1 + v2（或 v3），以兼容旧设备和最新安全特性。

### R8 混淆与内联

R8 是 Android 的代码压缩和混淆工具，它整合了 ProGuard 的功能并优化了性能。R8 会：

1. **压缩（Shrinking）**：移除未使用的类、字段、方法。
2. **优化（Optimization）**：内联方法、移除死代码、简化控制流。
3. **混淆（Obfuscation）**：缩短类名、方法名、字段名。
4. **预校验（Preverification）**：为 Dalvik/ART 插入预校验信息。

过度激进的优化可能导致反射调用失败，因此需要仔细维护 `proguard-rules.pro` 中的 keep 规则。

---

## 最佳实践

1. **签名密码绝不入仓**：使用 `gradle.properties` 读取环境变量，本地开发通过 `local.properties` 覆盖，CI 通过 Secrets 注入。
2. **Release 构建必须与 CI 产物一致**：禁止本地手动发包，所有 Release 包必须从 CI 流水线生成，确保可复现构建。
3. **建立版本号规范和 Git Tag 机制**：每次 Release 自动打 Tag，便于后续追溯和回滚。
4. **发布前在低端设备上验证**：高端设备上运行流畅不代表低端设备没问题，建议在 Android 8.1 + 2GB RAM 的设备上做最终验证。
5. **mapping.txt 与版本号绑定归档**：线上崩溃还原的必备条件，缺失 mapping 会导致问题无法定位。
6. **多渠道包管理**：如果应用需要分发到多个国内渠道（华为、小米、OPPO、Vivo），使用 Walle / VasDolly 等渠道包工具，避免为每个渠道重新编译。
7. **Release Note 模板化**：每次发布前按功能、修复、优化、已知问题分类整理 Release Note，提升用户和测试团队的沟通效率。
8. **建立发布审批流程**：每次发布前由技术负责人、测试负责人、产品经理三方签字确认，避免未经充分测试的版本上线。

---

## 常见坑点

1. **debug 签名残留到 release build**：`signingConfig` 错误配置为 debug，导致应用商店拒绝上架或安全扫描不通过。
2. **`applicationIdSuffix ".debug"` 未移除**：debug 构建使用了不同的 applicationId，导致推送 SDK 的 appId 不匹配，release 包收不到推送。
3. **混淆后的崩溃堆栈未保存 mapping.txt**：线上问题无法还原，开发和运维互相推诿。
4. **本地测试数据未清理**：release 包中夹带 mock 服务器地址或测试账号密码，存在严重安全隐患。
5. **ProGuard 规则遗漏反射类**：Gson 解析的 DTO、Retrofit 接口、EventBus 订阅方法等未 keep，导致 Release 包运行时崩溃。
6. **未验证 Release 包的核心路径**：Release 构建通过了编译，但 smoke test 未覆盖核心功能，上线后才发现收藏按钮点击崩溃。
7. **版本号重复或回退**：`versionCode` 未单调递增，导致应用商店拒绝上传或用户无法收到更新。
8. **CI 构建环境与本地环境不一致**：CI 使用了不同的 Gradle 版本或 JDK 版本，导致 CI 构建的 release 包与本地测试结果不一致。

---

## 知识延伸

- **Google Play App Signing**：Google Play 提供托管签名服务，开发者上传的签名密钥由 Google 保管，支持密钥升级和丢失恢复。
- **SLSA 与可复现构建**：软件供应链安全（SLSA）要求构建过程可审计、可复现。Android 项目可通过固定依赖版本、使用 Docker 化构建环境、签名构建产物来提升供应链安全。
- **国内渠道包合规**：国内主流应用商店（华为、小米、OPPO、Vivo）对应用权限、隐私政策、SDK 备案有严格要求，上架前需仔细阅读各商店的审核指南。
- **热修复与动态更新**：Tinker、Sophix 等热修复方案可以在不重新发版的情况下修复线上 bug，但部分应用商店禁止或限制热修复框架的使用，需提前了解平台政策。
- **App Bundle 与动态功能模块**：AAB 不仅支持动态交付，还支持 Dynamic Feature Modules。对于功能庞大的应用，可以将非核心功能拆分为动态模块，按需下载，显著降低初始安装包大小。
