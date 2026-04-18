# 第四十二天：周末项目 — 将新闻客户端改造为组件化架构（至少 3 个业务模块 + ARouter）

## 学习目标

1. 将单体新闻客户端完整重构为组件化架构，掌握从 0 到 1 搭建多模块 Android 项目的工程能力。
2. 实践 ARouter 路由跳转、服务发现、拦截器拦截、Autowired 参数注入在真实业务场景中的落地。
3. 实现至少 3 个业务模块（新闻、用户、搜索），每个模块支持 standalone 独立编译运行。
4. 通过源码级调试理解模块间编译隔离、Manifest 切换、资源隔离的工程细节。
5. 输出可运行的完整项目结构、模块依赖图、ARouter 路径常量表及独立运行文档。

## 核心概念

### 一、项目整体架构设计

本次周末项目要求将传统单体新闻客户端拆分为以下模块：

| 模块 | 类型 | 职责 |
|------|------|------|
| `app` | Android Application | 壳工程。负责初始化 ARouter、加载多模块底部导航、集成各业务模块。自身不含任何业务逻辑。 |
| `base` | Android Library | 基础层。提供 `BaseActivity`、`BaseFragment`、通用 UI 组件（如 `LoadingDialog`）、网络/图片加载的抽象接口、ARouter 依赖。严禁下沉业务代码。 |
| `news-api` | Java Library | 新闻模块契约层。暴露 `INewsService`、数据模型 `Article`、ARouter 路径常量。 |
| `news-module` | Android Library | 新闻模块实现层。包含新闻列表页、新闻详情页、`INewsService` 实现。支持 debug  standalone 运行。 |
| `user-api` | Java Library | 用户模块契约层。暴露 `IUserService`、登录状态事件、路径常量。 |
| `user-module` | Android Library | 用户模块实现层。包含登录页、个人中心页、`IUserService` 实现。支持 debug standalone 运行。 |
| `search-api` | Java Library | 搜索模块契约层。暴露搜索接口与路径常量。 |
| `search-module` | Android Library | 搜索模块实现层。包含搜索首页、搜索结果页。支持 debug standalone 运行。 |

架构原则：
- **壳工程零业务逻辑**：`app` 只负责初始化和导航，不处理任何业务数据。
- **接口下沉**：所有跨模块调用必须通过 `-api` 模块的接口完成。
- **独立运行**：每个 `xxx-module` 在 `debug` 源集下拥有独立的 `AndroidManifest.xml` 和 Launcher Activity。

### 二、ARouter 路由与服务发现实践

#### 2.1 路径常量统一管理

所有 ARouter 路径定义在对应 `api` 模块中，避免硬编码：

```java
public final class NewsRoute {
    public static final String LIST = "/news/list";
    public static final String DETAIL = "/news/detail";
}
```

#### 2.2 页面跳转与参数传递

新闻列表页点击条目后跳转详情页，通过 `@Autowired` 注入文章 ID：

```java
@Route(path = NewsRoute.DETAIL)
public class NewsDetailActivity extends BaseActivity {
    @Autowired(name = "article_id")
    long articleId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ARouter.getInstance().inject(this);
        // articleId 已自动注入
    }
}
```

#### 2.3 服务发现实现跨模块调用

新闻详情页需要判断用户是否登录，它不能依赖 `user-module`，只能依赖 `user-api`：

```java
IUserService userService = ARouter.getInstance().navigation(IUserService.class);
boolean isLogin = userService != null && userService.isLoggedIn();
```

### 三、Standalone 调试机制

每个业务模块的 `build.gradle` 需要配置 `sourceSets`，使 debug 构建时使用独立的 Manifest：

```groovy
android {
    sourceSets {
        main {
            manifest.srcFile 'src/main/AndroidManifest.xml'
        }
        debug {
            manifest.srcFile 'src/debug/AndroidManifest.xml'
        }
    }
}
```

