# 第九天课后练习

## 练习 1：OkHttp GET 请求
使用 OkHttp 请求一个公开的测试 API（如 `https://jsonplaceholder.typicode.com/posts/1`），在日志中打印返回的 JSON 字符串。要求使用异步回调 `enqueue()`。

## 练习 2：JSON 解析
给定以下 JSON 数组：
```json
[
  {"id":1, "title":"Learn Java", "completed":false},
  {"id":2, "title":"Learn Android", "completed":true}
]
```
定义对应的 `Todo` POJO 类，使用 Gson 解析该数组为 `List<Todo>`，并打印每个 todo 的标题。

## 练习 3：POST 请求
使用 OkHttp 向 `https://httpbin.org/post` 发送一个 POST 请求，提交 JSON 数据 `{"username":"admin","password":"123456"}`。在回调中解析响应体并打印服务器回显的内容。

## 练习 4：主线程切换
在练习 1 的基础上，将解析后的 `title` 显示到 Activity 的 TextView 中。要求在回调内部正确切回主线程，不能抛出线程异常。

## 练习 5：网络异常处理
为练习 1 添加完整的异常处理：
1. 网络不可用（无 WiFi/数据）时 Toast 提示 "请检查网络"。
2. 服务器返回 404 时提示 "资源不存在"。
3. 请求超时（10 秒）时提示 "请求超时"。
