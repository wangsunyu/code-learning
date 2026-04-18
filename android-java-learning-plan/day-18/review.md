# Day 18 习题讲解与评分标准

## 评分维度（练习 1：个人资料编辑页）

| 维度 | 权重 | 说明 |
|------|------|------|
| 控件使用 | 40% | 是否正确使用了所有要求的控件 |
| ScrollView | 25% | 是否正确使用了 ScrollView 包裹内容 |
| 点击事件 | 20% | 保存按钮的点击事件是否正确 |
| 代码规范 | 15% | 命名、格式 |

---

## 参考答案

### XML 布局

```xml
<?xml version="1.0" encoding="utf-8"?>
<ScrollView
    xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:fillViewport="true">

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="vertical"
        android:gravity="center_horizontal"
        android:padding="24dp">

        <ImageView
            android:id="@+id/iv_avatar"
            android:layout_width="100dp"
            android:layout_height="100dp"
            android:src="@drawable/ic_launcher_foreground"
            android:scaleType="centerCrop" />

        <EditText
            android:id="@+id/et_name"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:hint="姓名"
            android:layout_marginTop="16dp" />

        <EditText
            android:id="@+id/et_email"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:hint="邮箱"
            android:inputType="textEmailAddress"
            android:layout_marginTop="8dp" />

        <EditText
            android:id="@+id/et_phone"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:hint="手机号"
            android:inputType="phone"
            android:layout_marginTop="8dp" />

        <EditText
            android:id="@+id/et_bio"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:hint="个人简介"
            android:inputType="textMultiLine"
            android:minLines="3"
            android:layout_marginTop="8dp" />

        <Button
            android:id="@+id/btn_save"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:text="保存"
            android:layout_marginTop="24dp" />

    </LinearLayout>
</ScrollView>
```

### Java 代码

```java
public class ProfileActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        Button btnSave = findViewById(R.id.btn_save);
        btnSave.setOnClickListener(v -> {
            Toast.makeText(ProfileActivity.this, "保存成功", Toast.LENGTH_SHORT).show();
        });
    }
}
```

---

## 常见错误提醒

1. **ScrollView 中有多个直接子视图**：必须用 LinearLayout 等包裹。
2. **`inputType` 没有设置**：邮箱和手机号没有弹出对应的键盘。
3. **EditText 高度用了 `match_parent`**：在 ScrollView 中会导致问题，应使用 `wrap_content`。
4. **`findViewById` 返回 null**：检查 ID 是否和 XML 中一致。
5. **Toast 的第一个参数传了 `this`**：如果在匿名内部类中，应该传 `ActivityName.this`。
