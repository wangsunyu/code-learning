# Day 62：Gradle 多模块项目结构

## 学习目标

1. 理解 `settings.gradle` 如何注册模块，能独立配置多模块项目。
2. 掌握 `api` 与 `implementation` 的区别，能正确选择依赖传递方式。
3. 能搭建一个包含 app + library 的多模块 Android 项目并编译运行。

## 前置知识

- Day 13：Gradle 与 Android 项目结构入门（单模块 build.gradle 基础配置）。
- 已理解 `compileSdk`、`minSdk`、`dependencies` 等基本概念。

---

## 1. 核心概念讲解

### 1.1 为什么需要多模块

当项目代码量增大时，单模块会带来以下问题：

- **编译慢**：修改一行代码，Gradle 要重新编译整个项目。
- **耦合高**：所有代码混在一起，容易形成"大泥球"。
- **复用难**：公共代码无法被其他项目引用。
- **团队冲突**：多人同时修改同一模块，Git 冲突频繁。

**多模块的优势**：

- 修改一个模块，Gradle 只重新编译该模块及依赖它的模块。
- 公共逻辑下沉到 library 模块，业务层只依赖接口。
- 不同团队负责不同模块，边界清晰。

> aiuiassistant2.0 有 100+ 个 Gradle 模块，按功能分层：`app`、`speechbusiness`、`lib_tts`、`lib_asr`、`sysAdapter/xxx` 等。

---

### 1.2 settings.gradle — 模块注册表

`settings.gradle`（或 `settings.gradle.kts`）是多模块项目的"目录"，告诉 Gradle 这个项目包含哪些模块。

**最小示例**：

```gradle
// settings.gradle
rootProject.name = "MyMultiModuleApp"
include ':app'
include ':library-core'
```

**带路径的模块注册**（模块不在项目根目录时）：

```gradle
// 模块位于 sysAdapter/chery 目录下
include ':sysAdapter:chery'
project(':sysAdapter:chery').projectDir = file('sysAdapter/chery')
```

> 在 aiuiassistant2.0 中，大量模块通过脚本动态 include：
> ```gradle
> file("sysAdapter").listFiles().each { dir ->
>     include ":sysAdapter:${dir.name}"
> }
> ```

---

### 1.3 模块间依赖 — api vs implementation

在模块的 `build.gradle` 中声明对其他模块的依赖：

```gradle
dependencies {
    implementation project(':library-core')
    api project(':library-feature')
}
```

| 关键字 | 含义 | 依赖是否传递 |
|--------|------|------------|
| `implementation` | 当前模块使用，不暴露给上层 | 不传递 |
| `api` | 当前模块使用，并暴露给上层 | 传递 |

**举例说明**：

```
app 依赖 library-core (implementation)
library-core 依赖 okhttp (implementation)
```

结果：app **无法**直接使用 okhttp 的类。

```
app 依赖 library-core (implementation)
library-core 依赖 okhttp (api)
```

结果：app **可以**直接使用 okhttp 的类（因为依赖传递了）。

**最佳实践**：

- 优先使用 `implementation`，减少依赖暴露面。
- 只有 library 的公共 API 中使用了某个第三方库时，才用 `api`。
- 这类似于 Swift 的 `internal` vs `public`：implementation = internal（模块私有），api = public（对外暴露）。

---

### 1.4 模块类型

| 类型 | 插件 | 用途 |
|------|------|------|
| Application | `com.android.application` | 可打包成 APK |
| Library | `com.android.library` | 被其他模块依赖，打包成 AAR |
| Java Library | `java-library` | 纯 Java/Kotlin 代码，打包成 JAR |

---

## 2. 与 Swift / JS 的对比

### 对比 1：模块声明方式

| 维度 | Gradle (Android) | Swift Package Manager | npm / JS |
|------|------------------|----------------------|----------|
| 模块注册文件 | `settings.gradle` / `settings.gradle.kts` | `Package.swift` | `package.json` + 目录结构 |
| 声明方式 | `include ':module-name'` | `.target(name:)` | 每个目录一个 `package.json` |
| 路径自定义 | `project(':x').projectDir = file('path')` | `path:` 参数 | 文件系统路径或 `file:` 协议 |
| 动态注册 | Groovy/Kotlin 脚本循环 include | Swift 代码逻辑 | Node.js 脚本 |

**差异解释**：

- Gradle 使用专门的 `settings.gradle` 文件来声明项目结构，这与 SwiftPM 把模块定义放在 `Package.swift` 中类似，但 Gradle 的脚本能力更强（可以用循环动态 include）。
- npm 没有中心化的"模块注册表"文件，而是通过目录结构和 `package.json` 自动发现 workspace 中的包。

### 对比 2：依赖传递控制

| 维度 | Gradle | SwiftPM | npm |
|------|--------|---------|-----|
| 不传递依赖 | `implementation` | `target.dependency` 默认不传递 | `dependencies` 默认不传递（peer 除外） |
| 传递依赖 | `api` | 无直接等价（通过产品包暴露） | `peerDependencies` 可传递约束 |
| 依赖类型 | 编译期 + 运行期 | 编译期 + 运行期 | 运行期为主 |

**差异解释**：

