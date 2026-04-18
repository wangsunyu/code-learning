# Day 18：常用 UI 控件 — TextView、EditText、Button、ImageView、ScrollView

## 学习目标

1. 掌握 Android 常用 UI 控件的基本用法和常用属性。
2. 能搭建一个包含多种控件的完整界面。
3. 理解 ScrollView 的使用场景。

## 前置知识

- Day 15 ~ Day 17 的内容。

---

## 1. TextView

用于显示文本。

```xml
<TextView
    android:id="@+id/tv_title"
    android:layout_width="wrap_content"
    android:layout_height="wrap_content"
    android:text="Hello Android"
    android:textSize="20sp"
    android:textColor="#FF0000"
    android:textStyle="bold"
    android:gravity="center"
    android:maxLines="2"
    android:ellipsize="end" />
```

### 常用属性

| 属性 | 作用 |
|------|------|
| `text` | 显示的文本 |
| `textSize` | 文字大小（sp） |
| `textColor` | 文字颜色 |
| `textStyle` | 样式：`normal`、`bold`、`italic` |
| `gravity` | 文字对齐方式 |
| `maxLines` | 最大行数 |
| `ellipsize` | 文字截断方式：`end`、`start`、`middle` |
| `lineSpacingExtra` | 行间距 |

---

## 2. EditText

用于输入文本。

```xml
<EditText
    android:id="@+id/et_email"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:hint="请输入邮箱"
    android:inputType="textEmailAddress"
    android:maxLines="1" />
```

### inputType 常用值

| 值 | 作用 |
|----|------|
| `text` | 普通文本 |
| `textPassword` | 密码（显示为点） |
| `number` | 数字键盘 |
| `textEmailAddress` | 邮箱键盘（带 @ 符号） |
| `phone` | 电话键盘 |
| `textMultiLine` | 多行文本 |

### 代码中获取输入

```java
EditText etEmail = findViewById(R.id.et_email);
String email = etEmail.getText().toString();
```

---

## 3. Button

按钮控件，继承自 TextView。

```xml
<Button
    android:id="@+id/btn_submit"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:text="提交"
    android:backgroundTint="@color/purple_500"
    android:textColor="@android:color/white" />
```

### 点击事件

```java
Button btnSubmit = findViewById(R.id.btn_submit);
btnSubmit.setOnClickListener(v -> {
    Toast.makeText(this, "点击了提交", Toast.LENGTH_SHORT).show();
});
```

---

## 4. ImageView

用于显示图片。

```xml
<ImageView
    android:id="@+id/iv_avatar"
    android:layout_width="100dp"
    android:layout_height="100dp"
    android:src="@drawable/ic_avatar"
    android:scaleType="centerCrop" />
```

### scaleType 常用值

| 值 | 作用 |
|----|------|
| `center` | 居中，不缩放 |
| `centerCrop` | 居中裁剪，填满视图 |
| `fitCenter` | 居中适配，保持比例 |
| `fitXY` | 拉伸填满（可能变形） |

### 代码中设置图片

```java
ImageView ivAvatar = findViewById(R.id.iv_avatar);
ivAvatar.setImageResource(R.drawable.ic_avatar);
// 或加载网络图片（后续学 Glide）
```

---

## 5. ScrollView

当内容超出屏幕时，允许用户滚动查看。

```xml
<ScrollView
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:fillViewport="true">

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="vertical">

        <!-- 这里放很多内容 -->

    </LinearLayout>
</ScrollView>
```

### 重要限制

- ScrollView **只能包含一个直接子视图**。
- 子视图的高度应该是 `wrap_content`。
- 横向滚动用 `HorizontalScrollView`。

---

## 6. 完整示例：个人资料展示页

文件路径：`examples/ProfilePage/`（完整 Android 项目）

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
            android:layout_width="120dp"
            android:layout_height="120dp"
            android:src="@drawable/ic_launcher_foreground"
            android:scaleType="centerCrop"
            android:background="@drawable/circle_bg" />

        <TextView
            android:id="@+id/tv_name"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="张三"
            android:textSize="24sp"
            android:textStyle="bold"
            android:layout_marginTop="16dp" />

        <TextView
            android:id="@+id/tv_bio"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="Android 开发者，热爱编程"
            android:textSize="14sp"
            android:textColor="#666666"
            android:layout_marginTop="8dp" />

        <Button
            android:id="@+id/btn_follow"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="关注"
            android:layout_marginTop="16dp" />

        <TextView
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:text="个人简介"
            android:textSize="18sp"
            android:textStyle="bold"
            android:layout_marginTop="24dp" />

        <TextView
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:text="这里是详细的个人简介内容..."
            android:layout_marginTop="8dp" />

    </LinearLayout>
</ScrollView>
```

---

## 7. 常见坑点

1. **EditText 没有设置 `inputType="textPassword"`**：密码明文显示，不安全。
2. **ScrollView 中放了多个直接子视图**：ScrollView 只能有一个直接子视图，需要用 LinearLayout 等包裹。
3. **`getText()` 返回 `Editable`**：需要用 `.toString()` 转成 String。
4. **ImageView 的 `src` 和 `background` 混淆**：`src` 是图片内容，`background` 是背景。
5. **文字大小用了 dp 而不是 sp**：sp 会根据用户系统设置缩放，dp 不会。

---

## 8. 今日作业

见 `exercises.md`。
