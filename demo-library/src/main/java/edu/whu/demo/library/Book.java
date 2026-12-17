package edu.whu.demo.library;

import java.util.Objects;

/** 图书领域对象：保存编号、书名和当前状态，并把状态相关行为委托给 BookState。 */
public final class Book {
    private final String bookId;
    private final String title;
    private BookState state;

    public Book(String bookId, String title, BookState initialState) {
        this.bookId = Objects.requireNonNull(bookId, "bookId");
        this.title = Objects.requireNonNull(title, "title");
        this.state = Objects.requireNonNull(initialState, "initialState");
    }

    public String getBookId() {
        return bookId;
    }

    public String getTitle() {
        return title;
    }

    public BookState getState() {
        return state;
    }

    /** 写入已由当前状态规则计算出的下一状态。 */
    void changeState(BookState nextState) {
        this.state = Objects.requireNonNull(nextState, "nextState");
    }

    /** 归还：由当前状态对象决定下一状态或拒绝，成功后写入新状态。 */
    public void returnBook() {
        changeState(state.returnBook(bookId));
    }
}
