# Day 56（结业）习题讲解与评分标准

## 评分维度

| 维度 | 权重 | 说明 |
|------|------|------|
| 代码自测（10 题） | 30% | 回答准确，理解到位 |
| 项目复盘 | 30% | 反思真诚，有具体案例 |
| 后续计划 | 25% | 目标具体，可执行 |
| 项目截图 | 15% | 至少 3 张不同页面截图 |

---

## 自测题参考答案（部分）

### 1. String 和 StringBuilder 的区别？

`String` 是不可变的，每次拼接都会创建新对象。`StringBuilder` 是可变的，在原有对象上修改，效率更高。大量字符串拼接时应使用 `StringBuilder`。

### 3. Activity 的生命周期有哪些？

onCreate -> onStart -> onResume -> onPause -> onStop -> onDestroy。还有 onRestart（从后台回到前台）。

### 6. ViewModel 为什么能在屏幕旋转后保留数据？

ViewModel 由 ViewModelProvider 管理，存储在 Activity/Fragment 的 ViewModelStore 中。配置变更时 Activity 重建，但 ViewModelStore 由系统保留，因此 ViewModel 实例不会销毁。

### 8. Room 的三个核心组件是什么？

Entity（实体类）、Dao（数据访问接口）、Database（数据库类）。Entity 定义表结构，Dao 定义查询方法，Database 是访问入口。

### 10. APK 签名的作用是什么？

验证 APK 的完整性和来源。Android 系统要求所有安装的应用必须经过签名，防止 APK 被篡改。

---

## 项目复盘参考答案框架

**最满意的部分**：
使用了完整的 Jetpack 架构（MVVM + ViewModel + LiveData + Room + Repository），数据流清晰，旋转屏幕不丢数据，代码易于维护。

**如果重做会改进的地方**：
1. 引入 Navigation 组件后，Fragment 之间的数据共享可以通过共享 ViewModel 进一步优化
2. 统计图表可以做得更精细，比如加入更多动画效果
3. 可以引入 DataBinding 减少 findViewById 的样板代码

**最大困难和解决方法**：
自定义 View 的柱状图绘制时，Canvas 坐标计算容易出错。通过打印 log 和在 onDraw 中逐步调试，最终理清了坐标系。

---

## 后续学习路线建议

### 3 个月内
- 用 Kotlin 重写习惯追踪 App
- 学习 Jetpack Compose（声明式 UI）
- 深入学习自定义 View 和动画

### 6 个月内
- 阅读 Android Framework 源码（Activity 启动流程、Handler 机制）
- 学习 Kotlin Coroutines（替代 Handler/Thread）
- 参与一个开源项目

### 1 年内
- 掌握性能优化（内存、启动、渲染）
- 学习 Flutter 或 Kotlin Multiplatform
- 建立个人技术博客

---

## 恭喜完成 56 天学习！

你已经完成了从 Java 基础到 Android 实战的完整学习路线。回顾一下你掌握的技能：

- Java 语言基础与进阶
- Android 四大组件与生命周期
- UI 布局与自定义 View
- 数据持久化（SQLite、Room、SharedPreferences）
- 网络编程（OkHttp、Retrofit、Glide）
- Jetpack 架构组件（ViewModel、LiveData、Navigation）
- 完整项目开发流程

这只是一个开始。Android 开发的世界很大，保持好奇心，多写代码，你会越来越熟练。

**Keep coding. Keep learning. Keep shipping.**
