# Android + Java 10天快速入门

> 面向有 8 年以上开发经验的资深开发者，快速建立 Android 和 Java 的基础认知，为后续 2 个月进阶学习计划打下坚实基础。
> > 学习节奏：每天 2 小时，共 10 天。

---

## 整体路线

| 阶段 | 天数 | 主题 | 核心产出 |
|------|------|------|----------|
| Java 速成 | Day 01-03 | 语法、OOP、集合泛型 | 掌握 Java 与主流语言的差异，能独立编写 Java 程序 |
| Android 入门 | Day 04-06 | 环境搭建、四大组件、基础 UI | 能搭建环境并写出有界面的 App |
| Android 核心 | Day 07-09 | RecyclerView、数据存储、网络请求 | 掌握移动开发三大核心能力 |
| 综合实战 | Day 10 | 待办事项 App | 一个完整的可运行项目 |

---

## 每日内容

### Day 01：Java 基础语法速通
- Java 类型系统、自动装箱拆箱、控制流、异常处理
- 方法重载/重写/可变参数
- 值传递的本质辨析
- **产出**：类型陷阱分析 + StringBuilder 性能对比代码

### Day 02：面向对象基础
- 类与对象、访问修饰符、static/final
- 继承、多态、抽象类与接口
- 内部类与匿名内部类的内存泄漏风险
- **产出**：Shape 图形系统 + SafeHandler 示例

### Day 03：Java 集合框架与泛型基础
- List/Set/Map 家族与底层数据结构
- 泛型类型擦除与 PECS 原则
- HashMap 源码核心逻辑
- **产出**：手写 LRU 缓存 + List 性能基准测试

### Day 04：Android 开发环境搭建与项目结构
- Android Studio、SDK、Gradle 配置
- 项目目录结构、AndroidManifest.xml 解析
- APK 构建与部署流程
- **产出**：第一个 HelloWorld App + 自定义 Application

### Day 05：Android 四大组件与 Activity 生命周期
- Activity/Service/BroadcastReceiver/ContentProvider 职责边界
- Activity 完整生命周期与状态保存
- Intent 显式/隐式跳转与传值
- **产出**：生命周期日志追踪 + Parcelable 传值示例

### Day 06：Android 基础 UI — 布局与常用控件
- LinearLayout、RelativeLayout、ConstraintLayout
- TextView、EditText、Button、ImageView、ScrollView
- dp/sp/px 单位体系与屏幕适配
- **产出**：登录界面布局 + Spannable 富文本示例

### Day 07：RecyclerView 列表展示
- Adapter + ViewHolder + LayoutManager 架构
- ViewHolder 四级缓存机制
- 多 ViewType、DiffUtil、网格布局
- **产出**：联系人列表 Adapter（含点击删除动画）

### Day 08：Android 数据存储基础
- SharedPreferences 适用场景与 apply/commit 陷阱
- SQLite 数据库建表与 CRUD
- 内部/外部文件存储与 Scoped Storage
- **产出**：SettingsManager 封装 + TodoDbHelper

### Day 09：Android 网络请求基础
- HTTP GET/POST、请求头、响应码
- OkHttp 同步/异步请求
- JSON 解析（org.json + Gson）
- 主线程限制与线程切换
- **产出**：OkHttp GET/POST 请求 + Gson 解析示例

### Day 10：综合实战 — 待办事项 App
- 整合 RecyclerView + SQLite + ConstraintLayout
- 实现添加/完成/删除/持久化四大功能
- （选做）网络同步与数据导出
- **产出**：一个完整可运行的 Todo App

---

## 学完这 10 天后，你应该具备

1. **Java 基础能力**：能看懂和编写标准的 Java 代码，理解 OOP 和集合框架。
2. **Android 环境熟悉**：能独立搭建开发环境，创建项目，部署到真机。
3. **UI 开发能力**：能使用 ConstraintLayout 和 RecyclerView 搭建常见界面。
4. **数据与网络基础**：会使用 SQLite 做本地持久化，使用 OkHttp 做网络请求。
5. **项目实战能力**：完成过一个完整的 Android 小项目，对 Android 开发流程有整体认知。

---

## 与后续 2 个月进阶计划的关系

这 10 天快速入门是**预科班**。完成入门后，你将进入为期 8 周（56 天）的进阶学习：

- **Week 1-2**：深入 Java 核心源码与 Android Framework 源码
- **Week 3-4**：Jetpack 架构组件与现代化开发
- **Week 5**：性能优化方法论
- **Week 6**：Binder、JNI、热修复、插件化、组件化
- **Week 7**：测试与 CI/CD 工程化
- **Week 8**：综合实战与面试冲刺

---

## 每日文件夹结构

```
day-XX/
├── study.md          # 当天详细学习内容
├── exercises.md      # 课后练习
├── review.md         # 作业批改标准 + 参考答案
└── examples/         # 可直接运行的示例代码
```

---

## 学习建议

1. **不要跳过代码实践**。有 8 年开发经验的你，看文档会很快，但 Android 有很多平台特有的陷阱，必须手写代码才能遇到。
2. **每天至少编译运行一次示例代码**。环境配置、依赖版本、运行时权限等问题，只有真机/模拟器上才能暴露。
3. **Day 10 的实战项目务必独立完成**。这个项目是你进入进阶阶段前的"入学考试"。
4. **遇到不懂的 API 直接查官方文档**。培养阅读 Android Developer 文档的习惯，比看视频更高效。

---

## 推荐工具

- **IDE**：Android Studio（最新稳定版）
- **JDK**：17（AGP 8.0+ 要求）
- **调试设备**：优先使用真机（小米/华为/OPPO/vivo/三星均可）
- **API 测试**：Postman 或 curl（配合 jsonplaceholder.typicode.com）
