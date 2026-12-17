package edu.whu.demo.library;

/** 已借出状态：允许归还并恢复在架状态，拒绝再次借阅。 */
public final class BorrowedState implements BookState {
    BorrowedState() {
    }

    @Override
    public String name() {
        return "BORROWED";
    }

    @Override
    public BookState borrow(String bookId) {
        throw BookState.reject(bookId, this, "借阅");
    }

    @Override
    public BookState returnBook(String bookId) {
        return BookState.AVAILABLE;
    }
}
