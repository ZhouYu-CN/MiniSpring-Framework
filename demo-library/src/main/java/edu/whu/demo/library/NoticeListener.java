package edu.whu.demo.library;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** 借阅成功事件的通知监听器：只依赖 NoticeSender，不关心具体是邮件还是短信。 */
public final class NoticeListener implements BorrowListener {
    private final NoticeSender sender;
    private final List<BorrowSucceededEvent> receivedEvents = new ArrayList<>();

    public NoticeListener(NoticeSender sender) {
        this.sender = Objects.requireNonNull(sender, "sender");
    }

    @Override
    public void onBorrowSucceeded(BorrowSucceededEvent event) {
        Objects.requireNonNull(event, "event");
        receivedEvents.add(event);
        BorrowRecord record = event.record();
        sender.send(record.borrowerId(), "借阅成功:" + record.bookId() + ":" + record.days() + "天");
    }

    public List<BorrowSucceededEvent> getReceivedEvents() {
        return List.copyOf(receivedEvents);
    }

    public int getReceivedCount() {
        return receivedEvents.size();
    }
}
