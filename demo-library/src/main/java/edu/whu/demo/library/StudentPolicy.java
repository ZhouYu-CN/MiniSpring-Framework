package edu.whu.demo.library;

/** 学生借阅策略：借期 14 天。 */
public final class StudentPolicy implements BorrowPolicy {
    @Override
    public int loanDays() {
        return 14;
    }
}
