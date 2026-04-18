# Day 20：Fragment 基础 — 生命周期、与 Activity 通信、返回栈

## 学习目标

1. 理解 Fragment 的概念和使用场景。
2. 掌握 Fragment 的生命周期和基本操作（添加、替换、移除）。
3. 了解 Fragment 与 Activity 之间的通信方式。

## 前置知识

- Day 15 ~ Day 19 的内容。

---

## 1. 什么是 Fragment

Fragment 是 Android 中的**可复用 UI 组件**，它有自己的布局和生命周期，但必须依附于 Activity。

### Fragment vs Activity

| | Fragment | Activity |
|---|----------|----------|
| 独立运行 | 不能，必须依附于 Activity | 可以独立运行 |
| 复用性 | 高，可在多个 Activity 中复用 | 低 |
| 返回栈 | 有自己的返回栈 | 有任务栈 |
| 生命周期 | 受宿主 Activity 影响 | 独立 |

### 典型使用场景

- 底部导航栏切换不同页面（单 Activity + 多 Fragment）
- 平板上的双栏布局（列表 + 详情）
- 可复用的 UI 模块

### 对比速查

| 概念 | Android | Objective-C | JavaScript (React) |
|------|---------|-------------|-------------------|
| 可复用 UI 块 | Fragment | UIView (组合) | Component |
| 容器页面 | Activity + Fragment | UIViewController | Page 组件 |
| 生命周期 | onAttach → onCreateView → onDestroy | viewDidLoad → dealloc | mount → unmount |
| 通信方式 | 接口回调 / ViewModel | Delegate / Notification | Props / Callback |
| 底部导航 | Fragment 切换 | UITabBarController | 路由切换 |

---

## 2. 创建 Fragment

```java
public class HomeFragment extends Fragment {

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // 加载布局
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // 初始化视图
        TextView tvTitle = view.findViewById(R.id.tv_title);
        tvTitle.setText("首页");
    }
}
```

---

## 3. Fragment 的生命周期

```
onAttach()      → 关联到 Activity
    |
onCreate()      → 初始化
    |
onCreateView()  → 创建视图
    |
onViewCreated() → 视图创建完成
    |
onStart()
    |
onResume()      → 可见且可交互
    |
onPause()
    |
onStop()
    |
onDestroyView() → 视图被销毁
    |
onDestroy()
    |
onDetach()      → 与 Activity 解绑
```

### 与 Activity 生命周期的关系

Activity 的 `onResume()` 调用后，其中所有 Fragment 的 `onResume()` 才会调用。

---

## 4. Fragment 操作

### 4.1 添加 Fragment

```java
// 在 Activity 中
getSupportFragmentManager()
    .beginTransaction()
    .add(R.id.container, new HomeFragment())
    .commit();
```

### 4.2 替换 Fragment

```java
getSupportFragmentManager()
    .beginTransaction()
    .replace(R.id.container, new ProfileFragment())
    .addToBackStack(null)  // 添加到返回栈，按返回键可回到上一个 Fragment
    .commit();
```

### 4.3 移除 Fragment

```java
Fragment fragment = getSupportFragmentManager().findFragmentById(R.id.container);
if (fragment != null) {
    getSupportFragmentManager()
        .beginTransaction()
        .remove(fragment)
        .commit();
}
```

---

## 5. Fragment 与 Activity 通信

### 5.1 Fragment 调用 Activity

```java
// 在 Fragment 中
if (getActivity() instanceof MainActivity) {
    ((MainActivity) getActivity()).doSomething();
}
```

### 5.2 Activity 调用 Fragment

```java
// 在 Activity 中
HomeFragment fragment = (HomeFragment) getSupportFragmentManager()
    .findFragmentById(R.id.container);
if (fragment != null) {
    fragment.updateData("new data");
}
```

### 5.3 Fragment 之间通信（推荐通过 Activity）

```java
// Fragment A 发送数据到 Activity，Activity 再转发给 Fragment B
public interface OnDataListener {
    void onDataReceived(String data);
}
```

---

## 6. 完整示例：底部导航栏切换 Fragment

文件路径：`examples/BottomNavFragment/`（完整 Android 项目）

```java
public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        BottomNavigationView bottomNav = findViewById(R.id.bottom_nav);
        bottomNav.setOnItemSelectedListener(item -> {
            Fragment selectedFragment = null;
            int itemId = item.getItemId();
            if (itemId == R.id.nav_home) {
                selectedFragment = new HomeFragment();
            } else if (itemId == R.id.nav_discover) {
                selectedFragment = new DiscoverFragment();
            } else if (itemId == R.id.nav_profile) {
                selectedFragment = new ProfileFragment();
            }

            if (selectedFragment != null) {
                getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, selectedFragment)
                    .commit();
            }
            return true;
        });

        // 默认显示首页
        if (savedInstanceState == null) {
            getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, new HomeFragment())
                .commit();
        }
    }
}
```

### activity_main.xml

```xml
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout
    xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="vertical">

    <FrameLayout
        android:id="@+id/fragment_container"
        android:layout_width="match_parent"
        android:layout_height="0dp"
        android:layout_weight="1" />

    <com.google.android.material.bottomnavigation.BottomNavigationView
        android:id="@+id/bottom_nav"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        app:menu="@menu/bottom_nav_menu" />

</LinearLayout>
```

---

## 7. 常见坑点

1. **使用 `getFragmentManager()` 而非 `getSupportFragmentManager()`**：前者是旧版 API，应使用 support 包中的版本。
2. **在 `onCreateView` 中操作视图**：视图还没有完全创建好，应在 `onViewCreated` 中操作。
3. **`commit()` 在 `onSaveInstanceState` 之后调用**：会抛出 `IllegalStateException`。用 `commitAllowingStateLoss()` 代替。
4. **Fragment 重复叠加**：`add()` 会叠加在已有 Fragment 上，通常用 `replace()`。
5. **没有处理配置变更**：和 Activity 一样，Fragment 在旋转屏幕时也会重建，需要保存状态。

---

## 8. 今日作业

见 `exercises.md`。
