package com.example.day42;

import android.os.Bundle;
import android.widget.Toast;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import com.alibaba.android.arouter.launcher.ARouter;
import com.google.android.material.bottomnavigation.BottomNavigationView;

/**
 * 壳工程主页面示例：通过 BottomNavigationView 切换三个业务模块的 Fragment。
 *
 * 关键约束：
 * 1. app 模块不直接引用 news-module / search-module / user-module 中的任何类。
 * 2. 所有 Fragment 实例均通过 ARouter 路由发现获取。
 * 3. 若某模块未集成，ARouter 返回 null，壳工程展示降级提示。
 */
public class MainActivity extends AppCompatActivity {

    private FragmentManager fm;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        fm = getSupportFragmentManager();
        BottomNavigationView bottomNav = findViewById(R.id.bottom_nav);

        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_news) {
                switchFragment("/news/list");
                return true;
            } else if (id == R.id.nav_search) {
                switchFragment("/search/home");
                return true;
            } else if (id == R.id.nav_user) {
                switchFragment("/user/profile");
                return true;
            }
            return false;
        });

        // 默认展示新闻 Tab
        if (savedInstanceState == null) {
            bottomNav.setSelectedItemId(R.id.nav_news);
        }
    }

    private void switchFragment(String path) {
        Object instance = ARouter.getInstance().build(path).navigation();
        if (instance instanceof Fragment) {
            fm.beginTransaction()
              .replace(R.id.container, (Fragment) instance)
              .commitAllowingStateLoss();
        } else {
            Toast.makeText(this, "模块未集成或路由未找到: " + path, Toast.LENGTH_SHORT).show();
        }
    }
}
