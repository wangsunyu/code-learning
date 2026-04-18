# Day 63：ProductFlavor 与 BuildType

## 学习目标

1. 理解 `ProductFlavor` 和 `BuildType` 的作用，能独立定义多个 Flavor。
2. 掌握 Flavor 差异化配置：不同的 `applicationId`、资源文件、源代码。
3. 能解释 Variant = Flavor × BuildType 的矩阵关系。

## 前置知识

- Day 13：单模块 build.gradle 基础配置（`buildTypes`、`defaultConfig`）。
- Day 62：多模块项目结构与模块间依赖。

---

## 1. 核心概念讲解

### 1.1 为什么需要 ProductFlavor

在实际项目中，同一套代码经常需要打出多个"版本"：

- 不同车型（Chery E0YFL、Chery TIGGO、Exeed 等）。
- 不同渠道（国内版、海外版）。
- 不同客户（Demo 版、量产版）。

如果为每个版本复制一份代码，维护成本极高。**ProductFlavor** 就是用来解决这个问题的：同一套代码，通过 Flavor 注入差异。

> aiuiassistant2.0 有 18 个 ProductFlavor，每个对应一款车型。通过 `sysAdapter/{flavor}` 模块注入车厂差异代码。

---

### 1.2 BuildType vs ProductFlavor

| 概念 | 用途 | 典型值 |
|------|------|--------|
| **BuildType** | 构建类型，控制编译行为 | `debug`、`release` |
| **ProductFlavor** | 产品风味，控制产品差异 | `chery`、`exeed`、`demo` |

**BuildType** 关注的是"怎么编译"：

- `debug`：开启调试、不混淆、签名用 debug.keystore。
- `release`：关闭调试、开启混淆、签名用正式证书。

**ProductFlavor** 关注的是"编译成什么"：

- 不同的 `applicationId`（包名）。
- 不同的资源文件（logo、颜色、文案）。
- 不同的源代码（车型适配逻辑）。

---

### 1.3 Variant 矩阵

Gradle 最终生成的构建目标 = **Flavor × BuildType**。

```gradle
android {
    buildTypes {
        debug { ... }
        release { ... }
    }
    flavorDimensions "brand"
    productFlavors {
        chery { ... }
        exeed { ... }
    }
}
```

这会生成 4 个 Variant：

| Variant | Flavor | BuildType |
|---------|--------|-----------|
| cheryDebug | chery | debug |
| cheryRelease | chery | release |
| exeedDebug | exeed | debug |
| exeedRelease | exeed | release |

Gradle Task 命名规则：`assemble{Flavor}{BuildType}`，例如：

```bash
./gradlew assembleCheryDebug
./gradlew assembleExeedRelease
```

---

### 1.4 Flavor 配置项

```gradle
productFlavors {
    chery {
        applicationId "com.iflytek.aiui.chery"
        versionCode 100
        versionName "1.0.0-chery"
        buildConfigField "String", "CAR_MODEL", "\"CheryE0YFL\""
        resValue "string", "app_name", "Chery语音助手"
    }
    exeed {
        applicationId "com.iflytek.aiui.exeed"
        versionCode 200
        versionName "1.0.0-exeed"
        buildConfigField "String", "CAR_MODEL", "\"ExeedLX\""
        resValue "string", "app_name", "Exeed语音助手"
    }
}
```

**关键配置说明**：

| 配置 | 作用 |
|------|------|
| `applicationId` | 该 Flavor 的包名，覆盖 `defaultConfig` 中的值 |
| `versionCode` / `versionName` | 该 Flavor 的版本号 |
| `buildConfigField` | 生成 `BuildConfig.java` 中的常量 |
| `resValue` | 动态生成资源值，等效于在 `res/values/` 中定义 |

生成的 `BuildConfig.java` 示例：

```java
public final class BuildConfig {
    public static final String CAR_MODEL = "CheryE0YFL";
    public static final String FLAVOR = "chery";
    public static final boolean DEBUG = true;
}
```

代码中可以直接使用：

```java
String model = BuildConfig.CAR_MODEL; // "CheryE0YFL" 或 "ExeedLX"
```

