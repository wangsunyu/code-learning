# Day 55（项目实战 Day 6）：测试、打包与发布准备

## 学习目标

1. 了解 Android 应用发布前的基本检查清单。
2. 学会生成签名 APK。
3. 理解 ProGuard/R8 混淆的基础配置。
4. 掌握 JUnit、Room 测试、Espresso UI 测试和 Mockito 的基本用法。

## 前置知识

- Day 50-54：项目实战开发

---

## 1. 发布前检查清单

### 1.1 功能检查

- [ ] 所有功能正常运行（添加习惯、打卡、统计、设置）
- [ ] 旋转屏幕后数据不丢失
- [ ] 夜间模式切换正常
- [ ] 无网络时应用不崩溃
- [ ] 数据库操作不阻塞 UI

### 1.2 代码清理

- [ ] 移除所有 `System.out.println` 和 `Log.d` 调试日志
- [ ] 移除未使用的资源和导入
- [ ] 检查是否有硬编码的测试数据

---

## 2. JUnit 单元测试基础

单元测试用于验证单个方法或类的逻辑是否正确，运行速度快且不依赖 Android 框架。

### 2.1 依赖配置

在 `build.gradle`（Module: app）中添加：

```gradle
dependencies {
    testImplementation 'junit:junit:4.13.2'
    testImplementation 'org.mockito:mockito-core:5.7.0'
    androidTestImplementation 'androidx.test.ext:junit:1.1.5'
    androidTestImplementation 'androidx.test.espresso:espresso-core:3.5.1'
    androidTestImplementation 'androidx.room:room-testing:2.6.1'
}
```

### 2.2 基本示例

```java
package com.example.habittracker;

import org.junit.Test;
import static org.junit.Assert.*;

public class CalculatorTest {

    @Test
    public void addition_isCorrect() {
        int result = 2 + 2;
        assertEquals(4, result);
    }

    @Test
    public void string_isNotEmpty() {
        String name = "Android";
        assertFalse(name.isEmpty());
    }
}
```

### 2.3 常用断言

| 断言 | 作用 |
|------|------|
| `assertEquals(expected, actual)` | 判断两个值相等 |
| `assertTrue(condition)` | 判断条件为真 |
| `assertFalse(condition)` | 判断条件为假 |
| `assertNull(object)` | 判断对象为空 |
| `assertNotNull(object)` | 判断对象不为空 |

---

## 3. Room 数据库测试

Room 提供了 `@DatabaseTest` 注解和 `Room.inMemoryDatabaseBuilder`，可在内存中创建数据库进行测试，测试结束后自动销毁。

### 3.1 测试配置

```java
package com.example.habittracker.data;

import android.content.Context;
import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class HabitDaoTest {

    private AppDatabase db;
    private HabitDao habitDao;

    @Before
    public void createDb() {
        Context context = ApplicationProvider.getApplicationContext();
        // 使用内存数据库，测试结束后自动销毁
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase.class)
                .allowMainThreadQueries()  // 测试允许主线程查询
                .build();
        habitDao = db.habitDao();
    }

    @After
    public void closeDb() {
        db.close();
    }

    @Test
    public void insertAndReadHabit() {
        Habit habit = new Habit("跑步", "每天晨跑 3 公里", "07:00");
        habitDao.insert(habit);

        List<Habit> habits = habitDao.getAllHabits();
        assertEquals(1, habits.size());
        assertEquals("跑步", habits.get(0).getTitle());
    }

    @Test
    public void deleteHabit() {
        Habit habit = new Habit("阅读", "每天阅读 30 分钟", "21:00");
        habitDao.insert(habit);
        habitDao.delete(habit);

        List<Habit> habits = habitDao.getAllHabits();
        assertTrue(habits.isEmpty());
    }
}
```

### 3.2 注意事项

- 测试文件放在 `src/androidTest/java/` 目录下。
- 使用 `ApplicationProvider.getApplicationContext()` 获取测试上下文。
- `allowMainThreadQueries()` 仅用于测试环境，生产代码不要开启。

---

## 4. Espresso UI 测试基础

Espresso 是 Android 官方的 UI 测试框架，用于模拟用户操作并验证界面状态。

### 4.1 基本用法

