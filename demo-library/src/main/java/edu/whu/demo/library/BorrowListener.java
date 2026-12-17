package edu.whu.demo.library;

/** 借阅成功事件的监听器，由业务模块实现，不依赖框架事件总线。 */
public interface BorrowListener {
    void onBorrowSucceeded(BorrowSucceededEvent event);
}
