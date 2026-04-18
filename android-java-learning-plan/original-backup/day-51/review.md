# 第五十一天 作业批改标准

## 评分维度（满分 100）

| 维度 | 权重 | 评分标准 |
|------|------|----------|
| 源码理解 | 15% | 准确描述 Glide 生命周期注入与清理机制，指出 Application context 缺少 Fragment 监听器的问题。 |
| 网络封装 | 25% | OkHttpClient 单例配置完整，CallAdapter 能正确拆 envelope 并抛出自定义异常；Retrofit 接口定义规范。 |
| Room 实现 | 25% | Database、Entity、Dao、Migration 完整，测试覆盖迁移前后数据一致性。 |
| 架构基类 | 15% | BaseViewModel 不持有 View 引用，CompositeDisposable 清理到位；BaseRepository 抽象合理。 |
| 编译隔离 | 10% | feature 模块独立编译通过，且无法引用 app 模块类；Gradle 配置清晰。 |
| 设计分析 | 10% | ImageLoader 接口升级方案向后兼容，Builder/Options 设计合理。 |

---

## 逐题讲解

### 练习 1：源码阅读题 — Glide 的生命周期绑定

#### 参考答案
1. **`RequestManagerFragment` 的添加机制**：
   - `RequestManagerRetriever` 调用 `FragmentManager.findFragmentByTag(FRAGMENT_TAG)` 检查是否已存在该 Fragment。
   - 若不存在，则创建新的 `RequestManagerFragment` 并通过 `FragmentTransaction.add()` 提交；若已存在，则直接复用。
   - 因此不会重复添加。

2. **配置变更时的处理**：
   - Activity 销毁时，`RequestManagerFragment.onDestroy()` 被调用，进而触发 `RequestManager.onDestroy()`，取消并回收该 Activity 下的所有请求。
   - 新的 Activity 实例创建后，`Glide.with(newActivity)` 会再次查找或创建新的 `RequestManagerFragment`，新的请求绑定到新的实例上。

3. **Service/Application 上下文的问题**：
   - Service 和 Application 没有 `FragmentManager`，Glide 无法注入 `RequestManagerFragment`，只能退化为 `ApplicationLifecycle`。
   - `ApplicationLifecycle` 仅在系统低内存时通过 `ComponentCallbacks2` 被动清理，无法精确感知生命周期。
   - 如果在 Service 中加载大量图片且不及时手动 `clear()`，可能导致内存持续增长，最终引发 OOM。

#### 常见错误提醒
- 认为 Glide 在所有上下文中都能自动生命周期管理，忽略了 Application context 的局限性。
- 未说明 `RequestManagerFragment` 的查找-复用机制。

---

### 练习 2：编码题 — 网络层封装

#### 参考答案骨架

**NetworkModule（Hilt）**：

```java
@Module
@InstallIn(SingletonComponent.class)
public class NetworkModule {

    @Provides
    @Singleton
    public OkHttpClient provideOkHttpClient(HttpLoggingInterceptor loggingInterceptor) {
        return new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .connectionPool(new ConnectionPool(5, 5, TimeUnit.MINUTES))
                .addInterceptor(loggingInterceptor)
                .build();
    }

    @Provides
    public HttpLoggingInterceptor provideLoggingInterceptor() {
        HttpLoggingInterceptor interceptor = new HttpLoggingInterceptor();
        interceptor.setLevel(BuildConfig.DEBUG ? Level.BODY : Level.NONE);
        return interceptor;
    }
}
```

**EnvelopeCallAdapterFactory**：

```java
public class EnvelopeCallAdapterFactory extends CallAdapter.Factory {
    @Override
    public CallAdapter<?, ?> get(Type returnType, Annotation[] annotations, Retrofit retrofit) {
        if (getRawType(returnType) != Single.class) return null;
        Type responseType = getParameterUpperBound(0, (ParameterizedType) returnType);
        if (getRawType(responseType) != ApiResult.class) return null;
        Type dataType = getParameterUpperBound(0, (ParameterizedType) responseType);
        CallAdapter<?, ?> delegate = retrofit.nextCallAdapter(this, returnType, annotations);
        return new EnvelopeCallAdapter(delegate, dataType);
    }

    private static class EnvelopeCallAdapter implements CallAdapter<Object, Single<?>> {
        private final CallAdapter<Object, ?> delegate;
        private final Type dataType;

        EnvelopeCallAdapter(CallAdapter<Object, ?> delegate, Type dataType) {
            this.delegate = delegate;
            this.dataType = dataType;
        }

        @Override
        public Type responseType() { return dataType; }

        @Override
        public Single<?> adapt(Call<Object> call) {
            Single<ApiResult<?>> single = (Single<ApiResult<?>>) delegate.adapt(call);
            return single.flatMap(result -> {
                if (result.code != 0) {
                    return Single.error(new ApiException(result.code, result.message));
                }
                return Single.just(result.data);
            });
        }
    }
}
```

