# Day 07 评分标准与参考答案

## 评分维度（满分 100 分 + 扩展 10 分）

| 维度 | 权重 | 说明 |
|------|------|------|
| 功能完整性 | 40% | 7 个核心功能是否全部正确实现 |
| 代码结构 | 25% | 类的划分是否合理，职责是否清晰 |
| 边界处理 | 20% | 异常输入、重复 ISBN、不存在的图书等是否处理 |
| 代码规范 | 15% | 命名、格式、异常处理是否规范 |
| 扩展加分 | +10 | 持久化、排序、批量导入等扩展功能 |

---

## 功能点评分细则（40 分）

| 功能 | 分值 | 评分要点 |
|------|------|----------|
| 添加图书 | 6 分 | ISBN 去重、非空校验、成功提示 |
| 删除图书 | 5 分 | 存在性校验、成功提示 |
| 查询图书 | 6 分 | 模糊匹配、不区分大小写、无结果提示 |
| 借阅图书 | 6 分 | 存在性校验、状态校验、状态变更 |
| 归还图书 | 6 分 | 存在性校验、状态校验、状态变更 |
| 列出所有图书 | 6 分 | 格式整洁、信息完整 |
| 退出程序 | 5 分 | 能正常退出、无崩溃 |

---

## 参考答案

### 项目结构

```
examples/weekly-demo/
├── Book.java
├── Library.java
├── LibraryException.java
└── LibraryApp.java
```

### Book.java

```java
public class Book {
    private String title;
    private String author;
    private String isbn;
    private boolean borrowed;

    public Book(String title, String author, String isbn) {
        this.title = title;
        this.author = author;
        this.isbn = isbn;
        this.borrowed = false;
    }

    public String getTitle() { return title; }
    public String getAuthor() { return author; }
    public String getIsbn() { return isbn; }
    public boolean isBorrowed() { return borrowed; }

    public void setBorrowed(boolean borrowed) { this.borrowed = borrowed; }

    @Override
    public String toString() {
        return String.format("%-20s %-15s %-15s %-10s",
                title, author, isbn, borrowed ? "已借出" : "可借阅");
    }
}
```

### LibraryException.java

```java
public class LibraryException extends RuntimeException {
    public LibraryException(String message) {
        super(message);
    }
}
```

### Library.java

```java
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Library {
    private Map<String, Book> books = new HashMap<>();

    public void addBook(Book book) {
        if (book == null || book.getIsbn() == null || book.getIsbn().isEmpty()) {
            throw new LibraryException("ISBN 不能为空");
        }
        if (books.containsKey(book.getIsbn())) {
            throw new LibraryException("该 ISBN 已存在: " + book.getIsbn());
        }
        books.put(book.getIsbn(), book);
    }

    public void removeBook(String isbn) {
        if (!books.containsKey(isbn)) {
            throw new LibraryException("图书不存在: " + isbn);
        }
        books.remove(isbn);
    }

    public List<Book> searchByTitle(String keyword) {
        List<Book> result = new ArrayList<>();
        String lowerKeyword = keyword.toLowerCase();
        for (Book book : books.values()) {
            if (book.getTitle().toLowerCase().contains(lowerKeyword)) {
                result.add(book);
            }
        }
        return result;
    }

    public void borrowBook(String isbn) {
        Book book = books.get(isbn);
        if (book == null) {
            throw new LibraryException("图书不存在: " + isbn);
        }
        if (book.isBorrowed()) {
            throw new LibraryException("该图书已被借出: " + isbn);
        }
        book.setBorrowed(true);
    }

    public void returnBook(String isbn) {
        Book book = books.get(isbn);
        if (book == null) {
            throw new LibraryException("图书不存在: " + isbn);
        }
        if (!book.isBorrowed()) {
            throw new LibraryException("该图书未被借出: " + isbn);
        }
        book.setBorrowed(false);
    }

    public List<Book> listAllBooks() {
        return new ArrayList<>(books.values());
    }
}
```

### LibraryApp.java

```java
import java.util.List;
import java.util.Scanner;

public class LibraryApp {
    public static void main(String[] args) {
        Library library = new Library();
        Scanner scanner = new Scanner(System.in);

        // 预置一些数据方便测试
        library.addBook(new Book("Java核心技术", "Cay Horstmann", "978-7-111-1"));
        library.addBook(new Book("Effective Java", "Joshua Bloch", "978-0-13-2"));
        library.addBook(new Book("深入理解Java虚拟机", "周志明", "978-7-111-3"));

        while (true) {
            System.out.println("\n===== 图书管理系统 =====");
            System.out.println("1. 添加图书");
            System.out.println("2. 删除图书");
            System.out.println("3. 查询图书");
            System.out.println("4. 借阅图书");
            System.out.println("5. 归还图书");
            System.out.println("6. 列出所有图书");
            System.out.println("0. 退出");
            System.out.print("请选择操作: ");

            int choice = scanner.nextInt();
            scanner.nextLine(); // consume newline

            try {
                switch (choice) {
                    case 1:
                        System.out.print("书名: ");
                        String title = scanner.nextLine();
                        System.out.print("作者: ");
                        String author = scanner.nextLine();
                        System.out.print("ISBN: ");
                        String isbn = scanner.nextLine();
                        library.addBook(new Book(title, author, isbn));
                        System.out.println("图书《" + title + "》添加成功");
                        break;
                    case 2:
                        System.out.print("ISBN: ");
                        library.removeBook(scanner.nextLine());
                        System.out.println("删除成功");
                        break;
                    case 3:
                        System.out.print("书名关键字: ");
                        List<Book> found = library.searchByTitle(scanner.nextLine());
                        if (found.isEmpty()) {
                            System.out.println("未找到相关图书");
                        } else {
                            printHeader();
                            for (Book b : found) {
                                System.out.println(b);
                            }
                        }
                        break;
                    case 4:
                        System.out.print("ISBN: ");
                        library.borrowBook(scanner.nextLine());
                        System.out.println("借阅成功");
                        break;
                    case 5:
                        System.out.print("ISBN: ");
                        library.returnBook(scanner.nextLine());
                        System.out.println("归还成功");
                        break;
                    case 6:
                        List<Book> all = library.listAllBooks();
                        if (all.isEmpty()) {
                            System.out.println("图书馆暂无图书");
                        } else {
                            printHeader();
                            for (Book b : all) {
                                System.out.println(b);
                            }
                        }
                        break;
                    case 0:
                        System.out.println("再见！");
                        scanner.close();
                        return;
                    default:
                        System.out.println("无效选项，请重新输入");
                }
            } catch (LibraryException e) {
                System.out.println("错误: " + e.getMessage());
            }
        }
    }

    private static void printHeader() {
        System.out.printf("%-20s %-15s %-15s %-10s%n", "书名", "作者", "ISBN", "状态");
        System.out.println("---------------------------------------------------------------");
    }
}
```

---

## 常见错误提醒

1. **缺少 `scanner.nextLine()` 消费换行符**：导致读取书名时读到空字符串。
2. **`removeBook` 后直接操作 `Map`**：应该先判断存在性，给出明确错误提示。
3. **查询时大小写敏感**：`"Java".contains("java")` 返回 `false`，必须先转小写。
4. **`listAllBooks` 返回内部引用**：外部调用者可能意外修改集合结构。返回副本更安全。
5. **所有逻辑堆在 `main` 方法里**：没有拆分 `Book` 和 `Library` 类，代码难以维护和测试。
