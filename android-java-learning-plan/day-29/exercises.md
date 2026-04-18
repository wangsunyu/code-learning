# Day 29 课后练习

## 练习 1：主题设置保存（必做）

创建一个设置页面，使用 SharedPreferences 保存用户偏好。

### 需求

1. 界面包含：
   - Switch：夜间模式开关
   - RadioGroup：字体大小选择（小/中/大）
   - EditText：用户名输入
   - "保存"按钮
2. 点击"保存"时，将所有设置保存到 SharedPreferences。
3. 下次打开应用时，自动加载之前保存的设置。
4. 在界面上方显示当前保存的用户名和设置状态。

---

## 练习 2：封装 SettingsManager（选做）

将 SharedPreferences 操作封装成一个 `SettingsManager` 单例类。

### 要求

- 提供 `setDarkMode(boolean)`、`isDarkMode()`、`setFontSize(int)`、`getFontSize()`、`setUsername(String)`、`getUsername()` 方法。
- 使用 apply() 异步保存。

---

## 提交方式

截图运行效果 + SettingsManager.java + Activity 代码发送给我。