#### 常见错误提醒
- `EnvelopeCallAdapterFactory` 未处理非 200 HTTP 状态码，直接 Gson 解析空 body 导致 NPE。
- 未按优先级注册 CallAdapterFactory，导致 `RxJava3CallAdapterFactory` 先于 `EnvelopeCallAdapterFactory` 生效，拆包失败。

---

### 练习 3：编码题 — Room 数据库与迁移

#### 参考答案骨架

```java
@Database(entities = {FeedItemEntity.class, SearchHistoryEntity.class}, version = 2)
@TypeConverters({Converters.class})
public abstract class AppDatabase extends RoomDatabase {
    public abstract FeedItemDao feedItemDao();
    public abstract SearchHistoryDao searchHistoryDao();
}

@Entity(tableName = "feed_item", indices = {@Index(value = "category")})
public class FeedItemEntity {
    @PrimaryKey @NonNull public String itemId;
    public String title;
    public String summary;
    public String coverUrl;
    public String category;
    public long publishedAt;
    public String source;
    public boolean isFavorite;
}

@Entity(tableName = "search_history")
public class SearchHistoryEntity {
    @PrimaryKey(autoGenerate = true) public int id;
    public String keyword;
    public long timestamp;
}

@Dao
public interface CollectionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertOrUpdateFeedItem(FeedItemEntity item);

    @Query("SELECT * FROM feed_item WHERE category = :category ORDER BY publishedAt DESC")
    List<FeedItemEntity> getByCategory(String category);

    @Query("SELECT * FROM feed_item ORDER BY publishedAt DESC LIMIT :limit OFFSET :offset")
    List<FeedItemEntity> getFeedItems(int limit, int offset);

    @Query("DELETE FROM search_history WHERE timestamp < :expireTime")
    void deleteExpiredHistory(long expireTime);
}

static final Migration MIGRATION_1_2 = new Migration(1, 2) {
    @Override
    public void migrate(@NonNull SupportSQLiteDatabase db) {
        db.execSQL("ALTER TABLE feed_item ADD COLUMN source TEXT NOT NULL DEFAULT ''");
    }
};
```

**Migration Test**：

```java
@Test
public void migrate1To2() throws IOException {
    SupportSQLiteDatabase db = helper.createDatabase(TEST_DB, 1);
    db.execSQL("INSERT INTO feed_item (itemId, title) VALUES ('1', 'News Title')");
    db.close();

    db = helper.runMigrationsAndValidate(TEST_DB, 2, true, MIGRATION_1_2);
    Cursor cursor = db.query("SELECT * FROM feed_item WHERE itemId = '1'");
    assertTrue(cursor.moveToFirst());
    assertEquals("News Title", cursor.getString(cursor.getColumnIndexOrThrow("title")));
    assertEquals("", cursor.getString(cursor.getColumnIndexOrThrow("source")));
    cursor.close();
}
```

#### 常见错误提醒
- Room migration 中 `ALTER TABLE` 语法错误（如遗漏 `NOT NULL DEFAULT`）。
- 测试未关闭 Cursor 或数据库连接，导致后续测试失败。

---

### 练习 4：架构实践 — Base 类设计

#### 参考答案骨架

```java
public abstract class BaseViewModel<T> extends ViewModel {
    protected final CompositeDisposable disposables = new CompositeDisposable();
    protected final MutableLiveData<UiState<T>> _uiState = new MutableLiveData<>();
    public final LiveData<UiState<T>> uiState = _uiState;

    protected void launch(Single<T> single, Consumer<T> onSuccess, Consumer<Throwable> onError) {
        disposables.add(single.subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(onSuccess, onError));
    }

    @Override
    protected void onCleared() {
        disposables.clear();
        super.onCleared();
    }
}
```

