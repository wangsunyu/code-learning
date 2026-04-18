# Day 67 周末项目讲解与评分标准

## 评分维度

| 维度 | 权重 | 说明 |
|------|------|------|
| 功能完整性 | 40% | 3 模块、2 Flavor、接口实现分离、BuildConfig、资源差异均正确实现 |
| 代码规范 | 20% | 目录结构清晰，命名规范，无重复配置（使用了 Convention 插件加分） |
| 设计合理性 | 20% | 模块职责清晰，依赖方向正确（app → feature → core），无循环依赖 |
| 扩展性 | 20% | 新增第三个 Flavor 时工作量小（只需新增 SourceSet 和配置） |

---

## 参考答案

完整项目代码见 `examples/weekly-demo/`。

### 关键文件清单

| 文件 | 作用 |
|------|------|
| `settings.gradle` | 注册 3 个模块，include build-logic |
| `build.gradle` | 声明 AGP 和 Kotlin 插件版本 |
| `build-logic/.../AndroidApplicationConventionPlugin.kt` | app 模块公共配置 |
| `build-logic/.../AndroidLibraryConventionPlugin.kt` | library 模块公共配置 |
| `library-core/build.gradle` | 应用 Convention 插件 |
| `library-core/.../IVehicleAdapter.java` | 公共接口 |
| `library-feature/build.gradle` | 应用 Convention 插件，api 依赖 core |
| `library-feature/.../VoiceManager.java` | 语音功能类 |
| `app/build.gradle` | 应用 Convention 插件，定义 Flavor，依赖 feature |
| `app/src/main/.../MainActivity.java` | 主界面 |
| `app/src/chery/.../VehicleAdapterImpl.java` | 奇瑞适配实现 |
| `app/src/exeed/.../VehicleAdapterImpl.java` | 星途适配实现 |

---

## 常见错误提醒

1. **Duplicate class**：main 和 Flavor 中同时存在同名实现类。解决：main 中只放接口，实现类完全下沉到 Flavor SourceSet。
2. **api vs implementation 混淆**：`library-feature` 对 `library-core` 如果用 `implementation`，`app` 中无法直接使用 `IVehicleAdapter`。解决：公共 API 暴露的依赖用 `api`。
3. **build-logic 编译失败**：`build-logic/build.gradle.kts` 中 `compileOnly` 的 AGP 版本与根目录 `build.gradle` 中的版本不一致。解决：统一版本号。
4. **BuildConfig 字符串缺少转义**：`buildConfigField "String", "KEY", "value"` 会生成 `public static final String KEY = value;`（缺少引号）。正确：`"\"value\""`。
5. **忘记 Sync**：修改 `build-logic` 后未重新 Sync，导致模块使用的是旧插件逻辑。
6. **applicationId 冲突**：两个 Flavor 的 `applicationId` 相同，导致手机上只能安装一个版本。解决：为每个 Flavor 设置不同的 `applicationId`。
