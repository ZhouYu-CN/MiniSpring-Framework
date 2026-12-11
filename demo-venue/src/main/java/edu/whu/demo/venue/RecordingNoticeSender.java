package edu.whu.demo.venue;

import java.util.ArrayList;
import java.util.List;

/** 两种模拟渠道共用记录逻辑，每个发送器独立保存自己的发送历史。 */
public abstract class RecordingNoticeSender implements NoticeSender {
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
