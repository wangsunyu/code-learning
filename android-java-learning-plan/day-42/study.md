# Day 42（周末项目）：带网络请求的新闻阅读 App v1

## 学习目标

1. 综合运用 Week 6 所学的网络层知识。
2. 结合 Retrofit、Gson、Glide、RecyclerView 完成一个完整的新闻 App。
3. 实现离线缓存功能。

## 前置知识

- Day 36 ~ Day 41 的全部内容。

---

## 项目需求

实现一个**新闻阅读 App**，支持以下功能：

1. **新闻列表**：从网络 API 获取新闻列表，用 RecyclerView 展示（标题 + 图片 + 来源）。
2. **新闻详情**：点击列表项进入详情页，显示完整内容。
3. **图片加载**：使用 Glide 加载新闻缩略图。
4. **下拉刷新**：支持下拉刷新获取最新新闻。
5. **离线缓存**：使用 Room 缓存新闻列表，无网络时显示缓存数据。
6. **网络状态提示**：无网络时显示提示条。

### API 建议

使用 `https://jsonplaceholder.typicode.com/` 或新闻 API（如 NewsAPI）的免费套餐。

如果没有真实新闻 API，可以自己构造模拟数据：

```java
// Mock 数据
List<News> mockNews = Arrays.asList(
    new News(1, "Android 14 新特性", "Google 发布了 Android 14...", "https://picsum.photos/200/200?random=1", "TechNews"),
    new News(2, "Kotlin 2.0 发布", "JetBrains 发布了 Kotlin 2.0...", "https://picsum.photos/200/200?random=2", "DevDaily")
);
```

---

## 技术栈

- Retrofit + Gson：网络请求和 JSON 解析
- Glide：图片加载
- RecyclerView：列表展示
- Room：离线缓存
- SwipeRefreshLayout：下拉刷新

---

## 页面设计

### 主页面

- 顶部：网络状态提示条（无网络时显示）
- 中间：SwipeRefreshLayout + RecyclerView
- 底部：无

### 详情页

- 顶部：新闻标题
- 中间：新闻图片 + 正文内容
- 底部：来源和时间

---

## 完整参考实现

参考实现位于 `examples/weekly-demo/` 目录下。

---

## 常见坑点

1. **SwipeRefreshLayout 和 RecyclerView 冲突**：SwipeRefreshLayout 只能包含一个直接子视图，通常是 RecyclerView。
2. **下拉刷新时数据重复**：刷新前应清空旧数据。
3. **Room 主线程查询**： Room 默认不允许主线程查询，开发时可以用 `allowMainThreadQueries()`，但生产环境应使用子线程或协程。
4. **Glide 加载图片时 RecyclerView 快速滑动**：Glide 会自动取消不可见的加载请求，但如果自定义逻辑可能导致图片错位。
5. **Retrofit baseUrl 拼接错误**：注意 baseUrl 必须以 `/` 结尾。

---

## 今日作业

见 `exercises.md`。
