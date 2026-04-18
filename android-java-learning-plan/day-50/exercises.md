# Day 50（项目实战 Day 1）课后练习

## 练习：习惯追踪 App 需求分析与项目初始化（必做）

完成习惯追踪 App 的第一步：项目创建和数据模型设计。

### 需求

1. 在 Android Studio 中创建新项目 `HabitTracker`：
   - 选择 Empty Activity 模板
   - 语言选择 Java
   - Minimum SDK: API 24 (Android 7.0)
2. 在 `build.gradle` 中添加依赖：
   - Room、Lifecycle、Navigation、Material、Glide
3. 创建数据模型：
   - `Habit.java`（Entity）：id、name、icon、color、createdAt
   - `HabitRecord.java`（Entity）：id、habitId、date、completed
4. 创建 DAO 接口 `HabitDao`：
   - 查询所有习惯（LiveData）
   - 插入/更新/删除习惯
   - 按 habitId 和 date 查询记录
   - 查询某习惯在某段时间内的记录
5. 创建 `HabitDatabase`（Room Database，单例模式）

### 提示

- `date` 字段存储当天 0 点的时间戳，便于按天查询
- `icon` 字段先用字符串存储（如 "run", "read"），后续用首字母显示
- `color` 用 int 存储 ARGB 值

### 验收标准

- [ ] 项目能成功编译运行
- [ ] Habit 和 HabitRecord 实体类正确创建
- [ ] DAO 接口包含所有必需的查询方法
- [ ] Database 使用单例模式管理
- [ ] 代码结构清晰，文件放在正确的包中

---

## 提交方式

截图项目结构 + Entity + DAO + Database 代码发送给我。