**为什么不重写 `setContentView`**：
- 重写 `setContentView` 会强制所有子类 Activity 接受统一布局注入，破坏灵活性。
- 某些页面（如全屏播放页）不需要 Toolbar 或 Loading，却被强制注入。
- 更合理的方案：通过 `BaseFragment` 提供通用布局，或在 Activity 中显式引入一个 `LoadingOverlay` 组合控件。

#### 常见错误提醒
- `BaseViewModel` 中 `CompositeDisposable` 使用 `dispose()` 而非 `clear()`，导致复用时异常。
- 在 BaseActivity 中注入全局 UI，导致与 DataBinding/Compose 冲突。

---

### 练习 5：集成挑战 — 编译隔离验证

#### 参考答案

**验证步骤**：
1. 在 `feature:feed/build.gradle` 中确认未声明 `implementation project(':app')`。
2. 运行 `./gradlew :feature:feed:assembleDebug`，预期成功。
3. 在 `feature:feed` 的某个 Java 文件中临时添加 `import com.example.newsclient.MainActivity;`，再次运行 `./gradlew :feature:feed:assembleDebug`。
4. 预期编译失败，错误信息类似：`error: package com.example.newsclient does not exist`。

#### 常见错误提醒
- 在 feature 模块中直接引用 `R.string.app_name` 等 app 模块资源，破坏模块边界。
- 通过 `compileOnly` 或 `api` 间接引入 app 模块依赖，导致编译隔离名存实亡。

---

### 练习 6：设计分析题 — 图片加载接口的演进

#### 参考答案

**升级方案**：

```java
public class ImageOptions {
    public int placeholderRes;
    public int errorRes;
    public boolean circleCrop;
    public int cornerRadiusDp;
    public ImageLoadListener listener;
}

public interface ImageLoader {
    void load(ImageView target, String url);
    void load(ImageView target, String url, ImageOptions options);
    void preload(String url);
    void clear(ImageView target);
}
```

- 现有调用 `load(target, url)` 保持不变，向后兼容。
- 新需求通过 `ImageOptions` 传入，避免接口方法爆炸。
- Glide 实现中：
  - 圆角/圆形通过 `RequestOptions.bitmapTransform(new RoundedCorners(...))` 或 `CircleCrop()` 实现。
  - 主题动态切换通过 `ImageOptions.placeholderRes` 传入夜间模式对应的资源 ID。
  - 进度回调通过 `RequestListener.onResourceReady/onLoadFailed` 实现，或自定义 `ProgressTarget`。

#### 常见错误提醒
- 直接在 `ImageLoader` 接口中新增大量方法（如 `loadCircle`、`loadRounded`、`loadWithProgress`），导致接口臃肿。
- 未考虑 Glide 的 `RequestOptions` 复用问题，每次加载都创建新的 Options 对象。

---

### 练习 7：场景思考题 — 数据库访问线程与 ANR

#### 参考答案
1. **ANR 根本原因**：`feedItemDao().getAll()` 返回 `List<T>` 是同步阻塞调用，虽然 `postValue()` 本身不阻塞主线程，但如果 `Repository` 或 `ViewModel` 直接在主线程调用该 DAO 方法，就会阻塞主线程超过 5 秒，触发 ANR。
2. **`List<T>` vs `Flowable<T>` / `Single<T>` 的区别**：
   - `List<T>`：Room 在主线程同步执行查询（除非显式切换到后台线程）。
   - `Flowable<T>` / `Single<T>`：Room 自动生成异步实现，在后台线程执行查询，结果通过 RxJava 回调到订阅线程。
3. **同步返回的安全替代方案**：
   - 如果确实需要同步结果，使用 `AsyncTask`（已废弃，不推荐）、`Executors` 线程池、`RxJava` / `Kotlin Coroutines` 包装。
   - 对于小数据量的同步读取，可在非主线程（如 Worker 线程）中调用，但绝不能在主线程执行。

#### 常见错误提醒
- 认为 `LiveData.postValue()` 能自动将 DAO 调用切到后台线程，忽略了 `postValue` 只是将结果投递到主线程，DAO 调用本身仍可能在主线程执行。
- 使用 `allowMainThreadQueries()` 绕过 Room 的主线程保护，这是饮鸩止渴。
