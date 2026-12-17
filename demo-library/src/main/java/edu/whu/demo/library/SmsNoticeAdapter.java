package edu.whu.demo.library;

import java.util.Objects;

/** 适配器：把 NoticeSender 调用转换为第三方 LegacySmsClient.pushText，并映射失败结果。 */
public final class SmsNoticeAdapter implements NoticeSender {
    private final LegacySmsClient client;

    public SmsNoticeAdapter(LegacySmsClient client) {
        this.client = Objects.requireNonNull(client, "client");
    }

    @Override
    public void send(String recipient, String message) {
        if (!client.pushText(recipient, message)) {
            throw new NotificationException("短信发送失败: recipient=" + recipient);
        }
    }
}
