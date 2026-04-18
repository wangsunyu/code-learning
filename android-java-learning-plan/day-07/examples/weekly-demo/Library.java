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