`src/debug/AndroidManifest.xml` 示例：

```xml
<manifest package="com.example.news">
    <application android:name=".DebugApplication" android:label="News Module">
        <activity android:name=".NewsListActivity" android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
```

在 Android Studio 的 Build Variants 中将 `news-module` 切换为 `debug`，即可直接点击 Run 安装独立 APK。

### 四、登录拦截器设计

新闻详情页要求登录后才能查看完整内容。拦截器实现如下逻辑：
1. 拦截所有导航到 `NewsRoute.DETAIL` 的请求。
2. 通过 `IUserService` 检查登录状态。
3. 若未登录，跳转 `UserRoute.LOGIN` 并中断原导航。
4. 登录成功后，通过事件总线或全局状态通知拦截器放行（简化版可直接在登录页 finish 后由用户重新点击）。

### 五、底部导航与模块解耦

壳工程的 `MainActivity` 使用 `BottomNavigationView`，三个 Tab 分别对应新闻、搜索、用户模块：

```java
bottomNav.setOnItemSelectedListener(item -> {
    int id = item.getItemId();
    if (id == R.id.nav_news) {
        ARouter.getInstance().build(NewsRoute.LIST).navigation();
    } else if (id == R.id.nav_search) {
        ARouter.getInstance().build(SearchRoute.HOME).navigation();
    } else if (id == R.id.nav_user) {
        ARouter.getInstance().build(UserRoute.PROFILE).navigation();
    }
    return true;
});
```

为了提升体验，壳工程使用一个 `FrameLayout` 容器承载三个 Fragment，每个 Fragment 通过 ARouter 获取：

```java
Fragment newsFragment = (Fragment) ARouter.getInstance().build(NewsRoute.LIST).navigation();
```

注意：ARouter 的 `@Route` 也可以标注 Fragment 类，此时 `navigation()` 返回的是 Fragment 实例而非执行跳转。

## 源码分析

### ARouter Fragment 获取的源码逻辑

在 `LogisticsCenter` 中，当 `RouteMeta` 的 `type` 为 `FRAGMENT` 时，ARouter 不会执行 `startActivity`，而是直接反射实例化 Fragment 并返回：

```java
switch (postcard.getType()) {
    case ACTIVITY:
        // 构建 Intent 并 startActivity
        break;
    case FRAGMENT:
        Class<?> fragmentMeta = postcard.getDestination();
        Object instance = fragmentMeta.getConstructor().newInstance();
        return instance;
    // ...
}
```

这意味着壳工程可以在不直接引用 `news-module` 的情况下动态获取新闻列表 Fragment，实现真正的运行时解耦。

### Manifest 切换的 Gradle 源码逻辑

Android Gradle Plugin 在合并 Manifest 时，会根据 `sourceSets` 配置的 `manifest.srcFile` 决定参与合并的源文件。`debug` 变体下的 `sourceSets.debug.manifest.srcFile` 会覆盖 `main` 中的配置，从而允许业务模块在 debug 模式下拥有独立的 application 节点和 launcher Activity。

## 最佳实践

1. **壳工程绝对零业务逻辑**：不要在 `app` 中写任何与新闻、用户、搜索相关的代码，包括数据模型、网络请求、UI 布局。壳工程只负责初始化、导航、主题配置。
2. **base 模块保持极简**：base 中只放所有模块都需要的公共基类。如果某个工具类只有 2 个模块使用，宁可在这 2 个模块中各写一份，也不要下沉到 base。
3. **路径常量集中管理**：每个 `api` 模块中建立一个 `Route` 常量类，所有路径必须从这里引用。配合自定义 Lint 规则禁止硬编码 ARouter 路径字符串。
4. **debug Manifest 与 release Manifest 严格分离**：release Manifest 只声明 Activity/Service，不声明 `application` 的 `name` 和 `theme`，避免与壳工程合并冲突。
5. **模块内使用 mock 数据**：standalone 运行时，业务模块没有壳工程的数据源，应在 `debug/` 源集中提供 mock repository 和假数据，保证独立运行即可看到效果。
6. **ARouter 初始化放在主进程**：在 `app` 的 `Application.onCreate()` 中判断进程名，仅在主进程执行 `ARouter.init(this)`，避免推送进程重复初始化。
7. **拦截器优先级分层设计**：权限拦截器（priority=1）、登录拦截器（priority=5）、AB 实验拦截器（priority=9），高优先级先执行，低优先级后执行。
8. **资源命名前缀隔离**：每个模块的 string、drawable、layout 资源建议加模块前缀（如 `news_item_article.xml`、`user_bg_avatar.xml`），防止资源 ID 冲突。

