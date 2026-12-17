package edu.whu.demo.library;

/** 成功借阅后保存的内存记录。 */
public record BorrowRecord(String borrowerId, String bookId, int days) {
}
