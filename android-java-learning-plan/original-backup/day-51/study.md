# 第五十一天：综合实战 — 基础框架搭建（网络 + 图片 + 数据库 + 路由）

## 学习目标

1. 掌握多模块 Gradle 项目的初始化与依赖管理，能够使用 Gradle Version Catalogs 或 `buildSrc` 统一管理版本号。
2. 深入理解 OkHttp + Retrofit 的网络栈搭建，包括拦截器链、超时配置、连接池调优和自定义 `CallAdapter`。
3. 学会在模块化项目中封装 Glide，通过 `ImageLoader` 接口解耦 feature 模块与具体图片库实现。
4. 掌握 Room 数据库的完整配置：Entity、Dao、Database、Migration、TypeConverter、以及内存数据库测试变体。
5. 理解 MVVM 基类设计原则，编写不持有 View 强引用的 `BaseViewModel` 和 `BaseRepository`。
6. 学会验证模块编译隔离，确保 feature 模块不依赖 app 模块，且能独立编译通过。

---

## 核心概念一：Gradle 多模块项目初始化

### 1.1 模块结构与 settings.gradle

在 Day 50 的模块划分基础上，需要在 `settings.gradle` 中注册所有模块：

```groovy
rootProject.name = "NewsClient"
include ':app'
include ':core:network'
include ':core:db'
include ':core:ui'
include ':core:navigation'
include ':feature:feed'
include ':feature:detail'
include ':feature:search'
include ':feature:collection'
```

### 1.2 依赖版本统一管理

推荐使用 Gradle Version Catalogs（`gradle/libs.versions.toml`）集中管理版本号，避免各模块版本不一致：

```toml
[versions]
compileSdk = "34"
minSdk = "24"
targetSdk = "34"
retrofit = "2.9.0"
okhttp = "4.12.0"
glide = "4.16.0"
room = "2.6.1"
paging = "3.2.1"
rxjava = "3.1.8"

[libraries]
retrofit = { module = "com.squareup.retrofit2:retrofit", version.ref = "retrofit" }
retrofit-rxjava3 = { module = "com.squareup.retrofit2:adapter-rxjava3", version.ref = "retrofit" }
okhttp-logging = { module = "com.squareup.okhttp3:logging-interceptor", version.ref = "okhttp" }
glide = { module = "com.github.bumptech.glide:glide", version.ref = "glide" }
room-runtime = { module = "androidx.room:room-runtime", version.ref = "room" }
room-rxjava3 = { module = "androidx.room:room-rxjava3", version.ref = "room" }
room-compiler = { module = "androidx.room:room-compiler", version.ref = "room" }
paging-runtime = { module = "androidx.paging:paging-runtime", version.ref = "paging" }
paging-rxjava3 = { module = "androidx.paging:paging-rxjava3", version.ref = "paging" }
rxjava = { module = "io.reactivex.rxjava3:rxjava", version.ref = "rxjava" }
rxandroid = { module = "io.reactivex.rxjava3:rxandroid", version.ref = "rxjava" }
```

feature 模块的 `build.gradle` 中按需引入依赖：

```groovy
dependencies {
    implementation project(':core:network')
    implementation project(':core:db')
    implementation project(':core:ui')
    implementation project(':core:navigation')
    implementation libs.retrofit
    implementation libs.rxjava
    implementation libs.paging.runtime
    kapt libs.room.compiler
}
```

---

## 核心概念二：网络层框架搭建

### 2.1 OkHttpClient 单例配置

网络层是应用的核心基础设施，必须保证单例、可配置、可扩展。推荐在 `core:network` 模块中通过 Dagger/Hilt 提供单例 `OkHttpClient`：

```java
@Module
@InstallIn(SingletonComponent.class)
public class NetworkModule {

    @Provides
    @Singleton
    public OkHttpClient provideOkHttpClient(
            @ApplicationContext Context context,
            HttpLoggingInterceptor loggingInterceptor,
            AuthInterceptor authInterceptor) {
        return new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .connectionPool(new ConnectionPool(5, 5, TimeUnit.MINUTES))
                .addInterceptor(authInterceptor)
                .addInterceptor(loggingInterceptor)
                .cache(new Cache(new File(context.getCacheDir(), "http_cache"), 50 * 1024 * 1024))
                .build();
    }

    @Provides
    @Singleton
    public HttpLoggingInterceptor provideLoggingInterceptor() {
        HttpLoggingInterceptor interceptor = new HttpLoggingInterceptor();
        interceptor.setLevel(BuildConfig.DEBUG ? HttpLoggingInterceptor.Level.BODY : HttpLoggingInterceptor.Level.NONE);
        return interceptor;
    }
}
```

### 2.2 Retrofit 与自定义 CallAdapter

新闻客户端的 API 采用统一响应 envelope，需要自定义 `CallAdapter` 自动拆包并将业务错误码转换为异常：

