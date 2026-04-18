# Day 66 课后练习

## 练习 1：编写自定义 Gradle Task（必做）

在 app 模块的 `build.gradle` 中编写两个自定义 Task。

### 需求

1. **Task `copyAssets`**：
   - 将 `app/src/main/assets/` 下的所有文件复制到 `app/build/outputs/assets-backup/`。
   - 如果目标目录不存在，自动创建。
   - 复制完成后打印复制的文件数量和总大小（字节）。

2. **Task `printVariantInfo`**：
   - 在 `afterEvaluate` 钩子中注册（确保 `android` 扩展已配置）。
   - 打印当前模块的所有 BuildType 名称和 ProductFlavor 名称。
   - 如果没有 Flavor，打印 "No flavors defined"。

### 提示

- 使用 `fileTree('src/main/assets')` 遍历 assets 目录。
- `android.buildTypes` 和 `android.productFlavors` 是命名域集合，可以用 `.each` 遍历。
- 注意 `doLast` 的使用，避免在 Configuration 阶段执行文件操作。

### 验收标准

- [ ] `./gradlew copyAssets` 能成功运行，且 `build/outputs/assets-backup/` 中的文件与 `src/main/assets/` 一致。
- [ ] `./gradlew printVariantInfo` 能正确列出所有 BuildType 和 Flavor。
- [ ] 提交运行截图或终端输出。

---

## 练习 2：Task 依赖与构建钩子（选做）

在上题基础上，实现以下功能：

1. 让 `copyAssets` 在 `mergeDebugAssets` 之后执行（`mergeDebugAssets` 是 Android Gradle Plugin 自带的 Task）。
2. 使用 `gradle.buildFinished` 钩子，在构建结束时打印构建耗时（从启动到结束的总时间）。
3. 使用 `tasks.whenTaskAdded` 钩子，每当有新 Task 被添加时，如果 Task 名称包含 "Test"，则打印 `"Test task added: xxx"`。

### 验收标准

- [ ] `./gradlew assembleDebug` 执行时，`copyAssets` 在资源合并后自动运行。
- [ ] 构建结束时能看到耗时统计。
- [ ] 构建过程中能看到 Test task 的添加日志。
