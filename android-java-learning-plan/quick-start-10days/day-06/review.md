# 第六天作业批改标准

## 评分维度
| 维度 | 权重 |
|------|------|
| 布局能力 | 35% |
| 控件熟练度 | 25% |
| 适配意识 | 20% |
| Material 组件 | 20% |

## 逐题讲解

### 练习 1
核心约束思路：
- Logo：`app:layout_constraintTop_toTopOf="parent"`，`app:layout_constraintStart_toStartOf="parent"`，`app:layout_constraintEnd_toEndOf="parent"`，宽度 0dp + `layout_constraintWidth_percent="0.3"`。
- 输入框：链式约束（chain），`app:layout_constraintVertical_chainStyle="packed"`。
- 按钮：`app:layout_constraintStart_toStartOf="parent"`，`app:layout_constraintEnd_toEndOf="parent"`，底部约束到"忘记密码"上方。

### 练习 2
```java
SpannableString ss = new SpannableString("用户协议和隐私政策");
ss.setSpan(new ForegroundColorSpan(Color.BLUE), 0, 4, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
ss.setSpan(new ClickableSpan() {
    @Override public void onClick(View widget) {
        Toast.makeText(MainActivity.this, "用户协议", Toast.LENGTH_SHORT).show();
    }
}, 0, 4, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
// 同理设置"隐私政策"
textView.setText(ss);
textView.setMovementMethod(LinkMovementMethod.getInstance());
```

### 练习 3
xxhdpi = 3x，所以 90px ÷ 3 = **30dp**。mdpi = 1x，所以 mdpi 设备上实际像素为 **30px**。

### 练习 4
- `fitXY`：拉伸填满，宽高比可能失真。
- `centerCrop`：等比缩放，短边填满，长边裁剪。
- `fitCenter`：等比缩放，完全显示，可能留白。
- `center`：不缩放，居中显示，可能只显示图片中心部分。

### 练习 5
```xml
<com.google.android.material.textfield.TextInputLayout
    android:id="@+id/tilUsername"
    android:layout_width="0dp"
    android:layout_height="wrap_content"
    app:errorEnabled="true">
    <com.google.android.material.textfield.TextInputEditText
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:hint="用户名" />
</com.google.android.material.textfield.TextInputLayout>
```

代码中校验：
```java
if (editText.getText().toString().trim().isEmpty()) {
    tilUsername.setError("用户名不能为空");
} else {
    tilUsername.setError(null);
}
```
