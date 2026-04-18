# 第四十五天：ProGuard/R8 规则编写、混淆排错、mapping.txt 堆栈还原

## 学习目标

1. 深入理解 R8 与旧版 ProGuard 在架构、性能和行为差异上的本质区别，能够在项目中正确选择和配置 shrinker。
2. 精通 ProGuard/R8 规则语法（`-keep`、`-keepclassmembers`、`-keepnames`、`-dontwarn` 等），能够针对反射、序列化、Parcelable、View  inflation 等场景编写精准的 keep 规则。
3. 掌握 release-only crash 的排查方法论：复现、捕获、retrace、定位、修复的完整闭环。
4. 熟练使用 `retrace` 工具（命令行与 Gradle 任务）将混淆后的堆栈还原为可读堆栈。
5. 通过源码分析解释 R8 的 live/dead 分析、tree shaking、obfuscation、inlining 四大阶段的工作原理。

## 核心概念

### 一、R8 与 ProGuard 的架构演进

在 Android Gradle Plugin 3.4 之前，代码压缩和混淆由 ProGuard 完成，后续由 DX/D8 生成 DEX。R8 是 Google 开发的下一代 shrinker，它将 shrinking、obfuscation、optimization 和 DEX 生成合并为单一 pass，显著提升了构建速度。

#### 1.1 行为差异与兼容性

R8 与 ProGuard 的配置语言保持兼容（都使用 `-keep` 语法），但 R8 更加激进：
- **Inlining**：R8 会将短方法内联到调用处，减少方法调用开销，但可能导致 retraced 堆栈中缺少某些方法帧。
- **Outline conversion**：R8 会将重复代码提取为 outline 方法，进一步优化 DEX 大小。
- **Kotlin metadata 重写**：R8 会重写 Kotlin 的 `@Metadata` 注解，某些依赖反射读取 Kotlin 元数据的库（如 Jackson、Moshi）可能需要额外的 keep 规则。
- **默认优化级别**：R8 默认启用更多优化，某些在 ProGuard 下正常运行的代码在 R8 下可能因过度优化而崩溃。

#### 1.2 何时需要禁用 R8 优化

如果遇到难以解释的 release-only crash，可以临时禁用 R8 优化以缩小问题范围：

```proguard
-dontoptimize
-dontshrink
```

注意：`-dontshrink` 会完全禁用代码删除，APK 体积会显著增大，仅用于调试。

### 二、Keep 规则语义精讲

#### 2.1 `-keep` 家族

- **`-keep class xxx { ... }`**：保留类名和指定的成员（字段/方法），防止被重命名和删除。
- **`-keepclassmembers class xxx { ... }`**：保留成员，但允许类名被混淆。适用于只需要反射访问成员、类名本身不重要的场景。
- **`-keepnames class xxx`**：如果类被保留（未被 tree shaking 删除），则保留其原始类名；如果类本身就会被删除，则不强制保留。
- **`-keepclassmembernames class xxx { ... }`**：与 `-keepnames` 类似，但作用于成员。
- **`-dontwarn class xxx`**：抑制关于缺失类的警告。仅用于可选依赖，滥用会导致运行时 `NoClassDefFoundError`。

#### 2.2 反射与序列化的 keep 策略

任何通过反射访问的类、方法、字段都必须显式 keep。常见场景：

- **Gson / Jackson 模型**：保留类、无参构造器、字段名。
  ```proguard
  -keep class com.example.model.** {
    <init>();
    <fields>;
  }
  ```
- **Room 实体与 DAO**：保留 `@Entity` 类及其字段、`@Dao` 接口及其方法。
  ```proguard
  -keep class * { @androidx.room.Entity <fields>; }
  -keep interface * { @androidx.room.Dao <methods>; }
  ```
- **Parcelable**：保留 `CREATOR` 字段和 `Parcel` 构造器。
  ```proguard
  -keepclassmembers class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator CREATOR;
    public <init>(android.os.Parcel);
  }
  ```
- **View Inflation**：从 XML 中 inflate 的自定义 View 需要保留双参构造器。
  ```proguard
  -keepclassmembers class * extends android.view.View {
    public <init>(android.content.Context, android.util.AttributeSet);
  }
  ```

### 三、mapping.txt 与 retrace

#### 3.1 mapping.txt 的结构

R8 在构建 release 变体时生成 `app/build/outputs/mapping/<variant>/mapping.txt`。每一行映射一个原始名称到混淆后的名称：

