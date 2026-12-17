package edu.whu.demo.library;

/**
 * 图书状态对象。每个状态决定借阅或归还后的下一状态，或者拒绝当前操作。
 * 状态方法只计算并返回下一状态，不直接修改图书；借阅在借期计算完成后才由图书写入。
 */
public sealed interface BookState permits AvailableState, BorrowedState, MaintenanceState {
    BookState AVAILABLE = new AvailableState();
    BookState BORROWED = new BorrowedState();
    BookState MAINTENANCE = new MaintenanceState();

    String name();

    BookState borrow(String bookId);

    BookState returnBook(String bookId);

    static IllegalStateException reject(String bookId, BookState current, String operation) {
        return new IllegalStateException("图书 " + bookId + " 当前状态为 " + current.name()
                + "，不允许执行" + operation);
    }
}
