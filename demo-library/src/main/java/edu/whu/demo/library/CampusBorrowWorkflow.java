package edu.whu.demo.library;

/** 校园借阅流程：覆盖借期计算步骤，委托策略路由按身份选择学生或教师策略。 */
public final class CampusBorrowWorkflow extends AbstractBorrowWorkflow {
    public CampusBorrowWorkflow(BookStore books, BorrowRecordStore records,
                                BorrowPolicyRouter policies, BorrowEventPublisher publisher) {
        super(books, records, policies, publisher);
    }

    @Override
    protected int resolveLoanDays(BorrowRequest request) {
        return policyRouter().select(request.borrowerType()).loanDays();
    }
}
