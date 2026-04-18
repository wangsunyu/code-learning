# Day 64：SourceSet 与资源合并

## 学习目标

1. 理解 SourceSet 的概念，能解释 `main`、`{flavor}`、`{buildType}` 的目录结构。
2. 掌握资源合并优先级：BuildType > Flavor > main。
3. 能在实际项目中正确放置 Flavor 专属代码，避免 Duplicate class 错误。

## 前置知识

- Day 13：Android 项目目录结构（`src/main/java`、`src/main/res`）。
- Day 63：ProductFlavor 与 BuildType 的定义和配置。

---

## 1. 核心概念讲解

### 1.1 什么是 SourceSet

SourceSet 是 Gradle 中一组源代码和资源的集合。在 Android 项目中，默认的 SourceSet 是 `main`，对应 `src/main/java` 和 `src/main/res`。

当你定义了 Flavor 和 BuildType 后，Gradle 会自动创建额外的 SourceSet：

```
src/
├── main/              # 默认 SourceSet，所有 Variant 共享
├── chery/             # chery Flavor 的 SourceSet
├── exeed/             # exeed Flavor 的 SourceSet
├── debug/             # debug BuildType 的 SourceSet
├── release/           # release BuildType 的 SourceSet
├── cheryDebug/        # chery + debug 的组合 SourceSet（优先级最高）
└── cheryRelease/      # chery + release 的组合 SourceSet
```

> aiuiassistant2.0 中，每个车型的适配代码放在 `sysAdapter/{flavor}/src/main/java/` 中，这就是独立的 library 模块 + SourceSet 的组合用法。

---

### 1.2 资源合并优先级

当多个 SourceSet 中存在同名资源时，Gradle 按照以下优先级合并（高优先级覆盖低优先级）：

```
BuildType > Flavor > main
```

具体顺序（从高到低）：

1. `src/{buildType}`（例如 `src/debug/res/values/strings.xml`）
2. `src/{flavor}{BuildType}`（例如 `src/cheryDebug/res/values/strings.xml`）
3. `src/{flavor}`（例如 `src/chery/res/values/strings.xml`）
4. `src/main`（例如 `src/main/res/values/strings.xml`）

**举例**：

如果 `src/main/res/values/strings.xml` 定义了 `app_name = "Demo"`，而 `src/chery/res/values/strings.xml` 定义了 `app_name = "Chery Demo"`，那么编译 `cheryDebug` 时，最终使用的 `app_name` 是 `"Chery Demo"`。

---

### 1.3 Java 代码的合并规则

Java 代码的合并与资源不同：**同名同包的类只能存在一个**。

```
src/main/java/com/example/demo/CarConfig.java      ← 公共接口或基类
src/chery/java/com/example/demo/CarConfig.java     ← chery 专属实现
```

如果 `main` 和 `chery` 中同时存在 `com.example.demo.CarConfig`，Gradle 会报错：

```
Duplicate class found in the file ...
```

**正确做法**：

- 公共接口/基类放在 `main` 中。
- Flavor 专属实现放在 `src/{flavor}/java/` 中，且**不在 main 中放置同名类**。
- 或者使用 `main` 中放默认实现，Flavor 中放覆盖实现（但类名必须不同，或通过工厂模式切换）。

---

### 1.4 自定义 SourceSet

除了 Gradle 自动创建的 SourceSet，你也可以手动定义：

```gradle
android {
    sourceSets {
        main {
            java.srcDirs = ['src/main/java', 'src/main/kotlin']
            res.srcDirs = ['src/main/res', 'src/main/resources']
        }
        chery {
            java.srcDirs = ['src/chery/java']
            res.srcDirs = ['src/chery/res']
        }
    }
}
```

通常不需要手动配置，遵循约定目录结构即可。

---

### 1.5 多模块项目中的 SourceSet

在多模块项目中，每个模块有自己的 SourceSet。app 模块的 Flavor 不会直接影响 library 模块的 SourceSet，除非通过 `matchingFallbacks` 配置：

```gradle
// library 模块的 build.gradle
android {
    defaultConfig {
        // 当 app 模块的 Flavor 无法匹配 library 的 Flavor 时，使用以下 fallback
        matchingFallbacks = ['debug', 'release']
    }
}
```

> aiuiassistant2.0 的 `sysAdapter/chery` 等模块就是独立的 library 模块，app 模块通过 `implementation project(':sysAdapter:chery')` 依赖特定 Flavor 的适配模块。

---

## 2. 与 Swift / JS 的对比

### 对比 1：代码/资源覆盖机制