```java
public class EnvelopeCallAdapterFactory extends CallAdapter.Factory {
    @Override
    public CallAdapter<?, ?> get(Type returnType, Annotation[] annotations, Retrofit retrofit) {
        // 仅适配返回类型为 ApiResult<T> 或 RxJava 类型的方法
        // 具体实现见示例代码
    }
}
```

Retrofit 配置：

```java
@Provides
@Singleton
public Retrofit provideRetrofit(OkHttpClient client, Gson gson) {
    return new Retrofit.Builder()
            .baseUrl(BuildConfig.BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .addCallAdapterFactory(new EnvelopeCallAdapterFactory())
            .addCallAdapterFactory(RxJava3CallAdapterFactory.createSynchronous())
            .build();
}
```

---

## 核心概念三：图片加载封装

### 3.1 为什么需要 ImageLoader 接口

在模块化项目中，feature 模块不应直接依赖 Glide。应在 `core:ui` 中定义 `ImageLoader` 接口：

```java
public interface ImageLoader {
    void load(ImageView target, String url);
    void load(ImageView target, String url, int placeholderRes, int errorRes);
    void preload(String url);
    void clear(ImageView target);
}
```

`core:ui` 模块提供 Glide 实现：

```java
public class GlideImageLoader implements ImageLoader {
    private final RequestManager requestManager;

    public GlideImageLoader(RequestManager requestManager) {
        this.requestManager = requestManager;
    }

    @Override
    public void load(ImageView target, String url) {
        requestManager.load(url).into(target);
    }

    @Override
    public void clear(ImageView target) {
        requestManager.clear(target);
    }
}
```

这样，未来如果需要替换为 Coil 或 Picasso，只需修改 `core:ui` 模块的实现类，feature 模块完全无感知。

---

## 核心概念四：Room 数据库完整配置

### 4.1 Database、Entity、Dao

```java
@Database(entities = {FeedItemEntity.class, SearchHistoryEntity.class}, version = 2)
public abstract class AppDatabase extends RoomDatabase {
    public abstract FeedItemDao feedItemDao();
    public abstract SearchHistoryDao searchHistoryDao();
}
```

### 4.2 Migration 策略

从 version 1 升级到 2，新增 `isFavorite` 列：

```java
static final Migration MIGRATION_1_2 = new Migration(1, 2) {
    @Override
    public void migrate(@NonNull SupportSQLiteDatabase db) {
        db.execSQL("ALTER TABLE feed_item ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0");
    }
};
```

数据库构建：

```java
AppDatabase db = Room.databaseBuilder(context, AppDatabase.class, "news_db")
        .addMigrations(MIGRATION_1_2)
        .build();
```

### 4.3 TypeConverter

对于 `List<String>` 或复杂对象，使用 Gson 转换为 JSON 字符串存储：

```java
public class Converters {
    @TypeConverter
    public static List<String> fromString(String value) {
        return new Gson().fromJson(value, new TypeToken<List<String>>(){}.getType());
    }

    @TypeConverter
    public static String fromList(List<String> list) {
        return new Gson().toJson(list);
    }
}
```

在 Database 类上标注 `@TypeConverters({Converters.class})`。

### 4.4 内存数据库测试变体

Instrumentation Test 中使用内存数据库，避免污染真实数据库：

```java
AppDatabase testDb = Room.inMemoryDatabaseBuilder(context, AppDatabase.class)
        .addMigrations(MIGRATION_1_2)
        .allowMainThreadQueries()
        .build();
```

---

## 核心概念五：MVVM 基类设计

### 5.1 BaseViewModel

`BaseViewModel` 管理 `CompositeDisposable` 和 `LiveData<UiState<T>>`，不持有任何 View 引用：

```java
public abstract class BaseViewModel<T> extends ViewModel {
    protected final CompositeDisposable disposables = new CompositeDisposable();
    protected final MutableLiveData<UiState<T>> _uiState = new MutableLiveData<>();
    public final LiveData<UiState<T>> uiState = _uiState;

    @Override
    protected void onCleared() {
        disposables.clear();
        super.onCleared();
    }
}
```

### 5.2 BaseRepository

`BaseRepository` 定义远程和本地数据源的抽象获取方式：

```java
public abstract class BaseRepository<Local, Remote> {
    protected final Local localDataSource;
    protected final Remote remoteDataSource;

    public BaseRepository(Local localDataSource, Remote remoteDataSource) {
        this.localDataSource = localDataSource;
        this.remoteDataSource = remoteDataSource;
    }
}
```

### 5.3 为什么不建议在 BaseActivity 中注入全局 UI

重写 `setContentView(int)` 来注入全局 Loading 或 Toolbar 会导致：
- 子类 Activity 的布局结构不可预测，难以调试。
- 某些页面不需要全局 UI，却被强制注入。
- 与 DataBinding/Compose 等现代 UI 技术冲突。

推荐通过自定义 `BaseFragment` 或组合式 Widget 实现复用，保持 `BaseActivity` 极简。

---

## 源码分析/实战分析

### OkHttp ConnectionPool 源码分析

