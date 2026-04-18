# Day 67（周末）：项目 —— 3 模块 2 Flavor 的 Demo 项目

## 学习目标

1. 综合运用 Week A2 所学知识，搭建一个完整的多模块、多 Flavor Android 项目。
2. 通过 Flavor 注入不同的业务逻辑，理解大型项目中"一套代码、多车型适配"的构建模式。
3. 掌握从项目创建到编译运行的完整流程，能独立排查多模块构建中的常见问题。

## 前置知识

- Day 62 ~ Day 66 的全部内容。
- 已掌握 Android Studio 项目创建、Gradle Sync、Build Variant 切换。

---

## 1. 项目需求

### 1.1 项目概述

创建一个名为 `WeekA2Demo` 的 Android 项目，包含 **3 个模块** 和 **2 个 ProductFlavor**：

**模块结构**：

| 模块 | 类型 | 职责 |
|------|------|------|
| `app` | Application | 主入口，展示车型信息和功能调用结果 |
| `library-core` | Library | 提供公共接口 `IVehicleAdapter` 和工具类 |
| `library-feature` | Library | 依赖 core，提供语音功能 `VoiceManager` |

**Flavor 定义**：

| Flavor | 车型 | 差异点 |
|--------|------|--------|
| `chery` | 奇瑞 E0YFL | 有天窗、使用百度地图 |
| `exeed` | 星途 LX | 无天窗、使用高德地图 |

### 1.2 功能需求

1. **模块依赖**：
   - `app` 依赖 `library-feature`（`implementation`）。
   - `library-feature` 依赖 `library-core`（`api`，让 app 也能访问 core 的接口）。

2. **Flavor 专属实现**：
   - `library-core` 的 `main` 中定义接口 `IVehicleAdapter`。
   - `app` 的 `src/chery/java/` 中实现 `CheryVehicleAdapter`。
   - `app` 的 `src/exeed/java/` 中实现 `ExeedVehicleAdapter`。

3. **BuildConfig 注入**：
   - 每个 Flavor 定义 `CAR_MODEL`、`NAVI_PROVIDER` 两个 `buildConfigField`。

4. **资源差异**：
   - 每个 Flavor 有不同的主题颜色（`theme_color`）和应用名称（`app_name`）。

5. **界面展示**：
   - `MainActivity` 显示当前车型、导航提供商、是否有天窗、主题颜色。

---

## 2. 项目架构图

```
WeekA2Demo/
├── app/                          # Application 模块
│   ├── build.gradle              # 定义 Flavor，依赖 library-feature
│   └── src/
│       ├── main/
│       │   ├── java/.../MainActivity.java
│       │   ├── res/values/
│       │   └── AndroidManifest.xml
│       ├── chery/
│       │   ├── java/.../CheryVehicleAdapter.java
│       │   └── res/values/colors.xml
│       └── exeed/
│           ├── java/.../ExeedVehicleAdapter.java
│           └── res/values/colors.xml
├── library-core/                 # Library 模块
│   ├── build.gradle              # 应用 Convention 插件（可选）
│   └── src/main/java/.../
│       └── IVehicleAdapter.java
├── library-feature/              # Library 模块
│   ├── build.gradle              # 依赖 library-core（api）
│   └── src/main/java/.../
│       └── VoiceManager.java
└── build-logic/                  # Convention 插件（可选，加分项）
    └── ...
```

---

## 3. 与 Swift / JS 的对比

### 对比：大型项目的多目标构建

| 维度 | Gradle 多模块 + Flavor | Swift Multi-Target + xcconfig | JS Monorepo + 环境变量 |
|------|------------------------|-------------------------------|------------------------|
| 模块数量 | 100+ 模块，动态 include | 通常 1 个 Project，多个 Target | 多个 Package，Workspace 管理 |
| 差异化方式 | SourceSet + BuildConfig + 资源覆盖 | Target 级别配置 + `#if` 条件编译 | 运行时环境变量 + 构建时替换 |
| 编译期隔离 | 强（不同 Variant 生成不同 APK） | 中（不同 Target 生成不同二进制） | 弱（通常同一套产物） |
| 配置复用 | Convention 插件 | `.xcconfig` 文件 include | 根目录共享配置 |
| 构建命令 | `./gradlew assembleCheryDebug` | `xcodebuild -target X` | `npm run build:xxx` |

