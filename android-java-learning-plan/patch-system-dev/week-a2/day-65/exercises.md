# Day 65 课后练习

## 练习 1：创建 Convention 插件统一版本号（必做）

在 `build-logic` 中创建一个 Convention 插件，统一所有模块的 `compileSdk` 和 `minSdk`。

### 需求

1. 创建 `build-logic` 模块，编写 `VersionConventionPlugin`。
2. 插件中定义 `compileSdk = 34`、`minSdk = 24`、`targetSdk = 34`。
3. 插件同时自动添加公共依赖：`androidx.appcompat:appcompat:1.6.1`。
4. `app` 模块和 `library-core` 模块都应用该插件。
5. 在 `app` 模块的 `MainActivity` 中显示 `BuildConfig.VERSION_NAME`，验证插件生效。

### 提示

- 自动添加依赖需要在插件中操作 `target.dependencies`。
- Kotlin DSL 中依赖的写法：`target.dependencies.add("implementation", "androidx.appcompat:appcompat:1.6.1")`。
- 记得在 `build-logic/build.gradle.kts` 的 `gradlePlugin` 块中注册新插件。

### 验收标准

- [ ] `app/build.gradle` 和 `library-core/build.gradle` 中不出现 `compileSdk`、`minSdk`、`targetSdk` 的重复配置。
- [ ] 项目能编译运行，`app` 的 `BuildConfig` 正确生成。
- [ ] 修改 `build-logic` 中的 `compileSdk` 后，Sync 能影响所有模块。

---

## 练习 2：为 Convention 插件添加 BuildType 配置（选做）

扩展练习 1 的插件，自动配置以下 BuildType：

1. `debug`：开启调试信息，设置 `applicationIdSuffix ".debug"`（仅 app 模块）。
2. `release`：关闭调试，开启代码压缩（`minifyEnabled true`）。
3. `staging`：新增一个 BuildType，继承 `release` 的配置，但 `applicationIdSuffix ".staging"`。

### 验收标准

- [ ] `./gradlew assembleStaging` 能成功编译（可能需要配置签名或关闭签名验证）。
- [ ] Build Variants 窗口中能看到 `staging` 选项。
- [ ] `staging` 版本的包名包含 `.staging` 后缀。
