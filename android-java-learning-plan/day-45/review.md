# Day 45 习题讲解与评分标准

## 评分维度（练习 1：单 Activity 多 Fragment 新闻应用）

| 维度 | 权重 | 说明 |
|------|------|------|
| Navigation Graph 配置 | 30% | fragment、action、argument 是否正确配置 |
| 底部导航集成 | 25% | BottomNavigationView + NavigationUI 是否正确绑定 |
| 页面跳转与传参 | 25% | 跳转、传参、获取参数是否正确 |
| 返回栈管理 | 15% | 返回按钮和系统返回键行为是否正确 |
| 代码规范 | 5% | 命名、结构清晰 |

---

## nav_graph.xml 参考答案

```xml
<?xml version="1.0" encoding="utf-8"?>
<navigation xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:id="@+id/nav_graph"
    app:startDestination="@id/homeFragment">

    <fragment
        android:id="@+id/homeFragment"
        android:name="com.example.navdemo.HomeFragment"
        android:label="首页">
        <action
            android:id="@+id/action_home_to_detail"
            app:destination="@id/detailFragment" />
    </fragment>

    <fragment
        android:id="@+id/detailFragment"
        android:name="com.example.navdemo.DetailFragment"
        android:label="详情">
        <argument
            android:name="newsId"
            app:argType="integer" />
        <argument
            android:name="newsTitle"
            app:argType="string" />
    </fragment>

    <fragment
        android:id="@+id/profileFragment"
        android:name="com.example.navdemo.ProfileFragment"
        android:label="我的" />

</navigation>
```

## activity_main.xml 参考答案

```xml
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="vertical">

    <androidx.fragment.app.FragmentContainerView
        android:id="@+id/nav_host_fragment"
        android:name="androidx.navigation.fragment.NavHostFragment"
        android:layout_width="match_parent"
        android:layout_height="0dp"
        android:layout_weight="1"
        app:navGraph="@navigation/nav_graph"
        app:defaultNavHost="true" />

    <com.google.android.material.bottomnavigation.BottomNavigationView
        android:id="@+id/bottom_nav"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        app:menu="@menu/bottom_nav_menu" />

</LinearLayout>
```

## menu/bottom_nav_menu.xml

```xml
<?xml version="1.0" encoding="utf-8"?>
<menu xmlns:android="http://schemas.android.com/apk/res/android">
    <item
        android:id="@+id/homeFragment"
        android:title="首页"
        android:icon="@drawable/ic_home" />
    <item
        android:id="@+id/profileFragment"
        android:title="我的"
        android:icon="@drawable/ic_person" />
</menu>
```

## HomeFragment.java 参考答案

```java
public class HomeFragment extends Fragment {

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Button btnDetail = view.findViewById(R.id.btn_detail);
        btnDetail.setOnClickListener(v -> {
            Bundle bundle = new Bundle();
            bundle.putInt("newsId", 100);
            bundle.putString("newsTitle", "Android Navigation 组件详解");
            Navigation.findNavController(v).navigate(
                R.id.action_home_to_detail, bundle);
        });
    }
}
```

## DetailFragment.java 参考答案

```java
public class DetailFragment extends Fragment {

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_detail, container, false);
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        TextView tvNewsId = view.findViewById(R.id.tv_news_id);
        TextView tvNewsTitle = view.findViewById(R.id.tv_news_title);
        Button btnBack = view.findViewById(R.id.btn_back);

        // 获取参数
        int newsId = getArguments().getInt("newsId");
        String newsTitle = getArguments().getString("newsTitle");

        tvNewsId.setText("新闻 ID: " + newsId);
        tvNewsTitle.setText("标题: " + newsTitle);

        btnBack.setOnClickListener(v -> {
            Navigation.findNavController(v).navigateUp();
        });
    }
}
```

## MainActivity.java 参考答案

```java
public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        BottomNavigationView bottomNav = findViewById(R.id.bottom_nav);
        NavController navController = Navigation.findNavController(
            this, R.id.nav_host_fragment);
        NavigationUI.setupWithNavController(bottomNav, navController);
    }
}
```

---

## 常见错误提醒

1. **BottomNavigationView 的 menu ID 和 nav_graph 的 fragment ID 不匹配**：导致点击底部导航无反应。
2. **NavHostFragment 的 ID 传错**：`findNavController(this, R.id.nav_host_fragment)` 中的 ID 必须是 FragmentContainerView 的 ID。
3. **参数在 nav_graph 中没有声明**：代码中传了参数但 nav_graph 里没有 `<argument>`，运行时可能出错。
4. **忘记设置 `app:defaultNavHost="true"`**：系统返回键不会正确管理返回栈。
5. **在 Fragment 中直接 `new Fragment()` 跳转**：没有使用 Navigation 组件，无法管理返回栈和生命周期。
