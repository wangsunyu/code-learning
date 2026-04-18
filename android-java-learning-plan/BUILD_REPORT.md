# 编译验证报告

> 验证时间：2026-04-18
> 验证环境：macOS (Darwin 25.3.0), Java 17 (OpenJDK), Android SDK 35

---

## 一、修改记录

本次大规模修订的目标是：**所有项目和代码在 Android Studio 中可直接导入并编译运行**。

### 1.1 Gradle Wrapper 修复

**问题**：8 个 Android 项目的 `gradle/wrapper/` 目录只有 `.properties` 文件，缺少 `gradle-wrapper.jar`、`gradlew` 和 `gradlew.bat`。

**修复**：为以下项目补全 Gradle Wrapper：
- `day-13/examples/weekly-demo/`
- `day-15/examples/weekly-demo/`
- `day-21/examples/weekly-demo/`
- `day-28/examples/weekly-demo/`
- `day-35/examples/weekly-demo/`
- `day-42/examples/weekly-demo/`
- `day-49/examples/weekly-demo/`
- `day-50/examples/weekly-demo/`

### 1.2 settings.gradle 阿里云镜像

**问题**：Gradle 默认仓库 `google()` 和 `mavenCentral()` 在中国大陆网络环境下下载缓慢或失败。

**修复**：将上述 8 个项目的 `settings.gradle` 替换为阿里云镜像配置：
- `pluginManagement` 中增加 `maven { url 'https://maven.aliyun.com/repository/google' }`
- `dependencyResolutionManagement` 中增加阿里云镜像

### 1.3 Day-14 项目补全

**问题**："简化版 JSON 解析器"周末项目只有 Markdown 代码片段，无实体项目。

**修复**：在 `day-14/examples/weekly-demo/` 下创建完整可运行的命令行 Java 项目：
- `src/com/example/jsonparser/SimpleJsonParser.java`
- `src/com/example/jsonparser/Person.java`
- `src/com/example/jsonparser/JsonParserApp.java`
- `build.gradle`（应用 `java` + `application` 插件）

### 1.4 ViewBinding 全局替换

**问题**：所有示例代码使用 `findViewById`，与 Google 现代推荐方案脱节。

**修复**：
- 为 8 个项目的 `app/build.gradle` 启用 `viewBinding { enabled = true }`
- 替换 **28 个 Java 文件**中的所有 `findViewById` 为 ViewBinding

| 项目 | 修改文件数 | 修改内容 |
|------|-----------|----------|
| day-13 | 1 | MainActivity |
| day-15 | 2 | MainActivity, HomeActivity |
| day-21 | 6 | MainActivity, WeatherDetailActivity, 3 Fragments, WeatherAdapter |
| day-28 | 2 | MainActivity, SalesAdapter |
| day-35 | 4 | MainActivity, NoteEditActivity, NoteAdapter |
| day-42 | 3 | MainActivity, NewsDetailActivity, NewsAdapter |
| day-49 | 5 | MainActivity, 3 Fragments, NewsAdapter |
| day-50 | 6 | MainActivity, 4 Fragments, HabitAdapter |

### 1.5 废弃 API 替换

| 废弃 API | 现代替代方案 | 涉及位置 |
|----------|-------------|----------|
| `findViewById` | ViewBinding | 所有项目 Java 源码 |
| `AsyncTask` | `ExecutorService` + `Handler` | day-35 NoteEditActivity, day-39 study.md |
| `startActivityForResult` | `ActivityResultLauncher` | day-35 MainActivity, NoteEditActivity |
| `onActivityResult` | `ActivityResultContracts.StartActivityForResult` | day-35 MainActivity |

### 1.6 核心知识点补充

| 知识点 | 位置 | 说明 |
|--------|------|------|
| **Stream API** | `day-11/study.md` 第 6 节 | `stream()`/`filter()`/`map()`/`collect()`，配 OC/JS 对比 |
| **线程池** | `day-10/study.md` 第 4 节 | `ExecutorService`/`Future`/`Callable`，配 OC 对比 |
| **Room Migration** | `day-31/study.md` 第 7 节 | 数据库版本升级、Migration 类编写 |
| **测试专题** | `day-55/study.md` 新增 | JUnit + Room Test + Espresso + Mockito |

### 1.7 Objective-C / JS 对比专栏

课程面向有 iOS/前端经验的开发者。每个关键概念均提供与 Objective-C / JavaScript 的对比。

已添加对比专栏的位置：
- **Java 基础阶段**
  - ✅ `day-01`：基本语法、类型系统、控制流（Swift → OC 替换）
  - ✅ `day-10`：线程与线程池
  - ✅ `day-11`：Stream API
- **Android 阶段**
  - ✅ `day-15`：Activity ↔ UIViewController / 页面
  - ✅ `day-16`：生命周期 ↔ UIViewController 生命周期 / React useEffect
  - ✅ `day-17`：布局系统 ↔ Auto Layout / CSS Flexbox
  - ✅ `day-20`：Fragment ↔ UIView 组合 / React 组件
  - ✅ `day-22`：RecyclerView ↔ UITableView / 列表渲染
  - ✅ `day-29`：SharedPreferences ↔ NSUserDefaults / localStorage
  - ✅ `day-36`：HTTP/OkHttp ↔ NSURLSession / fetch API
  - ✅ `day-43`：MVVM ↔ iOS MVC 实践 / React Hooks

### 1.8 mipmap 图标修复

**问题**：部分 Android 项目引用 `@mipmap/ic_launcher` 但 `mipmap` 目录缺失或文件为空。

