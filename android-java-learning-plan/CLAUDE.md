# Android + Java 进阶学习计划 — 项目总览

> 一个面向有 iOS/前端经验、首次系统学习 Android + Java 的开发者的 56 天课程体系。
> **最后更新**：2026/04/18

---

## 项目结构

```
android-java-learning-plan/
├── CLAUDE.md              # 本文件：项目总览与规范
├── README.md              # 课程大纲与时间表
├── PROGRESS.md            # 课程重构进度追踪
├── COURSE_RULES.md        # 内容编写规范
├── day-01 ~ day-56/       # 每日学习资料
│   ├── study.md           # 当天学习内容（概念 + 代码示例）
│   ├── exercises.md       # 课后练习
│   ├── review.md          # 参考答案与评分标准
│   └── examples/          # 示例代码
│       └── weekly-demo/   # 周末完整项目（Day 07/14/21/28/35/42/49）
└── quick-start-10days/    # 10 天快速入门版
```

---

## 课程阶段

| 阶段 | 天数 | 主题 | 周末项目 |
|------|------|------|----------|
| Week 1 | Day 01-07 | Java 语言基础 | 命令行图书管理系统 |
| Week 2 | Day 08-14 | Java 进阶与 Android 前置 | 简化版 JSON 解析器 |
| Week 3 | Day 15-21 | Android 基础 — 四大组件 | 多页面天气预报 App |
| Week 4 | Day 22-28 | Android UI 进阶 | 带图表和列表的统计页面 |
| Week 5 | Day 29-35 | 数据持久化与本地存储（Day 33 可提前到 Week 4 后学习） | 完整本地笔记 App |
| Week 6 | Day 36-42 | 网络层与数据交互 | 带网络请求的新闻阅读 App v1 |
| Week 7 | Day 43-49 | Jetpack 架构组件 | Jetpack 全套重构新闻阅读 App v2 |
| Week 8 | Day 50-56 | 综合实战与收尾 | 习惯追踪 App + 知识体系梳理 |

---

## 技术栈与版本

- **IDE**：Android Studio（最新稳定版）
- **JDK**：17
- **compileSdk**：34
- **minSdk**：24
- **targetSdk**：34
- **Gradle**：8.4
- **构建语言**：Java（Week 8 Day 48 含 Kotlin 互操作专题）

---

## 核心修改记录（2026/04/18）

本次大规模修订的目标是：**所有项目和代码在 Android Studio 中可直接导入并编译运行**。

详细修改记录见 [BUILD_REPORT.md](./BUILD_REPORT.md)。

### 1. Gradle Wrapper 修复

为 8 个 Android 项目补全了 `gradlew`、`gradlew.bat` 和 `gradle-wrapper.jar`。

### 2. settings.gradle 阿里云镜像

将 8 个项目的 `settings.gradle` 替换为阿里云镜像配置，解决中国大陆网络环境下的 Gradle 依赖下载问题。

### 3. Day-14 项目补全

创建了完整可运行的命令行 JSON 解析器项目（SimpleJsonParser + Person + JsonParserApp + build.gradle）。

### 4. ViewBinding 全局替换

- 为 8 个项目的 `app/build.gradle` 启用 `viewBinding { enabled = true }`
- 替换 **28 个 Java 文件**中的所有 `findViewById` 为 ViewBinding

| 项目 | 修改文件数 |
|------|-----------|
| day-13 | 1 |
| day-15 | 2 |
| day-21 | 6 |
| day-28 | 2 |
| day-35 | 4 |
| day-42 | 3 |
| day-49 | 5 |
| day-50 | 6 |

### 5. 废弃 API 替换

| 废弃 API | 现代替代方案 | 涉及位置 |
|----------|-------------|----------|
| `findViewById` | ViewBinding | 所有项目 Java 源码 |
| `AsyncTask` | `ExecutorService` + `Handler` | day-35 NoteEditActivity, day-39 study.md |
| `startActivityForResult` | `ActivityResultLauncher` | day-35 MainActivity, NoteEditActivity |
| `onActivityResult` | `ActivityResultContracts.StartActivityForResult` | day-35 MainActivity |

### 6. 核心知识点补充

