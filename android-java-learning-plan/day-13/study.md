# Day 13：Gradle 与 Android 项目结构入门

## 学习目标

1. 了解 Android 项目的基本目录结构。
2. 理解 `build.gradle` 中常见配置的含义。
3. 能独立创建第一个 Android 项目并跑通。

## 前置知识

- Day 01 ~ Day 12 的全部内容。
- 已安装 Android Studio 和 JDK 17。

---

## 1. Android 项目目录结构

一个典型的 Android 项目结构如下：

```
MyApp/
├── app/                          # 应用模块
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/             # Java 源代码
│   │   │   ├── res/              # 资源文件
│   │   │   │   ├── layout/       # 布局 XML
│   │   │   │   ├── drawable/     # 图片资源
│   │   │   │   ├── values/       # 颜色、字符串、尺寸
│   │   │   │   └── mipmap/       # 应用图标
│   │   │   └── AndroidManifest.xml  # 应用配置
│   │   └── test/                 # 单元测试
│   └── build.gradle              # 模块级构建配置
├── build.gradle                  # 项目级构建配置
├── settings.gradle               # 项目设置
├── gradle.properties             # Gradle 属性
└── gradle/
    └── wrapper/                  # Gradle Wrapper
```

---

## 2. build.gradle 解析

### 2.1 项目级 build.gradle

```gradle
// Top-level build file
plugins {
    id 'com.android.application' version '8.1.0' apply false
    id 'com.android.library' version '8.1.0' apply false
}
```

### 2.2 模块级 build.gradle（重点）

```gradle
plugins {
    id 'com.android.application'
}

android {
    namespace 'com.example.myapp'
    compileSdk 34

    defaultConfig {
        applicationId "com.example.myapp"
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
    implementation 'androidx.appcompat:appcompat:1.6.1'
    implementation 'com.google.android.material:material:1.9.0'
    implementation 'androidx.constraintlayout:constraintlayout:2.1.4'
}
```

### 关键配置说明

| 配置 | 含义 |
|------|------|
| `compileSdk` | 编译时使用的 SDK 版本 |
| `minSdk` | 支持的最低 Android 版本 |
| `targetSdk` | 目标 Android 版本 |
| `applicationId` | 应用唯一标识（包名） |
| `versionCode` | 内部版本号（整数） |
| `versionName` | 对外显示的版本号 |
| `implementation` | 添加依赖库 |

---

## 3. AndroidManifest.xml

每个 Android 应用必须有的配置文件：

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <application
        android:allowBackup="true"
        android:icon="@mipmap/ic_launcher"
        android:label="@string/app_name"
        android:theme="@style/Theme.MyApp">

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

- `<activity>` 声明 Activity。
- `intent-filter` 中的 `MAIN` + `LAUNCHER` 表示这是应用的入口。

---

## 4. 创建第一个 Android 项目

### 步骤

1. 打开 Android Studio → New Project → Empty Views Activity。
2. 填写 Name、Package name、Save location。
3. Language 选择 **Java**。
4. Minimum SDK 选择 **API 24**。
5. 点击 Finish，等待 Gradle Sync 完成。
6. 点击运行按钮（▶），选择模拟器或真机。

### 项目跑通后的文件

- `MainActivity.java`：主 Activity，包含 `onCreate()` 方法。
- `activity_main.xml`：主界面布局，定义 UI 结构。
- `res/values/strings.xml`：字符串资源。
- `res/values/colors.xml`：颜色资源。

---

## 5. 完整示例：自定义 Application 类

在 Android 中，可以自定义 `Application` 类来做全局初始化。

文件路径：`examples/MyApplication.java`

```java
package com.example.myapp;

import android.app.Application;

public class MyApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        // 全局初始化，如日志配置、第三方 SDK 初始化等
        System.out.println("Application created!");
    }
}
```

在 `AndroidManifest.xml` 中注册：

```xml
<application
    android:name=".MyApplication"
    ... >
</application>
```

---

## 6. 常见坑点

1. **Gradle Sync 失败**：检查网络、代理设置、Gradle 版本兼容性。
2. **`minSdk` 设得太低**：某些 API 在低版本不存在，运行时报错。
3. **忘记在 Manifest 中注册 Activity**：启动时会报错 `ActivityNotFoundException`。
4. **混淆了项目级和模块级 build.gradle**：依赖应写在模块级。
5. **中文路径导致编译失败**：项目路径不要包含中文或特殊字符。

---

## 7. 今日作业

见 `exercises.md`。
