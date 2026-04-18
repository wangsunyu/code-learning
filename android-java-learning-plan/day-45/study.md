# Day 45：Navigation 组件

## 学习目标

1. 理解 Navigation 组件的作用和基本用法。
2. 掌握 Navigation Graph 的创建和使用。
3. 了解单 Activity 多 Fragment 架构。

## 前置知识

- Day 43 ~ Day 44 的内容。

---

## 1. 什么是 Navigation

Navigation 是 Jetpack 组件，用于管理 Fragment 之间的跳转。它提供了：
- 可视化的导航图（Navigation Graph）
- 简化 Fragment 跳转代码
- 支持深层链接（DeepLink）
- 自动处理返回栈

---

## 2. 添加依赖

```gradle
dependencies {
    implementation 'androidx.navigation:navigation-fragment:2.7.7'
    implementation 'androidx.navigation:navigation-ui:2.7.7'
}
```

---

## 3. 创建 Navigation Graph

在 `res/navigation/` 下创建 `nav_graph.xml`：

```xml
<?xml version="1.0" encoding="utf-8"?>
<navigation xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:id="@+id/nav_graph"
    app:startDestination="@id/homeFragment">

    <fragment
        android:id="@+id/homeFragment"
        android:name="com.example.app.HomeFragment"
        android:label="首页">
        <action
            android:id="@+id/action_home_to_detail"
            app:destination="@id/detailFragment" />
    </fragment>

    <fragment
        android:id="@+id/detailFragment"
        android:name="com.example.app.DetailFragment"
        android:label="详情">
        <argument
            android:name="itemId"
            app:argType="integer" />
    </fragment>

</navigation>
```

---

## 4. 在布局中使用 NavHostFragment

```xml
<?xml version="1.0" encoding="utf-8"?>
<androidx.fragment.app.FragmentContainerView
    xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:id="@+id/nav_host_fragment"
    android:name="androidx.navigation.fragment.NavHostFragment"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    app:navGraph="@navigation/nav_graph"
    app:defaultNavHost="true" />
```

---

## 5. 代码中导航

### 5.1 跳转

```java
// 在 HomeFragment 中
Button btnDetail = view.findViewById(R.id.btn_detail);
btnDetail.setOnClickListener(v -> {
    Bundle bundle = new Bundle();
    bundle.putInt("itemId", 100);
    Navigation.findNavController(v).navigate(R.id.action_home_to_detail, bundle);
});
```

### 5.2 返回

```java
// 在 DetailFragment 中
Button btnBack = view.findViewById(R.id.btn_back);
btnBack.setOnClickListener(v -> {
    Navigation.findNavController(v).navigateUp();
});
```

### 5.3 获取参数

```java
// 在 DetailFragment 中
@Override
public void onViewCreated(View view, Bundle savedInstanceState) {
    int itemId = getArguments().getInt("itemId");
    tvDetail.setText("Item ID: " + itemId);
}
```

---

## 6. 完整示例：底部导航 + Navigation

文件路径：`examples/NavigationDemo/`（完整 Android 项目）

```java
public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        BottomNavigationView bottomNav = findViewById(R.id.bottom_nav);
        NavController navController = Navigation.findNavController(this, R.id.nav_host_fragment);
        NavigationUI.setupWithNavController(bottomNav, navController);
    }
}
```

### menu/bottom_nav_menu.xml

```xml
<?xml version="1.0" encoding="utf-8"?>
<menu xmlns:android="http://schemas.android.com/apk/res/android">
    <item
        android:id="@+id/homeFragment"
        android:title="首页"
        android:icon="@drawable/ic_home" />
    <item
        android:id="@+id/searchFragment"
        android:title="搜索"
        android:icon="@drawable/ic_search" />
    <item
        android:id="@+id/profileFragment"
        android:title="我的"
        android:icon="@drawable/ic_person" />
</menu>
```

---

## 7. 常见坑点

1. **NavHostFragment 的 ID 不对**：`Navigation.findNavController()` 需要传入正确的 NavHostFragment ID。
2. **BottomNavigationView 的 menu ID 和 navigation graph 的 fragment ID 不匹配**：导致切换无反应。
3. **返回栈管理不当**：多次 navigate 后按返回键的行为不符合预期，需要设置 `app:popUpTo`。
4. **Fragment 重复创建**：每次 navigate 都会创建新的 Fragment 实例，除非使用 `app:popUpTo` 和 `app:popUpToInclusive`。
5. **深层链接配置错误**：URL 格式或参数类型不匹配导致无法跳转。

---

## 8. 今日作业

见 `exercises.md`。
