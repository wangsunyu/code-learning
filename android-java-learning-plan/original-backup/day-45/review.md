# 第四十五日习题逐题讲解与评分标准

## 评分标准（总分 100 分）

| 评分维度 | 权重 | 说明 |
|---------|------|------|
| Keep 规则精准度 | 25% | 覆盖 Room/Retrofit/Gson/Parcelable，规则窄化，无过度保留 |
| Retrace 操作正确性 | 20% | 手动还原准确、CLI 命令正确、行号缺失原因解释到位 |
| Release-only crash 修复 | 25% | 最小规则正确、R8 行为解释清晰、无 mapping 时的排查策略合理 |
| R8 源码分析深度 | 20% | live/dead 分析、传递闭包、tree shaking vs obfuscation 理解准确 |
| Mapping 管理政策 | 10% | 生成存储、访问控制、丢失应对策略完整 |

## 习题一参考答案

### 完整 Keep 规则

```proguard
# === Room ===
-keep class * extends androidx.room.RoomDatabase {
  <init>();
  <fields>;
  <methods>;
}
-keep class * { @androidx.room.Entity <fields>; }
-keep class * { @androidx.room.Embedded <fields>; }
-keep class * { @androidx.room.Relation <fields>; }
-keep interface * { @androidx.room.Dao <methods>; }
-keep interface * { @androidx.room.Query <methods>; }
-keep interface * { @androidx.room.Insert <methods>; }
-keep interface * { @androidx.room.Update <methods>; }
-keep interface * { @androidx.room.Delete <methods>; }

# === Retrofit ===
-keepattributes Signature, Exceptions, *Annotation*
-keep interface * { @retrofit2.http.* <methods>; }

# === Gson ===
-keep class com.example.news.model.** {
  <init>();
  <fields>;
}
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken { *; }

# === Parcelable ===
-keepclassmembers class * implements android.os.Parcelable {
  public static final android.os.Parcelable$Creator CREATOR;
  public <init>(android.os.Parcel);
}

# === 行号信息（retrace 必需）===
-keepattributes LineNumberTable, SourceFile
```

### 为何 Gson 模型必须同时保留构造器和字段
Gson 通过反射完成 JSON 到 Java 对象的映射：
1. **无参构造器**：Gson 使用 `Class.newInstance()` 或 `UnsafeAllocator` 创建对象实例。如果构造器被 R8 删除或重命名，实例化会抛出 `NoSuchMethodException`。
2. **字段名**：Gson 默认按字段名匹配 JSON key。如果字段名被混淆（如 `title` 变成 `a`），Gson 将无法找到对应的 JSON 字段，导致反序列化后所有字段值为 `null`。

如果仅保留构造器而不保留字段，运行期不会出现崩溃，但对象的所有字段都会被反序列化为默认值（`null` / `0` / `false`），这是一种极其隐蔽的数据丢失 bug。

### 常见错误提醒
- 使用 `-keep class **.model.** { *; }`，过度保留，导致 shrinking 效果大打折扣。
- 忘记保留 `LineNumberTable`，导致 retrace 无法还原行号。
- 对 Room DAO 使用 `-keep class` 而非 `-keep interface`，错误地保留了实现类而非接口。

## 习题二参考答案

### 手动还原堆栈
根据 mapping 片段：
- `com.example.news.a` 对应 `com.example.news.ui.ArticleListViewModel`
- `com.example.news.a.a()` 对应 `ArticleListViewModel.fetchArticles()`
- `com.example.news.b` 对应 `com.example.news.data.ArticleRepository`
- `com.example.news.b.run()` 对应 `ArticleRepository.loadArticles()`

还原后：
```
java.lang.NullPointerException: Attempt to invoke virtual method 'void a.b.c.d()' on a null object reference
    at com.example.news.ui.ArticleListViewModel.fetchArticles(ArticleListViewModel.java:12)
    at com.example.news.data.ArticleRepository.loadArticles(ArticleRepository.java:4)
```

### retrace 命令
```bash
$ANDROID_HOME/cmdline-tools/latest/bin/retrace mapping.txt obfuscated_trace.txt > retraced_trace.txt
```

### 行号缺失原因
如果 mapping 中某行显示 `Unknown source`，最可能的原因是 ProGuard/R8 规则中缺少：
```proguard
-keepattributes LineNumberTable, SourceFile
```
`LineNumberTable` 是 Java 字节码属性，记录了字节码指令与源代码行号的映射关系。R8 默认会保留它，但如果被显式移除或某些构建流程（如二次混淆）丢失了该属性，retrace 就无法还原行号。

### 常见错误提醒
- 手动还原时混淆类名与方法名对应错误，如将 `b.run` 错误对应到 `ArticleListViewModel`。
- retrace 命令中 `mapping.txt` 与 `obfuscated_trace.txt` 顺序写反。

## 习题三参考答案

### 最小 Keep 规则
```proguard
-keep class com.example.news.model.Article {
  <init>();
  <fields>;
}
```

