# Modern Android 进阶补丁模块

> 本模块是 56 天核心课程的**进阶扩展**，涵盖当前 Android 开发的主流现代技术。
> **学习时机**：建议完成 Week 8（Day 50~56）后再学习本模块。

---

## 模块概览

| 专题 | 内容 | 预计学习时间 |
|------|------|-------------|
| [Jetpack Compose](./jetpack-compose.md) | 声明式 UI 框架、State 管理、重组机制 | 3~5 天 |
| [Hilt 依赖注入](./hilt-di.md) | 依赖注入概念、Hilt 配置、常用注解 | 2~3 天 |
| [Paging 3](./paging-3.md) | 分页加载、RemoteMediator、与 Room 结合 | 2~3 天 |
| [性能优化](./performance-optimization.md) | 内存泄漏检测、布局优化、启动速度、电量优化 | 2~3 天 |

---

## 为什么需要这个补丁？

56 天核心课程使用 **Java + XML + ViewBinding** 教学，这是为了让你扎实掌握 Android 底层原理。但在实际工作中，现代 Android 开发已经发生了很大变化：

- **UI**：Jetpack Compose 已成为 Google 官方推荐的 UI 工具包，新项目默认使用 Compose
- **架构**：Hilt 简化了依赖注入，是 MVVM 架构的标准搭档
- **列表**：Paging 3 是长列表分页的官方解决方案
- **质量**：性能优化是中级/高级开发者的必备能力

---

## 学习建议

1. **不要跳过核心课程直接学 Compose**：理解 XML 布局、View 绘制流程、生命周期后，再学 Compose 会事半功倍。
2. **Java 基础仍然重要**：Compose 和 Hilt 底层仍然依赖你学过的生命周期、ViewModel、LiveData。
3. **先学 Hilt 再学 Compose**：Hilt 的依赖注入思想在 Compose 中同样适用。
4. **边学边做**：每个专题末尾都有推荐的小项目，不要只看不写。

---

## 后续路线

完成本补丁模块后，你可以继续深入：

- **Kotlin 进阶**：协程（Coroutines）、Flow、DSL
- **架构模式**：Clean Architecture、MVI
- **跨平台**：KMM（Kotlin Multiplatform Mobile）
- **系统层**：AOSP 源码、Framework 开发
- **AI 集成**：ML Kit、TensorFlow Lite、端侧大模型
