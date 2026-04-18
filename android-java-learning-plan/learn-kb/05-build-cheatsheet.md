# Gradle 构建与渠道速查

> 编译命令、渠道配置、构建系统快速参考

---

## 常用构建命令

```bash
# 编译指定渠道 Debug APK（最常用）
./gradlew assembleChery_mega_e0yfl_8295Debug

# 编译指定渠道 Release APK
./gradlew assembleChery_mega_e0yfl_8295Release

# 编译所有渠道 Debug
./gradlew assembleDebug

# 编译所有渠道 Release
./gradlew assembleRelease

# 清理
./gradlew clean

# 跳过资源下载，纯代码编译（加速）
./gradlew assembleChery_mega_e0yfl_8295Debug -PskipResDownload

# 验证 SettingsBean 与 settings.json 配置同步
./gradlew :SpeechHMI:checkSettingsBeanConfig

# 单元测试
./gradlew :speechbusiness:test
```

**APK 输出路径**：`deploy/app/IflytekSpeechClient_${versionName}.apk`

---

## 渠道列表（18 个 ProductFlavor）

| 渠道名 | 供应商 | 车型 | 芯片 | 平台类型 |
|--------|--------|------|------|----------|
| `chery_mega_e0yfl_8295` | 镁佳 | E0YFL | 8295 | **mega8295** |
| `chery_mega_t1gc_8155` | 镁佳 | T1GC | 8155 | common |
| `chery_mega_t1q_8155` | 镁佳 | T1Q | 8155 | common |
| `chery_mega_t19cfl_8155` | 镁佳 | T19CFL | 8155 | common |
| `chery_mega_t29_t16a_8678` | 镁佳 | T29/T16A | 8678 | common |
| `chery_desaysv_t28_8255` | 德赛 | T28 | 8255 | common |
| `chery_desaysv_t1g_8155` | 德赛 | T1G | 8155 | common |
| `chery_desaysv_e02_8255` | 德赛 | E02 | 8255 | common |
| `chery_desaysv_m1efl_8255` | 德赛 | M1EFL | 8255 | common |
| `chery_desaysv_m32tfl3_8255` | 德赛 | M32TFL3 | 8255 | common |
| `chery_desaysv_t1q_8775` | 德赛 | T1Q | 8775 | common |
| `chery_luxshare_t18fl4_8255` | 立讯 | T18FL4 | 8255 | common |
| `chery_luxshare_t1g_8255` | 立讯 | T1G | 8255 | common |
| `chery_visteon_e0v_8397` | 伟世通 | E0V | 8397 | common |
| `chery_siwei_t16a_8155` | 四维 | T16A | 8155 | common |
| `chery_autolink_t12a_8155` | 车联 | T12A | 8155 | common |
| `chery_neusoft_t12a_8666` | 东软 | T12A | 8666 | common |
| `chery_neusoft_hh12_8666` | 东软 | HH12 | 8666 | common |

**注意**：E0YFL 是唯一使用 `platformType=mega8295` 的渠道，其余均走 `platform_common`。

---

## 关键配置文件

| 文件 | 用途 |
|------|------|
| `gradle.properties` | SDK 版本号（`VERSION_*`）、功能开关（`SHOW_LOG`、`REPLACE_TTS`）、JVM 配置 |
| `multi_res.properties` | 各渠道远程资源下载地址和认证信息 |
| `build-logic/convention/.../Variants.kt` | 18 个渠道定义（签名、平台类型）|
| `build-logic/convention/.../Signing.kt` | 签名配置 |
| `build-logic/convention/.../ApplicationSetting.kt` | 全局编译配置（SDK 版本、版本号生成策略）|

---

## 构建系统

- **Gradle**：Kotlin DSL + Version Catalogs
- **版本目录**：`gradle/libs.versions.toml`（三方依赖）、`gradle/convention.versions.toml`（构建插件）
- **自定义插件**（`build-logic/convention/`）：
  - `autofly.android.application` — App 模块配置
  - `autofly.android.application.sysadapter` — 自动按渠道关联 sysAdapter/sysPlatform
  - `autofly.android.library` — Library 模块配置
  - `autofly.android.flavors.generate` — KotlinPoet 生成渠道枚举类到 BuildConfig
  - `autofly.java.library` — 纯 Java 库配置
- **SDK 版本**：compileSdk 34, minSdk 28, targetSdk 28, Java 11
- **架构**：仅 arm64-v8a
- **资源下载**：preBuild 时从 `multi_res.properties` 下载渠道资源包（SO 库），验证 MD5 后解压到 `Res/multi_res_temp/{渠道}/`
- **Maven 仓库**：`https://depend.iflytek.com/artifactory/mvn-repo`

---

## 渠道编译的自动关联

编译指定渠道时，Gradle 自动关联：
- `sysAdapter:{渠道名}` — 渠道适配模块
- `sysPlatform:platform_{platformType}` — 平台适配模块（默认 `common`，E0YFL 为 `mega8295`）

---

## 项目规范

### Git 提交格式

```
[类型|模块|功能][渠道名][BugId/TaskId:ID-描述;]具体修改说明
```

