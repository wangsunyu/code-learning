# 第八天课后练习

## 练习 1：SharedPreferences 封装
封装一个 `SettingsManager` 类，提供以下方法：
- `setUsername(String username)`
- `getUsername()`
- `setDarkMode(boolean enabled)`
- `isDarkMode()`
所有写入使用 `apply()`，并确保 Context 使用 `getApplicationContext()`。

## 练习 2：SQLite 基础操作
使用 `SQLiteOpenHelper` 创建一个 `TodoDbHelper`，包含一张 `todos` 表：
- `id` (INTEGER PRIMARY KEY AUTOINCREMENT)
- `title` (TEXT)
- `completed` (INTEGER，0/1)
实现增删改查四个方法：`addTodo()`、`getAllTodos()`、`updateTodo()`、`deleteTodo()`。

## 练习 3：文件读写
编写一个方法 `saveLog(String content)`，将日志内容追加写入应用内部存储的 `logs/app_log.txt` 文件中。再编写 `readLogs()` 读取全部内容并返回 String。

## 练习 4：事务批量插入
向 `todos` 表中批量插入 1000 条测试数据。对比"逐条插入"和"事务批量插入"的耗时差异。

## 练习 5：存储方案选型
为以下场景选择最合适的存储方案，并说明理由：
1. 保存用户是否首次启动的标记
2. 保存用户拍摄的照片原图
3. 保存一个包含 500 条记录的通讯录
4. 保存用户登录后的 JWT Token（需加密）
