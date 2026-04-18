# Day 13 习题讲解与评分标准

## 评分维度（练习 1：第一个 Android 项目）

| 维度 | 权重 | 说明 |
|------|------|------|
| 项目创建 | 30% | 是否正确创建了项目，选择了 Java 语言 |
| 代码修改 | 30% | Log 语句和 TextView 内容是否正确修改 |
| 运行成功 | 30% | 是否能编译运行到设备上 |
| 截图提交 | 10% | 是否提交了运行截图 |

---

## MainActivity 参考代码

```java
package com.example.myfirstapp;

import android.os.Bundle;
import android.util.Log;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Log.d("MainActivity", "Hello Android!");

        TextView textView = findViewById(R.id.textView);
        textView.setText("Hello, Android!");
    }
}
```

---

## activity_main.xml 布局参考

```xml
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout 
    xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:gravity="center"
    android:orientation="vertical">

    <TextView
        android:id="@+id/textView"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="Hello World!"
        android:textSize="24sp" />

</LinearLayout>
```

---

## 常见错误提醒

1. **语言选成了 Kotlin**：创建项目时要注意选择 Language 为 Java。
2. **`findViewById` 找不到控件**：确保 XML 中设置了 `android:id="@+id/xxx"`，且 ID 拼写一致。
3. **Log 没有输出**：确保选择了正确的进程和日志级别（Debug）。
4. **模拟器无法启动**：检查是否有足够的磁盘空间，或者使用真机调试。
5. **Gradle 同步卡住**：检查网络连接，或者尝试 File → Invalidate Caches。