### 崩溃原因解释
- **R8 的 tree shaking**：R8 在分析代码时，发现 `Article` 的无参构造器没有任何直接调用点（因为 Gson 通过反射 `Class.newInstance()` 调用它）。因此 R8 认为该构造器是 dead code，将其删除。
- **Debug 构建为何正常**：debug 构建通常 `minifyEnabled false`，R8/ProGuard 不参与，所有类和方法保持原样，因此构造器存在。

### 无 mapping.txt 时的排查策略
1. **确认版本号**：通过崩溃报告中的 `versionName` 或 `versionCode` 定位到具体发布版本。
2. **重建 exact tag**：从版本控制中检出该版本的 Git tag，使用当时的 CI 环境或本地环境重新执行 release 构建。
3. **对比构建产物**：如果重建成功，新生成的 `mapping.txt` 理论上与旧版本一致（前提是依赖版本和构建工具版本未变）。
4. **Fallback 策略**：如果无法精确重建，尝试根据崩溃堆栈中的混淆类名长度和包结构，结合源码进行人工推测；若仍无法定位，将该崩溃标记为“不可追溯”，优先处理新版本的问题。

### 常见错误提醒
- 使用 `-keepnames` 而非 `-keep`，`-keepnames` 只防止重命名，不防止删除，无法解决该崩溃。
- 使用 `@Keep` 注解但忘记引入 `androidx.annotation:annotation` 依赖，导致注解无效。

## 习题四参考答案

### Live/Dead 判定逻辑
R8 的 `Enqueuer` 从以下三个维度判定类的存活状态：
1. **入口点（Entry Points）**：Manifest 中注册的 Activity/Service/Receiver/Provider、`-keep` 规则显式保留的类、`main` 方法、JNI 方法等，都是默认 live 的。
2. **调用链（Transitive Closure）**：从入口点开始，R8 递归追踪所有被引用的类、字段、方法。如果一个类被某个 live 方法引用，它也会被标记为 live。
3. **静态初始化器副作用**：如果一个类的 `<clinit>` 中包含对外部系统有副作用的操作（如注册 native 方法、初始化全局状态），R8 会保守地保留该类，即使它看起来未被调用。

### 为何一条 -keep 会拉入大量类
这与 R8 的 **传递闭包分析** 有关。当你 `-keep` 一个类时，R8 必须保留该类的所有成员签名中引用的类型（字段类型、方法参数类型、返回值类型）、其直接父类、以及所有注解类型。这些被引用的类又可能引用更多类，形成连锁反应。因此，保留一个核心入口类（如 Application 或主 Activity）通常会导致大量框架类和依赖库类被连带保留。

### Tree Shaking 与 Obfuscation 的关系
- **Tree Shaking**：删除所有标记为 dead 的类、字段和方法，减小 DEX 体积。
- **Obfuscation**：对保留的 live 类和成员进行重命名，分配短名称（如 `a`, `b`），进一步减小体积并增加逆向难度。

两者在 R8 中是 **同一 pass 中顺序执行** 的，但逻辑上相互依赖：只有经过 tree shaking 确定哪些类/成员需要保留后，obfuscation 才对这些保留项进行重命名。R8 的优化（如 inlining）则在两者之后或之中进行。

### 常见错误提醒
- 认为 `-keep` 只保留类名，不保留成员。实际上 `-keep class X { *; }` 会保留类及其所有成员。
- 混淆 tree shaking 和 obfuscation 的顺序，认为 obfuscation 先执行。

## 习题五参考答案

### Mapping 管理政策

**1. 生成与存储**
每次 release 构建完成后，CI 自动将 `app/build/outputs/mapping/release/mapping.txt` 上传至公司内部的 S3/MinIO 对象存储，文件路径按 `mappings/{versionName}/{buildNumber}/mapping.txt` 组织。mapping 文件永久保留，与 release 产物生命周期一致。

**2. 访问控制**
mapping 文件的读取权限仅限于 Android 工程团队和安全合规团队。外部团队（如客服、运营）如需查看崩溃详情，应通过 Crashlytics/Sentry 等统一平台，而非直接访问 mapping 文件。任何对 mapping 存储桶的访问都会被审计日志记录。

**3. 丢失应对策略**
若收到旧版本崩溃但 mapping 已丢失，首先尝试从版本控制中重建该版本的 release 构建（使用当时的 `gradle-wrapper.properties` 和依赖锁定文件）。如果重建成功，新生成的 mapping 可用于 retrace。若无法重建（如依赖仓库已下线），则将该崩溃标记为“不可追溯”，仅统计其发生频率，不投入开发资源修复，优先确保当前版本的稳定性。

### 常见错误提醒
- mapping 文件仅存储在本地 CI runner 上，构建结束后被自动清理。
- 未建立 `versionName` 到 mapping 文件的索引表，导致查找效率低下。
- 对 mapping 文件未加密存储，存在敏感代码结构泄露风险。
