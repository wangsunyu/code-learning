# Day 56：结业总结

## 学习目标

1. 系统梳理 8 周所学知识体系。
2. 了解后续学习路线。
3. 完成结业自测。

---

## 1. 知识体系梳理

### Week 1-2：Java 基础

```
Java 基础
├── 类型系统：基本类型、包装类、String、数组
├── 面向对象：类、继承、多态、接口、抽象类
├── 集合框架：List、Set、Map、ArrayList、HashMap
├── 泛型：泛型类、方法、通配符
├── Lambda：函数式接口、方法引用
├── 并发：Thread、Runnable、synchronized
├── IO：文件读写、字节流/字符流
└── 反射与注解：基础用法
```

### Week 3-4：Android 基础与 UI

```
Android 基础
├── Activity：生命周期、Intent、启动模式
├── Service / BroadcastReceiver / ContentProvider
├── Fragment：生命周期、与 Activity 通信
├── 基础布局：LinearLayout、ConstraintLayout
├── UI 控件：TextView、EditText、RecyclerView
├── 自定义 View：onDraw、Canvas、Paint、动画
└── 事件分发：触摸事件处理
```

### Week 5-6：数据与网络

```
数据与网络
├── 本地存储：SharedPreferences、SQLite、Room
├── 文件存储：Scoped Storage
├── Bitmap：内存管理、采样率
├── 网络：OkHttp、Retrofit、JSON 解析
├── 图片加载：Glide
└── 线程切换：Handler、Looper、runOnUiThread
```

### Week 7-8：Jetpack 与实战

```
Jetpack 与实战
├── ViewModel：生命周期感知的数据容器
├── LiveData：生命周期感知的观察者
├── Navigation：单 Activity 多 Fragment
├── Repository 模式：数据层统一入口
├── WorkManager：可靠的后台任务
├── Kotlin 互操作：Java 调用 Kotlin
└── 综合项目：习惯追踪 App
```

---

## 2. 高频面试题 30 问（基础版）

### Java 基础（1-10）

1. `String` 和 `StringBuilder` 的区别？
2. `==` 和 `equals()` 的区别？
3. `ArrayList` 和 `LinkedList` 的区别？
4. `HashMap` 的底层原理？
5. `final`、`finally`、`finalize` 的区别？
6. 接口和抽象类的区别？
7. 什么是泛型？为什么需要泛型？
8. Lambda 表达式是什么？需要什么前提条件？
9. `synchronized` 的作用？
10. 异常处理中 `try-catch-finally` 的执行顺序？

### Android 基础（11-20）

11. Activity 的生命周期有哪些回调？
12. Activity 的四种启动模式？
13. `onSaveInstanceState` 什么时候调用？
14. Service 和 Activity 的区别？
15. Fragment 的生命周期？
16. RecyclerView 的 Adapter 和 ViewHolder 是什么？
17. 自定义 View 需要重写哪些方法？
18. 事件分发机制的三个方法？
19. Handler、Looper、MessageQueue 的关系？
20. Android 主线程不能做什么操作？

### 架构与数据（21-30）

21. ViewModel 的作用？为什么比直接保存在 Activity 中好？
22. LiveData 为什么不会内存泄漏？
23. Room 的三个核心组件是什么？
24. Retrofit 是什么？有什么优点？
25. Glide 的三级缓存是什么？
26. Repository 模式的作用？
27. Navigation 组件的优点？
28. WorkManager 的适用场景？
29. SharedPreferences 的 `apply` 和 `commit` 区别？
30. APK 签名的作用？

---

## 3. 后续成长路线

### 3 个月内

- **学习 Kotlin**：将习惯追踪 App 用 Kotlin 重写一遍
- **学习 Jetpack Compose**：Google 推出的声明式 UI 框架（类似 SwiftUI）
- **深入学习一个领域**：如自定义 View、性能优化、或音视频开发

### 6 个月内

- **阅读源码**：从 Android Framework 层开始，如 Activity 启动流程、Handler 机制
- **参与开源项目**：为感兴趣的 Android 开源项目提交 PR
- **建立技术博客**：记录学习心得和技术总结

### 1 年内

- **掌握 Kotlin Coroutines**：替代 Handler/Thread 的异步编程方案
- **学习跨平台**：Flutter 或 Kotlin Multiplatform
- **建立个人项目**：一个完整的、可展示的作品集

---

## 4. 推荐资源

### 书籍

1. 《第一行代码 Android》（郭霖）— 适合初学者的中文教材
2. 《Android 开发艺术探索》（任玉刚）— 进阶必读
3. 《Kotlin 实战》— Kotlin 入门经典

### 官方资源

- [Android 开发者官网](https://developer.android.com/)
- [Android 开发者博客](https://medium.com/androiddevelopers)
- [Google 示例代码](https://github.com/android/architecture-samples)

---

## 最后的话

8 周的学习只是一个开始。Android 开发的美妙之处在于它连接了编程语言、操作系统、图形渲染和硬件传感器。保持好奇心，多写代码，多遇到问题，你会在这个领域走得更远。

Keep coding. Keep learning. Keep shipping.

---

## 今日作业

见 `exercises.md`。
