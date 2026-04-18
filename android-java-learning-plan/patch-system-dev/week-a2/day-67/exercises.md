# Day 67 周末项目作业

## 项目：3 模块 2 Flavor 的 Demo 项目（必做）

按照 `study.md` 中的需求，独立完成 `WeekA2Demo` 项目。

### 需求清单

1. **模块结构**：`app`（Application）+ `library-core`（Library）+ `library-feature`（Library）。
2. **Flavor 定义**：`chery`（奇瑞）和 `exeed`（星途），使用 `flavorDimensions "brand"`。
3. **接口与实现分离**：
   - `library-core` 中定义 `IVehicleAdapter` 接口。
   - `app` 的每个 Flavor 中提供独立的 `VehicleAdapterImpl` 实现。
4. **BuildConfig 注入**：每个 Flavor 至少定义 2 个 `buildConfigField`。
5. **资源差异**：每个 Flavor 有不同的 `theme_color` 和 `app_name`。
6. **功能展示**：`MainActivity` 展示车型信息、导航提供商、天窗支持情况。
7. **（加分项）** 使用 `build-logic` Convention 插件统一管理 `compileSdk`、`minSdk` 等配置。

### 提示

- 先创建模块和 Flavor，再写代码。每完成一步就 Sync 一次，避免问题堆积。
- `library-feature` 对 `library-core` 使用 `api` 依赖，确保 `app` 能访问 `IVehicleAdapter`。
- Flavor 专属实现类不要放在 `main` 中。

### 验收标准

- [ ] `./gradlew :app:assembleCheryDebug` 编译成功。
- [ ] `./gradlew :app:assembleExeedDebug` 编译成功。
- [ ] `cheryDebug` APK 运行后显示奇瑞车型信息和橙色主题。
- [ ] `exeedDebug` APK 运行后显示星途车型信息和蓝色主题。
- [ ] 两个 APK 的包名不同（`com.example.weeka2demo.chery` vs `com.example.weeka2demo.exeed`）。
- [ ] 提交项目源码 + 两张运行截图（chery 和 exeed）。
