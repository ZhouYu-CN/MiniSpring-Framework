package edu.whu.demo.library;

/** 一次借阅请求的领域数据。由调用方直接创建，不注册为 Bean。 */
public record BorrowRequest(String borrowerId, BorrowerType borrowerType, String bookId) {
}
                                    