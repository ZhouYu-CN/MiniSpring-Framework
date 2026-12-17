package edu.whu.demo.library;

/** 借期计算策略，不同借阅者身份返回不同的允许借阅天数。 */
public interface BorrowPolicy {
    int loanDays();
}
