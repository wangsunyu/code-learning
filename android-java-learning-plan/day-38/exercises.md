# Day 38 课后练习

## 练习 1：用 Retrofit 请求文章列表（必做）

使用 Retrofit + Gson 请求文章列表 API。

### 需求

1. 定义 `Post` 数据类：`userId`、`id`、`title`、`body`。
2. 定义 API 接口：
   - `GET("posts")` 获取所有文章
   - `GET("posts/{id}")` 获取单篇文章
3. 使用 `https://jsonplaceholder.typicode.com/` 作为 baseUrl。
4. 在 Activity 中发起异步请求，用 RecyclerView 展示文章列表（只显示 title）。

---

## 练习 2：POST 创建文章（选做）

添加创建文章功能：

1. 添加 `POST("posts")` 接口，用 `@Body Post post` 提交。
2. 在界面上添加输入框和按钮，输入标题和内容后提交。
3. 提交成功后显示 Toast。

---

## 提交方式

截图运行效果 + ApiService.java + Post.java + Activity 代码发送给我。
