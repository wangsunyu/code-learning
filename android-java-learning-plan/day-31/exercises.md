# Day 31 课后练习

## 练习 1：Room 版笔记数据库（必做）

将昨天的 SQLite 笔记数据库改为 Room 实现。

### 需求

1. 创建 Note Entity（id、title、content、createTime）。
2. 创建 NoteDao，包含：
   - insert(Note)
   - update(Note)
   - delete(Note)
   - getAllNotes()
   - searchNotes(String keyword)
3. 创建 AppDatabase。
4. 在 Activity 中使用 Room 完成增删改查，用 RecyclerView 展示。

### 验收标准

- [ ] Room 依赖已正确添加
- [ ] 编译通过（Room 会生成实现类）
- [ ] 所有 CRUD 功能正常

---

## 练习 2：数据迁移（选做）

将数据库版本从 1 升级到 2，新增一个 `category` 字段。

### 要求

- 使用 Migration 处理版本升级。
- 已有数据不能丢失。

---

## 提交方式

截图运行效果 + Entity + DAO + Database 代码发送给我。
