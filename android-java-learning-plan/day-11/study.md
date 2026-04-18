# Day 11：Java IO 基础 — 文件读写、字节流/字符流

## 学习目标

1. 掌握 Java 中文件读写的常用方式。
2. 理解字节流和字符流的区别。
3. 能独立完成文件的复制、读取和写入操作。

## 前置知识

- Day 01 ~ Day 10 的全部内容。

---

## 1. File 类

`File` 类代表文件或目录的路径，不表示文件内容。

```java
import java.io.File;

File file = new File("data.txt");
System.out.println(file.exists());       // 是否存在
System.out.println(file.isFile());       // 是否是文件
System.out.println(file.isDirectory());  // 是否是目录
System.out.println(file.getAbsolutePath()); // 绝对路径
System.out.println(file.length());       // 文件大小（字节）
```

---

## 2. 字节流（InputStream / OutputStream）

用于读写二进制数据（图片、视频、任何文件）。

### 2.1 FileInputStream / FileOutputStream

```java
// 复制文件
public static void copyFile(String srcPath, String destPath) throws IOException {
    try (InputStream in = new FileInputStream(srcPath);
         OutputStream out = new FileOutputStream(destPath)) {

        byte[] buffer = new byte[1024];
        int len;
        while ((len = in.read(buffer)) != -1) {
            out.write(buffer, 0, len);
        }
    }
}
```

### 2.2 BufferedInputStream / BufferedOutputStream

带缓冲区的字节流，减少系统调用次数，提高性能。

```java
try (BufferedInputStream bis = new BufferedInputStream(new FileInputStream("src.zip"));
     BufferedOutputStream bos = new BufferedOutputStream(new FileOutputStream("dest.zip"))) {
    byte[] buffer = new byte[1024];
    int len;
    while ((len = bis.read(buffer)) != -1) {
        bos.write(buffer, 0, len);
    }
}
```

---

## 3. 字符流（Reader / Writer）

用于读写文本数据，自动处理字符编码。

### 3.1 FileReader / FileWriter

```java
// 读取文本文件
public static String readTextFile(String path) throws IOException {
    StringBuilder sb = new StringBuilder();
    try (Reader reader = new FileReader(path)) {
        char[] buffer = new char[1024];
        int len;
        while ((len = reader.read(buffer)) != -1) {
            sb.append(buffer, 0, len);
        }
    }
    return sb.toString();
}
```

### 3.2 BufferedReader / BufferedWriter

```java
// 逐行读取
public static void readLines(String path) throws IOException {
    try (BufferedReader br = new BufferedReader(new FileReader(path))) {
        String line;
        while ((line = br.readLine()) != null) {
            System.out.println(line);
        }
    }
}
```

### 3.3 指定编码

`FileReader` 使用系统默认编码，跨平台可能出问题。推荐用 `InputStreamReader` 指定编码：

```java
try (BufferedReader br = new BufferedReader(
        new InputStreamReader(new FileInputStream("data.txt"), "UTF-8"))) {
    String line;
    while ((line = br.readLine()) != null) {
        System.out.println(line);
    }
}
```

---

## 4. 字节流 vs 字符流

| 特性 | 字节流 | 字符流 |
|------|--------|--------|
| 基类 | `InputStream` / `OutputStream` | `Reader` / `Writer` |
| 处理单位 | byte | char |
| 适用场景 | 二进制文件（图片、视频） | 文本文件 |
| 编码处理 | 不处理 | 自动处理（或指定编码） |
| 缓冲类 | `BufferedInputStream` | `BufferedReader` |

**Android 开发建议**：
- 读取本地配置文件、JSON → 字符流
- 复制图片、APK 文件 → 字节流
- 网络请求数据 → 通常先用字节流读取，再按编码转为字符串

---

## 5. 完整示例：配置文件读取器

文件路径：`examples/ConfigReader.java`

