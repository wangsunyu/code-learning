# 第四十五日课后习题 —— ProGuard / R8 与混淆排错

## 习题一：编码题 —— 精准 Keep 规则编写（25 分）

你正在维护一个新闻客户端，技术栈包括：Room（实体、DAO、Database）、Retrofit（REST 接口）、Gson（JSON 反序列化）、Parcelable（跨组件传参）。请为该项目编写一份 `proguard-rules.pro`，要求：

1. 保留所有 Room 实体类、DAO 接口、`AppDatabase` 类及其构造器。
2. 保留 Retrofit 服务接口及其方法上的 HTTP 注解（如 `@GET`、`@POST`）。
3. 保留 Gson 模型类（包路径 `com.example.news.model.**`）的无参构造器和所有字段。
4. 保留所有 `Parcelable` 实现类的 `CREATOR` 字段和 `Parcel` 构造器。
5. **不保留任何其他不必要的类或成员**，规则应尽量窄化。

此外，请解释：为何 Gson 模型必须同时保留 `\u003cinit\u003e()` 和 `\u003cfields\u003e`？如果仅保留构造器而字段被混淆，运行期会出现什么现象？

## 习题二：实操题 —— 手动与自动 Retrace（20 分）

某用户反馈应用在 release 构建中崩溃，你拿到了以下混淆堆栈和 mapping 片段：

**混淆堆栈：**
```
java.lang.NullPointerException: Attempt to invoke virtual method 'void a.b.c.d()' on a null object reference
    at com.example.news.a.a(Unknown Source:12)
    at com.example.news.b.run(Unknown Source:4)
```

**mapping 片段：**
```
com.example.news.ui.ArticleListViewModel -> com.example.news.a:
    void fetchArticles() -> a
    java.lang.Runnable refreshRunnable -> b
com.example.news.data.ArticleRepository -> com.example.news.b:
    void loadArticles() -> run
```

要求：
1. 手动还原上述堆栈，写出还原后的完整堆栈（含类名、方法名、行号）。
2. 写出使用 Android SDK `retrace` 命令行工具的完整命令。
3. 如果 `mapping.txt` 中某一行缺少行号映射（显示为 `Unknown source`），可能是什么原因导致的？

## 习题三：排错题 —— Release-Only Crash 修复（25 分）

你收到一个生产环境崩溃报告：

```
Caused by: java.lang.NoSuchMethodException: com.example.news.model.Article.\u003cinit\u003e []
    at java.lang.Class.getConstructor0(Class.java:2328)
```

已知：
- `Article` 类是 Gson 的 JSON 反序列化目标类。
- 源码中 `Article` 确实有一个 public 的无参构造器。
- 该崩溃仅在 `minifyEnabled true` 的 release 构建中出现，debug 构建完全正常。

要求：
1. 写出修复该崩溃的**最小** ProGuard/R8 keep 规则。
2. 解释为什么 R8 会在 release 构建中删除或重命名这个构造器，而 debug 构建不会。
3. 描述如果该崩溃发生在用户设备上，而你手头没有对应版本的 `mapping.txt`，你的排查策略是什么？

## 习题四：源码阅读题 —— R8 的 Tree Shaking 与 Obfuscation（20 分）

阅读 R8 源码中的 `com.android.tools.r8.shaking.Enqueuer` 和 `com.android.tools.r8.naming.ClassNameMinifier`，回答：

1. R8 如何判定一个类是 "live"（存活）还是 "dead"（可删除）？请从入口点、调用链、静态初始化器副作用三个角度说明。
2. 为什么为某一个类添加一条 `-keep` 规则，可能导致大量看似无关的类也被保留下来？这与 R8 的哪个分析阶段有关？
3. R8 的 "tree shaking" 阶段和 "obfuscation" 阶段分别做什么？它们之间是独立的还是相互依赖的？

## 习题五：策略设计题 —— Mapping 文件管理政策（10 分）

你的应用每月发布一个版本。请设计一份 `mapping.txt` 管理政策（200 字左右），必须明确回答：

1. `mapping.txt` 的生成时机、存储位置、保留期限。
2. 谁有权访问 mapping 文件？访问是否需要审批？
3. 如果收到一个 6 个月前版本的崩溃报告，而当时的 mapping 文件已丢失，你如何处理？