| 维度 | Gradle SourceSet | Swift Target + `#if` | JS 条件导入 / 环境变量 |
|------|------------------|----------------------|------------------------|
| 覆盖层级 | BuildType > Flavor > main | 编译条件覆盖（`#if DEBUG`） | 运行时判断 `process.env` |
| 同名资源 | 高优先级自动覆盖低优先级 | 同一文件内条件编译 | 打包工具（webpack/vite）按配置选择文件 |
| 同名类 | 不允许，会报 Duplicate class | 同一 Target 内不允许同名类 | 模块系统不允许同名导出 |
| 目录约定 | `src/{sourceSet}/java/` | 无特定目录约定 | `src/env.{ENV}.js` 等约定 |

**差异解释**：

- Gradle 的 SourceSet 是文件系统级别的隔离，编译时按优先级合并。Swift 的条件编译是在同一个文件内通过 `#if` 切代码块，没有文件级别的 SourceSet 概念。JS 项目通常通过打包工具的配置（如 webpack 的 `resolve.alias`）在构建时选择不同文件，但运行时无法切换。

### 对比 2：多环境配置管理

| 维度 | Gradle `buildConfigField` + SourceSet | Swift `.xcconfig` + Scheme | JS `.env` 文件 |
|------|---------------------------------------|----------------------------|----------------|
| 配置位置 | `build.gradle` + `res/values/` | Xcode 项目设置 / 配置文件 | 项目根目录 `.env.*` |
| 编译期可用 | 是（BuildConfig） | 是（预处理器宏） | 部分可用（需打包工具替换） |
| 运行时可用 | 是 | 是（通过 Info.plist） | 是（process.env） |
| 多环境切换 | Build Variant 窗口 / 命令行 | Scheme 选择 | 启动命令指定 |

**差异解释**：

- Android 的 BuildConfig + SourceSet 是编译期和运行时都可用的强类型常量。Swift 的 `.xcconfig` 更偏向编译期宏定义。JS 的 `.env` 文件是运行时环境变量，但敏感信息可能泄露到前端代码中。

---

## 3. 完整代码示例

### 项目结构

```
sourceset-demo/
├── settings.gradle
├── build.gradle
└── app/
    ├── build.gradle
    └── src/
        ├── main/
        │   ├── java/com/example/sourcesetdemo/
        │   │   ├── MainActivity.java
        │   │   └── VehicleConfig.java
        │   ├── res/values/
        │   │   ├── strings.xml
        │   │   └── colors.xml
        │   └── AndroidManifest.xml
        ├── chery/
        │   ├── java/com/example/sourcesetdemo/
        │   │   └── CarConfig.java
        │   └── res/values/
        │       └── colors.xml
        ├── exeed/
        │   ├── java/com/example/sourcesetdemo/
        │   │   └── CarConfig.java
        │   └── res/values/
        │       └── colors.xml
        └── debug/
            └── res/values/
                └── strings.xml
```

### 3.1 settings.gradle

文件路径：`sourceset-demo/settings.gradle`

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
rootProject.name = "sourceset-demo"
include ':app'
```

### 3.2 项目级 build.gradle

文件路径：`sourceset-demo/build.gradle`

```gradle
plugins {
    id 'com.android.application' version '8.2.0' apply false
}
```

### 3.3 app/build.gradle

文件路径：`sourceset-demo/app/build.gradle`

```gradle
plugins {
    id 'com.android.application'
}

android {
    namespace 'com.example.sourcesetdemo'
    compileSdk 34

    defaultConfig {
        applicationId "com.example.sourcesetdemo"
        minSdk 24
        targetSdk 34
        versionCode 1
        versionName "1.0"
    }

    buildTypes {
        debug {
            buildConfigField "String", "BUILD_TYPE_NAME", "\"debug\""
        }
        release {
            buildConfigField "String", "BUILD_TYPE_NAME", "\"release\""
            minifyEnabled false
            proguardFiles getDefaultProguardFile('proguard-android-optimize.txt'), 'proguard-rules.pro'
        }
    }

    flavorDimensions "brand"
    productFlavors {
        chery {
            dimension "brand"
            buildConfigField "String", "BRAND_NAME", "\"Chery\""
        }
        exeed {
            dimension "brand"
            buildConfigField "String", "BRAND_NAME", "\"Exeed\""
        }
    }

    compileOptions {
        sourceCompatibility JavaVersion.VERSION_17
        targetCompatibility JavaVersion.VERSION_17
    }
}

dependencies {
    implementation 'androidx.appcompat:appcompat:1.6.1'
}
```

### 3.4 main 源代码

文件路径：`sourceset-demo/app/src/main/java/com/example/sourcesetdemo/VehicleConfig.java`

```java
package com.example.sourcesetdemo;

public interface VehicleConfig {
    String getBrand();
    boolean hasSunroof();
}
```

文件路径：`sourceset-demo/app/src/main/java/com/example/sourcesetdemo/MainActivity.java`

```java
package com.example.sourcesetdemo;

