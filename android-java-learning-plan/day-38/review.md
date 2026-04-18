# Day 38 习题讲解与评分标准

## 评分维度（练习 1：用 Retrofit 请求文章列表）

| 维度 | 权重 | 说明 |
|------|------|------|
| 接口定义 | 30% | Retrofit 接口和注解是否正确 |
| 数据模型 | 25% | Post 类是否正确 |
| 请求执行 | 25% | 是否正确发起异步请求 |
| 列表展示 | 20% | RecyclerView 是否正确显示 |

---

## ApiService.java 参考答案

```java
public interface ApiService {
    @GET("posts")
    Call<List<Post>> getPosts();

    @GET("posts/{id}")
    Call<Post> getPost(@Path("id") int id);

    @POST("posts")
    Call<Post> createPost(@Body Post post);
}
```

## Post.java 参考答案

```java
public class Post {
    private int userId;
    private int id;
    private String title;
    private String body;

    public Post(int userId, String title, String body) {
        this.userId = userId;
        this.title = title;
        this.body = body;
    }

    public int getUserId() { return userId; }
    public int getId() { return id; }
    public String getTitle() { return title; }
    public String getBody() { return body; }
}
```

## MainActivity.java 参考答案

```java
public class MainActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private PostAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        recyclerView = findViewById(R.id.recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        Retrofit retrofit = new Retrofit.Builder()
            .baseUrl("https://jsonplaceholder.typicode.com/")
            .addConverterFactory(GsonConverterFactory.create())
            .build();

        ApiService api = retrofit.create(ApiService.class);
        api.getPosts().enqueue(new Callback<List<Post>>() {
            @Override
            public void onResponse(Call<List<Post>> call, Response<List<Post>> response) {
                if (response.isSuccessful()) {
                    adapter = new PostAdapter(response.body());
                    recyclerView.setAdapter(adapter);
                }
            }

            @Override
            public void onFailure(Call<List<Post>> call, Throwable t) {
                Toast.makeText(MainActivity.this, "请求失败", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
```

---

## 常见错误提醒

1. **baseUrl 没有以 / 结尾**：会导致路径拼接错误。
2. **没有添加 GsonConverterFactory**：Retrofit 返回的是 ResponseBody，不会自动解析 JSON。
3. **@Path 和 @Query 混淆**：Path 是 URL 路径的一部分，Query 是 ?key=value 参数。
4. **Callback 中直接操作 UI**：Retrofit 的 Callback 默认在主线程，可以直接更新 UI。
5. **Call 执行两次**：Call 只能执行一次，需要重新创建才能再次请求。