```java
import java.io.*;
import java.util.HashMap;
import java.util.Map;

public class ConfigReader {

    public static Map<String, String> readConfig(String path) {
        Map<String, String> config = new HashMap<>();
        File file = new File(path);
        if (!file.exists()) {
            System.out.println("配置文件不存在: " + path);
            return config;
        }

        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;  // 跳过空行和注释
                }
                String[] parts = line.split("=", 2);
                if (parts.length == 2) {
                    config.put(parts[0].trim(), parts[1].trim());
                }
            }
        } catch (IOException e) {
            System.err.println("读取配置失败: " + e.getMessage());
        }
        return config;
    }

    public static void writeConfig(String path, Map<String, String> config) {
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(path))) {
            for (Map.Entry<String, String> entry : config.entrySet()) {
                bw.write(entry.getKey() + "=" + entry.getValue());
                bw.newLine();
            }
        } catch (IOException e) {
            System.err.println("写入配置失败: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        // 写入测试配置
        Map<String, String> config = new HashMap<>();
        config.put("app_name", "MyApp");
        config.put("version", "1.0.0");
        config.put("debug", "true");
        writeConfig("app.config", config);

        // 读取并打印
        Map<String, String> read = readConfig("app.config");
        for (Map.Entry<String, String> entry : read.entrySet()) {
            System.out.println(entry.getKey() + " = " + entry.getValue());
        }
    }
}
```

---

## 6. Stream API（Java 8）

Java 8 引入了 Stream API，让你可以用链式操作处理集合，代码更简洁。

### 6.1 常用操作

```java
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

List<String> names = Arrays.asList("Tom", "Jerry", "Bob", "Alice");

// filter：过滤
List<String> longNames = names.stream()
    .filter(name -> name.length() > 3)
    .collect(Collectors.toList());
// 结果：[Jerry, Alice]

// map：转换
List<Integer> nameLengths = names.stream()
    .map(String::length)
    .collect(Collectors.toList());
// 结果：[3, 5, 3, 5]

// reduce：聚合
int totalLength = names.stream()
    .mapToInt(String::length)
    .sum();
// 结果：16

// 链式组合
List<String> result = names.stream()
    .filter(name -> name.length() > 3)
    .map(String::toUpperCase)
    .collect(Collectors.toList());
// 结果：[JERRY, ALICE]
```

### 6.2 Stream vs 传统循环

| 场景 | 传统 for | Stream |
|------|----------|--------|
| 过滤 + 转换 | 5~10 行 | 1 行链式调用 |
| 可读性 | 需要阅读完整循环体 | 意图直观 |
| 并行处理 | 手动多线程 | `.parallelStream()` |

### 对比速查

| 概念 | Java Stream | Objective-C | JavaScript |
|------|-------------|-------------|------------|
| 过滤 | `.filter()` | `-[NSArray filteredArrayUsingPredicate:]` | `.filter()` |
| 映射 | `.map()` | `-[NSArray valueForKey:]` | `.map()` |
| 汇总 | `.reduce()` / `.sum()` | `-[NSArray valueForKeyPath:@"@sum.xxx"]` | `.reduce()` |
| 排序 | `.sorted()` | `-[NSArray sortedArrayUsingComparator:]` | `.sort()` |

---

## 7. 常见坑点

1. **忘记关闭流**：导致文件句柄泄漏。用 try-with-resources 自动关闭。
2. **使用 `FileReader` 不指定编码**：在 Windows 上可能是 GBK，Linux/Mac 上是 UTF-8，导致中文乱码。
3. **字节流读文本文件**：读取到的 byte[] 需要按编码转为 String，否则中文乱码。
4. **逐字符读取大文件**：效率极低，应使用缓冲区。
5. **路径分隔符硬编码**：Windows 用 `\`，Linux/Mac 用 `/`。应使用 `File.separator`。
6. **Stream 只能消费一次**：Stream 被 `collect()` 或 `forEach()` 后就不能再次使用，需要重新创建。

---

## 8. 今日作业

见 `exercises.md`。
