# Day 17：Android 基础布局 — LinearLayout、RelativeLayout、ConstraintLayout

## 学习目标

1. 掌握 Android 三种基础布局的使用方法。
2. 理解 `match_parent`、`wrap_content` 的含义。
3. 能使用 `ConstraintLayout` 搭建常见界面。

## 前置知识

- Day 13 ~ Day 16 的内容。

---

## 1. 布局基础概念

### 1.1 尺寸模式

| 值 | 含义 |
|----|------|
| `match_parent` | 填满父容器（相当于 iOS 的 `fill`、前端的 `100%`） |
| `wrap_content` | 包裹内容，根据内容大小自适应 |
| 具体数值 | 如 `100dp`，固定大小 |

### 1.2 单位

| 单位 | 说明 |
|------|------|
| `dp` | 密度无关像素，UI 尺寸统一用 dp |
| `sp` | 缩放无关像素，文字大小用 sp |
| `px` | 实际像素，不推荐直接使用 |

### 对比速查

| 概念 | Android | Objective-C | CSS |
|------|---------|-------------|-----|
| 声明式布局 | XML | Storyboard / XIB | HTML + CSS |
| 线性排列 | LinearLayout | UIStackView | flexbox |
| 相对定位 | RelativeLayout / ConstraintLayout | Auto Layout 约束 | position: relative/absolute |
| 尺寸单位 | dp / sp | pt / point | px / rem / vw |
| 权重分配 | layout_weight | UIStackView.distribution | flex-grow |

---

## 2. LinearLayout（线性布局）

子视图按水平或垂直方向排列。

```xml
<LinearLayout
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="vertical"
    android:padding="16dp">

    <TextView
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="标题" />

    <Button
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="按钮" />

</LinearLayout>
```

### 权重（layout_weight）

让子视图按比例分配剩余空间：

```xml
<LinearLayout
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="horizontal">

    <View
        android:layout_width="0dp"
        android:layout_height="match_parent"
        android:layout_weight="1"
        android:background="#FF0000" />

    <View
        android:layout_width="0dp"
        android:layout_height="match_parent"
        android:layout_weight="2"
        android:background="#00FF00" />

</LinearLayout>
```

---

## 3. RelativeLayout（相对布局）

子视图相对于父容器或其他子视图定位。

```xml
<RelativeLayout
    android:layout_width="match_parent"
    android:layout_height="match_parent">

    <TextView
        android:id="@+id/tv_title"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:layout_centerInParent="true"
        android:text="居中标题" />

    <Button
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:layout_below="@id/tv_title"
        android:layout_centerHorizontal="true"
        android:text="在标题下方" />

</RelativeLayout>
```

### 常用属性

| 属性 | 作用 |
|------|------|
| `android:layout_alignParentTop` | 对齐父容器顶部 |
| `android:layout_alignParentBottom` | 对齐父容器底部 |
| `android:layout_centerInParent` | 在父容器中居中 |
| `android:layout_below` | 在某视图下方 |
| `android:layout_toRightOf` | 在某视图右侧 |
| `android:layout_alignTop` | 与某视图顶部对齐 |

---

## 4. ConstraintLayout（约束布局）

Android 推荐的现代布局方式，通过约束关系定位，性能更好。

```xml
<androidx.constraintlayout.widget.ConstraintLayout
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:padding="16dp">

    <TextView
        android:id="@+id/tv_title"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="登录"
        android:textSize="24sp"
        app:layout_constraintTop_toTopOf="parent"
        app:layout_constraintStart_toStartOf="parent"
        app:layout_constraintEnd_toEndOf="parent" />

    <EditText
        android:id="@+id/et_username"
        android:layout_width="0dp"
        android:layout_height="wrap_content"
        android:hint="用户名"
        app:layout_constraintTop_toBottomOf="@id/tv_title"
        app:layout_constraintStart_toStartOf="parent"
        app:layout_constraintEnd_toEndOf="parent"
        android:layout_marginTop="16dp" />

    <EditText
        android:id="@+id/et_password"
        android:layout_width="0dp"
        android:layout_height="wrap_content"
        android:hint="密码"
        android:inputType="textPassword"
        app:layout_constraintTop_toBottomOf="@id/et_username"
        app:layout_constraintStart_toStartOf="parent"
        app:layout_constraintEnd_toEndOf="parent"
        android:layout_marginTop="8dp" />

    <Button
        android:id="@+id/btn_login"
        android:layout_width="0dp"
        android:layout_height="wrap_content"
        android:text="登录"
        app:layout_constraintTop_toBottomOf="@id/et_password"
        app:layout_constraintStart_toStartOf="parent"
        app:layout_constraintEnd_toEndOf="parent"
        android:layout_marginTop="16dp" />

</androidx.constraintlayout.widget.ConstraintLayout>
```

