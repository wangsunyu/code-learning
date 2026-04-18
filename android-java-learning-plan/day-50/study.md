# Day 50（项目实战 Day 1）：需求分析与模块设计

## 学习目标

1. 学会将一个完整的 App 需求拆解为可开发的功能模块。
2. 理解项目的数据模型设计。
3. 能够画出简单的模块结构图。

## 前置知识

- Day 43-49：Jetpack 全套组件

---

## 项目介绍：习惯追踪 App

本项目是一个完整的习惯追踪应用，帮助用户记录每日习惯完成情况，查看统计数据。

### 核心功能

1. **习惯列表**：展示所有习惯，显示今日完成状态
2. **添加/编辑习惯**：创建新习惯，设置名称、图标、颜色
3. **打卡功能**：点击习惯标记今日已完成/未完成
4. **统计页面**：查看周/月打卡统计（柱状图）
5. **设置页面**：切换夜间模式、清除数据

### 数据模型

```java
@Entity(tableName = "habits")
public class Habit {
    @PrimaryKey(autoGenerate = true)
    public int id;
    
    public String name;      // 习惯名称
    public String icon;      // 图标名称（如 "run", "read"）
    public int color;        // 颜色（如 0xFF6200EE）
    public long createdAt;   // 创建时间
}

@Entity(tableName = "records")
public class HabitRecord {
    @PrimaryKey(autoGenerate = true)
    public int id;
    
    public int habitId;      // 关联的习惯 ID
    public long date;        // 记录日期（当天 0 点的时间戳）
    public boolean completed;// 是否完成
}
```

### 模块结构

```
app/
├── data/
│   ├── Habit.java          // 实体类
│   ├── HabitRecord.java    // 记录实体
│   ├── HabitDao.java       // DAO 接口
│   ├── HabitDatabase.java  // Room Database
│   ├── HabitRepository.java// 仓库层
│   └── HabitViewModel.java // ViewModel
├── ui/
│   ├── MainActivity.java   // 主 Activity（底部导航）
│   ├── HabitListFragment.java    // 习惯列表
│   ├── AddHabitFragment.java     // 添加习惯
│   ├── StatsFragment.java        // 统计页面
│   ├── SettingsFragment.java     // 设置页面
│   └── adapter/
│       └── HabitAdapter.java // RecyclerView Adapter
└── util/
    └── DateUtil.java       // 日期工具类
```

### 与 Swift/JS 的对比

| 设计环节 | Android | iOS | 前端 |
|---------|---------|-----|------|
| 数据持久化 | Room (SQLite) | Core Data | localStorage/IndexedDB |
| 图表绘制 | 自定义 View (Canvas) | Charts 库 | ECharts/Chart.js |
| 主题切换 | AppCompat DayNight | UIUserInterfaceStyle | CSS variables |

---

## 今日任务

1. 在 Android Studio 中创建新项目 `HabitTracker`
2. 添加必要依赖（Room、Navigation、Material、Glide）
3. 创建数据模型（Habit、HabitRecord）
4. 设计数据库 Schema（DAO、Database）

---

## 常见坑点

1. **表关系设计错误**：`habitId` 应该关联 `Habit.id`，但不需要外键约束（简化设计）。
2. **日期存储格式**：用 `long` 存储当天 0 点的时间戳，便于按天查询。
3. **颜色存储**：用 `int` 存储 ARGB 值，不要存字符串。

---

## 今日作业

见 `exercises.md`。
