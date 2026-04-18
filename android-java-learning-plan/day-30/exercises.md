# Day 30 课后练习

## 练习 1：SQLite 笔记数据库（必做）

使用 SQLiteOpenHelper 创建一个笔记数据库，完成增删改查。

### 需求

1. 创建 `NoteDbHelper` 和 `NoteDao`。
2. Note 表结构：id、title、content、create_time。
3. 实现：
   - 添加笔记
   - 查询所有笔记（按时间倒序）
   - 更新笔记
   - 删除笔记
4. 在 Activity 中测试所有操作，用 RecyclerView 展示列表。

### 验收标准

- [ ] 能正确创建数据库和表
- [ ] 增删改查功能正常
- [ ] 列表能正确显示数据

---

## 练习 2：搜索功能（选做）

在笔记列表上方添加搜索框，根据标题关键字搜索笔记。

### 要求

- 使用 SQL LIKE 语句实现模糊搜索。
- 搜索时实时更新列表。

---

## 提交方式

截图运行效果 + NoteDbHelper.java + NoteDao.java + Activity 代码发送给我。
