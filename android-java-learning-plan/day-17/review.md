# Day 17 习题讲解与评分标准

## 评分维度（练习 1：登录界面布局）

| 维度 | 权重 | 说明 |
|------|------|------|
| 布局完整性 | 40% | 是否包含了所有要求的控件 |
| ConstraintLayout 使用 | 30% | 是否正确使用了约束属性 |
| 界面美观 | 20% | 间距、对齐是否合理 |
| 代码规范 | 10% | XML 格式、命名是否规范 |

---

## 参考答案

```xml
<?xml version="1.0" encoding="utf-8"?>
<androidx.constraintlayout.widget.ConstraintLayout
    xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:padding="32dp">

    <TextView
        android:id="@+id/tv_title"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="用户登录"
        android:textSize="28sp"
        android:textStyle="bold"
        app:layout_constraintTop_toTopOf="parent"
        app:layout_constraintStart_toStartOf="parent"
        app:layout_constraintEnd_toEndOf="parent"
        android:layout_marginTop="64dp" />

    <EditText
        android:id="@+id/et_username"
        android:layout_width="0dp"
        android:layout_height="wrap_content"
        android:hint="用户名"
        android:drawableStart="@android:drawable/ic_menu_myplaces"
        app:layout_constraintTop_toBottomOf="@id/tv_title"
        app:layout_constraintStart_toStartOf="parent"
        app:layout_constraintEnd_toEndOf="parent"
        android:layout_marginTop="48dp" />

    <EditText
        android:id="@+id/et_password"
        android:layout_width="0dp"
        android:layout_height="wrap_content"
        android:hint="密码"
        android:inputType="textPassword"
        android:drawableStart="@android:drawable/ic_lock_lock"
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
        android:layout_marginTop="32dp" />

    <TextView
        android:id="@+id/tv_register"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="还没有账号？立即注册"
        android:textColor="@android:color/holo_blue_dark"
        app:layout_constraintTop_toBottomOf="@id/btn_login"
        app:layout_constraintStart_toStartOf="parent"
        app:layout_constraintEnd_toEndOf="parent"
        android:layout_marginTop="16dp" />

</androidx.constraintlayout.widget.ConstraintLayout>
```

---

## 常见错误提醒

1. **ConstraintLayout 的约束不全**：只设置了 top，没有设置 start/end，导致视图位置不对。
2. **`layout_width="0dp"` 误解**：在 ConstraintLayout 中这是"约束决定宽度"，不是真的 0。
3. **使用 dp 设置文字大小**：文字大小应该用 sp，不是 dp。
4. **嵌套 LinearLayout 做约束布局能做的事**：增加了不必要的层级。
5. **忘记添加 ConstraintLayout 依赖**：导致布局无法渲染。