```java
package com.example.habittracker;

import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.typeText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;

@RunWith(AndroidJUnit4.class)
public class MainActivityTest {

    @Rule
    public ActivityScenarioRule<MainActivity> activityRule =
            new ActivityScenarioRule<>(MainActivity.class);

    @Test
    public void addHabit_showsInList() {
        // 在输入框中输入习惯名称
        onView(withId(R.id.et_habit_name))
                .perform(typeText("早起"));

        // 点击添加按钮
        onView(withId(R.id.btn_add_habit))
                .perform(click());

        // 验证列表中显示了该习惯
        onView(withId(R.id.tv_habit_name))
                .check(matches(withText("早起")));
    }

    @Test
    public void clickCheckButton_showsSuccessMessage() {
        onView(withId(R.id.btn_check_in))
                .perform(click());

        onView(withId(R.id.tv_status))
                .check(matches(withText("打卡成功")));
    }
}
```

### 4.2 核心 API

| API | 作用 |
|-----|------|
| `onView(withId(R.id.xxx))` | 定位视图 |
| `perform(click())` | 模拟点击 |
| `perform(typeText("text"))` | 输入文本 |
| `check(matches(withText("text")))` | 验证文本 |
| `check(matches(isDisplayed()))` | 验证视图可见 |

---

## 5. Mockito 简介

Mockito 用于创建 Mock 对象，隔离被测单元，避免依赖真实的外部系统（如网络、数据库）。

### 5.1 基本示例

```java
package com.example.habittracker;

import org.junit.Test;
import org.mockito.Mockito;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class MockitoTest {

    @Test
    public void mockObjectTest() {
        // 创建 Mock 对象
        HabitDao mockDao = mock(HabitDao.class);

        // 定义 Mock 行为
        when(mockDao.getHabitCount()).thenReturn(5);

        // 调用被测方法
        int count = mockDao.getHabitCount();

        // 验证结果
        assertEquals(5, count);

        // 验证方法是否被调用
        verify(mockDao).getHabitCount();
    }

    @Test
    public void verifyMethodCalled() {
        HabitRepository repository = mock(HabitRepository.class);

        repository.insertHabit(new Habit("游泳", "每周三次", "18:00"));

        // 验证 insertHabit 被调用了一次
        verify(repository, times(1)).insertHabit(any(Habit.class));
    }
}
```

### 5.2 常用 API

| API | 作用 |
|-----|------|
| `mock(Class.class)` | 创建 Mock 对象 |
| `when(mock.method()).thenReturn(value)` | 定义方法返回值 |
| `verify(mock).method()` | 验证方法被调用 |
| `verify(mock, times(n)).method()` | 验证方法被调用 n 次 |
| `any(Class.class)` | 匹配任意参数 |

---

## 6. 签名 APK

### 6.1 生成签名密钥（命令行）

```bash
keytool -genkey -v -keystore habittracker.keystore -alias habittracker -keyalg RSA -keysize 2048 -validity 10000
```

### 6.2 Gradle 配置

```gradle
android {
    signingConfigs {
        release {
            storeFile file("habittracker.keystore")
            storePassword "your_password"
            keyAlias "habittracker"
            keyPassword "your_password"
        }
    }

    buildTypes {
        release {
            minifyEnabled true
            proguardFiles getDefaultProguardFile('proguard-android-optimize.txt'), 'proguard-rules.pro'
            signingConfig signingConfigs.release
        }
    }
}
```

### 6.3 生成 APK

```bash
./gradlew assembleRelease
```

APK 输出路径：`app/build/outputs/apk/release/app-release.apk`

---

## 7. ProGuard 基础配置

```proguard
# Room
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep class * { @androidx.room.Entity <fields>; }
-keep interface * { @androidx.room.Dao <methods>; }

# 保留实体类
-keep class com.example.habittracker.data.Habit { *; }
-keep class com.example.habittracker.data.HabitRecord { *; }
```

---

## 8. 真机调试与安装

```bash
# 连接真机，开启 USB 调试
adb devices

# 安装 APK
adb install app/build/outputs/apk/release/app-release.apk
```

---

## 与 iOS / 前端的对比

| 发布环节 | Android | iOS | 前端 |
|---------|---------|-----|------|
| 签名 | keystore + jarsigner | Apple Developer Certificate | HTTPS (无签名) |
| 打包 | APK / AAB | IPA | 静态文件 |
| 分发 | Google Play / 侧载 | App Store | Web 服务器 |
| 混淆 | ProGuard / R8 | 无（Swift 编译优化） | 代码压缩/混淆工具 |
| 单元测试 | JUnit + Mockito | XCTest | Jest / Mocha |
| UI 测试 | Espresso | XCUITest | Cypress / Playwright |

---

## 今日作业

见 `exercises.md`。
