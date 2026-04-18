# Day 20 习题讲解与评分标准

## 评分维度（练习 1：底部导航栏 Fragment 切换）

| 维度 | 权重 | 说明 |
|------|------|------|
| Fragment 创建 | 30% | 三个 Fragment 是否正确创建 |
| 导航切换 | 30% | BottomNavigationView 是否能正确切换 Fragment |
| 布局设计 | 25% | 每个 Fragment 是否有独立布局和内容 |
| 代码规范 | 15% | FragmentTransaction 使用是否正确 |

---

## MainActivity.java 参考答案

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

        if (savedInstanceState == null) {
            getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, new HomeFragment())
                .commit();
        }
    }
}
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
        TextView tvTitle = view.findViewById(R.id.tv_title);
        tvTitle.setText("首页");
    }
}
```

---

## 常见错误提醒

1. **使用了 `getFragmentManager()`**：应该用 `getSupportFragmentManager()`。
2. **Fragment 类继承的是 `android.app.Fragment`**：应继承 `androidx.fragment.app.Fragment`。
3. **`commit()` 在 `onSaveInstanceState` 之后调用**：会崩溃。需要检查状态或用 `commitAllowingStateLoss()`。
4. **BottomNavigationView 的 menu 没有配置**：需要在 `res/menu/bottom_nav_menu.xml` 中定义菜单项。
5. **Fragment 的 `onCreateView` 返回 null**：必须返回一个 View。
