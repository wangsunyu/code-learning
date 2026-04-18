# gradle-task-demo

Day 66 完整代码示例：Gradle 任务与生命周期。

## 项目结构

```
gradle-task-demo/
├── app/
│   └── build.gradle            # 包含多个自定义 Task 和生命周期钩子
```

## 运行方式

1. 用 Android Studio 打开 `gradle-task-demo` 文件夹。
2. 等待 Gradle Sync 完成。
3. 在 Terminal 中运行自定义 Task：

```bash
./gradlew hello
./gradlew generateVersionInfo
./gradlew countLines
./gradlew assembleDebug
```

## 关键知识点

- Gradle 构建三阶段：Initialization → Configuration → Execution
- 自定义 Task 使用 `tasks.register`，实际工作放在 `doLast` / `doFirst` 中
- 生命周期钩子：`afterEvaluate`、`tasks.whenTaskAdded`、`gradle.buildFinished`
- Task 依赖：`dependsOn`、`finalizedBy`
