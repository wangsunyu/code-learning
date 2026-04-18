# day-84 复习与自测

## 评分标准

| 项目 | 分值 | 说明 |
|------|------|------|
| 环境检查 | 15 分 | 确认 JDK、Gradle、SDK、关键文件均存在 |
| Gradle 同步 | 15 分 | 依赖解析成功，Settings 校验通过 |
| 构建成功 | 40 分 | E0YFL Debug APK 构建成功 |
| APK 验证 | 20 分 | 包名、版本号、SO 库数量验证正确 |
| 问题排查 | 10 分（加分）| 遇到问题并成功解决 |
| **总分** | **100 分** | 80 分为合格线 |

## 参考答案

### 作业 1

- `java -version`：应输出 JDK 11 或 17。
- `./gradlew --version`：应输出 Gradle 8.x。
- `$ANDROID_SDK_ROOT`：应指向有效的 Android SDK 目录。
- `settings.gradle.kts`：应存在且包含 `include(":SpeechHMI")` 等模块声明。
- `jniLibs/chery_mega_e0yfl_8295/arm64-v8a/`：如存在 SO 库文件，说明资源已就绪；如为空，需使用 `-PskipResDownload` 或从远程下载。

### 作业 2

依赖树中应包含：

```
chery_mega_e0yfl_8295DebugRuntimeClasspath
+--- project :speechbusiness
|    +--- project :aiuiassistant2.0-speechsdk:speechsdk
|    |    +--- project :aiuiassistant2.0-speechsdk:lib_mvw
|    |    +--- project :aiuiassistant2.0-speechsdk:lib_tts
|    |    +--- ...
+--- project :sysAdapter:chery_mega_e0yfl_8295
+--- project :sysPlatform:platform_mega8295
+--- project :repos:lion_api
+--- ...
```

`checkSettingsBeanConfig` 应输出 `BUILD SUCCESSFUL`。

### 作业 3

- **构建命令**：`./gradlew assembleChery_mega_e0yfl_8295Debug -PskipResDownload`
- **预期构建时间**：首次构建 5~20 分钟（取决于机器性能和模块数量），增量构建 1~3 分钟。
- **APK 路径**：`SpeechHMI/build/outputs/apk/chery_mega_e0yfl_8295/debug/SpeechHMI-chery_mega_e0yfl_8295-debug.apk`（具体文件名以项目配置为准）。
- **APK 大小**：通常 50MB~200MB（含 SO 库、资源、第三方 SDK）。

### 作业 4

- **包名**：`com.iflytek.cutefly.speechclient.hmi`
- **版本号**：与 `gradle.properties` 或 `SpeechHMI/build.gradle.kts` 中配置的 `versionName` 一致。
- **SO 库数量**：通常 10~30 个（取决于渠道和平台）。

示例输出：

```bash
$ aapt dump badging *.apk | grep package
package: name='com.iflytek.cutefly.speechclient.hmi' versionCode='10000' versionName='1.0.0'

$ unzip -l *.apk | grep "\.so$" | wc -l
18
```

## 常见错误

1. **JDK 版本不匹配**：Gradle 8.x 需要 JDK 11+，如果系统默认是 JDK 8，会报错。解决：设置 `JAVA_HOME` 指向 JDK 11/17。
2. **缺少签名密钥库**：Debug 构建不应需要自定义签名，如果报错检查 `build.gradle.kts` 中 `signingConfigs` 是否错误配置。
3. **SO 库缺失导致构建失败**：使用 `-PskipResDownload` 时，如果本地没有 SO 库，某些任务可能失败。解决：获取对应渠道的 SO 库包并放入 `jniLibs/`。
4. **依赖无法解析**：检查网络连接和 Maven 仓库配置，必要时使用公司内网镜像或离线依赖。
5. **APK 安装失败**：系统级应用（`sharedUserId=android.uid.system`）需要系统签名或 root 设备才能安装。普通测试可临时移除 `sharedUserId`（不要提交）。
