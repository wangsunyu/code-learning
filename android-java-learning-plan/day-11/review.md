# Day 11 习题讲解与评分标准

## 评分维度（练习 1：文件复制工具）

| 维度 | 权重 | 说明 |
|------|------|------|
| 功能正确性 | 40% | 是否能正确复制文件 |
| 性能优化 | 30% | 是否使用 BufferedStream 和缓冲区 |
| 异常处理 | 20% | 是否处理了各种异常场景 |
| 用户体验 | 10% | 是否打印了大小和耗时 |

---

## 练习 1 参考答案

```java
import java.io.*;

public class FileCopier {
    public static void copy(String srcPath, String destPath) {
        File srcFile = new File(srcPath);
        if (!srcFile.exists()) {
            System.err.println("源文件不存在: " + srcPath);
            return;
        }

        long startTime = System.currentTimeMillis();
        long totalBytes = 0;

        try (BufferedInputStream bis = new BufferedInputStream(new FileInputStream(srcFile));
             BufferedOutputStream bos = new BufferedOutputStream(new FileOutputStream(destPath))) {

            byte[] buffer = new byte[1024];
            int len;
            while ((len = bis.read(buffer)) != -1) {
                bos.write(buffer, 0, len);
                totalBytes += len;
            }

            long endTime = System.currentTimeMillis();
            System.out.println("复制完成！");
            System.out.println("文件大小: " + totalBytes + " 字节");
            System.out.println("耗时: " + (endTime - startTime) + " 毫秒");

        } catch (FileNotFoundException e) {
            System.err.println("文件未找到: " + e.getMessage());
        } catch (IOException e) {
            System.err.println("IO 错误: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        copy("source.txt", "dest.txt");
    }
}
```

---

## 练习 2 参考答案

```java
import java.io.*;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LogAnalyzer {
    public static void main(String[] args) {
        Map<String, Integer> levelCount = new HashMap<>();
        Pattern pattern = Pattern.compile("\\[(ERROR|WARN|INFO|DEBUG)\\]");

        try (BufferedReader br = new BufferedReader(new FileReader("app.log"))) {
            String line;
            while ((line = br.readLine()) != null) {
                Matcher matcher = pattern.matcher(line);
                if (matcher.find()) {
                    String level = matcher.group(1);
                    levelCount.put(level, levelCount.getOrDefault(level, 0) + 1);
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }

        for (Map.Entry<String, Integer> entry : levelCount.entrySet()) {
            System.out.println(entry.getKey() + ": " + entry.getValue());
        }
    }
}
```

---

## 常见错误提醒

1. **没有用 try-with-resources**：流没有关闭，文件句柄泄漏。
2. **缓冲区太小**：`new byte[1]` 或 `new byte[10]` 效率极低，建议 1024 或 8192。
3. **没有判断源文件是否存在**：直接 new FileInputStream 会抛出 FileNotFoundException。
4. **字符流复制二进制文件**：图片/视频用字符流复制会损坏。
5. **路径写死为 Windows 格式**：应使用 File.separator 或直接用 /（Java 内部会转换）。
