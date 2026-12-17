package edu.whu.demo.library;

/** 在架可借状态：允许借阅并转为借出状态，拒绝归还。 */
public final class AvailableState implements BookState {
    AvailableState() {
    }

    @Override
    public String name() {
        return "AVAILABLE";
    }

    @Override
    public BookState borrow(String bookId) {
        return BookState.BORROWED;
    }

    @Override
    public BookState returnBook(String bookId) {
        throw BookState.reject(bookId, this, "归还");
    }
}
