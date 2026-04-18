# 第五十五天习题逐题讲解与评分标准

## 评分标准（共 8 题，满分 100 分）

| 维度 | 权重 | 说明 |
|------|------|------|
| 检查清单完整性 | 20% | 四个维度覆盖完整，检查方法具体可执行，阻断项/建议项区分合理 |
| README 质量 | 15% | 结构清晰，内容完整，模块说明和构建步骤易于理解 |
| 签名配置 | 15% | 环境变量、local.properties、CI Secrets 三层注入逻辑正确，缺失时给出明确错误 |
| 版本管理 | 15% | 脚本功能完整，versionCode 单调递增原则说明清晰 |
| 场景分析 | 15% | smoke test 原因分析到位，CI 自动触发方案可行 |
| mapping/多渠道/流程设计 | 20% | 存储方案比较合理，retrace 命令正确，多渠道配置可落地，发布审批流程设计完善 |

---

## 习题 1：发布检查清单

### 参考答案

**技术维度**：
1. Release 构建通过 — 运行 `./gradlew assembleRelease` 成功。（阻断项）
2. Lint 零 fatal — 运行 `./gradlew lintRelease`，fatal 错误数为 0。（阻断项）
3. 单元测试通过 — 运行 `./gradlew testReleaseUnitTest`，失败数为 0。（阻断项）
4. ProGuard smoke test 通过 — 在 release 包上运行核心路径（Feed、详情、搜索、收藏），无崩溃。（阻断项）
5. 崩溃上报 SDK 已验证 — 手动触发测试崩溃，后台能看到报告。（建议项）

**安全维度**：
1. 无敏感日志 — 全局搜索 `Log.d`、`System.out.print`，确认无 token/密码打印。（阻断项）
2. HTTPS 强制启用 — `network_security_config.xml` 中无 `cleartextTrafficPermitted="true"`。（阻断项）
3. 签名密码未入仓 — 检查 Git 历史，确认无 keystore 密码提交记录。（阻断项）
4. 本地敏感数据已加密 — token 使用 EncryptedSharedPreferences 存储。（建议项）

**合规维度**：
1. 隐私政策链接可访问 — 点击应用内链接，确认页面正常打开。（阻断项）
2. 敏感权限说明完整 — 检查应用商店后台的权限说明是否与代码中一致。（建议项）
3. 第三方 SDK 初始化时机合规 — 确认用户同意隐私政策前未初始化统计/推送 SDK。（阻断项）
4. 应用内未包含未声明 SDK — 扫描依赖树，确认所有 SDK 已在隐私政策中披露。（建议项）

**体验维度**：
1. 低端设备验证 — 在 Android 8.1 + 2GB RAM 设备上运行 15 分钟，无 ANR/OOM。（建议项）
2. 深色模式适配 — 开启系统深色模式，检查所有页面无明显的颜色冲突。（建议项）
3. DeepLink 验证 — 通过 adb 命令测试跳转。（建议项）
4. 推送通知验证 — 发送测试推送，点击后正确跳转到目标页面。（建议项）

### 核心思路分析

- 阻断项是发布前必须通过的硬性条件，任何一项失败都意味着存在严重的技术、安全或合规风险。
- 建议项是提升用户体验和稳定性的加分项，未通过时需要记录并评估是否可以在后续补丁中修复。

### 常见错误提醒

- 检查清单过于笼统（如"确保没有 bug"），缺乏具体的检查方法和工具。
- 未区分阻断项和建议项，导致清单失去优先级指导意义。

---

## 习题 2：README 编写

### 参考答案

```markdown
# 新闻客户端

一款基于 Android Jetpack + RxJava + MVVM 架构的新闻资讯阅读应用。

## 核心功能
- 首页 Feed 流：支持分类切换、下拉刷新、上拉加载更多
- 资讯详情：本地缓存优先、静默网络更新、DeepLink 支持
- 搜索发现：Debounce 搜索、历史记录、热门搜索
- 收藏与阅读历史：离线阅读、乐观更新、后台同步
- 用户中心：夜间模式、字体大小调节、推送开关

## 技术栈

| 层级 | 技术 |
|------|------|
| 语言 | Java 17 |
| 架构 | MVVM + Repository |
| 网络 | Retrofit 2 + OkHttp 3 |
| 图片 | Glide 4 |
| 数据库 | Room 2 |
| DI | Hilt |
| 分页 | Paging 3 |
| 导航 | Jetpack Navigation |

## 模块结构

```
app/                    — 应用壳模块
core/
  ├── network/          — 网络层封装
  ├── db/               — Room 数据库
  ├── ui/               — 共享 UI 组件
  └── navigation/       — 跨模块导航接口
