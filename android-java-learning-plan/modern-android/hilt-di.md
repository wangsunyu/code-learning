# Hilt 依赖注入

> Hilt 是 Android 官方推荐的依赖注入（DI）框架，基于 Dagger 构建，大幅简化了 DI 的配置成本。

---

## 前置知识

- 完成 Week 7（Day 43~49）的 MVVM + ViewModel + Repository 内容。
- 理解"依赖"的概念（A 类使用 B 类，A 依赖 B）。

---

## 1. 什么是依赖注入

### 1.1 问题：传统写法的问题

```java
public class UserRepository {
    // 直接创建依赖 → 耦合度高，难以测试
    private UserDao userDao = new UserDao();
    private ApiService apiService = new ApiService();
}
```

**问题**：
- `UserRepository` 自己负责创建 `UserDao` 和 `ApiService`
- 如果想换 Mock 数据测试，必须修改 `UserRepository` 的代码
- 依赖关系隐藏在类内部，不直观

### 1.2 解决：依赖注入

```java
public class UserRepository {
    private final UserDao userDao;
    private final ApiService apiService;

    // 依赖从外部传入，而不是自己创建
    public UserRepository(UserDao userDao, ApiService apiService) {
        this.userDao = userDao;
        this.apiService = apiService;
    }
}
```

**好处**：
- 低耦合：Repository 不关心依赖如何创建
- 易测试：测试时传入 Mock 对象即可
- 职责清晰：依赖关系在构造函数中一目了然

---

## 2. 为什么要用 Hilt？

手动注入在大型项目中会变得复杂：
- 每个 Activity/Fragment/ViewModel 都需要手动传入依赖
- 依赖图复杂时，创建顺序难以管理

Hilt 帮你**自动生成依赖的创建和注入代码**。

---

## 3. Hilt 基础配置

### 3.1 添加依赖

```groovy
// build.gradle (Project)
plugins {
    id 'com.google.dagger.hilt.android' version '2.50' apply false
}

// build.gradle (App)
plugins {
    id 'com.google.dagger.hilt.android'
}

dependencies {
    implementation 'com.google.dagger:hilt-android:2.50'
    annotationProcessor 'com.google.dagger:hilt-compiler:2.50'
}
```

### 3.2 Application 入口

```java
package com.example.hiltdemo;

import android.app.Application;
import dagger.hilt.android.HiltAndroidApp;

@HiltAndroidApp
public class MyApplication extends Application {
}
```

```xml
<application
    android:name=".MyApplication"
    ... />
```

---

## 4. 核心注解

| 注解 | 作用 | 使用位置 |
|------|------|----------|
| `@HiltAndroidApp` | 标记 Application，启用 Hilt | Application 类 |
| `@AndroidEntryPoint` | 标记需要注入的 Android 组件 | Activity / Fragment / Service |
| `@Inject` | 标记需要注入的依赖 | 构造函数 / 字段 |
| `@ViewModelInject` | 标记 ViewModel 构造函数（旧版） | ViewModel |
| `@HiltViewModel` | 标记 ViewModel（新版） | ViewModel 类 |
| `@Module` | 定义依赖提供方式 | 模块类 |
| `@Provides` | 在模块中提供依赖实例 | Module 中的方法 |
| `@Singleton` | 依赖单例化 | 提供方法 / 组件类 |

---

## 5. 注入 Repository 和 ViewModel

### 5.1 Repository 注入

```java
package com.example.hiltdemo.data;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton  // 整个应用生命周期只有一个实例
public class UserRepository {

    private final UserDao userDao;
    private final ApiService apiService;

    // Hilt 会自动找到 UserDao 和 ApiService 的提供方式并注入
    @Inject
    public UserRepository(UserDao userDao, ApiService apiService) {
        this.userDao = userDao;
        this.apiService = apiService;
    }
}
```

### 5.2 ViewModel 注入

```java
package com.example.hiltdemo.ui;

import androidx.lifecycle.ViewModel;
import dagger.hilt.android.lifecycle.HiltViewModel;
import javax.inject.Inject;

@HiltViewModel
public class UserViewModel extends ViewModel {

    private final UserRepository repository;

    @Inject
    public UserViewModel(UserRepository repository) {
        this.repository = repository;
    }
}
```

### 5.3 Activity 中使用

```java
package com.example.hiltdemo;

import android.os.Bundle;
import androidx.activity.viewModels;
import androidx.appcompat.app.AppCompatActivity;
import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint  // 标记此类需要 Hilt 注入
public class MainActivity extends AppCompatActivity {

    // 由 Hilt 自动创建并注入的 ViewModel
    private final UserViewModel viewModel = new ViewModelProvider(this).get(UserViewModel.class);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // 直接使用 viewModel，无需手动传 Repository
        viewModel.loadUsers();
    }
}
```

---

## 6. Module：提供第三方库的依赖

Hilt 无法自动创建 Room 数据库实例、Retrofit 实例等，需要你用 Module 告诉它怎么创建：

```java
package com.example.hiltdemo.di;

import android.content.Context;
import androidx.room.Room;
import com.example.hiltdemo.data.AppDatabase;
import com.example.hiltdemo.data.UserDao;
import dagger.Module;
import dagger.Provides;
import dagger.hilt.InstallIn;
import dagger.hilt.android.qualifiers.ApplicationContext;
import dagger.hilt.components.SingletonComponent;
import javax.inject.Singleton;

@Module
@InstallIn(SingletonComponent.class)  // 指定作用域：应用生命周期
public class DatabaseModule {

    @Provides
    @Singleton
    public AppDatabase provideDatabase(@ApplicationContext Context context) {
        return Room.databaseBuilder(context, AppDatabase.class, "app.db")
            .build();
    }

    @Provides
    public UserDao provideUserDao(AppDatabase database) {
        return database.userDao();
    }
}
```

---

## 7. Hilt 与 MVVM 的关系

引入 Hilt 后，Day 43~49 的 MVVM 架构代码可以大幅简化：

| 变化前（手动） | 变化后（Hilt） |
|---|---|
| `new UserRepository(dao, api)` | `@Inject UserRepository` |
| `new UserViewModel(repository)` | `@Inject UserViewModel` |
| ViewModelFactory 手动创建 | Hilt 自动生成 |

**核心好处**：你不再需要写 ViewModelFactory，不再需要在 Activity 中手动组装依赖链。

---

## 8. 常见坑点

1. **忘记 `@AndroidEntryPoint`**：Activity / Fragment 没有标记会导致注入失败。
2. **忘记 `@HiltAndroidApp`**：Application 没标记，整个 Hilt 系统不工作。
3. **循环依赖**：A 依赖 B，B 又依赖 A → 编译错误。需要用 `@Provides` 打破循环。
4. **混淆问题**：Release 包需要添加 Hilt 的 ProGuard 规则。

---

## 练习建议

将 Day 49 的新闻阅读 App v2 用 Hilt 重构：
- 用 `@Module` 提供 Room 数据库和 Retrofit 实例
- 用 `@Inject` 注入 Repository 和 ViewModel
- 删除所有手动创建的 `new XXX()` 代码