**差异解释**：

- Android/Gradle 的多模块 + Flavor 方案是编译期强隔离的典范，每个 Variant 都是独立的编译单元，生成完全独立的 APK。这与车载项目中"同一套语音 SDK、不同车型不同适配"的需求完美匹配。Swift 的多 Target 方案类似，但通常在一个 Project 内管理。JS 项目由于运行时的灵活性，差异化更多依赖环境变量和运行时判断。

---

## 4. 完整代码示例

### 4.1 根目录配置

文件路径：`week-a2-demo/settings.gradle`

```gradle
pluginManagement {
    includeBuild('build-logic')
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
rootProject.name = "WeekA2Demo"
include ':app'
include ':library-core'
include ':library-feature'
```

文件路径：`week-a2-demo/build.gradle`

```gradle
plugins {
    id 'com.android.application' version '8.2.0' apply false
    id 'com.android.library' version '8.2.0' apply false
    id 'org.jetbrains.kotlin.android' version '1.9.0' apply false
}
```

### 4.2 build-logic（可选，简化版）

文件路径：`week-a2-demo/build-logic/settings.gradle.kts`

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://maven.aliyun.com/repository/public") }
    }
}
rootProject.name = "build-logic"
include("convention")
```

文件路径：`week-a2-demo/build-logic/build.gradle.kts`

```kotlin
plugins {
    `kotlin-dsl`
}

group = "com.example.buildlogic"

repositories {
    google()
    mavenCentral()
    maven { url = uri("https://maven.aliyun.com/repository/public") }
}

dependencies {
    compileOnly("com.android.tools.build:gradle:8.2.0")
}

gradlePlugin {
    plugins {
        register("androidApplication") {
            id = "weeka2.android.application"
            implementationClass = "AndroidApplicationConventionPlugin"
        }
        register("androidLibrary") {
            id = "weeka2.android.library"
            implementationClass = "AndroidLibraryConventionPlugin"
        }
    }
}
```

文件路径：`week-a2-demo/build-logic/convention/src/main/kotlin/AndroidApplicationConventionPlugin.kt`

```kotlin
import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.android.application")
            extensions.configure<ApplicationExtension> {
                compileSdk = 34
                defaultConfig {
                    minSdk = 24
                    targetSdk = 34
                }
                compileOptions {
                    sourceCompatibility = JavaVersion.VERSION_17
                    targetCompatibility = JavaVersion.VERSION_17
                }
                buildTypes {
                    release {
                        isMinifyEnabled = false
                        proguardFiles(
                            getDefaultProguardFile("proguard-android-optimize.txt"),
                            "proguard-rules.pro"
                        )
                    }
                }
            }
        }
    }
}
```

文件路径：`week-a2-demo/build-logic/convention/src/main/kotlin/AndroidLibraryConventionPlugin.kt`

```kotlin
import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.android.library")
            extensions.configure<LibraryExtension> {
                compileSdk = 34
                defaultConfig {
                    minSdk = 24
                    targetSdk = 34
                }
                compileOptions {
                    sourceCompatibility = JavaVersion.VERSION_17
                    targetCompatibility = JavaVersion.VERSION_17
                }
                buildTypes {
                    release {
                        isMinifyEnabled = false
                        proguardFiles(
                            getDefaultProguardFile("proguard-android-optimize.txt"),
                            "proguard-rules.pro"
                        )
                    }
                }
            }
        }
    }
}
```

### 4.3 library-core 模块

文件路径：`week-a2-demo/library-core/build.gradle`

```gradle
plugins {
    id 'weeka2.android.library'
}

android {
    namespace 'com.example.librarycore'
}
```

文件路径：`week-a2-demo/library-core/src/main/java/com/example/librarycore/IVehicleAdapter.java`

```java
package com.example.librarycore;

