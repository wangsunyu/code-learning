# 课程重构进度追踪

> 最后更新：2026/04/17
> 状态：全部完成（已进行代码正确性修复）
> 任务：将面向8+年资深开发者的56天课程，重写为适合有iOS/前端经验但无Java/Android基础的学习者。

---

## 总体计划（8周 / 56天）

| 周次 | 天数 | 主题 | 状态 |
|------|------|------|------|
| Week 1 | Day 01-07 | Java 语言基础 | 完成 |
| Week 2 | Day 08-14 | Java 进阶与Android前置知识 | 完成 |
| Week 3 | Day 15-21 | Android基础 — 四大组件与生命周期 | 完成 |
| Week 4 | Day 22-28 | Android UI进阶 — RecyclerView与自定义View | 完成 |
| Week 5 | Day 29-35 | 数据持久化与本地存储 | 完成 |
| Week 6 | Day 36-42 | 网络层与数据交互 | 完成 |
| Week 7 | Day 43-49 | Jetpack架构组件 | 完成 |
| Week 8 | Day 50-56 | 综合实战与收尾 | 完成 |

---

## 详细完成状态

### Week 1：Java 语言基础（已完成）
- [x] Day 01：Java类型系统、变量、运算符、控制流
- [x] Day 02：方法、数组、字符串
- [x] Day 03：面向对象基础 — 类、对象、构造器、static
- [x] Day 04：继承、多态、抽象类、接口
- [x] Day 05：异常处理、枚举、final关键字深入
- [x] Day 06：集合框架 — List、Set、Map
- [x] Day 07（周末项目）：命令行版图书管理系统

### Week 2：Java 进阶与Android前置知识（已完成）
- [x] Day 08：泛型基础与类型擦除
- [x] Day 09：内部类、匿名内部类、Lambda表达式
- [x] Day 10：Java并发基础 — Thread、Runnable、synchronized
- [x] Day 11：Java IO基础 — 文件读写
- [x] Day 12：注解与反射入门
- [x] Day 13：Gradle与Android项目结构入门
- [x] Day 14（周末项目）：简化版JSON解析器

### Week 3：Android基础 — 四大组件与生命周期（已完成）
- [x] Day 15：Activity基础 — 创建、布局加载、Intent跳转
- [x] Day 16：Activity生命周期与状态保存
- [x] Day 17：Android基础布局
- [x] Day 18：常用UI控件
- [x] Day 19：Service、BroadcastReceiver、ContentProvider
- [x] Day 20：Fragment基础
- [x] Day 21（周末项目）：多页面天气预报App

### Week 4：Android UI进阶（已完成）
- [x] Day 22：RecyclerView基础
- [x] Day 23：RecyclerView进阶 — 点击事件、DiffUtil
- [x] Day 24：View绘制流程与自定义View基础
- [x] Day 25：Canvas、Paint、Path基础
- [x] Day 26：属性动画与补间动画
- [x] Day 27：事件分发机制基础
- [x] Day 28（周末项目）：带图表和列表的统计页面

### Week 5：数据持久化与本地存储（已完成）
- [x] Day 29：SharedPreferences与DataStore
- [x] Day 30：SQLite基础
- [x] Day 31：Room入门
- [x] Day 32：文件存储与Scoped Storage
- [x] Day 33：Bitmap加载与内存管理
- [x] Day 34：ContentProvider与跨应用数据共享
- [x] Day 35（周末项目）：完整本地笔记App

### Week 6：网络层与数据交互（已完成）
- [x] Day 36：HTTP基础与OkHttp入门
- [x] Day 37：JSON解析 — org.json与Gson
- [x] Day 38：Retrofit入门
- [x] Day 39：主线程限制与线程切换
- [x] Day 40：Glide图片加载
- [x] Day 41：网络状态监听与错误处理
- [x] Day 42（周末项目）：带网络请求的新闻阅读App v1

