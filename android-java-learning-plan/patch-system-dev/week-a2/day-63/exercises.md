# Day 63 课后练习

## 练习 1：双 Flavor 天气 App（必做）

在单模块 Android 项目中定义两个 ProductFlavor：`beijing` 和 `shanghai`。

### 需求

1. 两个 Flavor 使用不同的 `applicationId`：
   - `beijing`：`com.example.weather.beijing`
   - `shanghai`：`com.example.weather.shanghai`
2. 使用 `buildConfigField` 定义不同的城市编码：
   - `beijing`：`"110000"`
   - `shanghai`：`"310000"`
3. 在 `MainActivity` 中显示当前 Flavor 的城市名和城市编码。
4. 为两个 Flavor 分别定义不同的主题颜色（`res/values/colors.xml` 中定义 `city_theme_color`）。

### 提示

- `flavorDimensions` 必须声明，且所有 Flavor 都要指定 `dimension`。
- 颜色资源放在 `src/beijing/res/values/colors.xml` 和 `src/shanghai/res/values/colors.xml`。
- `main` 中不要放与 Flavor 冲突的资源。

### 验收标准

- [ ] `./gradlew assembleBeijingDebug` 和 `./gradlew assembleShanghaiDebug` 都编译成功。
- [ ] 安装 Beijing 版本后，设置中显示包名为 `com.example.weather.beijing`。
- [ ] App 界面显示正确的城市名和编码，且两个 Flavor 的主题颜色不同。

---

## 练习 2：三维度 Flavor 实验（选做）

定义 `flavorDimensions "brand", "region"`，并创建以下 Flavor：

| brand | region |
|-------|--------|
| chery | china |
| exeed | oversea |

### 需求

1. 每个 Flavor 组合有不同的 `applicationIdSuffix`（例如 `cheryChina` 的包名为 `com.example.demo.chery.china`）。
2. 在 `BuildConfig` 中生成 `BRAND` 和 `REGION` 两个字段。
3. 在 `MainActivity` 中打印当前 Variant 的完整信息。

### 验收标准

- [ ] 能列出所有 Variant 名称（4 个 Flavor 组合 × 2 BuildType = 8 个 Variant）。
- [ ] 至少成功编译 2 个不同的 Variant 并运行验证。
