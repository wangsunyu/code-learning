# 第四天：Android 开发环境搭建、HelloWorld 与项目结构解析

## 学习目标
1. 完成 Android Studio 和 SDK 的安装配置，理解 Gradle 在项目中的角色。
2. 掌握一个 Android 项目的完整目录结构，理解 `AndroidManifest.xml` 的核心作用。
3. 能够独立创建、编译、部署第一个 Android 应用到真机或模拟器。

## 核心概念

### 1. 开发环境搭建
Android 开发的官方 IDE 是 Android Studio，基于 IntelliJ IDEA。关键组件：
- **JDK**：Android Studio 自带 JetBrains Runtime（JBR），但编译 Android 项目通常需要 JDK 17（AGP 8.0+ 强制要求）。
- **Android SDK**：包含平台工具（`adb`、`fastboot`）、构建工具（`aapt2`、`dx`、`zipalign`）、平台 API（`android.jar`）。
- **Gradle**：构建系统，负责依赖管理、编译、打包、签名。`gradle-wrapper.properties` 定义了 Gradle 版本，必须与 AGP 版本兼容。

### 2. 项目结构解析
一个标准的 Android 项目（以 app 模块为例）：

```
app/
├── build.gradle              # 模块级构建配置（依赖、编译选项、签名）
├── src/
│   ├── main/
│   │   ├── AndroidManifest.xml   # 应用清单（组件声明、权限、主题）
│   │   ├── java/                 # Java/Kotlin 源码
│   │   ├── res/                  # 资源文件
│   │   │   ├── drawable/         # 图片、矢量图、shape
│   │   │   ├── layout/           # XML 布局文件
│   │   │   ├── mipmap-xxx/       # 应用图标（按密度分目录）
│   │   │   ├── values/           # 颜色、字符串、尺寸、主题
│   │   │   └── xml/              # 配置文件（如网络安全配置）
│   │   └── assets/               # 原始资源（不编译，按路径读取）
│   ├── test/                     # JVM 单元测试
│   └── androidTest/              #  instrumentation 测试
└── proguard-rules.pro            # 混淆规则
```

`settings.gradle` 定义了参与构建的模块，`build.gradle`（Project 级）定义了全局仓库和插件版本。

### 3. AndroidManifest.xml
这是 Android 应用的"身份证"和"说明书"：
- **package**：应用唯一标识符（反向域名）。
- **四大组件声明**：`activity`、`service`、`receiver`、`provider`。
- **权限申请**：`uses-permission`（如 `INTERNET`、`CAMERA`）。
- **应用配置**：`application` 标签下的 `name`（自定义 Application 类）、`theme`（主题）、`icon`（图标）、`label`（应用名）。
- **Intent Filter**：为 Activity 配置入口 action（`MAIN` + `LAUNCHER`）。

### 4. 构建与部署流程
1. **编译**：Java/Kotlin 源码 → `.class` → `d8` 工具 → `.dex`。
2. **资源打包**：`aapt2` 编译资源 → `resources.arsc` + `R.java`。
3. **打包**：`apkbuilder` 将 `dex`、`资源`、`manifest`、`so` 打包为 APK。
4. **签名**：`apksigner` 对 APK 进行数字签名（debug 用自动生成的 debug.keystore）。
5. **安装**：`adb install app-debug.apk` 将 APK 推送到设备并安装。

## 源码分析重点
1. `ActivityThread.java` 中的 `handleBindApplication()`，理解 APK 安装后系统如何启动应用的第一个进程和 Application。
2. `PackageParser.java`（旧版）或 `ParsingPackageUtils.java`（新版）如何解析 `AndroidManifest.xml`。

## 最佳实践
1. 使用真机调试优先于模拟器，真机的性能和行为更接近用户场景。
2. `minSdk` 的设定应参考产品的用户画像和官方版本分布饼图，不要盲目追求最新 API。
3. 资源命名使用小写+下划线（`activity_main.xml`、`ic_launcher.png`）。
4. 字符串、颜色、尺寸等资源应抽取到 `values/` 中，避免硬编码在布局和代码里。
5. 自定义 Application 类时在 `AndroidManifest.xml` 中显式声明 `android:name`。

## 常见坑点
1. Gradle 下载慢：未配置国内镜像（阿里云、清华源）或公司私有 Maven 仓库。
2. `minSdk` 和 `targetSdk` 混淆：`minSdk` 决定最低支持的系统版本，`targetSdk` 决定应用以哪个版本的兼容性模式运行。
3. 模拟器无法连接网络：模拟器的网络代理或 DNS 配置错误。
4. `adb devices` 找不到真机：未开启开发者选项中的 USB 调试，或未安装对应厂商驱动。
5. `AndroidManifest.xml` 中 Activity 未声明，运行时直接 `ActivityNotFoundException` 崩溃。
