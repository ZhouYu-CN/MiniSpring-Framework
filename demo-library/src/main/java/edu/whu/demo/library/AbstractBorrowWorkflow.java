package edu.whu.demo.library;

import java.util.Objects;

/**
 * 借阅流程模板：固定“检查状态 → 计算借期 → 写入状态 → 保存记录 → 发布事件”的顺序，
 * 借期计算作为扩展步骤留给具体子类覆盖。
 */
public abstract class AbstractBorrowWorkflow {
    private final BookStore books;
    private final BorrowRecordStore records;
    private final BorrowPolicyRouter policies;
    private final BorrowEventPublisher publisher;

    protected AbstractBorrowWorkflow(BookStore books, BorrowRecordStore records,
                                     BorrowPolicyRouter policies, BorrowEventPublisher publisher) {
        this.books = Objects.requireNonNull(books, "books");
        this.records = Objects.requireNonNull(records, "records");
        this.policies = Objects.requireNonNull(policies, "policies");
        this.publisher = Objects.requireNonNull(publisher, "publisher");
    }

    public final BorrowRecord borrow(BorrowRequest request) {
        Objects.requireNonNull(request, "request");
        Book book = books.get(request.bookId());
        // 先按当前状态判断能否借阅并求出下一状态，拒绝时不会产生任何写入或事件。
        BookState nextState = book.getState().borrow(book.getBookId());
        int days = resolveLoanDays(request);
        book.changeState(nextState);
        BorrowRecord record = new BorrowRecord(request.borrowerId(), request.bookId(), days);
        records.add(record);
        publisher.publish(new BorrowSucceededEvent(record));
        return record;
    }

    protected abstract int resolveLoanDays(BorrowRequest request);

    protected final BorrowPolicyRouter policyRouter() {
        return policies;
    }
}
