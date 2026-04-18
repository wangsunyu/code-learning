# Day 32 习题讲解与评分标准

## 评分维度（练习 1：保存文本到文件）

| 维度 | 权重 | 说明 |
|------|------|------|
| 文件写入 | 35% | 是否能正确保存文本到文件 |
| 文件读取 | 30% | 是否能正确读取并显示 |
| 文件删除 | 20% | 是否能正确删除文件 |
| 异常处理 | 15% | 是否处理了 IO 异常 |

---

## FileHelper.java 参考答案

```java
public class FileHelper {
    private Context context;

    public FileHelper(Context context) {
        this.context = context;
    }

    public void saveToFile(String filename, String content) throws IOException {
        FileOutputStream fos = context.openFileOutput(filename, Context.MODE_PRIVATE);
        fos.write(content.getBytes());
        fos.close();
    }

    public String readFromFile(String filename) throws IOException {
        FileInputStream fis = context.openFileInput(filename);
        BufferedReader reader = new BufferedReader(new InputStreamReader(fis));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            sb.append(line).append("\n");
        }
        fis.close();
        return sb.toString();
    }

    public boolean deleteFile(String filename) {
        return context.deleteFile(filename);
    }
}
```

---

## 常见错误提醒

1. **没有关闭流**：导致文件句柄泄漏。
2. **没有处理 IOException**：文件不存在时读取会崩溃。
3. **文件路径写死为外部存储**：在 Android 10+ 上会失败。
4. **MODE_PRIVATE 和 MODE_APPEND 混淆**：PRIVATE 会覆盖，APPEND 会追加。
5. **没有判断文件是否存在**：读取前没有检查，导致异常。
