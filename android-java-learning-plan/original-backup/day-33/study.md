# 第三十三天：APK 包体积优化 — WebP、R8 代码压缩、动态功能模块

## 学习目标

- 深入理解 APK 包体积对安装转化率、OTA 升级带宽、运行时内存占用的影响机制。
- 掌握 WebP 有损/无损转换策略，以及矢量图（Vector Drawable）在多分辨率场景下的替代方案。
- 精通 R8 代码压缩、混淆、优化的配置方法，能够编写完整的 ProGuard 规则并排查误删问题。
- 理解动态功能模块（Dynamic Feature Modules）和 App Bundle 分发机制，能够设计按需下载的架构。
- 学会使用 APK Analyzer 逐层拆解包体积，建立系统化的体积治理流程。

## 核心概念

### 1. APK 解剖学与体积分层

APK 本质上是一个 ZIP 压缩包，其内部结构决定了优化必须分层进行：

- `classes.dex`：Dalvik/ART 可执行字节码。DEX 大小与代码量、方法数、字符串常量池直接相关。多 DEX（Multidex）会增加额外索引开销。
- `resources.arsc`：编译后的资源索引表。包含所有资源名称、类型、配置变体的映射。冗余语言和未使用的资源都会膨胀此文件。
- `res/`：图片、布局、动画、XML 可绘制对象等。图片资源通常是体积大户，尤其是未压缩的 PNG 和 JPEG。
- `lib/`：原生 `.so` 动态库。不同 ABI（`arm64-v8a`、`armeabi-v7a`、`x86`、`x86_64`）的库会全部打包，导致数倍膨胀。
- `assets/`：未经编译的原始文件（字体、游戏数据、配置文件、HTML5 资源）。`aapt2` 不会对其进行压缩或优化。
- `META-INF/`：签名信息（v1/v2/v3）。虽然不可删除，但可通过精简 v1 签名文件减少少量体积。

体积优化不是单点操作，而是针对每一层分别制定策略，再使用 APK Analyzer 验证效果。

### 2. WebP 转换与图片资源治理

WebP 是 Google 推出的现代图片格式，Android 支持情况如下：
- 有损 WebP：API 15+ 完整支持，通常比 JPEG 小 25%–35%。
- 无损/透明 WebP：API 18+ 支持，通常比 PNG 小 25%–35%。
- 动画 WebP：API 28+ 支持，可替代 GIF。

转换策略：
- 所有大于 100KB 的 PNG/JPEG 优先转为 WebP。Android Studio 提供批量转换工具（`Refactor → Convert to WebP`），支持有损预览和批量替换。
- 小于 1KB 的小图标（如 24×24 的 notification icon）不建议转 WebP，因为 WebP 文件头开销可能抵消压缩收益。
- 对于纯色或几何图形，优先使用 Vector Drawable。一个 XML 矢量文件可以替代 5 套密度切图（mdpi 到 xxxhdpi），显著减少 `res/` 体积。
- 对于复杂照片或渐变背景，WebP 有损质量设置为 75%–85% 是视觉无损与体积的最佳平衡点。

### 3. R8 代码压缩与混淆机制

R8 自 Android Gradle Plugin 3.4 起替代 ProGuard 成为默认压缩器。它在一个步骤中完成以下工作：
- **Tree Shaking（摇树优化）**：从 `-keep` 规则声明的入口类和 `AndroidManifest.xml` 中引用的组件出发，构建可达调用图，删除未被调用的类、方法、字段。
- **Code Optimization（代码优化）**：内联常量、删除死分支、简化反射调用、重新排序指令以提高压缩率。
- **Name Obfuscation（名称混淆）**：将包名、类名、方法名、字段名替换为短名称（如 `a`、`b`、`c`），显著减小 DEX 字符串常量池。
- **Dex Splitting（DEX 拆分）**：将优化后的类合并到最少数量的 `.dex` 文件中，减少 Multidex 开销。

R8 通常能将 Release DEX 体积减少 30%–50%。关键配置：
```gradle
android {
    buildTypes {
        release {
            minifyEnabled true
            shrinkResources true
            proguardFiles getDefaultProguardFile('proguard-android-optimize.txt'), 'proguard-rules.pro'
            zipAlignEnabled true
        }
    }
}
```

`shrinkResources` 的工作原理：
1. R8 先分析哪些代码是活的（reachable）。
2. 扫描 `resources.arsc` 和 `res/`，找出未被活代码引用的资源。
3. 将未使用资源替换为 1 字节占位文件，以保留资源 ID 不变性，防止 `Resources.getIdentifier` 等反射调用崩溃。

### 4. 动态功能模块与按需分发

动态功能模块（Dynamic Feature Module）允许将应用拆分为安装时模块和按需模块：
- **安装时分发**：用户从 Google Play 安装基础 APK 时一并安装。
- **按需分发**：用户首次进入某功能时，通过 Play Core Library 下载并安装该模块的 Split APK。
- **按条件分发**：根据设备特性（如 AR 支持、国家/地区）自动决定安装时机。

适用场景：
- 大型机器学习模型（如 TensorFlow Lite 模型）。
- 游戏引擎或大型原生库。
- 低频高级功能（如视频编辑、AR 试妆）。
- 多语言资源包（Language Split）。

