package edu.whu.demo.library;

import java.util.Objects;

import edu.whu.minispring.annotation.Monitored;

/** 图书借还服务：借阅委托模板工作流，归还委托馆藏图书，借阅方法启用代理监控。 */
public final class LibraryService implements LibraryOperations {
    private final AbstractBorrowWorkflow workflow;
    private final BookStore books;

    public LibraryService(AbstractBorrowWorkflow workflow, BookStore books) {
        this.workflow = Objects.requireNonNull(workflow, "workflow");
        this.books = Objects.requireNonNull(books, "books");
    }

    @Override
    @Monitored
    public BorrowRecord borrow(BorrowRequest request) {
        return workflow.borrow(request);
    }

    @Override
    public void returnBook(String bookId) {
        books.get(bookId).returnBook();
    }
}
