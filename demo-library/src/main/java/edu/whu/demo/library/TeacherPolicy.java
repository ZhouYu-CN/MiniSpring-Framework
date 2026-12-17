package edu.whu.demo.library;

/** 教师借阅策略：借期 30 天。 */
public final class TeacherPolicy implements BorrowPolicy {
    @Override
    public int loanDays() {
        return 30;
    }
}
