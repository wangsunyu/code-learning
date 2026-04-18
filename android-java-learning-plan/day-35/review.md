# Day 35 评分标准与参考答案

## 评分维度（满分 100 分 + 扩展 10 分）

| 维度 | 权重 | 说明 |
|------|------|------|
| 笔记 CRUD | 30% | 增删改查是否全部实现 |
| Room 使用 | 20% | Entity、DAO、Database 是否正确 |
| 搜索功能 | 20% | 搜索是否正确实现，是否有防抖 |
| 图片附件 | 15% | 图片选择、保存、缩略图显示是否正确 |
| 界面设计 | 15% | 布局是否整洁，交互是否友好 |
| 扩展加分 | +10 | 分类功能、导出功能 |

---

## Note.java 参考答案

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
    private String imagePath;

    @ColumnInfo(name = "update_time")
    private long updateTime;

    public Note(String title, String content, String imagePath, long updateTime) {
        this.title = title;
        this.content = content;
        this.imagePath = imagePath;
        this.updateTime = updateTime;
    }

    // getter 和 setter
    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getImagePath() { return imagePath; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }
    public long getUpdateTime() { return updateTime; }
    public void setUpdateTime(long updateTime) { this.updateTime = updateTime; }
}
```

---

## 常见错误提醒

1. **Room 主线程查询**：大量数据查询导致 ANR，应在子线程执行。
2. **图片路径保存为绝对路径**：应用重新安装后路径可能变化，应使用相对路径或重新生成。
3. **删除笔记时没有删除图片文件**：导致文件残留，占用存储空间。
4. **搜索没有防抖**：每次输入都查询数据库，导致频繁刷新和卡顿。
5. **Bitmap 没有采样直接加载**：大图作为缩略图会导致 OOM。
