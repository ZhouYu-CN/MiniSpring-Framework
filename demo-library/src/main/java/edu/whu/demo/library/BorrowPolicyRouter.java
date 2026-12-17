package edu.whu.demo.library;

import edu.whu.minispring.annotation.Qualifier;

/** 按每次请求的借阅者身份选择借期策略，两个候选策略通过 @Qualifier 注入。 */
public final class BorrowPolicyRouter {
    private final BorrowPolicy studentPolicy;
    private final BorrowPolicy teacherPolicy;

    public BorrowPolicyRouter(@Qualifier("studentPolicy") BorrowPolicy studentPolicy,
                              @Qualifier("teacherPolicy") BorrowPolicy teacherPolicy) {
        this.studentPolicy = studentPolicy;
        this.teacherPolicy = teacherPolicy;
    }

    public BorrowPolicy select(BorrowerType type) {
        if (type == null) {
            throw new IllegalArgumentException("借阅者身份不能为空");
        }
        return switch (type) {
            case STUDENT -> studentPolicy;
            case TEACHER -> teacherPolicy;
        };
    }
}
