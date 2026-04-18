# 第四十二日习题逐题讲解与评分标准

## 评分标准（总分 100 + 附加 10 分）

| 评分维度 | 权重 | 说明 |
|---------|------|------|
| 壳工程导航实现 | 20% | ARouter Fragment 获取正确、异常处理完善、生命周期管理得当 |
| Standalone 调试配置 | 20% | sourceSets 配置正确、debug Manifest 完整、package 一致性理解准确 |
| 登录拦截器闭环设计 | 25% | 参数传递可靠、跳转闭环完整、序列化问题考虑周全 |
| Manifest 合并原理 | 15% | 优先级、冲突解决、tools 命名空间使用正确 |
| 资源冲突分析与解决 | 15% | 原因分析到位、方案可行、批量修复思路合理 |
| 代码规范与文档 | 5% | 命名清晰、注释完整、Gradle 配置无误 |

## 习题一参考答案

### 核心思路
壳工程通过 ARouter 的 `navigation()` 获取 Fragment 实例，再用 `FragmentManager` 进行 `replace` 或 `add` 操作。与 Activity 跳转不同，Fragment 获取不会触发 `startActivity`，而是直接反射实例化目标类。

### 详细代码

```java
public class MainActivity extends BaseActivity {

    private final FragmentManager fm = getSupportFragmentManager();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        BottomNavigationView bottomNav = findViewById(R.id.bottom_nav);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_news) {
                switchFragment(NewsRoute.LIST);
            } else if (id == R.id.nav_search) {
                switchFragment(SearchRoute.HOME);
            } else if (id == R.id.nav_user) {
                switchFragment(UserRoute.PROFILE);
            }
            return true;
        });

        // 默认选中新闻 Tab
        bottomNav.setSelectedItemId(R.id.nav_news);
    }

    private void switchFragment(String path) {
        Object instance = ARouter.getInstance().build(path).navigation();
        if (instance instanceof Fragment) {
            fm.beginTransaction()
              .replace(R.id.container, (Fragment) instance)
              .commitAllowingStateLoss();
        } else {
            // 降级处理：如果模块不存在，展示空状态或提示
            Toast.makeText(this, "模块未集成: " + path, Toast.LENGTH_SHORT).show();
        }
    }
}
```

### ARouter Fragment 与 Activity 的内部差异
在 `LogisticsCenter` 的 `completion()` 方法中，ARouter 根据 `RouteMeta` 的 `type` 决定行为：
- `ACTIVITY`：构建 `Intent`，调用 `context.startActivity(intent)`。
- `FRAGMENT`：反射调用 `Class.getConstructor().newInstance()`，返回 Fragment 对象。

### 模块不存在时的处理
若 `news-module` 未集成，ARouter 找不到对应路由，会回调 `NavigationCallback.onLost()`（如果设置了回调），`navigation()` 返回 `null`。壳工程应判空并展示占位 UI 或 Toast，避免直接 `NullPointerException`。

### 常见错误提醒
- 未对 `navigation()` 返回值做 `instanceof Fragment` 检查，直接强转导致崩溃。
- 在 `onCreate()` 中直接 `commit()` Fragment 事务，可能在 Activity 状态恢复时触发 `IllegalStateException`，应使用 `commitAllowingStateLoss()` 或延迟到 `onPostResume()`。

## 习题二参考答案

### sourceSets 配置

```groovy
android {
    namespace 'com.example.news'
    compileSdk 34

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

### debug Manifest 示例

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    package="com.example.news">

    <application
        android:name=".DebugApplication"
        android:label="News Module"
        android:theme="@style/Theme.AppCompat.Light">
        <activity
            android:name=".NewsListActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
```

### package 不一致的后果
如果 `debug/AndroidManifest.xml` 的 `package` 与 `main/AndroidManifest.xml` 不一致，AGP 的 Manifest Merger 会检测到 package 冲突，通常会导致构建失败（`Manifest merger failed : Attribute package mismatch`）。即使强制合并成功，运行时生成的 `R.java` 包名也会混乱，导致 `Resources.NotFoundException`。最佳实践是统一使用模块的 namespace 作为 package。

### 常见错误提醒
- `debug/AndroidManifest.xml` 中忘记声明 `LAUNCHER` Activity，导致安装后桌面无图标。
- `DebugApplication` 中未调用 `ARouter.init(this)`，standalone 运行时路由失效。

## 习题三参考答案

### 核心思路
拦截器在跳转登录页时，将原目标路径（`postcard.getPath()`）和参数 Bundle 序列化为字符串或额外 Bundle，传递给登录页。登录成功后，登录页读取这些信息并重新发起 ARouter 导航。

### 拦截器代码

```java
@Interceptor(priority = 8, name = "login")
public class LoginInterceptor implements IInterceptor {

    @Override
    public void process(Postcard postcard, InterceptorCallback callback) {
        if ("/news/detail".equals(postcard.getPath())) {
            IUserService service = ARouter.getInstance().navigation(IUserService.class);
            if (service == null || !service.isLoggedIn()) {
                // 将原目标路径和参数传递给登录页
                Bundle extras = postcard.getExtras();
                ARouter.getInstance()
                    .build("/user/login")
                    .withString("target_path", postcard.getPath())
                    .withBundle("target_bundle", extras)
                    .navigation();
                callback.onInterrupt(new RuntimeException("需要登录"));
                return;
            }
        }
        callback.onContinue(postcard);
    }

    @Override
    public void init(Context context) { }
}
```

### 登录页代码