---

### 1.5 flavorDimensions — 多维度 Flavor

当差异需要多个维度组合时，使用 `flavorDimensions`：

```gradle
android {
    flavorDimensions "brand", "region"

    productFlavors {
        chery { dimension "brand" }
        exeed { dimension "brand" }
        china { dimension "region" }
        oversea { dimension "region" }
    }
}
```

这会生成 8 个 Variant（2 brand × 2 region × 2 buildType）：

- `cheryChinaDebug`
- `cheryChinaRelease`
- `cheryOverseaDebug`
- ...

> aiuiassistant2.0 实际使用单维度 Flavor（车型），但通过 `sysAdapter` 模块进一步拆分差异。

---

## 2. 与 Swift / JS 的对比

### 对比 1：多目标构建

| 维度 | Gradle Flavor | Swift Target | npm script + env |
|------|---------------|--------------|------------------|
| 定义位置 | `build.gradle` 的 `productFlavors` | `Package.swift` 的 `.target()` | `package.json` + `.env` 文件 |
| 差异化方式 | SourceSet、资源文件、BuildConfig | 条件编译 (`#if`)、不同 Target | 运行时判断 `process.env` |
| 构建命令 | `./gradlew assembleCheryDebug` | `swift build --target X` | `npm run build:xxx` |
| 产物隔离 | 每个 Variant 独立 APK/AAR | 独立二进制 | 通常共享产物，靠运行时区分 |

**差异解释**：

- Gradle 的 Flavor 是在编译期就完成代码和资源的隔离，生成完全独立的 APK。Swift 的条件编译也是编译期，但通常在一个 Target 内通过 `#if` 区分。前端项目更多依赖运行时环境变量（`process.env.NODE_ENV`），构建产物通常是同一套。

### 对比 2：BuildConfig / 编译期常量

| 维度 | Gradle `buildConfigField` | Swift `BuildConfig` | JS 编译期常量 |
|------|---------------------------|---------------------|---------------|
| 定义方式 | `buildConfigField "String", "KEY", "\"value\""` | `SWIFT_ACTIVE_COMPILATION_CONDITIONS` | `DefinePlugin` (webpack) / `vite.define` |
| 代码中使用 | `BuildConfig.KEY` | `#if FLAG` | `process.env.KEY`（部分可编译期替换） |
| 类型安全 | 生成 Java 常量，类型安全 | 编译条件，类型安全 | 通常是字符串，需自行转换 |

**差异解释**：

- Gradle 会生成一个 `BuildConfig.java` 类，里面包含所有 Flavor 定义的常量，这是 Android 特有的机制。Swift 使用编译条件（`#if DEBUG`）更灵活，但无法像 BuildConfig 那样在运行时读取字符串值。JS 的编译期常量通常通过打包工具替换，运行时仍可被篡改。

---

## 3. 完整代码示例

### 项目结构

```
flavor-demo/
├── settings.gradle
├── build.gradle
├── app/
│   ├── build.gradle
│   └── src/
│       ├── main/
│       │   ├── java/com/example/flavordemo/MainActivity.java
│       │   ├── res/values/strings.xml
│       │   └── AndroidManifest.xml
│       ├── chery/
│       │   ├── java/com/example/flavordemo/CarConfig.java
│       │   └── res/values/colors.xml
│       └── exeed/
│           ├── java/com/example/flavordemo/CarConfig.java
│           └── res/values/colors.xml
```

### 3.1 settings.gradle

文件路径：`flavor-demo/settings.gradle`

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
rootProject.name = "flavor-demo"
include ':app'
```

### 3.2 项目级 build.gradle

文件路径：`flavor-demo/build.gradle`

```gradle
plugins {
    id 'com.android.application' version '8.2.0' apply false
}
```

### 3.3 app/build.gradle

文件路径：`flavor-demo/app/build.gradle`

```gradle
plugins {
    id 'com.android.application'
}

