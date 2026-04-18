# Day 63 习题讲解与评分标准

## 评分维度（练习 1：双 Flavor 天气 App）

| 维度 | 权重 | 说明 |
|------|------|------|
| Flavor 配置 | 30% | 正确声明 flavorDimensions、productFlavors、applicationId、buildConfigField |
| 资源隔离 | 25% | 两个 Flavor 有独立的 colors.xml，且 main 中无冲突资源 |
| 代码实现 | 25% | MainActivity 正确读取 BuildConfig 并显示 |
| 编译运行 | 20% | 两个 Variant 都能编译运行，包名和颜色正确 |

---

## 参考答案

### app/build.gradle

```gradle
plugins {
    id 'com.android.application'
}

android {
    namespace 'com.example.weather'
    compileSdk 34

    defaultConfig {
        applicationId "com.example.weather"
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

    flavorDimensions "city"
    productFlavors {
        beijing {
            dimension "city"
            applicationId "com.example.weather.beijing"
            buildConfigField "String", "CITY_CODE", "\"110000\""
            buildConfigField "String", "CITY_NAME", "\"Beijing\""
        }
        shanghai {
            dimension "city"
            applicationId "com.example.weather.shanghai"
            buildConfigField "String", "CITY_CODE", "\"310000\""
            buildConfigField "String", "CITY_NAME", "\"Shanghai\""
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

### src/beijing/res/values/colors.xml

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="city_theme_color">#E53935</color>
</resources>
```

### src/shanghai/res/values/colors.xml

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="city_theme_color">#1E88E5</color>
</resources>
```

### src/main/java/com/example/weather/MainActivity.java

```java
package com.example.weather;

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

        int themeColor = getResources().getColor(R.color.city_theme_color);
        layout.setBackgroundColor(themeColor);

        TextView tvName = new TextView(this);
        tvName.setTextSize(24);
        tvName.setText("城市: " + BuildConfig.CITY_NAME);
        tvName.setTextColor(Color.WHITE);

        TextView tvCode = new TextView(this);
        tvCode.setTextSize(20);
        tvCode.setText("编码: " + BuildConfig.CITY_CODE);
        tvCode.setTextColor(Color.WHITE);

        TextView tvFlavor = new TextView(this);
        tvFlavor.setTextSize(20);
        tvFlavor.setText("Flavor: " + BuildConfig.FLAVOR);
        tvFlavor.setTextColor(Color.WHITE);

        layout.addView(tvName);
        layout.addView(tvCode);
        layout.addView(tvFlavor);
        setContentView(layout);
    }
}
```

### src/main/AndroidManifest.xml

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <application
        android:allowBackup="true"
        android:label="WeatherApp"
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

1. **flavorDimensions 漏写或顺序错误**：必须先在 `android` 块中声明 `flavorDimensions`，再定义 `productFlavors`。
2. **buildConfigField 字符串未加转义引号**：`"\"110000\""` 不能写成 `"110000"`，否则生成的 Java 代码会缺少引号导致编译错误。
3. **main 和 Flavor 资源冲突**：如果 `main/res/values/colors.xml` 和 `chery/res/values/colors.xml` 都定义了同名颜色，Flavor 的会覆盖 main 的。这是预期行为，但如果类文件同名且都在 main 中，就会报 Duplicate class。
4. **applicationId 和 applicationIdSuffix 混用**：`applicationId` 会完全覆盖默认值；`applicationIdSuffix` 是在默认值后追加后缀。两者不要同时用导致混淆。
5. **BuildConfig 未生成**：如果修改了 build.gradle 中的 `buildConfigField`，需要 Sync Project with Gradle Files 才能看到新的 BuildConfig 字段。