### ConstraintLayout 常用约束

| 属性 | 作用 |
|------|------|
| `app:layout_constraintTop_toTopOf` | 顶部对齐某视图顶部 |
| `app:layout_constraintTop_toBottomOf` | 顶部在某视图底部下方 |
| `app:layout_constraintStart_toStartOf` | 起始边对齐某视图起始边 |
| `app:layout_constraintEnd_toEndOf` | 结束边对齐某视图结束边 |
| `app:layout_constraintBottom_toBottomOf` | 底部对齐某视图底部 |
| `app:layout_constraintHorizontal_bias` | 水平偏移比例（0~1） |

---

## 5. 布局选择建议

| 场景 | 推荐布局 |
|------|----------|
| 简单垂直/水平排列 | LinearLayout |
| 复杂相对位置 | ConstraintLayout |
| 需要权重分配 | LinearLayout 或 ConstraintLayout |
| 减少嵌套层级 | ConstraintLayout |

**Android 官方推荐**：优先使用 ConstraintLayout，可以减少布局嵌套，提高性能。

---

## 6. 完整示例：登录界面

文件路径：`examples/LoginLayout/`（完整 Android 项目布局）

使用 ConstraintLayout 实现一个完整的登录界面：
- 顶部 Logo（ImageView）
- 用户名输入框
- 密码输入框
- 登录按钮
- 底部"忘记密码"链接

```xml
<?xml version="1.0" encoding="utf-8"?>
<androidx.constraintlayout.widget.ConstraintLayout
    xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:padding="24dp">

    <ImageView
        android:id="@+id/iv_logo"
        android:layout_width="100dp"
        android:layout_height="100dp"
        android:src="@drawable/ic_launcher_foreground"
        app:layout_constraintTop_toTopOf="parent"
        app:layout_constraintStart_toStartOf="parent"
        app:layout_constraintEnd_toEndOf="parent"
        android:layout_marginTop="48dp" />

    <EditText
        android:id="@+id/et_username"
        android:layout_width="0dp"
        android:layout_height="wrap_content"
        android:hint="用户名"
        app:layout_constraintTop_toBottomOf="@id/iv_logo"
        app:layout_constraintStart_toStartOf="parent"
        app:layout_constraintEnd_toEndOf="parent"
        android:layout_marginTop="32dp" />

    <EditText
        android:id="@+id/et_password"
        android:layout_width="0dp"
        android:layout_height="wrap_content"
        android:hint="密码"
        android:inputType="textPassword"
        app:layout_constraintTop_toBottomOf="@id/et_username"
        app:layout_constraintStart_toStartOf="parent"
        app:layout_constraintEnd_toEndOf="parent"
        android:layout_marginTop="16dp" />

    <Button
        android:id="@+id/btn_login"
        android:layout_width="0dp"
        android:layout_height="wrap_content"
        android:text="登录"
        app:layout_constraintTop_toBottomOf="@id/et_password"
        app:layout_constraintStart_toStartOf="parent"
        app:layout_constraintEnd_toEndOf="parent"
        android:layout_marginTop="24dp" />

    <TextView
        android:id="@+id/tv_forgot"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="忘记密码？"
        android:textColor="@android:color/holo_blue_dark"
        app:layout_constraintTop_toBottomOf="@id/btn_login"
        app:layout_constraintStart_toStartOf="parent"
        app:layout_constraintEnd_toEndOf="parent"
        android:layout_marginTop="16dp" />

</androidx.constraintlayout.widget.ConstraintLayout>
```

---

## 7. 常见坑点

1. **ConstraintLayout 忘记加 `app:` 前缀**：约束属性属于自定义命名空间，必须有 `app:`。
2. **`layout_width="0dp"` 在 ConstraintLayout 中表示"约束决定宽度"**：不是真的宽度为 0。
3. **嵌套太深**：LinearLayout 嵌套 LinearLayout 会导致布局层级过深，测量耗时增加。
4. **`wrap_content` + `layout_weight` 冲突**：同时设置时，weight 可能不生效。
5. **忘记在 build.gradle 中添加 ConstraintLayout 依赖**：
   ```gradle
   implementation 'androidx.constraintlayout:constraintlayout:2.1.4'
   ```

---

## 8. 今日作业

见 `exercises.md`。
