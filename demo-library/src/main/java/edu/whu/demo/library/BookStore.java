package edu.whu.demo.library;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** 内存馆藏：按图书编号保存图书领域对象。 */
public final class BookStore {
    private final Map<String, Book> books = new LinkedHashMap<>();

    public void add(Book book) {
        Objects.requireNonNull(book, "book");
        if (books.putIfAbsent(book.getBookId(), book) != null) {
            throw new IllegalArgumentException("图书已存在: " + book.getBookId());
        }
    }

    public Book get(String bookId) {
        Book book = books.get(bookId);
        if (book == null) {
            throw new IllegalArgumentException("未找到图书: " + bookId);
        }
        return book;
    }

    public Optional<Book> find(String bookId) {
        return Optional.ofNullable(books.get(bookId));
    }

    public List<Book> getAll() {
        return List.copyOf(books.values());
    }

    public int size() {
        return books.size();
    }
}
