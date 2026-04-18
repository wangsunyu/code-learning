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
