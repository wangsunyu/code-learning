# convention-plugin-demo

Day 65 完整代码示例：Gradle Convention 插件。

## 项目结构

```
convention-plugin-demo/
├── build-logic/                # 独立 included build
│   ├── settings.gradle.kts
│   ├── build.gradle.kts
│   └── convention/
│       └── src/main/kotlin/
│           ├── AndroidApplicationConventionPlugin.kt
│           └── AndroidLibraryConventionPlugin.kt
├── app/
│   └── build.gradle            # 应用 Convention 插件
└── library-core/
    └── build.gradle            # 应用 Convention 插件
```

## 运行方式

1. 用 Android Studio 打开 `convention-plugin-demo` 文件夹。
2. 等待 Gradle Sync 完成（build-logic 会先编译）。
3. 选择 `app` 模块，点击运行。
4. 观察 `app/build.gradle` 和 `library-core/build.gradle`，公共配置全部来自 Convention 插件。

## 关键知识点

- `build-logic` 是独立的 included build，需要在根目录 `settings.gradle` 中 `includeBuild('build-logic')`。
- Convention 插件用 Kotlin 编写，实现 `Plugin<Project>` 接口。
- 插件中通过 `extensions.configure<ApplicationExtension>` 修改 Android 构建配置。
- 模块级 `build.gradle` 只需要声明 `id 'my.convention.android.application'`，无需重复写 compileSdk 等。