阅读 `okhttp3.ConnectionPool`，它内部维护一个 `Deque<RealConnection>` 和一个清理线程。`cleanupRunnable` 会定期检查空闲连接，将超过 `keepAliveDuration` 的连接关闭。对于新闻客户端这种高频请求场景，默认的 5 个空闲连接和 5 分钟保活时间通常够用；如果用户频繁切换分类，可适当增加 `maxIdleConnections`。

### Room Database Open Helper 源码分析

Room 通过 `RoomDatabase.init()` -> `createOpenHelper()` -> `FrameworkSQLiteOpenHelperFactory` 最终委托到 `SupportSQLiteOpenHelper`。Room 拦截了 `onCreate`、`onUpgrade`、`onOpen` 回调，在 `onUpgrade` 中按顺序执行用户注册的 `Migration`。如果找不到对应版本的 Migration，且未开启 `fallbackToDestructiveMigration()`，则会抛出 `IllegalStateException`。这解释了为什么生产环境必须提供完整的 Migration 链。

### Glide RequestManagerFragment 生命周期绑定

Glide 的 `RequestManagerRetriever` 在 `Glide.with(activity)` 被调用时，会向该 Activity 的 `FragmentManager` 中插入一个不可见的 `RequestManagerFragment`。当 Activity 销毁时，`RequestManagerFragment.onDestroy()` 会触发 `RequestManager.onDestroy()`，取消所有未完成的请求并释放内存。如果在 `Service` 或 `Application` 上下文中调用 Glide，由于没有 `FragmentManager`，Glide 只能退化为 `ApplicationLifecycle`，依赖系统低内存回调进行清理，无法做到精确的生命周期管理。

---

## 最佳实践

1. **使用单一 OkHttpClient 实例**：通过 `newBuilder()` 创建变体（如图片请求使用不同的超时），共享连接池和线程池。
2. **Release 构建中移除 BODY 级别日志**：`HttpLoggingInterceptor` 在 release 中应设置为 `Level.NONE`，避免泄露敏感信息和影响性能。
3. **ImageLoader 接口解耦**：feature 模块只依赖 `ImageLoader` 接口，不直接依赖 Glide，便于未来替换。
4. **导出 Room Schema**：在 `build.gradle` 中配置 `room.schemaLocation`，将 JSON 文件提交到版本控制，用于迁移验证。
5. **在 `onCleared()` 中清理 RxJava 订阅**：使用 `disposables.clear()` 而非 `dispose()`，因为 `clear()` 可以重复清空，`dispose()` 会导致后续添加的 Disposable 立即被丢弃。
6. **编译隔离验证**：定期运行 `./gradlew :feature:feed:assembleDebug`，确保 feature 模块未意外引入 app 模块依赖。
7. **网络层错误统一转换**：在 `EnvelopeCallAdapter` 或 Repository 层将原始异常转换为业务错误，避免 ViewModel 直接处理 `IOException`。

---

## 常见坑点

1. **每次请求都创建新的 OkHttpClient**：这会销毁连接池，导致大量 TCP 连接无法复用，最终引发 socket 耗尽。
2. **ViewModel 中持有 Activity/Fragment 引用**：即使通过匿名内部类或回调间接持有，也会导致内存泄漏和配置变更崩溃。
3. **忘记添加 Room Compiler**：缺少 `kapt 'androidx.room:room-compiler'` 会导致 Room 在编译期不生成 `_Impl` 类，运行时报 `ClassNotFoundException`。
4. **在主线程访问数据库**：Room 默认禁止主线程查询，若使用 `allowMainThreadQueries()` 绕过，会在低端设备上引发 ANR。
5. **Glide 上下文不匹配**：在后台线程调用 `Glide.with(activity)` 会崩溃，应使用 `Glide.with(context.getApplicationContext())` 进行预加载。
6. **Migration 中遗漏 `NOT NULL DEFAULT`**：为现有表新增非空列时，必须提供默认值，否则 SQLite 会报错。
7. **TypeConverter 中 Gson 实例未复用**：每次转换都 `new Gson()` 会产生大量临时对象，建议将 Gson 作为单例注入。

---

## 知识延伸

- **OkHttp 的 EventListener**：通过自定义 `EventListener` 可以精确监控每个请求的 DNS 解析、连接建立、TLS 握手、请求发送、响应接收等阶段的耗时，是网络性能调优的利器。
- **Room 的 FTS（Full-Text Search）**：对于新闻客户端的搜索功能，如果本地数据量大，可以结合 Room 的 FTS4 扩展实现高效的本地全文检索。
- **Glide 的自定义 ModelLoader**：当图片 URL 需要动态签名（如携带 token 或时间戳）时，可以自定义 `ModelLoader` 和 `DataFetcher`，将签名逻辑内聚到 Glide 加载流程中。
- **DataStore 替代 SharedPreferences**：对于用户设置（如夜间模式、字体大小），推荐使用 Jetpack DataStore（Preferences 或 Proto），它提供异步 API、类型安全和事务一致性。