android {
    namespace 'com.example.flavordemo'
    compileSdk 34

    defaultConfig {
        applicationId "com.example.flavordemo"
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

    flavorDimensions "brand"
    productFlavors {
        chery {
            applicationId "com.example.flavordemo.chery"
            versionCode 101
            versionName "1.0.1-chery"
            buildConfigField "String", "CAR_MODEL", "\"CheryE0YFL\""
            buildConfigField "boolean", "HAS_SUNROOF", "true"
        }
        exeed {
            applicationId "com.example.flavordemo.exeed"
            versionCode 201
            versionName "1.0.1-exeed"
            buildConfigField "String", "CAR_MODEL", "\"ExeedLX\""
            buildConfigField "boolean", "HAS_SUNROOF", "false"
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

文件路径：`flavor-demo/app/src/main/java/com/example/flavordemo/MainActivity.java`

```java
package com.example.flavordemo;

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

        TextView tvModel = new TextView(this);
        tvModel.setTextSize(24);
        tvModel.setText("车型: " + BuildConfig.CAR_MODEL);

        TextView tvFlavor = new TextView(this);
        tvFlavor.setTextSize(20);
        tvFlavor.setText("Flavor: " + BuildConfig.FLAVOR);

        TextView tvConfig = new TextView(this);
        tvConfig.setTextSize(20);
        tvConfig.setText("天窗: " + CarConfig.hasSunroof());

        layout.addView(tvModel);
        layout.addView(tvFlavor);
        layout.addView(tvConfig);
        setContentView(layout);
    }
}
```

### 3.5 chery Flavor 专属代码

文件路径：`flavor-demo/app/src/chery/java/com/example/flavordemo/CarConfig.java`

```java
package com.example.flavordemo;

public class CarConfig {
    public static boolean hasSunroof() {
        return true;
    }
}
```

文件路径：`flavor-demo/app/src/chery/res/values/colors.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="brand_primary">#FF5722</color>
</resources>
```

### 3.6 exeed Flavor 专属代码

文件路径：`flavor-demo/app/src/exeed/java/com/example/flavordemo/CarConfig.java`

```java
package com.example.flavordemo;

public class CarConfig {
    public static boolean hasSunroof() {
        return false;
    }
}
```

文件路径：`flavor-demo/app/src/exeed/res/values/colors.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="brand_primary">#2196F3</color>
</resources>
```

### 3.7 main 公共资源

文件路径：`flavor-demo/app/src/main/res/values/strings.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="app_name">FlavorDemo</string>
</resources>
```

文件路径：`flavor-demo/app/src/main/AndroidManifest.xml`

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

### 3.8 运行方式

```bash
# 编译 chery debug 版本
./gradlew assembleCheryDebug

# 编译 exeed release 版本
./gradlew assembleExeedRelease
```

在 Android Studio 的 Build Variants 窗口中切换 `cheryDebug` / `exeedDebug`，点击运行，观察：

- `BuildConfig.CAR_MODEL` 的值不同。
- `CarConfig.hasSunroof()` 的返回值不同。
- `colors.xml` 中的 `brand_primary` 颜色不同（可用 Log 输出验证）。

---

## 4. 常见错误

### 错误 1：忘记声明 flavorDimensions

如果没有写 `flavorDimensions "brand"`，Gradle 会报错：

```
Error: All flavors must now belong to a named flavor dimension.
```

解决：所有 `productFlavors` 都必须指定 `dimension`，且 `flavorDimensions` 必须先声明。

### 错误 2：Flavor 和 main 的 Java 类冲突

如果 `main/java/.../CarConfig.java` 和 `chery/java/.../CarConfig.java` 同时存在，且包名和类名完全相同，Gradle 会报错：

```
Duplicate class found in the file ...
```

解决：Flavor 专属类不应放在 `main` 中，只放在对应 Flavor 的 SourceSet 中。

### 错误 3：buildConfigField 类型写错

```gradle
buildConfigField "String", "CAR_MODEL", "CheryE0YFL"   // 错误！缺少引号
```

正确写法：

```gradle
buildConfigField "String", "CAR_MODEL", "\"CheryE0YFL\""
```

因为 Gradle 会把第三个参数直接写入 Java 代码，所以字符串值必须带转义引号。

---

## 5. 今日作业

见 `exercises.md`。