feature/
  ├── feed/             — Feed 列表
  ├── detail/           — 详情页
  ├── search/           — 搜索页
  └── collection/       — 收藏与历史
```

## 构建步骤

1. 环境要求：JDK 17、Android Studio Hedgehog 或更高版本
2. 克隆项目后，在根目录创建 `local.properties`，配置 SDK 路径
3. （可选）配置签名：在 `~/.gradle/gradle.properties` 中设置 release keystore 路径和密码
4. 运行测试：`./gradlew testDebugUnitTest`
5. 构建 Debug APK：`./gradlew assembleDebug`
6. 构建 Release AAB：`./gradlew bundleRelease`

## 主要依赖版本

- Gradle: 8.4
- Android Gradle Plugin: 8.2.0
- JDK: 17
- Retrofit: 2.9.0
- Room: 2.6.1
- Paging: 3.2.1

## 截图

（待补充：首页 Feed 列表、详情页、搜索页、收藏页）

## 开源协议

[MIT](LICENSE)
```

### 核心思路分析

- README 是项目的门面，应该让新加入的开发者或面试官在 3 分钟内了解项目的技术栈、架构和构建方式。
- 模块结构图可以帮助读者快速定位代码，尤其是多模块项目。

### 常见错误提醒

- README 缺少构建步骤或依赖版本说明，导致其他开发者无法快速上手。
- 模块结构描述不清，未说明 feature 模块之间的依赖隔离规则。

---

## 习题 3：签名配置

### 参考答案

```groovy
// 从 local.properties 或环境变量读取签名配置
Properties localProps = new Properties()
File localPropsFile = rootProject.file('local.properties')
if (localPropsFile.exists()) {
    localPropsFile.withInputStream { localProps.load(it) }
}

def getSigningProp(String name, String envName) {
    return localProps.getProperty(name) ?: System.getenv(envName)
}

android {
    signingConfigs {
        release {
            def storeFilePath = getSigningProp('RELEASE_STORE_FILE', 'RELEASE_STORE_FILE')
            def storePassword = getSigningProp('RELEASE_STORE_PASSWORD', 'RELEASE_STORE_PASSWORD')
            def keyAlias = getSigningProp('RELEASE_KEY_ALIAS', 'RELEASE_KEY_ALIAS')
            def keyPassword = getSigningProp('RELEASE_KEY_PASSWORD', 'RELEASE_KEY_PASSWORD')

            if (!storeFilePath || !storePassword || !keyAlias || !keyPassword) {
                throw new GradleException(
                    "Release signing config is incomplete. " +
                    "Please set RELEASE_STORE_FILE, RELEASE_STORE_PASSWORD, " +
                    "RELEASE_KEY_ALIAS, and RELEASE_KEY_PASSWORD in local.properties or environment variables."
                )
            }

            this.storeFile = file(storeFilePath)
            this.storePassword = storePassword
            this.keyAlias = keyAlias
            this.keyPassword = keyPassword
        }
    }
    buildTypes {
        release {
            signingConfig signingConfigs.release
        }
    }
}
```

### 核心思路分析

- 优先级：`local.properties` > 环境变量 > `gradle.properties`。这样可以在本地开发时方便覆盖，CI 构建时通过 Secrets 注入。
- 缺失配置时必须抛出明确的 `GradleException`，而不是静默回退到 debug 签名。静默失败会导致 release 包实际上未使用 release 签名，上架后被拒。

### 常见错误提醒

- 签名密码硬编码在 `build.gradle` 中，存在严重安全隐患。
- 签名配置缺失时静默回退到 debug 签名，导致 release 包实际上未使用 release 签名。

---

## 习题 4：版本管理脚本

### 参考答案

