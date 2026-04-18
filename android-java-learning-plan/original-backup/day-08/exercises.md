# 第八天课后习题

## 习题 1：Build Trace 分析（场景思考题）

你负责优化一个中型 Android 项目的构建速度。当前 clean build 耗时约 8 分钟。

要求：
1. 设计一套完整的采集方案：使用 `./gradlew assembleDebug --profile`、`--scan`、`--configuration-cache` 三种参数，分别说明每种参数能获取到什么信息。
2. 假设 Build Analyzer 显示 `mergeDebugResources`、`dexBuilderDebug`、`packageDebug` 是 critical path 上最长的三个任务。请为每个任务提出至少一条具体优化建议。
3. 讨论：如果 `dexBuilderDebug` 耗时很长，是因为项目方法数过多，还是因为自定义 Transform 拖慢了 D8 编译？如何区分这两种情况？

---

## 习题 2：AAPT2 增量链接（编码题 + 场景思考题）

你设置了一个包含 50+ drawable 资源的项目。

要求：
1. 执行一次 full build，记录 `linkDebugResources` 的耗时。
2. 修改其中一个 drawable 文件（如替换一张 png），重新执行 debug build。
3. 使用 `gradle -i` 或查看 Gradle daemon 日志，说明 AAPT2 的 `compile` 和 `link` 命令分别执行了哪些文件。
4. 解释：为什么 `compile` 只重新编译了修改的 drawable，而 `link` 仍然执行了？`--stable-ids` 在此过程中起了什么作用？
5. 如果你删除 `build/intermediates/aapt_stable_id_file.txt` 后再构建，观察 `R.java` 是否重新生成，并解释原因。

---

## 习题 3：APK 解剖与自动化审计（编码题）

你构建了一个 release APK，需要对其内部结构进行全面检查。

要求：
1. 使用 `unzip -l` 列出 APK 中所有文件，并找出大于 1MB 的文件。
2. 使用 `aapt2 dump badging` 和 `aapt2 dump resources` 分别输出包信息和资源表摘要。
3. 使用 `apkanalyzer` 输出 dex 方法引用总数。
4. 编写一个 Bash 或 Java 脚本，自动执行上述检查，并对大于 1MB 的文件输出警告和修复建议（如压缩、分包、移除 debug 符号等）。
5. 讨论：如果 `lib/arm64-v8a/libfoo.so` 占用了 5MB，有哪些手段可以减小其体积？

---

## 习题 4：阅读 AGP 源码 — Task Graph（源码阅读题）

你克隆了 AGP 源码镜像，正在研究 `AppPlugin.kt`。

要求：
1. 用中文描述 `AppPlugin` 在配置阶段的主要职责（至少 3 条）。
2. `TaskManager` 创建的 `packageRelease` 任务直接依赖于哪些上游任务？请列出至少 4 个。
3. 签名配置（`SigningConfig`）是如何注入到 `packageRelease` 任务中的？是通过构造器传参、Task Input，还是 `doFirst` 闭包？
4. 如果你需要在 `packageRelease` 之后自动执行一个自定义任务（如上传 APK 到内测平台），应该如何安全地注册这个任务依赖？

---

## 习题 5：配置缓存修复（编码题）

你接管了一个遗留项目，运行 `./gradlew help --configuration-cache` 后发现两个配置缓存问题：

1. `build.gradle` 中使用了 `System.getenv("BUILD_NUMBER")` 直接设置 `versionCode`。
2. `build.gradle` 中使用了 `allprojects { ... }` 块统一配置仓库地址。

要求：
1. 解释为什么这两个写法会破坏配置缓存。
2. 将 `System.getenv` 改写为兼容配置缓存的 Provider API 写法。
3. 将 `allprojects` 块迁移为 Convention Plugin 或 `pluginManagement` 方案。
4. 记录修复前后的构建时间（至少 3 次取平均），并计算配置缓存带来的提升。

---

## 习题 6：Profiler 实战 — 内存泄漏定位（场景思考题）

你使用 Android Studio Memory Profiler 分析一个应用，发现 `Activity` 退出后仍然驻留在内存中。

要求：
1. 描述使用 Memory Profiler 定位泄漏的完整步骤：从捕获 Heap dump 到分析 Dominator Tree 和 Reference Chain。
2. 假设 Dominator Tree 显示 `MainActivity` 的 retained size 为 12MB，你该如何判断这 12MB 中哪些是 Activity 本身持有的、哪些是被外部引用的？
3. 如果 Reference Chain 显示 `MainActivity` 被 `MyApp.sBitmapCache`（静态 HashMap）引用，给出三种修复方案并比较优劣。
4. 讨论：Profiler 中的 "Shallow Size" 和 "Retained Size" 有什么区别？为什么泄漏分析更关注 Retained Size？

---

## 习题 7：AGP 8 迁移评估（设计分析题）

你的团队正在考虑将项目从 AGP 7.4 + Gradle 7.5 迁移到 AGP 8.x + Gradle 8.x。

要求：
1. 列出 AGP 8 的 3 项重大变更（如 namespace、non-transitive R class、R8 full mode），并说明每项对现有代码的潜在影响。
2. 设计一个迁移检查清单（Migration Checklist），包含编译前检查、编译中修复、编译后验证三个阶段。
3. 如果你的项目使用了自定义 Gradle Plugin 和 Transform API，迁移到 AGP 8 会遇到什么挑战？给出应对策略。