示例：
```
[fix|UI|UI][chery_mega_e0yfl_8295][BugId:27141-导航TBT;]导航TBT功能Revert
[feat|all|AI生图智能体][chery_mega_e0yfl_8295][TaskId:11831278-文生图;]文生图风控及加载逻辑
```

类型：`fix` / `feat` / `docs` / `refactor` / `perf` / `build` / `test` / `ci` / `revert` / `chore`

### 日志规范

**禁止使用 `android.util.Log`**，必须使用 `com.iflytek.autofly.util.log.Logging`。

```java
// 错误
import android.util.Log;
Log.d(TAG, "message");

// 正确
import com.iflytek.autofly.util.log.Logging;
Logging.d(TAG, "message");
```

项目已配置自定义 Lint 规则（`build-logic/lint/`），违规代码在 IDE 中实时标红，构建时 error 退出。豁免：`@SuppressLint("DirectLogUsage")`。

### gradle.properties 功能开关

| 开关 | 说明 |
|------|------|
| `SHOW_LOG` | 是否显示详细日志 |
| `REPLACE_TTS` | 是否替换 TTS 引擎 |
| `VERSION_SPEECHSDK` | SpeechSDK 版本号 |
| `VERSION_TTS` | TTS 版本号 |

---

## 快速排错

| 问题 | 可能原因 | 解决 |
|------|----------|------|
| 编译找不到渠道资源 | `multi_res.properties` 配置错误或网络不通 | 使用 `-PskipResDownload` 跳过 |
| 签名错误 | `build-logic/.../Signing.kt` 中 keystore 路径不对 | 检查 `keys/` 目录下对应渠道的签名文件 |
| `SettingsBean` 与 `settings.json` 不同步 | 新增/修改了配置字段 | 运行 `:SpeechHMI:checkSettingsBeanConfig` |
| `ProductFlavor` 枚举找不到 | 未执行 `autofly.android.flavors.generate` | Clean 后重新编译 |
| Lint 报错 DirectLogUsage | 使用了 `android.util.Log` | 替换为 `Logging.d(TAG, ...)` |

---

## 编译性能优化

### Gradle JVM 内存配置

在 `gradle.properties` 中配置：
```properties
org.gradle.jvmargs=-Xmx4096m -XX:+HeapDumpOnOutOfMemoryError
```

### 并行编译

```properties
org.gradle.parallel=true
```

### 构建缓存

```properties
org.gradle.caching=true
```

### 守护进程

Gradle 守护进程可加速多次构建：
```bash
./gradlew assembleChery_mega_e0yfl_8295Debug --daemon
```

---

## 常见编译错误及解决

| 错误 | 原因 | 解决 |
|------|------|------|
| `java.lang.OutOfMemoryError` | JVM 内存不足 | 增加 `org.gradle.jvmargs=-Xmx6144m` |
| `AAPT2 error: check logs` | 资源编译错误 | 检查 `res/` 目录下资源命名和格式 |
| `Circular dependency` | 模块依赖循环 | 检查 `build.gradle.kts` 中的 `dependencies` |
| `Could not resolve dependency` | Maven 仓库不可达 | 检查网络或 `repositories` 配置 |
| `Manifest merger failed` | AndroidManifest 冲突 | 检查各模块的 `AndroidManifest.xml` 中的 `tools:replace` |
| `R file not found` | 资源编译失败 | `./gradlew clean`，检查资源文件 |
| `Process 'command ...' finished with non-zero exit value` | 编译器错误 | 查看具体错误日志定位代码 |
| `Execution failed for task ':xxx:processDebugResources'` | AAPT 资源处理失败 | 检查资源文件命名是否合法（如不能以数字开头）|

---

## Gradle 调优参数速查

```properties
# JVM 参数
org.gradle.jvmargs=-Xmx6144m -XX:+HeapDumpOnOutOfMemoryError -Dfile.encoding=UTF-8

# 并行与缓存
org.gradle.parallel=true
org.gradle.caching=true
org.gradle.configureondemand=true

# 守护进程
org.gradle.daemon=true

# Kotlin 编译优化
kotlin.incremental=true
kotlin.code.style=official
```

---

## 日志系统深度配置

### 生产环境日志级别

通过 `gradle.properties` 的 `SHOW_LOG` 控制：
```properties
SHOW_LOG=true   # 显示详细日志
SHOW_LOG=false  # 生产环境隐藏
```

### 日志文件存储路径

```
/data/data/com.iflytek.cutefly.speechclient.hmi/files/logs/
```

### 运行时动态切换

- **不支持**（日志级别在编译时通过 `SHOW_LOG` 决定，运行时无法动态切换）

### 日志轮转策略

- 按天滚动
- 保留 7 天
- 超过 7 天的日志文件自动清理

### 日志模块说明

| 模块 | 作用 |
|------|------|
| `Logging` | 主日志类（禁止使用 `android.util.Log`）|
| `LogcatHandler` | 输出到 Logcat |
| `FileHandler` | 输出到本地文件 |
| `CrashHandler` | 捕获 UncaughtException 并写入日志 |
