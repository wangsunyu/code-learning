# day-80 复习与自测

## 评分标准

| 项目 | 分值 | 说明 |
|------|------|------|
| Convention 插件理解 | 25 分 | 能说明 3 个插件的职责差异 |
| Flavor 枚举分析 | 25 分 | 能解释 E0YFL 的签名、platformType、相机权限配置 |
| 构建命令实践 | 25 分 | 能正确执行 assemble 和 checkSettingsBeanConfig |
| APK 输出与资源下载 | 25 分 | 能说明 configureOutputs 和 preBuild 资源下载逻辑 |
| **总分** | **100 分** | 80 分为合格线 |

## 参考答案

### 作业 1

- E0YFL 枚举项：`chery_mega_e0yfl_8295(signing = Signing.Mega8295, shortName = "e0yfl", platformType = "mega8295", enableCameraPermission = true)`（具体字段名以源码为准）。
- 共 **18 个** ProductFlavor 枚举项。
- `Mega8295` 对应 `keyAlias = "chery"`，密钥库文件 `mega_8295.keystore`。

> 项目源码位置：`build-logic/convention/src/main/kotlin/com/iflytek/autofly/buildlogic/Variants.kt`、`Signing.kt`

### 作业 2

- `tasks --all | grep assemble` 会列出所有 `assemble{Flavor}{BuildType}` 任务，共 18 × 3 = 54 个（含 minify）。
- `checkSettingsBeanConfig` 校验 SettingsBean 配置是否正确。
- E0YFL Debug 构建命令：`./gradlew assembleChery_mega_e0yfl_8295Debug -PskipResDownload`

> 如果构建失败，常见原因：缺少签名密钥库、JDK 版本不匹配、SO 库缺失。

### 作业 3

- APK 输出目录：`${project.rootDir}/deploy/app`
- 文件名格式：`IflytekSpeechClient_${variant.versionName}.apk`
- 触发 buildType：`release`、`minify`（Debug 不触发 configureOutputs）

> 源码位置：`SpeechHMI/build.gradle.kts`

### 作业 4

新增渠道 `chery_new_t99_9999` 需要：

1. **修改文件**：
   - `Variants.kt`：新增 `ProductFlavor` 枚举项
   - `Signing.kt`：如需新签名则新增（本题复用 `Chery`，无需修改）
   - `multi_res.properties`：新增 `chery_new_t99_9999_remote_res` 配置

2. **新建目录/模块**：
   - `sysAdapter/chery_new_t99_9999/`：新建渠道适配模块
   - `SpeechHMI/jniLibs/chery_new_t99_9999/`：SO 库目录
   - `Res/multi_res/chery_new_t99_9999/`：渠道资源目录

3. **SO 库路径**：`SpeechHMI/jniLibs/chery_new_t99_9999/arm64-v8a/`

4. **资源文件路径**：`Res/multi_res_temp/chery_new_t99_9999/res/`

## 常见错误

1. **flavor 名称大小写错误**：Gradle 任务名区分大小写，`assembleChery_mega_e0yfl_8295Debug` 不能写成 `assemblechery_mega_e0yfl_8295Debug`。
2. **误以为 Debug 也会输出 APK 到 deploy/app**：`configureOutputs` 的过滤条件是 `buildType.name in listOf("release", "minify")`，Debug 不触发。
3. **手动添加 sysAdapter 依赖**：`AndroidApplicationSysAdapterConventionPlugin` 会自动注入，手动添加会导致重复依赖或冲突。
