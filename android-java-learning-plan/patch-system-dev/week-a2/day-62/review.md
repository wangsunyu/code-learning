# Day 62 习题讲解与评分标准

## 评分维度（练习 1：三模块项目）

| 维度 | 权重 | 说明 |
|------|------|------|
| 模块结构 | 25% | 是否正确创建了 app / data / domain 三个模块，settings.gradle 完整 |
| 依赖配置 | 25% | api / implementation 使用是否正确，无循环依赖 |
| 代码实现 | 30% | UserRepository 接口与实现是否规范，MainActivity 能正确调用 |
| 编译运行 | 20% | `./gradlew :app:assembleDebug` 成功，App 正常显示 |

---

## 参考答案

### settings.gradle

```gradle
pluginManagement {
    repositories {
        maven { url 'https://maven.aliyun.com/repository/google' }
        maven { url 'https://maven.aliyun.com/repository/gradle-plugin' }
        maven { url 'https://maven.aliyun.com/repository/public' }
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        maven { url 'https://maven.aliyun.com/repository/google' }
        maven { url 'https://maven.aliyun.com/repository/public' }
        mavenCentral()
    }
}
rootProject.name = "MyMultiModule"
include ':app'
include ':data'
include ':domain'
```

### domain/build.gradle

```gradle
plugins {
    id 'com.android.library'
}

android {
    namespace 'com.example.domain'
    compileSdk 34
    defaultConfig { minSdk 24; targetSdk 34 }
    compileOptions {
        sourceCompatibility JavaVersion.VERSION_17
        targetCompatibility JavaVersion.VERSION_17
    }
}
```

### domain/src/main/java/com/example/domain/User.java

```java
package com.example.domain;

public class User {
    private final String name;
    private final int age;

    public User(String name, int age) {
        this.name = name;
        this.age = age;
    }

    public String getName() { return name; }
    public int getAge() { return age; }

    @Override
    public String toString() {
        return name + "(" + age + ")";
    }
}
```

### domain/src/main/java/com/example/domain/UserRepository.java

```java
package com.example.domain;

import java.util.List;

public interface UserRepository {
    List<User> getAllUsers();
}
```

### data/build.gradle

```gradle
plugins {
    id 'com.android.library'
}

android {
    namespace 'com.example.data'
    compileSdk 34
    defaultConfig { minSdk 24; targetSdk 34 }
    compileOptions {
        sourceCompatibility JavaVersion.VERSION_17
        targetCompatibility JavaVersion.VERSION_17
    }
}

dependencies {
    implementation project(':domain')
}
```

### data/src/main/java/com/example/data/UserRepositoryImpl.java

```java
package com.example.data;

import com.example.domain.User;
import com.example.domain.UserRepository;
import java.util.ArrayList;
import java.util.List;

public class UserRepositoryImpl implements UserRepository {
    @Override
    public List<User> getAllUsers() {
        List<User> list = new ArrayList<>();
        list.add(new User("Alice", 28));
        list.add(new User("Bob", 24));
        list.add(new User("Charlie", 30));
        return list;
    }
}
```

### app/build.gradle

```gradle
plugins {
    id 'com.android.application'
}

android {
    namespace 'com.example.mymultimodule'
    compileSdk 34
    defaultConfig {
        applicationId "com.example.mymultimodule"
        minSdk 24
        targetSdk 34
        versionCode 1
        versionName "1.0"
    }
    buildTypes {
        release {
            minifyEnabled false
            proguardFiles getDefaultProguardFile('proguard-android-optimize.txt'), 'proguard-rules.pro'
        }
    }
    compileOptions {
        sourceCompatibility JavaVersion.VERSION_17
        targetCompatibility JavaVersion.VERSION_17
    }
}

dependencies {
    implementation project(':data')
}
```

### app/src/main/java/com/example/mymultimodule/MainActivity.java

```java
package com.example.mymultimodule;

import android.os.Bundle;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.example.data.UserRepositoryImpl;
import com.example.domain.User;
import java.util.List;

public class MainActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        TextView tv = new TextView(this);
        tv.setTextSize(20);

        UserRepositoryImpl repo = new UserRepositoryImpl();
        List<User> users = repo.getAllUsers();
        StringBuilder sb = new StringBuilder("Users:\n");
        for (User u : users) {
            sb.append(u.toString()).append("\n");
        }
        tv.setText(sb.toString());
        setContentView(tv);
    }
}
```

### app/src/main/AndroidManifest.xml

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <application
        android:allowBackup="true"
        android:label="MyMultiModule"
        android:theme="@style/Theme.AppCompat.Light.DarkActionBar">
        <activity
            android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
```

---

## 常见错误提醒

1. **settings.gradle 漏写模块**：只 include 了 app，导致 `project(':data')` 找不到。
2. **library 模块用了 application 插件**：library 必须用 `com.android.library`，不能用 `com.android.application`。
3. **app 模块没有 applicationId**：Application 模块的 `defaultConfig` 中必须设置 `applicationId`。
4. **循环依赖**：data 依赖 domain，domain 又依赖 data。library 层只能向下依赖，不能反向依赖 app。
5. **api/implementation 混用导致编译报错**：在 library 的公共接口中使用了第三方库的类型，但声明为 `implementation`，上层编译时找不到类。
