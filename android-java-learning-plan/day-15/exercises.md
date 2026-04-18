# Day 15 课后练习

## 练习 1：用户注册页面跳转（必做）

创建一个包含两个 Activity 的 Android 项目。

### 需求

1. **RegisterActivity**（注册页）：
   - 包含两个 `EditText`（用户名、密码）和一个"注册"按钮。
   - 点击按钮后，将用户名和密码传递给 HomeActivity。

2. **HomeActivity**（首页）：
   - 显示"欢迎, [用户名]!"
   - 显示"你的密码是: [密码]"（实际项目中不会这样显示，这里是练习）。

3. 在两个页面之间添加一个"返回"按钮，点击后返回到 RegisterActivity。

### 验收标准

- [ ] 能正确从 RegisterActivity 跳转到 HomeActivity
- [ ] 数据能正确传递并在 HomeActivity 中显示
- [ ] 返回按钮能正确返回

---

## 练习 2：隐式 Intent 打开浏览器（选做）

在 HomeActivity 中添加一个按钮"打开官网"，点击后用隐式 Intent 打开指定网址。

---

## 提交方式

截图运行效果 + 两个 Activity 的 Java 代码发送给我。
