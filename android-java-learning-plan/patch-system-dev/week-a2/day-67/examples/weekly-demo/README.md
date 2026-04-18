# WeekA2Demo

Day 67 周末完整项目：3 模块 2 Flavor 的 Demo 项目。

## 项目结构

```
WeekA2Demo/
├── build-logic/                # Convention 插件（独立 included build）
│   └── convention/
│       └── src/main/kotlin/
│           ├── AndroidApplicationConventionPlugin.kt
│           └── AndroidLibraryConventionPlugin.kt
├── library-core/               # 公共接口模块
│   └── IVehicleAdapter.java
├── library-feature/            # 业务功能模块
│   └── VoiceManager.java
└── app/                        # 主应用模块
    ├── src/main/               # 公共代码
    ├── src/chery/              # 奇瑞 Flavor 专属代码和资源
    └── src/exeed/              # 星途 Flavor 专属代码和资源
```

## 模块依赖关系

```
app (implementation) → library-feature (api) → library-core
```

## 运行方式

1. 用 Android Studio 打开 `weekly-demo` 文件夹。
2. 等待 Gradle Sync 完成（build-logic 会先编译）。
3. 打开 Build Variants 窗口，切换 `cheryDebug` 或 `exeedDebug`。
4. 点击运行，观察不同 Flavor 的差异：
   - **chery**：橙色主题、百度地图、支持天窗
   - **exeed**：蓝色主题、高德地图、不支持天窗

## 构建命令

```bash
./gradlew :app:assembleCheryDebug
./gradlew :app:assembleExeedDebug
```

## 验收 Checklist

- [ ] `cheryDebug` 和 `exeedDebug` 都能编译成功
- [ ] 两个 APK 的包名不同
- [ ] 界面显示对应车型的信息和主题颜色
- [ ] `library-core` 和 `library-feature` 使用了 Convention 插件，无重复配置