public interface IVehicleAdapter {
    String getCarModel();
    String getNaviProvider();
    boolean hasSunroof();
}
```

### 4.4 library-feature 模块

文件路径：`week-a2-demo/library-feature/build.gradle`

```gradle
plugins {
    id 'weeka2.android.library'
}

android {
    namespace 'com.example.libraryfeature'
}

dependencies {
    api project(':library-core')
}
```

文件路径：`week-a2-demo/library-feature/src/main/java/com/example/libraryfeature/VoiceManager.java`

```java
package com.example.libraryfeature;

import com.example.librarycore.IVehicleAdapter;

public class VoiceManager {
    private final IVehicleAdapter adapter;

    public VoiceManager(IVehicleAdapter adapter) {
        this.adapter = adapter;
    }

    public String startNavigation(String destination) {
        return "使用 " + adapter.getNaviProvider() + " 导航到: " + destination;
    }

    public String checkSunroof() {
        return adapter.hasSunroof() ? "支持天窗控制" : "不支持天窗控制";
    }
}
```

### 4.5 app 模块

文件路径：`week-a2-demo/app/build.gradle`

```gradle
plugins {
    id 'weeka2.android.application'
}

android {
    namespace 'com.example.weeka2demo'
    defaultConfig {
        applicationId "com.example.weeka2demo"
        versionCode 1
        versionName "1.0"
    }

    flavorDimensions "brand"
    productFlavors {
        chery {
            dimension "brand"
            applicationId "com.example.weeka2demo.chery"
            buildConfigField "String", "CAR_MODEL", "\"Chery E0YFL\""
            buildConfigField "String", "NAVI_PROVIDER", "\"百度地图\""
        }
        exeed {
            dimension "brand"
            applicationId "com.example.weeka2demo.exeed"
            buildConfigField "String", "CAR_MODEL", "\"Exeed LX\""
            buildConfigField "String", "NAVI_PROVIDER", "\"高德地图\""
        }
    }
}

dependencies {
    implementation project(':library-feature')
    implementation 'androidx.appcompat:appcompat:1.6.1'
}
```

文件路径：`week-a2-demo/app/src/main/java/com/example/weeka2demo/MainActivity.java`

```java
package com.example.weeka2demo;

import android.graphics.Color;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.example.librarycore.IVehicleAdapter;
import com.example.libraryfeature.VoiceManager;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(40, 40, 40, 40);

        // 使用 Flavor 专属实现
        IVehicleAdapter adapter = new VehicleAdapterImpl();
        VoiceManager voiceManager = new VoiceManager(adapter);

        int themeColor = getResources().getColor(R.color.theme_color);
        layout.setBackgroundColor(themeColor);

        TextView tvModel = new TextView(this);
        tvModel.setTextSize(22);
        tvModel.setTextColor(Color.WHITE);
        tvModel.setText("车型: " + BuildConfig.CAR_MODEL);

        TextView tvNavi = new TextView(this);
        tvNavi.setTextSize(18);
        tvNavi.setTextColor(Color.WHITE);
        tvNavi.setText("导航: " + BuildConfig.NAVI_PROVIDER);

        TextView tvSunroof = new TextView(this);
        tvSunroof.setTextSize(18);
        tvSunroof.setTextColor(Color.WHITE);
        tvSunroof.setText(voiceManager.checkSunroof());

        TextView tvNavResult = new TextView(this);
        tvNavResult.setTextSize(18);
        tvNavResult.setTextColor(Color.WHITE);
        tvNavResult.setText(voiceManager.startNavigation("科大讯飞"));

        layout.addView(tvModel);
        layout.addView(tvNavi);
        layout.addView(tvSunroof);
        layout.addView(tvNavResult);
        setContentView(layout);
    }
}
```

### 4.6 chery Flavor 专属代码

文件路径：`week-a2-demo/app/src/chery/java/com/example/weeka2demo/VehicleAdapterImpl.java`

```java
package com.example.weeka2demo;

import com.example.librarycore.IVehicleAdapter;

public class VehicleAdapterImpl implements IVehicleAdapter {
    @Override
    public String getCarModel() {
        return "Chery E0YFL";
    }