```bash
#!/bin/bash
set -e

VERSION_NAME=$1
if [ -z "$VERSION_NAME" ]; then
    echo "Usage: ./bump_version.sh <VERSION_NAME>"
    exit 1
fi

VERSION_CODE=$(date +%s)

# macOS 使用 -i ''，Linux 使用 -i
sed -i.bak "s/versionCode .*/versionCode $VERSION_CODE/g" app/build.gradle
sed -i.bak "s/versionName .*/versionName \"$VERSION_NAME\"/g" app/build.gradle
rm -f app/build.gradle.bak

git add app/build.gradle
git commit -m "Release $VERSION_NAME (versionCode $VERSION_CODE)"
git tag "v$VERSION_NAME"

cat > release_notes.md <<EOF
## Release $VERSION_NAME
- versionCode: $VERSION_CODE
- Date: $(date +%Y-%m-%d)
- Changes:
  - 
EOF

echo "Release $VERSION_NAME created with versionCode $VERSION_CODE"
```

**versionCode 必须单调递增的原因**：
- Android 系统通过 `versionCode` 判断应用版本新旧，只有 `versionCode` 更高时才会认为需要更新。
- 如果 `versionCode` 回退，已安装高 versionCode 的用户将无法收到低 versionCode 版本的更新，应用商店也会拒绝上传。

### 核心思路分析

- `versionCode` 使用 Unix 时间戳可以确保单调递增，且与发布时间强关联，便于追溯。
- `versionName` 使用语义化版本（如 `1.2.3`）便于用户理解和沟通。

### 常见错误提醒

- `versionCode` 使用语义化版本号（如 10203），导致后续小版本更新时位数不够或比较逻辑混乱。
- 脚本未检查 `VERSION_NAME` 参数，直接执行导致生成空版本号。

---

## 习题 5：Release 构建后的 Smoke Test

### 参考答案

1. **debug 正常但 release 崩溃的 3 种可能原因**：
   - **ProGuard/R8 混淆了反射类或 Gson DTO**：release 包中类名被缩短，Gson 无法找到默认构造函数或字段名映射失败。
   - **debug 和 release 的依赖版本不同**：某些库在 release 构建中使用了不同的实现（如 debug 用 mock 服务器，release 用生产服务器）。
   - **签名或权限差异**：release 包使用了不同的签名，导致某些需要签名校验的 SDK（如地图、支付）初始化失败。

2. **Release smoke test 应覆盖的核心路径**：
   - 冷启动到 Feed 列表正常展示
   - 点击 Feed 项进入详情页，正文加载正常
   - 搜索关键词，结果列表正常展示
   - 点击收藏/取消收藏，状态更新正常
   - 从详情页返回 Feed 列表，状态保留
   - 深色模式切换，UI 无异常
   - 推送通知点击，正确跳转到详情页

3. **CI 中自动触发 release smoke test**：
   - 在 CI 的 Merge workflow 中增加 `assembleRelease` 步骤。
   - 使用 Firebase Test Lab 或自研云测平台上传 release APK，自动运行预定义的 instrumentation test 脚本。
   - 若 smoke test 失败，阻断 artifact 上传和应用商店分发。

### 核心思路分析

- Release 包与 Debug 包在代码压缩、混淆、签名、依赖注入等方面都可能存在差异，因此必须在 Release 包上做独立的 smoke test。
- CI 自动化 smoke test 是防止问题版本上线的最后一道防线。

### 常见错误提醒

- 只在 debug 包上测试，忽略了 R8/ProGuard 对 release 包的影响。
- smoke test 覆盖路径不足，未覆盖收藏、搜索等高频交互。

---

## 习题 6：mapping.txt 管理与崩溃还原

### 参考答案

**自动归档方案**：
1. CI 构建 release 包后，将 `app/build/outputs/mapping/release/mapping.txt` 复制并重命名为 `mapping-v{versionName}-vc{versionCode}.txt`。
2. 作为 CI artifact 上传，或推送到内部对象存储（如 AWS S3、阿里云 OSS、公司内部网盘）。

**存储方案比较**：

| 方案 | 优点 | 缺点 |
|------|------|------|
| CI Artifact | 与构建流程天然集成，免费 | 保留期限有限（GitHub Actions 默认 90 天） |
| 内部对象存储（S3/OSS） | 永久保存，访问控制灵活 | 需要额外维护存储桶和权限 |
| Git LFS | 与版本控制绑定，便于追溯 | 仓库体积膨胀，LFS 配额有限 |

**retrace 命令**：

```bash
$ANDROID_HOME/cmdline-tools/latest/bin/retrace \
  -verbose mapping.txt obfuscated_stacktrace.txt > original_stacktrace.txt
```

或使用 ProGuard 自带的 retrace.jar：

```bash
java -jar $ANDROID_HOME/tools/proguard/lib/retrace.jar mapping.txt obfuscated_stacktrace.txt
```

### 核心思路分析

