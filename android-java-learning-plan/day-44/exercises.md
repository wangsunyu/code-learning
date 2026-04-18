# Day 44 课后练习

## 练习 1：LiveData 实时数据更新（必做）

创建一个使用 LiveData 的数据展示应用。

### 需求

1. 创建 `TimerViewModel`，包含一个 `LiveData<Integer>` 表示当前秒数。
2. 在 ViewModel 中启动一个定时器，每秒更新秒数（从 0 开始）。
3. Activity 中观察 LiveData，用 TextView 显示当前秒数。
4. Activity 进入后台时，定时器继续运行，但页面不再更新；回到前台后自动恢复更新。

### 提示

- 使用 `Handler` + `postDelayed` 实现定时器。
- 在 `ViewModel.onCleared()` 中停止定时器。

---

## 练习 2：LiveData 变换（选做）

在上面的项目中，添加一个 Transformations.map，将秒数格式化为 "MM:SS" 格式。

---

## 提交方式

截图运行效果 + ViewModel + Activity 代码发送给我。
