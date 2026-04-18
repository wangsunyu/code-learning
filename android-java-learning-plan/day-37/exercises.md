# Day 37 课后练习

## 练习 1：用 Gson 解析用户信息（必做）

创建一个用户数据模型，用 Gson 解析 JSON。

### 需求

1. 创建 `User` 类：包含 `id`、`name`、`email`、`address`（嵌套对象，包含 `city` 和 `street`）。
2. 给定 JSON：
   ```json
   {
     "id": 1,
     "name": "Alice",
     "email": "alice@example.com",
     "address": {
       "city": "Beijing",
       "street": "Main Street"
     }
   }
   ```
3. 用 Gson 解析为 User 对象。
4. 打印用户的姓名和城市。

---

## 练习 2：解析列表数据（选做）

解析一个用户列表 JSON：

```json
[
  {"id": 1, "name": "Alice"},
  {"id": 2, "name": "Bob"},
  {"id": 3, "name": "Charlie"}
]
```

### 要求

- 使用 Gson 的 TypeToken 解析为 `List<User>`。
- 遍历列表并打印所有用户名。

---

## 提交方式

User.java + 解析代码发送给我。
