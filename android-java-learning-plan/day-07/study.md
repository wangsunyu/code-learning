# Day 07（周末项目）：命令行版图书管理系统

## 学习目标

1. 综合运用 Week 1 所学的全部 Java 基础知识：类、继承/接口、集合、异常、控制流。
2. 理解如何将一个真实需求拆解为多个类和职责边界。
3. 完成一个可独立运行、有交互反馈的命令行项目。

## 前置知识

- Day 01 ~ Day 06 的全部内容。
- 会创建 Java 文件、编译（`javac`）、运行（`java`）。

---

## 项目需求

实现一个**命令行图书管理系统**（Library Management System），支持以下功能：

1. **添加图书**：输入书名、作者、ISBN，保存到系统中。
2. **删除图书**：根据 ISBN 删除图书。
3. **查询图书**：根据书名关键字模糊搜索（不区分大小写）。
4. **借阅图书**：根据 ISBN 将图书标记为"已借出"。
5. **归还图书**：根据 ISBN 将图书标记为"可借阅"。
6. **列出所有图书**：展示系统中所有图书的状态。
7. **退出程序**。

### 数据要求

- 一本书包含：`title`（书名）、`author`（作者）、`isbn`（唯一标识）、`borrowed`（是否已借出）。
- ISBN 是图书的唯一标识，不允许重复。
- 内存中存储即可（不需要文件持久化）。

---

## 类设计参考

建议拆分为 3 个类：

### 1. `Book.java`

代表一本图书。可以用 `class` 或 `record`（如果你已经学了 record）。

```java
public class Book {
    private String title;
    private String author;
    private String isbn;
    private boolean borrowed;

    // 构造器、getter、setter、toString
}
```

### 2. `Library.java`

负责管理图书集合，封装所有业务逻辑。

```java
public class Library {
    // 用 HashMap<isbn, Book> 存储图书，方便按 ISBN 查找
    private Map<String, Book> books = new HashMap<>();

    public void addBook(Book book) { ... }
    public void removeBook(String isbn) { ... }
    public List<Book> searchByTitle(String keyword) { ... }
    public void borrowBook(String isbn) { ... }
    public void returnBook(String isbn) { ... }
    public List<Book> listAllBooks() { ... }
}
```

### 3. `LibraryApp.java`

命令行交互入口，负责打印菜单、读取用户输入、调用 `Library` 的方法。

```java
public class LibraryApp {
    public static void main(String[] args) {
        // 循环显示菜单，直到用户选择退出
    }
}
```

---

## 与 Swift / JS 的对比

| 概念 | Java 实现 | Swift / JS 对比 |
|------|-----------|-----------------|
| 数据模型 | `class Book` + getter/setter | Swift 用 `struct` 更简洁；JS 直接用对象字面量 |
| 集合选择 | `HashMap<String, Book>` | Swift 用 `[String: Book]`；JS 用 `Map` |
| 异常处理 | 自定义 `RuntimeException` 子类 | Swift 用 `throw`/`catch`；JS 用 `throw`/`try-catch` |
| 命令行交互 | `Scanner` + `while(true)` | Swift 用 `readLine()`；JS 用 `readline` 模块 |

---

## 异常处理建议

定义一个自定义异常，在业务规则被破坏时抛出：

```java
public class LibraryException extends RuntimeException {
    public LibraryException(String message) {
        super(message);
    }
}
```

使用场景：
- 添加图书时 ISBN 已存在 → `throw new LibraryException("该 ISBN 已存在");`
- 借阅图书时 ISBN 不存在 → `throw new LibraryException("图书不存在");`
- 借阅图书时已经借出 → `throw new LibraryException("该图书已被借出");`

在 `LibraryApp` 中统一 `try-catch` 并打印错误信息。

---

## 完整参考实现

参考实现位于 `examples/weekly-demo/` 目录下，包含：
- `Book.java`
- `Library.java`
- `LibraryException.java`
- `LibraryApp.java`

你可以先**不看参考代码**，自己尝试实现，遇到困难再对照。

---

## 常见坑点

1. **ISBN 重复没有校验**：添加图书前要先检查 `books.containsKey(isbn)`。
2. **`searchByTitle` 大小写敏感**：应该用 `.toLowerCase()` 统一转换后再比较。
3. **`Scanner.nextInt()` 后接 `Scanner.nextLine()` 的换行符问题**：
   ```java
   int choice = scanner.nextInt();
   scanner.nextLine(); //  consume the leftover newline
   ```
   如果不consume，下一次 `nextLine()` 会读到空字符串。
4. **删除图书时没有判断是否存在**：应该先查后删，或返回是否删除成功。
5. **`listAllBooks` 直接返回内部 `Map` 的 values**：注意返回的是引用，但在这个简单项目中可以接受。更安全的做法是返回 `new ArrayList<>(books.values())`。

---

## 今日作业

见 `exercises.md`。
