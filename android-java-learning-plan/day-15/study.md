# Day 15：Activity 基础 — 创建、布局加载、Intent 跳转与传值

## 学习目标

1. 理解 Activity 的概念和作用，能创建新的 Activity。
2. 掌握 `Intent` 的显式跳转和隐式跳转。
3. 能在 Activity 之间传递基本数据类型。

## 前置知识

- Day 01 ~ Day 14 的全部内容。
- 已创建并运行过第一个 Android 项目（Day 13）。

---

## 1. 什么是 Activity

Activity 是 Android 四大组件之一，代表一个**独立的用户界面屏幕**。你可以把它理解为：
- iOS 中的 `UIViewController`
- 前端中的"页面"

一个应用通常由多个 Activity 组成，用户通过点击、滑动等操作在不同 Activity 之间切换。

### 对比速查

| 概念 | Android | Objective-C | JavaScript |
|------|---------|-------------|------------|
| 页面容器 | Activity | UIViewController | 页面/路由 |
| 启动方式 | Intent + startActivity | presentViewController / push | window.location / 路由跳转 |
| 传值 | Intent.putExtra | prepareForSegue / 属性传值 | URL 参数 / state |
| 生命周期 | onCreate/onResume/onPause | viewDidLoad/viewWillAppear | useEffect / 组件生命周期 |

---

## 2. 创建 Activity

### 2.1 创建 Java 类

```java
package com.example.myapp;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;

public class SecondActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_second);
    }
}
```

### 2.2 创建布局文件

在 `res/layout/` 下创建 `activity_second.xml`：

```xml
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:gravity="center"
    android:orientation="vertical">

    <TextView
        android:id="@+id/tv_title"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="这是第二个页面"
        android:textSize="24sp" />

</LinearLayout>
```

### 2.3 在 Manifest 中注册

```xml
<activity android:name=".SecondActivity" />
```

---

## 3. Intent 显式跳转

从一个 Activity 跳转到另一个 Activity：

```java
// 在 MainActivity 中
Intent intent = new Intent(MainActivity.this, SecondActivity.class);
startActivity(intent);
```

### 3.1 传递数据

```java
Intent intent = new Intent(MainActivity.this, SecondActivity.class);
intent.putExtra("username", "Alice");
intent.putExtra("age", 25);
startActivity(intent);
```

在 SecondActivity 中接收：

```java
Intent intent = getIntent();
String username = intent.getStringExtra("username");
int age = intent.getIntExtra("age", 0);  // 0 是默认值
```

### 3.2 传递 Bundle

```java
Bundle bundle = new Bundle();
bundle.putString("username", "Alice");
bundle.putInt("age", 25);

Intent intent = new Intent(MainActivity.this, SecondActivity.class);
intent.putExtras(bundle);
startActivity(intent);
```

---

## 4. Intent 隐式跳转

不指定具体的 Activity，而是通过 Action 和 Category 让系统匹配合适的组件。

```java
// 打开网页
Intent intent = new Intent(Intent.ACTION_VIEW);
intent.setData(Uri.parse("https://www.google.com"));
startActivity(intent);

// 发送邮件
Intent intent = new Intent(Intent.ACTION_SEND);
intent.setType("text/plain");
intent.putExtra(Intent.EXTRA_EMAIL, new String[]{"test@example.com"});
intent.putExtra(Intent.EXTRA_SUBJECT, "主题");
intent.putExtra(Intent.EXTRA_TEXT, "邮件内容");
startActivity(intent);

// 选择图片并获取结果
ActivityResultLauncher<Intent> pickImageLauncher = registerForActivityResult(
    new ActivityResultContracts.StartActivityForResult(),
    result -> {
        if (result.getResultCode() == RESULT_OK && result.getData() != null) {
            Uri selectedImageUri = result.getData().getData();
            // 处理选中的图片 URI
        }
    }
);

Intent intent = new Intent(Intent.ACTION_PICK);
intent.setType("image/*");
pickImageLauncher.launch(intent);
```

---

## 5. 从 SecondActivity 返回结果

使用 Activity Result API 替代已废弃的 `startActivityForResult` / `onActivityResult`。

```java
// MainActivity 中注册启动器并启动，期望返回结果
public class MainActivity extends AppCompatActivity {

    private ActivityResultLauncher<Intent> secondActivityLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // 在 onCreate 中注册 ActivityResultLauncher
        secondActivityLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    String returnedResult = result.getData().getStringExtra("result");
                    Toast.makeText(this, returnedResult, Toast.LENGTH_SHORT).show();
                }
            }
        );

        Button btnOpen = findViewById(R.id.btn_open_second);
        btnOpen.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, SecondActivity.class);
            secondActivityLauncher.launch(intent);
        });
    }
}
```

```java
// SecondActivity 中设置返回结果
Intent resultIntent = new Intent();
resultIntent.putExtra("result", "操作成功");
setResult(RESULT_OK, resultIntent);
finish();
```

---

## 6. 完整示例：登录页 → 首页

文件路径：`examples/LoginToHome/`（完整 Android 项目）

### MainActivity.java（登录页）

```java
public class MainActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        EditText etUsername = findViewById(R.id.et_username);
        Button btnLogin = findViewById(R.id.btn_login);

        btnLogin.setOnClickListener(v -> {
            String username = etUsername.getText().toString();
            Intent intent = new Intent(MainActivity.this, HomeActivity.class);
            intent.putExtra("username", username);
            startActivity(intent);
        });
    }
}
```

### HomeActivity.java（首页）

```java
public class HomeActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        String username = getIntent().getStringExtra("username");
        TextView tvWelcome = findViewById(R.id.tv_welcome);
        tvWelcome.setText("欢迎, " + username + "!");
    }
}
```

---

## 7. 常见坑点

1. **Activity 没有在 Manifest 中注册**：启动时报 `ActivityNotFoundException`。
2. **`getIntExtra` 没有传默认值**：如果 key 不存在，返回默认值。不传默认值会编译错误。
3. **`findViewById` 在 `setContentView` 之前调用**：会返回 `null`。
4. **隐式 Intent 没有应用能处理**：调用前用 `resolveActivity()` 检查。
5. **在 `onCreate` 中做耗时操作**：会导致界面卡顿，应放到子线程。
6. **`registerForActivityResult` 注册时机**：必须在 Activity 的 `onCreate` 或 `onAttach`（Fragment）中调用，不能在点击事件里临时注册。

---

## 8. 今日作业

见 `exercises.md`。