import android.graphics.Color;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(40, 40, 40, 40);

        // 读取 BuildType 和 Flavor 信息
        TextView tvBuildType = new TextView(this);
        tvBuildType.setTextSize(20);
        tvBuildType.setText("BuildType: " + BuildConfig.BUILD_TYPE_NAME);

        TextView tvFlavor = new TextView(this);
        tvFlavor.setTextSize(20);
        tvFlavor.setText("Flavor: " + BuildConfig.BRAND_NAME);

        // 使用 Flavor 专属实现
        VehicleConfig config = new CarConfig();
        TextView tvBrand = new TextView(this);
        tvBrand.setTextSize(20);
        tvBrand.setText("Brand: " + config.getBrand());

        TextView tvSunroof = new TextView(this);
        tvSunroof.setTextSize(20);
        tvSunroof.setText("Sunroof: " + config.hasSunroof());

        // 演示资源合并优先级：debug > flavor > main
        TextView tvAppName = new TextView(this);
        tvAppName.setTextSize(20);
        tvAppName.setText(R.string.app_name);

        // 颜色资源：flavor 覆盖 main
        int themeColor = getResources().getColor(R.color.theme_color);
        layout.setBackgroundColor(themeColor);

        layout.addView(tvBuildType);
        layout.addView(tvFlavor);
        layout.addView(tvBrand);
        layout.addView(tvSunroof);
        layout.addView(tvAppName);
        setContentView(layout);
    }
}
```

文件路径：`sourceset-demo/app/src/main/res/values/strings.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="app_name">SourceSetDemo</string>
</resources>
```

文件路径：`sourceset-demo/app/src/main/res/values/colors.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="theme_color">#9E9E9E</color>
</resources>
```

### 3.5 chery Flavor 专属代码

文件路径：`sourceset-demo/app/src/chery/java/com/example/sourcesetdemo/CarConfig.java`

```java
package com.example.sourcesetdemo;

public class CarConfig implements VehicleConfig {
    @Override
    public String getBrand() {
        return "Chery";
    }

    @Override
    public boolean hasSunroof() {
        return true;
    }
}
```

文件路径：`sourceset-demo/app/src/chery/res/values/colors.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="theme_color">#FF5722</color>
</resources>
```

### 3.6 exeed Flavor 专属代码

文件路径：`sourceset-demo/app/src/exeed/java/com/example/sourcesetdemo/CarConfig.java`

```java
package com.example.sourcesetdemo;

public class CarConfig implements VehicleConfig {
    @Override
    public String getBrand() {
        return "Exeed";
    }

    @Override
    public boolean hasSunroof() {
        return false;
    }
}
```

文件路径：`sourceset-demo/app/src/exeed/res/values/colors.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="theme_color">#2196F3</color>
</resources>
```

### 3.7 debug BuildType 专属资源

文件路径：`sourceset-demo/app/src/debug/res/values/strings.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="app_name">SourceSetDemo-DEBUG</string>
</resources>
```

### 3.8 AndroidManifest.xml

文件路径：`sourceset-demo/app/src/main/AndroidManifest.xml`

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

### 3.9 运行验证

1. 切换 Build Variant 为 `cheryDebug`：
   - 背景色为橙色（`#FF5722`，来自 `src/chery/res/values/colors.xml`）。
   - App 名显示 `SourceSetDemo-DEBUG`（来自 `src/debug/res/values/strings.xml`，覆盖 main）。
   - `CarConfig.getBrand()` 返回 `"Chery"`，`hasSunroof()` 返回 `true`。

2. 切换 Build Variant 为 `exeedRelease`：
   - 背景色为蓝色（`#2196F3`，来自 `src/exeed/res/values/colors.xml`）。
   - App 名显示 `SourceSetDemo`（main 中的值，因为 release 没有覆盖）。
   - `CarConfig.getBrand()` 返回 `"Exeed"`，`hasSunroof()` 返回 `false`。

---

## 4. 常见错误

### 错误 1：main 和 Flavor 中同时存在同名类

```
src/main/java/.../CarConfig.java
src/chery/java/.../CarConfig.java
```

Gradle 报错 `Duplicate class`。解决：把公共部分提取为接口放在 main 中，Flavor 中只放实现类；或者确保 main 中不存在该类的默认实现。

### 错误 2：资源合并结果不符合预期

修改了 `src/chery/res/values/strings.xml`，但运行后仍然显示 main 中的值。

排查步骤：

1. 确认 Build Variant 确实选的是 chery。
2. 确认资源 ID 没有拼写错误。
3. 执行 Build → Clean Project，再重新编译。

### 错误 3：library 模块的 Flavor 与 app 模块不匹配

app 模块有 `chery` 和 `exeed` 两个 Flavor，但 library 模块没有定义对应的 Flavor。Gradle 会报错：

```
Unable to find a matching variant of project ':library'
```

解决：在 library 模块的 `defaultConfig` 中添加 `matchingFallbacks`，或者为 library 也定义相同的 Flavor。

---

## 5. 今日作业

见 `exercises.md`。