```
com.example.news.ui.ArticleListViewModel -> com.example.news.a:
    void fetchArticles() -> a
    java.lang.Runnable refreshRunnable -> b
```

#### 3.2 retrace 的使用

Android SDK 的 `cmdline-tools` 中提供了 `retrace` 工具：

```bash
$ANDROID_HOME/cmdline-tools/latest/bin/retrace mapping.txt obfuscated_trace.txt > retraced_trace.txt
```

Gradle 也提供了 `retrace` 任务：

```bash
./gradlew retrace --stacktrace-file=crash.txt --mapping-file=mapping.txt
```

#### 3.3 保留行号信息

如果 `mapping.txt` 中缺少行号映射，retrace 会输出 `Unknown source`。必须在 ProGuard 规则中保留：

```proguard
-keepattributes LineNumberTable, SourceFile
```

### 四、Release-Only Crash 排查方法论

Release-only crash（仅在 release/minified 构建中出现）通常由以下原因导致：
1. **反射访问的类/方法被删除或重命名**：如 Gson 模型缺少 keep 规则。
2. **R8 inlining 暴露了隐藏的 NPE**：某个方法在 debug 构建中因方法调用顺序巧合地避免了 NPE，但 inline 后执行顺序改变，触发了 NPE。
3. **`-dontwarn` 掩盖了真实的缺失依赖**：编译期警告被抑制，运行期类加载失败。
4. **Kotlin metadata 被重写导致库行为异常**：如某些依赖 Kotlin 反射的序列化库。

排查步骤：
1. **复现**：在本地构建一个 `minifyEnabled true` 但 `debuggable true` 的构建变体（如 `minifiedDebug`）。
2. **捕获**：运行应用，复现崩溃，通过 logcat 或崩溃报告工具获取完整堆栈。
3. **retrace**：使用对应版本的 `mapping.txt` 还原堆栈。
4. **定位**：分析还原后的堆栈，判断是类被删除、方法被 inline、还是反射失败。
5. **修复**：添加精准的 keep 规则，或重构代码避免反射，重新构建验证。

## 源码分析

### R8 ClassNameMinifier 的命名策略

在 `com.android.tools.r8.naming.ClassNameMinifier` 中，R8 按照以下策略为保留的类分配短名称：
1. 按类在继承层次中的深度和引用频率排序。
2. 优先分配单字母名称（`a`, `b`, `c` ...），然后是双字母名称（`aa`, `ab` ...）。
3. 命名是确定性的：只要输入（代码、依赖、keep 规则）不变，输出的混淆名称也是稳定的。

这解释了为什么：
- 不同构建之间的 `mapping.txt` 可能不同（因为依赖版本或代码变更导致排序变化）。
- 同一个版本的 release 构建，retraced 结果是一致的。

### R8 Enqueuer 的 Live/Dead 分析

在 `com.android.tools.r8.shaking.Enqueuer` 中，R8 通过以下步骤判断一个类是否“存活”：
1. 从入口点（manifest 中注册的组件、`-keep` 规则指定的类、JNI 方法、`main` 方法）开始遍历。
2. 追踪所有可达的类、字段、方法调用链（transitive closure）。
3. 如果一个类没有被任何存活的方法引用，且其静态初始化器（`<clinit>`）没有副作用，则标记为 dead，在 tree shaking 阶段被删除。
4. 如果某个类被 `-keep` 规则显式保留，即使没有任何调用链指向它，也会被标记为 live。

这解释了为什么添加一条 `-keep` 规则可能导致大量“无关”类被保留：因为被 keep 的类可能引用了其他类，R8 必须保留整个传递闭包以保证运行时不出现 `NoClassDefFoundError`。

### AGP R8Task 与 mapping 输出

在 `com.android.build.gradle.internal.tasks.R8Task` 中，AGP 调用 R8 并收集其输出的 `mapping.txt`。如果项目使用了 Firebase Crashlytics 等第三方崩溃报告服务，AGP 还会将 library 的 mapping 与 app 的 mapping 合并，生成统一的 mapping 文件供上传。

## 最佳实践