- mapping.txt 是 release 包问题定位的"钥匙"，必须与版本号绑定并长期保存。
- 推荐使用 CI artifact + 对象存储的双保险方案：短期通过 CI artifact 快速获取，长期通过对象存储归档。

### 常见错误提醒

- mapping.txt 未与 versionName 绑定，导致多个版本的 mapping 文件混乱。
- 使用与崩溃版本不对应的 mapping.txt 还原堆栈，结果完全错误。

---

## 习题 7：多渠道包管理

### 参考答案

**选择 Walle 方案**：
- Walle 是美团开源的 Android 多渠道打包工具，通过修改 APK 的 ZIP 注释区写入渠道信息，无需重新编译，生成速度极快（秒级）。
- 相比 Gradle `productFlavors`，Walle 不会增加构建时间，也不会导致 APK 体积膨胀。

**Gradle 配置**：

```groovy
apply plugin: 'walle'

walle {
    apkOutputFolder = new File("${project.buildDir}/outputs/channels")
    apkFileNameFormat = '${appName}-${packageName}-${channel}-${versionName}-${versionCode}-${buildType}.apk'
    channelConfig = new File("${project.getProjectDir()}/channel")
}
```

**生成命令**：

```bash
./gradlew clean assembleReleaseChannels
```

其中 `channel` 文件内容：

```
huawei
xiaomi
oppo
vivo
```

**读取渠道标识**：

```java
String channel = WalleChannelReader.getChannel(context);
// 上报到埋点平台
Tracker.setChannel(channel);
```

### 核心思路分析

- Walle 的核心优势是"一次编译，秒级生成 N 个渠道包"，非常适合国内渠道众多的分发场景。
- 如果使用 `productFlavors`，每个渠道都需要重新编译，构建时间随渠道数线性增长，效率低下。

### 常见错误提醒

- 使用 `productFlavors` 为每个渠道重新编译，导致构建时间随渠道数线性增长。
- 渠道信息写入 `AndroidManifest.xml` 的 meta-data，容易被反编译获取，且需要重新编译。

---

## 习题 8：发布审批流程设计

### 参考答案

**完整流程**：

1. **功能开发完成** → 开发者自测通过 → 提交 Pull Request
   - 负责人：开发者
   - 验收标准：本地单元测试通过，Lint 无 fatal 错误

2. **Code Review** → 至少 1 名资深工程师审批通过
   - 负责人：技术 reviewer
   - 验收标准：代码符合规范，无明显的性能或安全问题

3. **合并到 Release 分支** → CI 自动构建 Release 包
   - 负责人：CI 系统
   - 验收标准：`assembleRelease` 成功，生成 APK/AAB 和 mapping.txt

4. **QA 测试** → 在 Release 包上执行功能测试、回归测试、兼容性测试
   - 负责人：测试工程师
   - 验收标准：测试用例通过率达到 95% 以上，无 P0/P1 级 bug

5. **产品经理验收** → 确认功能符合需求文档
   - 负责人：产品经理
   - 验收标准：核心功能与需求一致，UI 还原度达标

6. **发布审批** → 技术负责人 + 测试负责人 + 产品经理三方签字
   - 负责人：技术负责人
   - 验收标准：所有阻断项检查通过，已知问题已评估风险

7. **上架分发** → 上传到应用商店或灰度平台
   - 负责人：运维/发布专员
   - 验收标准：上传成功，商店后台显示版本信息正确

**阻断点设置**：
- CI 构建失败 → 阻断
- QA 测试发现 P0/P1 bug → 阻断
- 发布审批未通过 → 阻断

**紧急 Bug 修复的快速发版**：
- 启动" hotfix 流程"：跳过非核心路径的回归测试，但 Code Review 和发布审批环节不可跳过。
- 使用热修复框架（如 Tinker）进行线上紧急修复，避免重新发版（需符合应用商店政策）。
- 事后补充完整的测试报告和事故复盘文档。

### 核心思路分析

- 发布审批流程的目的是在效率和质量之间取得平衡。阻断点设置过多会降低发布效率，设置过少则容易让问题版本上线。
- 紧急修复场景下，可以适当压缩测试范围，但核心审批环节不能省略，这是防止二次事故的关键。

### 常见错误提醒

- 流程设计过于复杂，导致正常版本发布周期过长，团队抵触执行。
- 紧急修复时完全跳过审批流程，导致未经 review 的代码直接上线，引发二次事故。
