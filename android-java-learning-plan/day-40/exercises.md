# Day 40 课后练习

## 练习 1：用 Glide 加载网络图片列表（必做）

使用 RecyclerView 展示一个带图片的新闻列表，图片使用 Glide 加载。

### 需求

1. 创建 `News` 类：`title`、`imageUrl`。
2. 创建新闻列表项布局：左侧图片（100dp × 100dp），右侧标题。
3. 使用 Glide 加载网络图片。
4. 至少展示 6 条新闻数据。
5. 图片加载时显示 placeholder，加载失败显示 error 图。

### 图片 URL 示例

```
https://picsum.photos/200/200?random=1
https://picsum.photos/200/200?random=2
...
```

---

## 练习 2：圆形头像（选做）

在列表中为每个新闻添加一个圆形头像，使用 Glide 的 `circleCrop()`。

---

## 提交方式

截图运行效果 + Adapter 代码 + Activity 代码发送给我。
