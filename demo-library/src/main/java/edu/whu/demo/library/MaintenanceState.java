package edu.whu.demo.library;

/** 维修中状态：借阅和归还都被拒绝，状态保持不变。 */
public final class MaintenanceState implements BookState {
    MaintenanceState() {
    }

    @Override
    public String name() {
        return "MAINTENANCE";
    }

    @Override
    public BookState borrow(String bookId) {
        throw BookState.reject(bookId, this, "借阅");
    }

    @Override
    public BookState returnBook(String bookId) {
        throw BookState.reject(bookId, this, "归还");
    }
}
