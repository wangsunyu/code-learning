# Day 36 课后练习

## 练习 1：用 OkHttp 请求天气数据（必做）

使用 OkHttp 请求一个免费的天气 API，解析并显示温度和城市。

### 需求

1. 使用 OkHttp 发起异步 GET 请求到免费天气 API（如 `https://api.openweathermap.org` 或 mock API）。
2. 在子线程中解析返回的 JSON（先用字符串打印）。
3. 将结果传递到主线程，用 TextView 显示城市名和温度。
4. 处理网络错误，用 Toast 提示用户。

### 免费测试 API

```
https://jsonplaceholder.typicode.com/posts/1
```

返回示例：
```json
{
  "userId": 1,
  "id": 1,
  "title": "sunt aut facere...",
  "body": "quia et suscipit..."
}
```

可以先用这个测试 API，显示 title。

---

## 练习 2：POST 请求提交表单（选做）

使用 OkHttp 发起 POST 请求，提交用户名和密码到测试接口。

### 要求

- 使用 FormBody 构造表单数据。
- 在 onResponse 中打印服务器返回结果。

---

## 提交方式

截图运行效果 + OkHttp 请求代码 + Activity 代码发送给我。
