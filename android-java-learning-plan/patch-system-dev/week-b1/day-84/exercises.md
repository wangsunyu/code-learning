# day-84 作业：成功构建 E0YFL Debug APK

## 作业 1：环境检查（必做）

在终端执行以下命令，记录输出结果：

1. `java -version`
2. `./gradlew --version`
3. `echo $ANDROID_SDK_ROOT`
4. `ls -la aiuiassistant2.0/settings.gradle.kts`
5. `ls -la aiuiassistant2.0/SpeechHMI/jniLibs/chery_mega_e0yfl_8295/arm64-v8a/`

**验收标准**：提交环境检查截图或文本，确认所有关键文件存在。

## 作业 2：Gradle 同步与依赖解析（必做）

执行以下命令并记录输出：

1. `./gradlew :SpeechHMI:dependencies --configuration chery_mega_e0yfl_8295DebugRuntimeClasspath`
   - 观察依赖树中是否包含 `:speechbusiness`、`:aiuiassistant2.0-speechsdk:speechsdk`、`:sysAdapter:chery_mega_e0yfl_8295`。
2. `./gradlew :SpeechHMI:checkSettingsBeanConfig`
   - 记录执行结果（成功或失败）。

**验收标准**：提交依赖树截图（至少包含上述 3 个模块）和 Settings 校验结果。

## 作业 3：构建 E0YFL Debug APK（必做）

执行构建命令：

```bash
./gradlew assembleChery_mega_e0yfl_8295Debug -PskipResDownload
```

记录以下信息：

1. 构建开始时间和结束时间。
2. 构建过程中出现的所有警告（Warning）和错误（Error）。
3. 如果构建失败，记录完整的错误日志，并尝试根据 `study.md` 中的“常见问题排查”解决。
4. 构建成功后，记录 APK 文件路径和文件大小。

**验收标准**：提交构建日志（最后 50 行即可）和 APK 信息。

## 作业 4：APK 验证（必做）

对构建成功的 APK 执行以下验证：

1. `aapt dump badging *.apk | grep package` —— 记录包名和版本号。
2. `aapt dump badging *.apk | grep application` —— 记录应用标签和图标。
3. `unzip -l *.apk | grep "\.so$" | wc -l` —— 统计 SO 库数量。
4. `unzip -l *.apk | grep "chery_mega_e0yfl_8295"` —— 检查 APK 中是否包含渠道相关资源。

**验收标准**：提交 APK 验证报告，包含包名、版本号、SO 库数量。

## 作业 5：问题排查记录（选做）

如果在构建过程中遇到任何问题，记录：

1. 问题现象（错误信息、截图）。
2. 尝试过的解决方案。
3. 最终解决方法。
4. 经验教训。

**验收标准**：提交问题排查记录文档（Markdown 格式）。
