package edu.whu.demo.library;

/** 借阅成功后同步发布的事件，携带本次借阅记录。 */
public record BorrowSucceededEvent(BorrowRecord record) {
}
