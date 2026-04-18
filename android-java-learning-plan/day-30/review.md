# Day 30 习题讲解与评分标准

## 评分维度（练习 1：SQLite 笔记数据库）

| 维度 | 权重 | 说明 |
|------|------|------|
| 数据库创建 | 25% | SQLiteOpenHelper 是否正确实现 |
| CRUD 操作 | 40% | 增删改查是否正确实现 |
| Cursor 处理 | 20% | 是否正确遍历和关闭 Cursor |
| 列表展示 | 15% | RecyclerView 是否正确显示数据 |

---

## Note.java

```java
public class Note {
    private long id;
    private String title;
    private String content;
    private long createTime;

    public Note(long id, String title, String content, long createTime) {
        this.id = id;
        this.title = title;
        this.content = content;
        this.createTime = createTime;
    }

    public long getId() { return id; }
    public String getTitle() { return title; }
    public String getContent() { return content; }
    public long getCreateTime() { return createTime; }
}
```

---

## 常见错误提醒

1. **Cursor 没有关闭**：导致内存泄漏，必须使用 cursor.close()。
2. **getColumnIndex 返回 -1**：列名拼写错误或不存在。
3. **在主线程做大量数据库操作**：会导致 ANR，应放到子线程。
4. **数据库版本升级没有处理**：修改表结构后必须增加 version 并处理 onUpgrade。
5. **SQL 注入风险**：拼接用户输入到 SQL 中，应使用参数化查询。
