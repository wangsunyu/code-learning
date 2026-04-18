# 第六天课后练习

## 练习 1：登录界面布局
使用 `ConstraintLayout` 实现一个登录界面，包含：
1. 顶部 Logo（ImageView，宽度为屏幕 30%）
2. 用户名输入框（EditText，带图标和 hint）
3. 密码输入框（EditText，inputType 为 password）
4. 登录按钮（Button，宽度 match_parent，高度 48dp）
5. 底部"忘记密码"链接（TextView）

要求在不同屏幕尺寸下保持合理间距，不使用任何嵌套的 LinearLayout。

## 练习 2：动态修改文本样式
在 Activity 中创建一个 TextView，通过代码实现：
1. "用户协议"四个字为蓝色且可点击，点击后弹出 Toast。
2. "和"字保持默认样式。
3. "隐私政策"四个字为蓝色且可点击。
提示：使用 `SpannableString` + `ClickableSpan` + `ForegroundColorSpan`。

## 练习 3：屏幕适配计算
某设计师提供了一张 1080×1920（xxhdpi）的设计稿，其中按钮高度为 90px。请问在 Android 布局中应写多少 dp？在 mdpi 设备上该按钮的实际物理像素是多少？

## 练习 4：ImageView scaleType 实验
准备一张宽高比为 16:9 的图片，分别设置为 `ImageView` 的 `scaleType` 为 `fitXY`、`centerCrop`、`fitCenter`、`center`。描述每种模式下的显示效果差异。

## 练习 5：Material 组件改造
将练习 1 中的 EditText 替换为 `TextInputLayout` + `TextInputEditText`，实现浮动标签（Floating Label）和错误提示（Error Message）功能。当用户名为空时点击登录按钮，显示红色错误提示。