| 知识点 | 位置 |
|--------|------|
| **Stream API** | `day-11/study.md` |
| **线程池** | `day-10/study.md` |
| **Room Migration** | `day-31/study.md` |
| **测试专题** | `day-55/study.md` |

### 7. Objective-C / JS 对比专栏

已添加对比专栏的位置（✅）：

**Java 基础阶段**：day-01（Swift→OC 替换）、day-10、day-11
**Android 阶段**：day-15、day-16、day-17、day-20、day-22、day-29、day-36、day-43

### 8. mipmap 图标修复

为 day-13/15/21/28/35/42/49 补全/修复了缺失或损坏的 mipmap 图标资源。

### 9. 编译错误修复

**day-42**：MockNewsApiService 的 retrofit2.Request 改为 okhttp3.Request；补充 timeout() 实现；补充 View import
**day-49**：bottom_nav_menu.xml 移除私有系统图标；MockNewsData 补充 isFavorite 参数

---

## 可运行性验证

> **详细编译验证报告**：[BUILD_REPORT.md](./BUILD_REPORT.md)
> 包含每个项目的编译命令、修复记录、环境配置。

### 验证结果总览

| 项目 | 类型 | 编译结果 | 备注 |
|------|------|----------|------|
| day-07 | 命令行 Java | ✅ BUILD SUCCESSFUL | `javac *.java` |
| day-14 | 命令行 Java | ✅ BUILD SUCCESSFUL | `javac -d build src/.../*.java` |
| day-13 | Android App | ✅ BUILD SUCCESSFUL | 33 tasks |
| day-15 | Android App | ✅ BUILD SUCCESSFUL | 33 tasks |
| day-21 | Android App | ✅ BUILD SUCCESSFUL | 33 tasks |
| day-28 | Android App | ✅ BUILD SUCCESSFUL | 33 tasks |
| day-35 | Android App | ✅ BUILD SUCCESSFUL | 34 tasks |
| day-42 | Android App | ✅ BUILD SUCCESSFUL | 修复 3 处编译错误 |
| day-49 | Android App | ✅ BUILD SUCCESSFUL | 修复 2 处编译错误 |
| day-50 | Android App | ✅ BUILD SUCCESSFUL | 34 tasks |

### 验证步骤

1. 打开 Android Studio
2. File → Open → 选择 `day-XX/examples/weekly-demo`
3. 等待 Gradle Sync 完成
4. Build → Make Project（或 `./gradlew assembleDebug`）

### 环境要求

- JDK 17（AGP 8.2.0 要求）
- Android SDK（compileSdk 34 / minSdk 24）
- Gradle 8.4（已通过 wrapper 配置）

---

## 常见问题

### 1. 导入项目后 Gradle Sync 失败？

确保 Android Studio 版本较新（推荐 Arctic Fox 或更高），且已安装 JDK 17。Gradle 8.4 需要对应版本的 Android Gradle Plugin。

### 2. ViewBinding 生成的类找不到？

确认 `app/build.gradle` 中包含：
```gradle
android {
    viewBinding {
        enabled = true
    }
}
```
Build → Clean Project 后再 Make。

### 3. minSdk 24 是否过低？

minSdk 24（Android 7.0）覆盖了 95%+ 的设备。课程中使用的基础 API（ViewBinding、Room、Navigation 等）在 minSdk 24 下完全兼容。

### 4. 代码中使用了 Java 8 特性（Lambda）？

所有项目已配置 `sourceCompatibility JavaVersion.VERSION_1_8`，Lambda 在 minSdk 24 下通过 desugaring 完全支持。

---

## 编写规范

参考 `COURSE_RULES.md`，核心原则：
1. 先讲"是什么/怎么用"，再讲"为什么"
2. 每个概念必须配 Objective-C / JavaScript 对比
3. 代码必须完整可运行（有 package、import、无语法错误）
4. 练习必须是功能实现题，有明确验收标准
5. 周末项目必须有验收 checklist
6. 废弃 API 必须替换为现代方案

---

## 后续优化方向

1. **Hilt（依赖注入）**：Week 7 可考虑加入 DI 专题
2. **Paging 3**：Week 6/7 列表分页
3. **性能优化**：内存泄漏检测、布局层级优化专题
4. **Jetpack Compose**：作为 Week 8 后的进阶路线
