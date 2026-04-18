# Day 16 课后练习

## 练习 1：生命周期日志追踪（必做）

创建一个 Activity，在**所有生命周期回调**中打印日志。

### 需求

1. 在 `MainActivity` 的每个生命周期方法中添加 `Log.d("Lifecycle", "onXxx called")`。
2. 添加一个 `EditText` 和一个 `Button`，点击按钮时增加计数器并显示在 `TextView` 中。
3. 运行程序，执行以下操作，观察 Logcat 输出：
   - 启动应用
   - 点击按钮几次
   - 按 Home 键回到桌面
   - 重新打开应用
   - 旋转屏幕
4. 回答：旋转屏幕后，计数器的值是否保留？如果没有，如何修复？

---

## 练习 2：保存和恢复复杂状态（选做）

在上面的项目中，添加一个 `CheckBox` 和一个 `RadioGroup`。

### 要求

- 在 `onSaveInstanceState` 中保存 `CheckBox` 的选中状态和 `RadioGroup` 的选中项。
- 在 `onCreate` 中恢复这些状态。
- 旋转屏幕后，这些控件的状态应该保持不变。

---

## 提交方式

截图 Logcat 中的生命周期日志 + MainActivity.java 代码发送给我。