    @Override
    public String getNaviProvider() {
        return "百度地图";
    }

    @Override
    public boolean hasSunroof() {
        return true;
    }
}
```

文件路径：`week-a2-demo/app/src/chery/res/values/colors.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="theme_color">#FF5722</color>
</resources>
```

文件路径：`week-a2-demo/app/src/chery/res/values/strings.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="app_name">WeekA2-Chery</string>
</resources>
```

### 4.7 exeed Flavor 专属代码

文件路径：`week-a2-demo/app/src/exeed/java/com/example/weeka2demo/VehicleAdapterImpl.java`

```java
package com.example.weeka2demo;

import com.example.librarycore.IVehicleAdapter;

public class VehicleAdapterImpl implements IVehicleAdapter {
    @Override
    public String getCarModel() {
        return "Exeed LX";
    }

    @Override
    public String getNaviProvider() {
        return "高德地图";
    }

    @Override
    public boolean hasSunroof() {
        return false;
    }
}
```

文件路径：`week-a2-demo/app/src/exeed/res/values/colors.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="theme_color">#2196F3</color>
</resources>
```

文件路径：`week-a2-demo/app/src/exeed/res/values/strings.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="app_name">WeekA2-Exeed</string>
</resources>
```

### 4.8 AndroidManifest.xml

文件路径：`week-a2-demo/app/src/main/AndroidManifest.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <application
        android:allowBackup="true"
        android:label="@string/app_name"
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

## 5. 运行验证

### 5.1 构建命令

```bash
# 编译 chery debug 版本
./gradlew :app:assembleCheryDebug

# 编译 exeed debug 版本
./gradlew :app:assembleExeedDebug
```

### 5.2 验收 Checklist

- [ ] 项目能在 Android Studio 中正常 Gradle Sync。
- [ ] `cheryDebug` 和 `exeedDebug` 两个 Variant 都能编译成功。
- [ ] 安装 `cheryDebug` APK 后：
  - 应用名显示 "WeekA2-Chery"
  - 背景色为橙色（`#FF5722`）
  - 显示 "车型: Chery E0YFL"
  - 显示 "导航: 百度地图"
  - 显示 "支持天窗控制"
  - 显示 "使用 百度地图 导航到: 科大讯飞"
- [ ] 安装 `exeedDebug` APK 后：
  - 应用名显示 "WeekA2-Exeed"
  - 背景色为蓝色（`#2196F3`）
  - 显示 "车型: Exeed LX"
  - 显示 "导航: 高德地图"
  - 显示 "不支持天窗控制"
  - 显示 "使用 高德地图 导航到: 科大讯飞"
- [ ] `library-core` 和 `library-feature` 的 build.gradle 中无重复配置（使用了 Convention 插件）。

---

## 6. 常见错误

### 错误 1：Flavor 专属类与 main 中类名冲突

如果在 `main/java/.../VehicleAdapterImpl.java` 和 `chery/java/.../VehicleAdapterImpl.java` 同时存在，会报 `Duplicate class`。解决：只在 Flavor 目录中放置实现类，main 中只保留接口。

### 错误 2：library 模块未应用 Convention 插件

如果 `library-core/build.gradle` 中未应用 `weeka2.android.library`，会导致缺少 `compileSdk` 等配置，Gradle Sync 失败。

### 错误 3：app 模块依赖了 library-core 但未通过 library-feature 传递

如果 `library-feature` 对 `library-core` 使用 `implementation` 而不是 `api`，`app` 模块中无法直接使用 `IVehicleAdapter`。解决：library 的公共 API 中暴露的模块依赖应使用 `api`。

### 错误 4：BuildConfig 字段类型错误

`buildConfigField "String", "CAR_MODEL", "Chery E0YFL"` 会编译失败，因为生成的 Java 代码会缺少引号。正确写法：`"\"Chery E0YFL\""`。

### 错误 5：忘记 include build-logic

根目录 `settings.gradle` 中缺少 `includeBuild('build-logic')`，导致 Convention 插件找不到。

---

## 7. 今日作业

见 `exercises.md`。