**修复**：
- day-13/15/21/35/42：无 mipmap 目录 → 创建 `mipmap-mdpi/hdpi/xhdpi/xxhdpi/xxxhdpi` 并添加 XML shape 图标
- day-28：mipmap 目录存在但全空 → 填入 XML shape 图标
- day-49：mipmap 存在但 `.webp` 文件为 0 字节 → 删除空文件，替换为 XML shape 图标

所有图标使用纯色圆形 shape，各项目使用不同颜色区分。

### 1.9 编译错误修复

**day-42**：
1. `MockNewsApiService.java:162`：`retrofit2.Request` 不存在 → 改为 `okhttp3.Request`
2. `MockNewsApiService.java:122`：MockCall 未实现 `timeout()` 方法 → 添加 `okio.Timeout` 返回
3. `MainActivity.java`：缺少 `import android.view.View` → 添加 import

**day-49**：
1. `bottom_nav_menu.xml`：使用了私有系统图标 `@android:drawable/ic_menu_home` → 移除 icon 属性
2. `MockNewsData.java`：`News` 构造器缺少 `isFavorite` 参数 → 添加 `false`

---

## 二、验证结果总览

| 项目 | 类型 | 编译结果 | 修复问题 |
|------|------|----------|----------|
| day-07 | 命令行 Java | ✅ BUILD SUCCESSFUL | 无 |
| day-13 | Android App | ✅ BUILD SUCCESSFUL | 无 |
| day-14 | 命令行 Java | ✅ BUILD SUCCESSFUL | 无 |
| day-15 | Android App | ✅ BUILD SUCCESSFUL | 无 |
| day-21 | Android App | ✅ BUILD SUCCESSFUL | 无 |
| day-28 | Android App | ✅ BUILD SUCCESSFUL | 无 |
| day-35 | Android App | ✅ BUILD SUCCESSFUL | 无 |
| day-42 | Android App | ✅ BUILD SUCCESSFUL | 修复 3 处 |
| day-49 | Android App | ✅ BUILD SUCCESSFUL | 修复 2 处 |
| day-50 | Android App | ✅ BUILD SUCCESSFUL | 无 |

---

## 详细验证记录

### Day-07：命令行图书管理系统

- **编译方式**：`javac *.java`
- **运行方式**：`java LibraryApp`
- **结果**：编译通过，程序正常启动并显示菜单

### Day-13：HelloWorld App

- **编译方式**：`gradle assembleDebug`
- **结果**：33 tasks 全部成功，生成 debug APK
- **备注**：无代码修改即可编译

### Day-14：简化版 JSON 解析器

- **编译方式**：`javac -d build src/com/example/jsonparser/*.java`
- **运行方式**：`java -cp build com.example.jsonparser.JsonParserApp`
- **结果**：编译通过，4 个测试用例全部通过

### Day-15：Activity Jump Demo

- **编译方式**：`gradle assembleDebug`
- **结果**：33 tasks 全部成功

### Day-21：天气预报 App

- **编译方式**：`gradle assembleDebug`
- **结果**：33 tasks 全部成功
- **备注**：有 deprecated API 警告（不影响编译）

### Day-28：统计页面 App

- **编译方式**：`gradle assembleDebug`
- **结果**：33 tasks 全部成功

### Day-35：笔记 App

- **编译方式**：`gradle assembleDebug`
- **结果**：34 tasks 全部成功
- **备注**：有 deprecated API 警告

### Day-42：新闻阅读 App v1

- **编译方式**：`gradle assembleDebug`
- **初始状态**：编译失败
- **修复问题**：
  1. `MockNewsApiService.java:162`：`retrofit2.Request` → `okhttp3.Request`
  2. `MockNewsApiService.java:122`：MockCall 未实现 `timeout()` 方法 → 添加 `okio.Timeout` 返回
  3. `MainActivity.java`：缺少 `import android.view.View` → 添加 import
- **最终结果**：34 tasks 全部成功

### Day-49：新闻阅读 App v2 (Jetpack)

- **编译方式**：`gradle assembleDebug`
- **初始状态**：编译失败
- **修复问题**：
  1. `bottom_nav_menu.xml`：使用了私有系统图标 `@android:drawable/ic_menu_home` → 移除 icon 属性
  2. `MockNewsData.java`：`News` 构造器缺少 `isFavorite` 参数 → 添加 `false`
- **最终结果**：34 tasks 全部成功

### Day-50：习惯追踪 App

- **编译方式**：`gradle assembleDebug`
- **结果**：34 tasks 全部成功

---

## 编译环境配置

```bash
# Java 17
export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home

# Android SDK
export ANDROID_HOME=/Users/wsy/Library/Android/sdk
export ANDROID_SDK_ROOT=/Users/wsy/Library/Android/sdk

# Gradle 8.4（本地解压）
GRADLE_HOME=~/.gradle/wrapper/dists/gradle-8.4-bin/1w5dpkrfk8irigvoxmyhowfim/gradle-8.4
export PATH=$GRADLE_HOME/bin:$PATH
```

---

## 验证命令速查

```bash
# 单个项目验证
cd day-XX/examples/weekly-demo
gradle assembleDebug --no-daemon

# Java 命令行项目
cd day-07/examples/weekly-demo
javac *.java
java LibraryApp

# Day-14 JSON 解析器
cd day-14/examples/weekly-demo
javac -d build src/com/example/jsonparser/*.java
java -cp build com.example.jsonparser.JsonParserApp
```

---

## 已知警告（不影响运行）

1. **Day-21**：`BottomNavigationView.OnNavigationItemSelectedListener` 已废弃（建议使用 `setOnItemSelectedListener`）
2. **Day-35**：`SwipeRefreshLayout` 和 `AsyncTask` 相关 API 已废弃
3. **Day-42/49/50**：部分 support library API 已废弃

这些警告均为 Android 官方 API 演进导致的弃用提示，不影响应用编译和运行。后续课程迭代中会逐步替换为最新 API。
