package edu.whu.demo.library;

import java.util.ArrayList;
import java.util.List;

/** 模拟邮件渠道：只记录接收者与内容，不发送真实邮件。 */
public final class EmailNoticeSender implements NoticeSender {
    public record SentNotice(String recipient, String message) {
    }

    private final List<SentNotice> sentNotices = new ArrayList<>();

    @Override
    public void send(String recipient, String message) {
        sentNotices.add(new SentNotice(recipient, message));
    }

    public List<SentNotice> getSentNotices() {
        return List.copyOf(sentNotices);
    }

    public int getSendCount() {
        return sentNotices.size();
    }
}
