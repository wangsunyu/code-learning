# Day 49（周末项目）习题讲解与评分标准

## 评分维度（Jetpack 新闻阅读 App v2）

| 维度 | 权重 | 说明 |
|------|------|------|
| 首页新闻列表 | 20% | RecyclerView + 网络请求 + 图片加载是否正确 |
| 新闻详情页 | 15% | Navigation 跳转 + 参数传递 + 内容展示 |
| 收藏功能 | 20% | Room 存储 + 收藏/取消收藏 + 我的收藏页 |
| 底部导航 | 15% | BottomNavigationView + Navigation 集成 |
| 离线缓存 | 15% | Repository 中网络/缓存切换逻辑 |
| 架构规范 | 15% | MVVM + Repository 分层是否清晰 |

---

## 核心参考答案

### NewsRepository.java

```java
public class NewsRepository {
    private NewsApi api;
    private NewsDao dao;
    private ExecutorService executor;

    public NewsRepository(NewsApi api, NewsDao dao) {
        this.api = api;
        this.dao = dao;
        this.executor = Executors.newSingleThreadExecutor();
    }

    public LiveData<List<News>> getNews() {
        refreshNews();
        return dao.getAllNews();
    }

    public LiveData<List<News>> getFavoriteNews() {
        return dao.getFavoriteNews();
    }

    private void refreshNews() {
        executor.execute(() -> {
            try {
                Response<List<News>> response = api.getNews().execute();
                if (response.isSuccessful() && response.body() != null) {
                    dao.insertAll(response.body());
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        });
    }

    public void toggleFavorite(News news) {
        news.isFavorite = !news.isFavorite;
        executor.execute(() -> dao.update(news));
    }
}
```

### NewsViewModel.java

```java
public class NewsViewModel extends AndroidViewModel {
    private NewsRepository repository;
    private LiveData<List<News>> allNews;
    private LiveData<List<News>> favoriteNews;

    public NewsViewModel(Application application) {
        super(application);
        AppDatabase db = AppDatabase.getInstance(application);
        NewsApi api = RetrofitClient.getApi();
        repository = new NewsRepository(api, db.newsDao());
        allNews = repository.getNews();
        favoriteNews = db.newsDao().getFavoriteNews();
    }

    public LiveData<List<News>> getAllNews() { return allNews; }
    public LiveData<List<News>> getFavoriteNews() { return favoriteNews; }
    public void toggleFavorite(News news) { repository.toggleFavorite(news); }
    public void refresh() { repository.refreshNews(); }
}
```

### nav_graph.xml 核心结构

```xml
<navigation ... app:startDestination="@id/homeFragment">
    <fragment android:id="@+id/homeFragment" ...>
        <action android:id="@+id/action_home_to_detail" 
                app:destination="@id/detailFragment" />
    </fragment>
    <fragment android:id="@+id/detailFragment" ...>
        <argument android:name="newsId" app:argType="integer" />
    </fragment>
    <fragment android:id="@+id/favoriteFragment" ... />
    <fragment android:id="@+id/profileFragment" ... />
</navigation>
```

---

## 常见错误提醒

1. **Repository 中没有缓存策略**：网络请求失败后 UI 显示空白，应该始终返回数据库缓存数据。
2. **收藏状态没有持久化**：点击收藏后状态只在内存中改变，应用重启后丢失。
3. **BottomNavigationView 的 menu ID 和 nav_graph fragment ID 不匹配**：导致点击底部导航无反应。
4. **详情页没有正确获取参数**：使用 `getArguments().getInt("newsId")` 获取传入的新闻 ID。
5. **没有使用 Repository 模式**：Activity 直接操作 Room 和网络，架构混乱。
6. **数据库操作在主线程执行**：Room 会抛出异常，增删改必须通过 Repository 的 Executor 在子线程执行。
7. **LiveData 查询返回 null**：可能 DAO 的查询条件写错，或者数据库中没有数据。