## 常见坑点

1. **模块间循环依赖**：`news-module` 依赖 `user-api`，`user-module` 又依赖 `news-api` 是允许的；但如果 `news-module` 直接依赖 `user-module`，就会形成编译期强耦合，组件化失败。
2. **缺少 annotationProcessor**：每个使用 ARouter 注解的模块都必须在 `build.gradle` 中声明 `annotationProcessor 'com.alibaba:arouter-compiler:1.5.2'`，否则生成的索引类为空，运行时所有路由都找不到。
3. **debug Manifest 缺少 launcher Activity**：standalone 运行时如果 `debug/AndroidManifest.xml` 中没有声明 `MAIN/LAUNCHER` 的 Activity，安装后桌面看不到图标，开发者会误以为构建失败。
4. **Manifest 合并冲突**：业务模块的 debug Manifest 中如果声明了 `application android:name=".DebugApplication"`，集成到壳工程时可能与 `app` 的 Application 冲突。应在 release Manifest 中移除 `application` 节点，或在 `app` 的 Manifest 中使用 `tools:replace="android:name"`。
5. **ARouter ProGuard 规则遗漏**：release 构建时如果未保留 `com.alibaba.android.arouter.routes.**`，所有生成的索引类会被 R8 删除，导致 `NoRouteFoundException`。
6. **Fragment 获取后未做生命周期管理**：通过 ARouter 获取的 Fragment 实例在 Activity 重建时会丢失，应配合 `FragmentManager` 的 `saveInstanceState` 和 `ViewPager2` + `FragmentStateAdapter` 使用。
7. **Standalone 调试时缺少 ARouter 初始化**：业务模块的 `DebugApplication` 中必须调用 `ARouter.init(this)`，否则 standalone 运行时路由服务不可用。

## 知识延伸

1. **组件化与插件化的边界**：组件化解决的是编译隔离和团队并行开发问题，模块代码最终仍打包进同一个 APK；插件化则支持在运行期下载并加载独立的 APK/DEX，适用于动态发版，但兼容性维护成本极高。
2. **多 Flavor 下的模块隔离**：当项目存在 `china`、`global` 等多渠道 flavor 时，某些业务模块可能只在特定 flavor 下存在。可以通过 `if (project.findProject(':xxx-module') != null)` 动态添加依赖，避免 global 构建因缺少模块而失败。
3. **组件化与响应式架构的结合**：在组件化项目中，`ViewModel` + `LiveData` / `Flow` 仍可在模块内部使用，但跨模块的数据流应通过 `api` 模块的接口方法返回，而不是直接暴露 `LiveData` 给外部模块。
4. **AAR 独立发版**：当组件化成熟后，可将 `news-module` 打包为 AAR 上传至 Maven 仓库，壳工程通过 `implementation 'com.example:news-module:1.0.0'` 引入，实现真正的模块版本化管理。
5. **跨平台路由统一**：如果未来引入 Flutter 或 H5，可以在 ARouter 之上封装一层统一路由协议，如 `/flutter/search` 映射到 FlutterContainerActivity，`/web/article` 映射到 WebViewActivity，保持全端路由一致性。
