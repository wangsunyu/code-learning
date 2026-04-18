# Day 42 评分标准与参考答案

## 评分维度（满分 100 分 + 扩展 10 分）

| 维度 | 权重 | 说明 |
|------|------|------|
| 网络请求 | 25% | Retrofit 请求是否正确，数据解析是否正确 |
| 列表展示 | 20% | RecyclerView + Glide 是否正确 |
| 下拉刷新 | 15% | SwipeRefreshLayout 是否正确使用 |
| 离线缓存 | 25% | Room 缓存是否正确实现 |
| 网络提示 | 15% | 无网络时是否有友好提示 |
| 扩展加分 | +10 | 上拉加载、收藏功能 |

---

## NewsApi.java 参考答案

```java
public interface NewsApi {
    @GET("posts")
    Call<List<Post>> getPosts();

    @GET("posts/{id}")
    Call<Post> getPost(@Path("id") int id);
}
```

## NewsRepository.java 参考答案

```java
public class NewsRepository {
    private NewsApi api;
    private NewsDao dao;

    public NewsRepository(Context context) {
        Retrofit retrofit = new Retrofit.Builder()
            .baseUrl("https://jsonplaceholder.typicode.com/")
            .addConverterFactory(GsonConverterFactory.create())
            .build();
        api = retrofit.create(NewsApi.class);

        AppDatabase db = Room.databaseBuilder(context, AppDatabase.class, "news_db")
            .allowMainThreadQueries()
            .build();
        dao = db.newsDao();
    }

    public List<Post> getPosts() {
        try {
            Response<List<Post>> response = api.getPosts().execute();
            if (response.isSuccessful()) {
                List<Post> posts = response.body();
                // 缓存到数据库
                for (Post post : posts) {
                    dao.insert(post);
                }
                return posts;
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        // 网络失败返回缓存
        return dao.getAllPosts();
    }

    public List<Post> getCachedPosts() {
        return dao.getAllPosts();
    }
}
```

---

## 常见错误提醒

1. **Retrofit 请求在主线程执行**：execute() 是同步的，会阻塞主线程。应使用 enqueue() 或在子线程调用。
2. **SwipeRefreshLayout 没有停止刷新**：数据加载完成后必须调用 setRefreshing(false)。
3. **Room 缓存数据重复插入**：没有处理主键冲突，应使用 OnConflictStrategy.REPLACE。
4. **Glide 传入 Activity 但 Activity 已销毁**：快速切换页面可能导致崩溃，应判断 Activity 是否销毁。
5. **网络请求和数据库操作混在一起**：代码结构不清晰，应使用 Repository 模式分离职责。
