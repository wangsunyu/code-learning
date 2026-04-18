# Day 62 课后练习

## 练习 1：创建三模块项目（必做）

创建一个多模块 Android 项目，结构如下：

```
MyMultiModule/
├── app/               # Application 模块
├── data/              # Library 模块（数据层）
└── domain/            # Library 模块（业务层）
```

### 需求

1. `domain` 模块提供一个 `UserRepository` 接口和一个 `User` 实体类。
2. `data` 模块依赖 `domain` 模块，提供 `UserRepositoryImpl` 实现（用内存 List 模拟数据）。
3. `app` 模块依赖 `data` 模块，在 `MainActivity` 中调用 `UserRepositoryImpl` 获取用户列表并显示在 `TextView` 中。
4. `data` 对 `domain` 使用 `implementation`；`app` 对 `data` 使用 `implementation`。

### 提示

- `domain` 模块的 `build.gradle` 不需要任何 `dependencies`。
- `data` 模块的 `build.gradle` 需要 `implementation project(':domain')`。
- `app` 模块的 `build.gradle` 需要 `implementation project(':data')`。
- 注意 `settings.gradle` 中必须 include 三个模块。

### 验收标准

- [ ] 项目能在 Android Studio 中 Gradle Sync 成功。
- [ ] `./gradlew :app:assembleDebug` 编译成功。
- [ ] App 运行后显示至少 2 个用户名。
- [ ] 修改 `domain` 模块中的 `User` 类后，Gradle 只重新编译 `domain` 和依赖它的模块（观察 Build 窗口）。

---

## 练习 2：体验 api vs implementation 的差异（选做）

在上题基础上：

1. 在 `domain` 模块中添加一个第三方依赖（例如 `implementation 'com.google.code.gson:gson:2.10.1'`）。
2. 在 `data` 模块中尝试使用 `Gson` 类（如果编译通过，说明 `implementation` 不影响本模块）。
3. 在 `app` 模块中尝试直接使用 `Gson` 类，观察编译是否报错。
4. 将 `domain` 对 `gson` 的依赖改为 `api`，再次观察 `app` 模块是否能使用 `Gson`。

### 验收标准

- [ ] 能清晰解释 `api` 和 `implementation` 对上层模块的影响差异。
- [ ] 提交对比实验的截图或文字说明。
