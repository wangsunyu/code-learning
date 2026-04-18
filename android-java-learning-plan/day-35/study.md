# Day 35（周末项目）：一个完整的本地笔记 App

## 学习目标

1. 综合运用 Week 5 所学的数据持久化知识。
2. 结合 RecyclerView、Room、文件存储完成一个完整的 Android 应用。
3. 实现搜索过滤功能。

## 前置知识

- Day 29 ~ Day 34 的全部内容。

---

## 项目需求

实现一个**本地笔记 App**，支持以下功能：

1. **笔记列表**：使用 RecyclerView 展示所有笔记（标题 + 部分内容 + 时间）。
2. **新建笔记**：点击 FAB（浮动按钮）进入新建页面，输入标题和内容。
3. **编辑笔记**：点击列表项进入编辑页面，可以修改和保存。
4. **删除笔记**：长按列表项或点击删除按钮删除笔记。
5. **搜索笔记**：在顶部添加搜索框，实时过滤笔记。
6. **图片附件**：新建笔记时可以选择一张图片作为附件保存到笔记中。

### 技术栈

- Room：笔记数据持久化
- RecyclerView：笔记列表展示
- SharedPreferences：保存用户设置（如列表排序方式）
- 文件存储：保存笔记附件图片

---

## 数据模型

```java
@Entity(tableName = "notes")
public class Note {
    @PrimaryKey(autoGenerate = true)
    private long id;

    @ColumnInfo(name = "title")
    private String title;

    @ColumnInfo(name = "content")
    private String content;

    @ColumnInfo(name = "image_path")
    private String imagePath;  // 图片附件路径

    @ColumnInfo(name = "update_time")
    private long updateTime;
}
```

---

## 页面设计

### 主页面

- 顶部：SearchView 搜索框
- 中间：RecyclerView 笔记列表
- 底部：FloatingActionButton 新建笔记

### 编辑页面

- 标题输入框
- 内容输入框（多行）
- 图片预览（如果有附件）
- "选择图片"按钮
- "保存"按钮

---

## 完整参考实现

参考实现位于 `examples/weekly-demo/` 目录下。

---

## 常见坑点

1. **Room 查询在主线程**：大量数据查询会导致 ANR，后续学习协程/线程处理。
2. **图片路径失效**：应用卸载或缓存清理后，外部存储路径可能失效。应存储到应用私有目录。
3. **搜索时频繁查询数据库**：每次输入都查询数据库效率低，应优化为延迟搜索（如 300ms 防抖）。
4. **RecyclerView 数据更新**：删除/添加后没有正确调用 notify 方法。
5. **图片加载导致 OOM**：没有采样率直接加载大图。

---

## 今日作业

见 `exercises.md`。