1. **Keep 规则尽量窄**：使用具体的包名和成员签名，避免 `-keep class **.model.** { *; }` 这种过度宽泛的规则。
2. **优先使用 `-keepclassmembers`**：如果只需要保留类的成员（如 Gson 字段），而类名本身可以混淆，应使用 `-keepclassmembers` 以进一步减小 APK。
3. **版本控制 `proguard-rules.pro`**：将 keep 规则作为代码资产进行管理，禁止在 `build.gradle` 中动态生成规则（除非必要）。
4. **归档每一版 mapping.txt**：每次 release 构建的 `mapping.txt` 必须上传到安全的 artifact 仓库或崩溃报告服务。丢失 mapping 意味着生产环境的混淆堆栈无法解读。
5. **谨慎使用 `@Keep` 注解**：`@Keep` 会污染源代码，将构建工具 concern 引入业务代码。仅在框架边界（如 `Parcelable`、自定义 View）少量使用，大规模 keep 规则应写在 `proguard-rules.pro` 中。
6. **构建 minifiedDebug 变体用于日常调试**：在 `buildTypes` 中定义一个 `minifiedDebug`，启用 `minifyEnabled true` 但保留 `debuggable true`，方便在开发期提前发现 R8 问题。
7. **定期检查 R8 full mode 兼容性**：AGP 8.0+ 默认启用 R8 full mode，行为比普通模式更激进。升级 AGP 后应全面测试 release 构建。
8. **使用 `-printconfiguration` 审查最终规则**：在 `proguard-rules.pro` 中添加 `-printconfiguration build/outputs/mapping/full-config.txt`，可以查看 R8 实际使用的完整规则集（包括 AGP 和依赖库注入的规则），便于排查意外 keep 或意外删除。

## 常见坑点

1. **`-dontwarn` 滥用**：用 `-dontwarn` 消除所有编译警告是一种掩耳盗铃的做法。它只抑制警告，不会将缺失的类加入 classpath，运行期很可能抛出 `NoClassDefFoundError`。
2. **过度宽泛的 `-keep` 规则**：`-keep class com.example.** { *; }` 会保留整个包下的所有类，严重削弱 shrinking 效果，导致 APK 体积大幅增加。
3. **忘记保留 `LineNumberTable`**：没有行号信息的 `mapping.txt` 只能还原类名和方法名，无法还原行号，导致生产崩溃几乎无法定位到具体代码行。
4. **假设 debug 和 release 行为一致**：R8 的 inlining 和 outline conversion 可能改变控制流，暴露出在 debug 构建中被掩盖的并发安全或空指针问题。
5. **丢失 `mapping.txt`**：CI 流水线如果没有将 `mapping.txt` 作为产物上传，几个月后收到旧版本崩溃报告时将束手无策。
6. **混淆后 Gson 反序列化字段名为空**：如果 keep 规则只保留了类和无参构造器，但字段名被混淆，Gson 可能因找不到匹配的 JSON key 而将所有字段反序列化为 null。必须同时保留 `<fields>;`。
7. **Kotlin `data class` 的 `componentN()` 被删除**：某些框架（如 Navigation Safe Args）依赖 Kotlin data class 的 `component1()` 等方法。R8 可能认为这些方法未被调用而删除，需要额外 keep `component*` 和 `copy*` 方法。

## 知识延伸

1. **R8 full mode 的额外行为**：在 full mode 下，R8 会假设代码中不存在通过 `Class.forName` 动态加载的类（除非显式 keep）。这会导致一些依赖运行时类发现的库（如某些 DI 框架）崩溃。升级到 AGP 8.0+ 时，务必仔细阅读 R8 full mode 的兼容性文档。
2. **Play App Signing 与上传密钥**：Google Play 要求使用 Play App Signing，开发者上传的 APK/AAB 使用“上传密钥”签名，而 Google 会用其管理的“应用签名密钥”重新签名。这意味着生产环境的签名密钥可能与你本地 CI 中的密钥不同，崩溃报告服务需要上传两套 mapping。
3. **DexGuard 的商业增强**：DexGuard 是 ProGuard 的商业版本，提供更强大的字符串加密、反射替换、资源混淆等能力。对于对逆向工程极度敏感的应用（如金融、游戏），可以考虑使用 DexGuard。
4. **ProGuard/R8 与 Compose 的兼容性**：Jetpack Compose 大量使用 Kotlin 元数据和内部编译器生成的类。AGP 和 Compose 编译器插件会自动注入必要的 keep 规则，但自定义 Compose 运行时扩展时仍需注意 `@Composable` 函数的 keep 问题。
5. **Mapping 文件的差分存储**：对于每月发布一次的应用，一年会产生 12 个 mapping 文件。可以使用版本控制系统（如 Git LFS）或对象存储（如 S3）进行归档，并建立 mapping 文件与 `versionName` 的索引表，便于快速检索。
