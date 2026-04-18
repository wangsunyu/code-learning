# day-80 作业：Gradle 构建系统与 Flavor 机制

## 作业 1：Convention 插件源码阅读（必做）

在 `build-logic/convention/src/main/kotlin/com/iflytek/autofly/buildlogic/` 目录下完成：

1. 打开 `Variants.kt`，找到 `ProductFlavor` 枚举。
2. 记录 E0YFL 渠道的完整枚举项，包括：`signing`、`shortName`、`platformType`、`manifestPlaceholders` 中的 `enableCameraPermission` 值。
3. 统计共有多少个 `ProductFlavor` 枚举项。
4. 打开 `Signing.kt`，记录 `Mega8295` 对应的 `keyAlias` 和密钥库文件名。

**验收标准**：提交一份表格，包含上述 4 项答案。

## 作业 2：构建命令实践（必做）

在项目根目录执行以下命令，并记录输出：

1. `./gradlew tasks --all | grep assemble` —— 查看所有可用的 assemble 任务。
2. `./gradlew :SpeechHMI:checkSettingsBeanConfig` —— 执行 Settings 校验。
3. `./gradlew assembleChery_mega_e0yfl_8295Debug -PskipResDownload` —— 尝试编译 E0YFL Debug（允许失败，记录错误信息）。

**验收标准**：提交命令输出截图或文本，并说明遇到的任何问题。

## 作业 3：APK 输出路径验证（必做）

1. 打开 `SpeechHMI/build.gradle.kts`，找到 `configureOutputs()` 调用。
2. 记录 APK 输出目录、文件名格式、哪些 buildType 会触发输出。
3. 检查本地 `deploy/app/` 目录是否存在，如果存在，列出其中的 APK 文件。

**验收标准**：提交 APK 输出配置说明及目录截图。

## 作业 4：新增渠道改动点分析（选做）

假设需要新增一个渠道 `chery_new_t99_9999`，供应商为“新辰”，芯片为 9999，签名使用现有 `Chery`，platformType 为 `common`，相机权限为 `true`。回答：

1. 需要修改哪些文件？
2. 需要新建哪些目录或模块？
3. SO 库应放在哪个目录？
4. 资源文件应放在哪个目录？

**验收标准**：提交一份新增渠道改动清单。