```java
@Route(path = "/user/login")
public class LoginActivity extends BaseActivity {

    @Autowired(name = "target_path")
    String targetPath;

    @Autowired(name = "target_bundle")
    Bundle targetBundle;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ARouter.getInstance().inject(this);
        setContentView(R.layout.activity_login);

        findViewById(R.id.btnLogin).setOnClickListener(v -> {
            // 模拟登录成功
            loginSuccess();
        });
    }

    private void loginSuccess() {
        if (targetPath != null && !targetPath.isEmpty()) {
            Postcard postcard = ARouter.getInstance().build(targetPath);
            if (targetBundle != null) {
                postcard.with(targetBundle);
            }
            postcard.navigation();
        }
        finish();
    }
}
```

### 序列化注意事项
- `Bundle` 内部的数据必须是可序列化的（`Serializable` 或 `Parcelable`）。如果原参数中包含自定义对象，需确保该对象实现了 `Parcelable`。
- 路径字符串本身无需序列化，直接通过 `withString` 传递即可。
- 避免在 `target_bundle` 中传递过大对象（如 Bitmap），否则可能造成 `TransactionTooLargeException`。

### 常见错误提醒
- 登录页 `finish()` 后才执行 `navigation()`，导致新页面在已销毁的 Activity 上下文中启动，可能触发异常。应先 `navigation()` 再 `finish()`。
- 忘记在登录页调用 `ARouter.getInstance().inject(this)`，导致 `targetPath` 和 `targetBundle` 为 null。

## 习题四参考答案

### Manifest 合并优先级
AGP 的 Manifest Merger 遵循以下优先级（从高到低）：
1. `buildType` 特定的 Manifest（如 `debug/AndroidManifest.xml`）
2. `productFlavor` 特定的 Manifest
3. `main` sourceSet 的 Manifest
4. 依赖库（library module）的 Manifest

因此，`debug` sourceSet 中的配置会覆盖 `main` 中的同名配置。

### 同名 Activity 冲突
如果 `news-module` 的 release Manifest 和 `app` 壳工程都声明了 `com.example.news.NewsListActivity`，Manifest Merger 默认会合并两者（不会报错），但如果属性冲突（如 `android:theme` 不同），则需要使用 `tools:replace` 显式指定以哪个为准。

### tools 命名空间使用场景
- `tools:node="remove"`：用于从依赖库中移除某个节点。例如，库中声明了一个不需要的 `<uses-permission>`，壳工程可以通过 `tools:node="remove"` 将其移除。
- `tools:replace`：用于解决属性冲突。例如，库中的 Activity 声明了 `android:theme="@style/LibTheme"`，壳工程希望使用自己的主题，可以声明 `tools:replace="android:theme"`。

### 常见错误提醒
- 在 library module 的 Manifest 中使用 `tools:replace`，这是无效的，`tools:replace` 只能在最终的应用模块（app）中使用。
- 忽略 Manifest Merger 的日志报告（`manifest-merger-debug-report.txt`），导致冲突被静默合并而不自知。

## 习题五参考答案

### 资源冲突原因
Android 的 AAPT 在合并多个模块的资源时，会为所有资源分配全局唯一的整数 ID。如果两个模块中存在同名同类型的资源（如 `drawable/ic_avatar.png`），AAPT 会将它们合并到同一个 `R.java` 中，后合并的资源可能覆盖先合并的资源，导致运行时加载到错误的资源。

### 解决方案

**方案一：资源前缀约束**
每个模块在 `build.gradle` 中通过 `resourcePrefix "模块名_"` 强制要求资源名以前缀开头。例如 `news-module` 的所有 drawable 必须以 `news_` 开头。优点是编译期即可拦截冲突；缺点是需要大规模重命名历史资源。

**方案二：AAPT2 的 --stable-ids 或私有资源**
将模块内部使用的资源声明为私有（`res/values/public.xml` 中不公开），或通过 Gradle 的 `android.aaptOptions` 配置资源隔离。优点是底层隔离更彻底；缺点是配置复杂，兼容性需验证。

### 批量检测与修复
- **检测**：编写 Gradle Task 或 Python 脚本，扫描所有模块的 `res/` 目录，按资源类型（drawable、layout、string 等）分组，找出同名文件。
- **修复**：对于已冲突的资源，优先采用“模块前缀 + 功能描述”的命名规范批量重命名；对于公共资源（如通用图标），提取到 `base` 模块中统一维护。

### 常见错误提醒
- 认为资源冲突只发生在 drawable，实际上 layout、string、color 同名都会冲突。
- 使用 `resourcePrefix` 后未清理历史资源，导致编译报错。

## 习题六参考答案（附加题）

### search-api 接口定义

```java
public interface ISearchService extends IProvider {
    List<String> getHotKeywords();
}
```

### search-module 实现

```java
@Route(path = "/search/service")
public class SearchServiceImpl implements ISearchService {
    @Override
    public List<String> getHotKeywords() {
        return Arrays.asList("Android 14", "Flutter", "Kotlin", "Jetpack Compose");
    }
    @Override
    public void init(Context context) { }
}
```

### news-module 调用代码

```java
ISearchService searchService = ARouter.getInstance().navigation(ISearchService.class);
List<String> keywords = searchService != null ? searchService.getHotKeywords() : Collections.emptyList();
// 将 keywords 展示在新闻列表顶部
```

### 依赖配置
`news-module/build.gradle` 中只需添加：

```groovy
implementation project(':search-api')
```

严禁依赖 `search-module`。

### 常见错误提醒
- `ISearchService` 未继承 `IProvider`，导致 ARouter 无法识别为服务接口。
- `news-module` 错误引入 `search-module` 依赖，破坏编译隔离。