- Gradle 的 `api` vs `implementation` 是 Android 大型项目的关键优化手段，用来控制依赖暴露面。SwiftPM 没有直接等价概念，通常通过模块化边界自然隔离。npm 的依赖默认不向上传递，但 `peerDependencies` 会要求上层安装特定版本。

---

## 3. 完整代码示例

### 项目结构

```
multi-module-demo/
├── settings.gradle
├── build.gradle
├── app/
│   └── build.gradle
├── library-core/
│   └── build.gradle
│   └── src/main/java/com/example/librarycore/
│       └── StringUtils.java
└── library-feature/
    └── build.gradle
    └── src/main/java/com/example/libraryfeature/
        └── FeatureApi.java
```

### 3.1 settings.gradle

文件路径：`multi-module-demo/settings.gradle`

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
rootProject.name = "multi-module-demo"
include ':app'
include ':library-core'
include ':library-feature'
```

### 3.2 项目级 build.gradle

文件路径：`multi-module-demo/build.gradle`

```gradle
plugins {
    id 'com.android.application' version '8.2.0' apply false
    id 'com.android.library' version '8.2.0' apply false
}
```

### 3.3 library-core 模块

文件路径：`multi-module-demo/library-core/build.gradle`

```gradle
plugins {
    id 'com.android.library'
}

android {
    namespace 'com.example.librarycore'
    compileSdk 34

    defaultConfig {
        minSdk 24
        targetSdk 34
    }

    compileOptions {
        sourceCompatibility JavaVersion.VERSION_17
        targetCompatibility JavaVersion.VERSION_17
    }
}
```

文件路径：`multi-module-demo/library-core/src/main/java/com/example/librarycore/StringUtils.java`

```java
package com.example.librarycore;

public class StringUtils {
    public static String reverse(String input) {
        if (input == null) return "";
        return new StringBuilder(input).reverse().toString();
    }
}
```

### 3.4 library-feature 模块

文件路径：`multi-module-demo/library-feature/build.gradle`

```gradle
plugins {
    id 'com.android.library'
}

android {
    namespace 'com.example.libraryfeature'
    compileSdk 34

    defaultConfig {
        minSdk 24
        targetSdk 34
    }

    compileOptions {
        sourceCompatibility JavaVersion.VERSION_17
        targetCompatibility JavaVersion.VERSION_17
    }
}

dependencies {
    // feature 模块依赖 core 模块，使用 api 让上层也能访问 StringUtils
    api project(':library-core')
}
```

文件路径：`multi-module-demo/library-feature/src/main/java/com/example/libraryfeature/FeatureApi.java`

```java
package com.example.libraryfeature;

import com.example.librarycore.StringUtils;

public class FeatureApi {
    public static String processText(String input) {
        return "Processed: " + StringUtils.reverse(input);
    }
}
```

### 3.5 app 模块

文件路径：`multi-module-demo/app/build.gradle`

```gradle
plugins {
    id 'com.android.application'
}

android {
    namespace 'com.example.multimodule'
    compileSdk 34

    defaultConfig {
        applicationId "com.example.multimodule"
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
    implementation project(':library-feature')
    // 由于 library-feature 用 api 依赖了 library-core，
    // app 中可以直接使用 StringUtils，但建议显式声明：
    // implementation project(':library-core')
}
```

文件路径：`multi-module-demo/app/src/main/java/com/example/multimodule/MainActivity.java`

```java
package com.example.multimodule;

import android.os.Bundle;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.example.libraryfeature.FeatureApi;
import com.example.librarycore.StringUtils;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        TextView tv = new TextView(this);
        tv.setText(FeatureApi.processText("hello") + "\n" + StringUtils.reverse("world"));
        tv.setTextSize(24);
        setContentView(tv);
    }
}
```

文件路径：`multi-module-demo/app/src/main/AndroidManifest.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <application
        android:allowBackup="true"
        android:label="MultiModuleDemo"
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

### 3.6 运行方式

1. 用 Android Studio 打开 `multi-module-demo` 文件夹。
2. 等待 Gradle Sync 完成。
3. 选择 `app` 模块，点击运行。
4. 预期看到：`Processed: olleh` 和 `dlrow`。

---

## 4. 常见错误

### 错误 1：Circular dependency（循环依赖）

```
app -> library-core
library-core -> app   // 错误！library 不能依赖 app
```

Gradle 会报错：`Circular dependency between the following tasks`。解决方式：把公共代码下沉到更底层的 library 模块。

### 错误 2：忘记在 settings.gradle 中 include 模块

如果在 `app/build.gradle` 中写了 `implementation project(':library-core')`，但 `settings.gradle` 里没有 `include ':library-core'`，Gradle Sync 会失败：

```
Project with path ':library-core' could not be found in project ':app'.
```

### 错误 3：混淆 api 与 implementation

在 library 模块中把依赖声明为 `implementation`，但上层模块需要直接使用该依赖的类。此时会编译报错：

```
error: package com.squareup.okhttp3 does not exist
```

解决：如果 library 的公共 API 中暴露了这个库的类型，改为 `api`；否则上层模块应自己声明依赖。

---

## 5. 今日作业

见 `exercises.md`。
