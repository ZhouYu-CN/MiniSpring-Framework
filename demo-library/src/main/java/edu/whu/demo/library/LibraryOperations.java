package edu.whu.demo.library;

/** 图书借阅与归还的业务入口，由 MiniSpring 创建并对借阅方法进行监控增强。 */
public interface LibraryOperations {
    BorrowRecord borrow(BorrowRequest request);

    void returnBook(String bookId);
}