### 5. Assets 与原生库体积优化

- `assets/` 中的文件不会被 `aapt2` 压缩。对于大型 JSON/XML 配置文件，应在打包前使用 gzip 压缩，运行时通过 `GZIPInputStream` 解压。
- 字体资源优先使用可变字体（Variable Font），单个 TTF/TTC 文件通过坐标轴（axes）替代多个字重文件。
- 原生库通过 `ndk.abiFilters` 仅保留目标 ABI，或使用 App Bundle 按 ABI 分包。Play Store 会自动为每个设备安装仅包含对应 ABI 的 APK。

## 源码分析

### R8 Tree Shaking — `Enqueuer.traceMethodDefinition`

R8 的摇树优化核心在 `com.android.tools.r8.shaking.Enqueuer` 中：
```java
void traceMethodDefinition(DexMethod method, ProgramMethod context) {
    if (!isMethodTargeted(method)) {
        return;
    }
    // 将方法标记为存活，并递归追踪其内部调用的其他方法
    markMethodAsLiveAndTrace(method, context);
}
```
- 逐行解读：
  - 第 1 行：`traceMethodDefinition` 接收一个 `DexMethod` 和调用上下文 `ProgramMethod`。
  - 第 2 行：`isMethodTargeted` 检查该方法是否被任何存活代码调用，或被 `-keep` 规则显式保留。
  - 第 3 行：如果未被目标化，直接返回，该方法将被后续阶段删除。
  - 第 5 行：标记方法为存活，并递归追踪其方法体中调用的所有类、方法、字段。

未被任何根节点（root）到达的方法会被剪枝。如果代码通过反射调用某个类但未在 ProGuard 规则中保留，R8 会误判为死代码，导致运行时 `ClassNotFoundException`。

### `aapt2` 资源编译与 `Shrinker` 资源剥离

`aapt2` 在链接阶段生成 `resources.arsc`，资源 ID 格式为 `0x7f010001`（包 ID + 类型 ID + 条目 ID）。

Gradle 资源压缩插件 `Shrinker.java` 的执行流程：
1. 读取 R8 生成的 `usage.txt`，获取所有被代码引用的资源 ID 集合。
2. 遍历 `resources.arsc`，删除未引用资源的条目，但保留 ID 槽位（用占位文件替代）。
3. 输出精简后的 `resources.arsc` 和 `res/` 目录。

这解释了为什么 `shrinkResources` 必须在 `minifyEnabled true` 时才能工作：没有代码可达性分析，就无法判断哪些资源是安全的。

## 最佳实践

1. 所有大于 100KB 的位图必须转为 WebP；小图标和简单图形全面替换为 Vector Drawable。
2. Release 构建必须同时开启 `minifyEnabled true`、`shrinkResources true`、`zipAlignEnabled true`。
3. 为 JSON 序列化模型类、反射调用类、Room 实体、Retrofit 接口编写明确的 `-keep` 规则，避免 R8 误删。
4. 使用 APK Analyzer 对比每次发版前后的体积变化，定位异常膨胀点。
5. 将大型原生库、ML 模型、低频功能拆分为 Dynamic Feature Module，降低基础 APK 体积。
6. 通过 `ndk.abiFilters` 或 App Bundle ABI Split 控制 `lib/` 体积，避免全量 ABI 打包。
7. 对 `assets/` 中的大型文本资源进行 gzip 预压缩，减少原始体积。
8. 移除未使用的第三方 SDK 和依赖库，定期运行 `./gradlew app:dependencies` 审查传递依赖。

## 常见坑点

1. `shrinkResources` 未配合 `minifyEnabled` 使用：资源压缩依赖代码可达性分析，单独开启无效。
2. 混淆了 Gson/Retrofit 使用的模型类但未保留字段名：导致 JSON 解析失败或字段全为 null。
3. 将小于 1KB 的 PNG 转为 WebP：WebP 文件头（约 20 字节）和容器开销可能导致体积反而增大。
4. 未在 `proguard-rules.pro` 中保留 `SerializedName` 注解：Gson 反射序列化时找不到字段映射。
5. 动态功能模块中引用了基础模块未暴露的类：导致 ClassNotFoundError，必须正确配置 `api` 依赖。
6. 使用 `tools:keep` 白名单时路径写错：Lint 不会报错，但运行时资源会被错误删除。
7. 未测试 R8 优化后的 Release 包：某些反射调用在 Debug 正常但在 Release 崩溃。

## 知识延伸

- **App Bundle 与 Play Feature Delivery**：深入学习 `bundletool` 命令行工具，模拟不同设备配置生成 APK 集合，验证拆分效果。
- **Baseline Profile**：结合 R8 优化与 Baseline Profile，提升应用启动速度的同时不增加包体积。
- **资源去重与合并**：大型项目中可能存在同名但内容相同的资源文件，可通过自定义 Gradle Task 进行 MD5 去重。
- **Native 代码体积优化**：使用 `-Oz` 编译标志、移除未使用的 C++ 模板实例化、启用 LTO（Link Time Optimization）进一步压缩 `.so` 体积。
