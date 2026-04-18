# 课程变更日志

> 记录 Android + Java 学习计划的内容修订、结构调整与功能新增。

---

## 2026/04/18 — 内容结构性优化（第三次修订）

### 1. Day 19 内容拆分与扩充

**问题**：Service、BroadcastReceiver、ContentProvider 三大组件挤在一天，内容过载。

**改动**：
- `day-19/study.md` 拆分为 **Day 19-A / 19-B / 19-C** 三天学习量：
  - **Day 19-A**：Service 深度掌握 — 增加 `startService` vs `bindService` 完整对比、Binder 双向通信、前台 Service 权限配置、`onStartCommand` 返回值详解
  - **Day 19-B**：BroadcastReceiver 全面理解 — 增加动态/静态注册对比、Android 8+ 隐式广播限制、有序广播拦截、`LocalBroadcastManager`
  - **Day 19-C**：ContentProvider 与跨应用数据共享 — 增加 URI 结构详解、`ContentResolver` CRUD、自定义 Provider 完整代码（含 `UriMatcher`）、运行时权限处理
- `day-19/exercises.md`：练习按三天分组，每组包含必做和选做
- `day-19/review.md`：参考答案和评分标准按三天分组，每组包含常见错误提醒

**影响文件**：
- `day-19/study.md`
- `day-19/exercises.md`
- `day-19/review.md`

---

### 2. 现代技术补丁模块（modern-android/）

**问题**：核心课程使用 Java + XML + ViewBinding，缺少 Jetpack Compose、Hilt、Paging 3 等现代技术。

**改动**：
- 新增 `modern-android/` 目录，包含 4 个专题：
  - `README.md` — 补丁模块总览、学习路线建议
  - `jetpack-compose.md` — 声明式 UI、State 管理、`LazyColumn`、Modifier、与既有代码集成
  - `hilt-di.md` — 依赖注入概念、Hilt 核心注解、`@Module` + `@Provides`、与 MVVM 架构集成
  - `paging-3.md` — `PagingSource`、`Pager`、`PagingDataAdapter`、与 Room 结合的 `RemoteMediator`
  - `performance-optimization.md` — 内存泄漏检测（LeakCanary）、布局层级优化、启动速度、电量优化、Profiler 使用

**建议学习时机**：完成 Week 8 后。

**影响文件**：
- 新增 `modern-android/README.md`
- 新增 `modern-android/jetpack-compose.md`
- 新增 `modern-android/hilt-di.md`
- 新增 `modern-android/paging-3.md`
- 新增 `modern-android/performance-optimization.md`

---

### 3. Day 33 学习顺序微调

**问题**：Bitmap 内存管理（Day 33）属于 UI/性能优化范畴，放在 Week 5（数据持久化）略显突兀。

**改动**：
- `day-33/study.md` — 前置知识中增加说明：建议在 Week 4（UI 进阶）后提前学习
- `day-25/study.md` — 末尾新增"延伸阅读"章节，交叉引用 Day 33
- `README.md` — Week 5 表格中标注 Day 33 为"跨周知识点，也可在 Week 4 后提前学习"
- `CLAUDE.md` — Week 5 描述中同步标注

**影响文件**：
- `day-33/study.md`
- `day-25/study.md`
- `README.md`
- `CLAUDE.md`

---

## 2026/04/17 ~ 2026/04/18 — 代码正确性修复（第二次修订）

详见 `PROGRESS.md` 和 `BUILD_REPORT.md`。

### 严重问题修复
- **day-51/study.md** — `HabitRepository` 在主线程调用同步 DAO 查询，修复为 `LiveData` + `getRecordSync()` 子线程方案
- **day-31/study.md** — `NoteRepository` 使用 `.allowMainThreadQueries()`，移除后主线程查询改为 `ExecutorService`

### 中等问题修复
- **day-38/study.md** — 注释误导（Retrofit Callback 默认在主线程回调）
- **day-46/study.md** — `TodoAdapter` 未处理点击事件，添加 `OnTodoClickListener`
- **day-52/review.md** — `HabitAdapter` 强转 Context 为 `MainActivity` 调用主线程查询，改为 LiveData 方案

### review.md 同步更新
- `day-51/review.md`、`day-46/review.md` 同步更新

---

## 2026/04/17 ~ 2026/04/18 — 大规模可运行性修订（第一次修订）

详见 `BUILD_REPORT.md`。

### Gradle 与构建修复
- 为 8 个 Android 项目补全 `gradlew`、`gradlew.bat`、`gradle-wrapper.jar`
- 所有项目 `settings.gradle` 替换为阿里云镜像配置

### API 现代化
- 全局替换 `findViewById` 为 **ViewBinding**（涉及 28 个 Java 文件，8 个项目）
- `AsyncTask` → `ExecutorService` + `Handler`
- `startActivityForResult` → `ActivityResultLauncher`

### 废弃 API 替换
| 废弃 API | 现代替代方案 |
|----------|-------------|
| `findViewById` | ViewBinding |
| `AsyncTask` | `ExecutorService` + `Handler` |
| `startActivityForResult` | `ActivityResultLauncher` |

### 项目补全
- **day-14** — 补全命令行 JSON 解析器完整项目
- **day-13/15/21/28/35/42/49** — 修复缺失或损坏的 mipmap 图标资源

### 核心知识点补充
- `day-11/study.md` — Stream API
- `day-10/study.md` — 线程池
- `day-31/study.md` — Room Migration
- `day-55/study.md` — 测试专题

### Objective-C / JS 对比专栏
已添加对比专栏的位置：day-01、day-10、day-11、day-15、day-16、day-17、day-20、day-22、day-29、day-36、day-43

### 编译错误修复
- **day-42** — `MockNewsApiService` 的 `retrofit2.Request` 改为 `okhttp3.Request`；补充 `timeout()` 实现；补充 View import
- **day-49** — `bottom_nav_menu.xml` 移除私有系统图标；`MockNewsData` 补充 `isFavorite` 参数

### 可运行性验证结果
| 项目 | 类型 | 编译结果 |
|------|------|----------|
| day-07 | 命令行 Java | BUILD SUCCESSFUL |
| day-14 | 命令行 Java | BUILD SUCCESSFUL |
| day-13/15/21/28/35/42/49/50 | Android App | BUILD SUCCESSFUL |

---

## 变更文件速查表

| 日期 | 文件 | 变更类型 |
|------|------|----------|
| 2026/04/18 | `day-19/study.md` | 重写拆分 |
| 2026/04/18 | `day-19/exercises.md` | 重写拆分 |
| 2026/04/18 | `day-19/review.md` | 重写拆分 |
| 2026/04/18 | `modern-android/` | 新增目录（5 个文件） |
| 2026/04/18 | `day-33/study.md` | 追加学习顺序建议 |
| 2026/04/18 | `day-25/study.md` | 追加延伸阅读 |
| 2026/04/18 | `README.md` | 更新 Week 5 描述 |
| 2026/04/18 | `CLAUDE.md` | 更新 Week 5 描述 |
| 2026/04/17 | `BUILD_REPORT.md` | 新增编译验证报告 |
| 2026/04/17 | `PROGRESS.md` | 更新修复记录 |
| 2026/04/17 | 8 个项目源码 | 编译修复、ViewBinding 替换、废弃 API 更新 |