### Week 7：Jetpack架构组件（已完成）
- [x] Day 43：MVVM模式与ViewModel
- [x] Day 44：LiveData与数据绑定
- [x] Day 45：Navigation组件
- [x] Day 46：Room + ViewModel + LiveData组合使用
- [x] Day 47：WorkManager后台任务
- [x] Day 48：Kotlin互操作与迁移准备
- [x] Day 49（周末项目）：Jetpack全套重构新闻阅读App v2

### Week 8：综合实战与收尾（已完成）
- [x] Day 50：项目实战 — 需求分析与模块设计（习惯追踪App Day 1）
- [x] Day 51：项目实战 — 基础框架搭建（习惯追踪App Day 2）
- [x] Day 52：项目实战 — 核心功能开发（习惯追踪App Day 3）
- [x] Day 53：项目实战 — 数据展示与统计图表（习惯追踪App Day 4）
- [x] Day 54：项目实战 — 设置页与主题切换（习惯追踪App Day 5）
- [x] Day 55：项目实战 — 测试、打包与发布准备（习惯追踪App Day 6）
- [x] Day 56（结业总结）：知识体系梳理 + 后续成长路线

---

---

## 代码正确性修复记录（2026/04/17）

通过自动化代码审查发现并修复了以下问题：

### 严重问题（主线程数据库操作）

1. **day-51/study.md** — `HabitRepository.isCompleted()` 和 `getWeekRecords()` 在主线程调用同步 DAO 查询，会导致 `IllegalStateException`
   - 修复：将 `HabitDao.getRecord()` 和 `getRecords()` 改为返回 `LiveData<T>`
   - 修复：`toggleRecord()` 中使用 `getRecordSync()` 在子线程执行查询
   - 修复：移除双大括号初始化（`new HabitRecord() {{ ... }}`），改用普通字段赋值
   - 修复：更新 `HabitViewModel` 的 `isTodayCompleted()` → `getTodayRecord()` 返回 LiveData

2. **day-31/study.md** — `NoteRepository` 示例代码使用了 `.allowMainThreadQueries()`，且 DAO 操作直接在主线程执行
   - 修复：移除 `.allowMainThreadQueries()`，改为使用 `ExecutorService` 在子线程执行
   - 修复：数据库创建示例也移除了 `.allowMainThreadQueries()`

### 中等问题

3. **day-38/study.md** — 注释"这里在子线程的回调中"具有误导性，Retrofit 的 Callback 默认在主线程回调
   - 修复：改为"Retrofit 的 Callback 默认在主线程回调，可直接更新 UI"

4. **day-46/study.md** — `TodoAdapter` 没有处理点击事件，CheckBox 无法交互
   - 修复：添加 `OnTodoClickListener` 回调接口，在 `onBindViewHolder` 中绑定点击事件
   - 修复：`setTodos()` 添加 null 检查
   - 修复：更新 `MainActivity` 中 Adapter 的创建，传入点击监听器

5. **day-52/review.md** — `HabitAdapter` 中直接强转 Context 为 MainActivity 调用 `isTodayCompleted()`
   - 修复：移除强转和主线程查询逻辑，改为由 Fragment 通过 LiveData 更新状态

### review.md 同步更新

- **day-51/review.md** — 参考答案同步更新为 LiveData 版本，添加"同步 DAO 查询在主线程执行"到常见错误
- **day-46/review.md** — 参考答案已包含正确的点击回调实现，无需修改

---

## 内容规范速查

编写时参考 `COURSE_RULES.md`，核心原则：
1. 先讲"是什么/怎么用"，再讲"为什么"
2. 每个概念必须配Swift/JS对比
3. 代码必须完整可运行
4. 练习必须是功能实现题，有明确验收标准
5. 周末项目必须有验收checklist

---

## 变更日志

课程结构修改和代码修订的完整记录见 [CHANGELOG.md](./CHANGELOG.md)。
