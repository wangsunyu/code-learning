# Day 49（周末项目）：用 Jetpack 全套重构新闻阅读 App

## 学习目标

1. 综合运用 MVVM + ViewModel + LiveData + Room + Navigation 完成一个完整项目。
2. 理解现代 Android 架构的分层设计。
3. 能够独立完成中等复杂度的 Android 应用开发。

## 前置知识

- Day 38：Retrofit
- Day 40：Glide
- Day 43-46：ViewModel、LiveData、Room、Repository
- Day 45：Navigation

---

## 项目需求

用 Jetpack 组件重构 Day 42 的新闻阅读 App，实现以下功能：

### 功能列表

1. **首页新闻列表**
   - 从网络 API 获取新闻列表
   - 用 RecyclerView 展示（标题 + 图片 + 摘要）
   - 支持下拉刷新
   - 点击进入详情页

2. **新闻详情页**
   - 展示完整内容
   - 用 Navigation 从首页跳转

3. **收藏功能**
   - 详情页可以收藏/取消收藏
   - 收藏的新闻保存到 Room 数据库
   - "我的收藏"页面展示收藏列表

4. **离线阅读**
   - 首页数据缓存到 Room
   - 无网络时显示缓存数据

5. **底部导航**
   - 首页 / 我的收藏 / 个人中心 三个 Tab
   - 用 Navigation + BottomNavigationView 实现

### 架构设计

```
UI 层（Activity / Fragment）
    ↓ observe
ViewModel + LiveData
    ↓ 调用
Repository
    ↓ 判断网络状态
    ├─ 网络可用 → Retrofit API
    └─ 网络不可用 → Room 缓存
    ↓ 统一返回
LiveData<List<News>>
```

---

## 模块设计

### 1. Entity

```java
@Entity(tableName = "news")
public class News {
    @PrimaryKey
    public int id;
    
    public String title;
    public String summary;
    public String content;
    public String imageUrl;
    public String publishTime;
    public boolean isFavorite;
}
```

### 2. DAO

```java
@Dao
public interface NewsDao {
    @Query("SELECT * FROM news ORDER BY publishTime DESC")
    LiveData<List<News>> getAllNews();

    @Query("SELECT * FROM news WHERE isFavorite = 1")
    LiveData<List<News>> getFavoriteNews();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<News> newsList);

    @Update
    void update(News news);
}
```

### 3. Repository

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
        // 先返回缓存数据
        refreshNews();
        return dao.getAllNews();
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

### 4. ViewModel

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

    public LiveData<List<News>> getAllNews() {
        return allNews;
    }

    public LiveData<List<News>> getFavoriteNews() {
        return favoriteNews;
    }

    public void toggleFavorite(News news) {
        repository.toggleFavorite(news);
    }

    public void refresh() {
        repository.refreshNews();
    }
}
```

### 5. Navigation Graph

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

## 验收 Checklist

- [ ] 首页正常显示新闻列表（含图片）
- [ ] 点击新闻进入详情页
- [ ] 详情页可以收藏/取消收藏
- [ ] "我的收藏"页面显示已收藏的新闻
- [ ] 无网络时首页显示缓存数据
- [ ] 底部导航三个 Tab 切换正常
- [ ] 旋转屏幕数据不丢失
- [ ] 代码结构符合 MVVM + Repository 模式

---

## 参考 API

如果没有可用的新闻 API，可以使用以下模拟数据：

```java
public class MockNewsApi implements NewsApi {
    @Override
    public Call<List<News>> getNews() {
        List<News> list = new ArrayList<>();
        list.add(new News(1, "Android Jetpack 新特性", "...", "...", "https://picsum.photos/200", "2024-01-15", false));
        list.add(new News(2, "Kotlin 协程最佳实践", "...", "...", "https://picsum.photos/201", "2024-01-14", false));
        // ...
        return new MockCall<>(200, list);
    }
}
```

---

## 今日作业

见 `exercises.md`。
