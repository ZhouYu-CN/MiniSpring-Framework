package edu.whu.demo.library;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SmsNoticeAdapterTest {
    @Test
    void t17AdapterCallsThirdPartyPushTextOnceAndCompletesOnTrue() {
        LegacySmsClient client = new LegacySmsClient();
        SmsNoticeAdapter adapter = new SmsNoticeAdapter(client);

        adapter.send("13800000000", "借阅成功:B-001:14天");

        assertEquals(1, client.getPushCount());
        assertEquals(List.of(new LegacySmsClient.PushedText("13800000000", "借阅成功:B-001:14天")),
                client.getPushedTexts());
    }

    @Test
    void l08AdapterMapsFalseResultToNotificationExceptionWithoutChangingThirdPartyComponent() throws Exception {
        LegacySmsClient client = new LegacySmsClient(() -> false);
        SmsNoticeAdapter adapter = new SmsNoticeAdapter(client);

        NotificationException failure = assertThrows(NotificationException.class,
                () -> adapter.send("13800000000", "借阅成功:B-001:14天"));

        assertTrue(failure.getMessage().contains("13800000000"), failure::getMessage);
        assertEquals(1, client.getPushCount());
        assertEquals(List.of(new LegacySmsClient.PushedText("13800000000", "借阅成功:B-001:14天")),
                client.getPushedTexts());

        // 第三方公开声明保持任务书约定：final 类，唯一 public 构造器，public boolean pushText(String, String)。
        assertTrue(Modifier.isPublic(LegacySmsClient.class.getModifiers()));
        assertTrue(Modifier.isFinal(LegacySmsClient.class.getModifiers()));
        assertEquals(1, LegacySmsClient.class.getConstructors().length);
        Method pushText = LegacySmsClient.class.getMethod("pushText", String.class, String.class);
        assertTrue(Modifier.isPublic(pushText.getModifiers()));
        assertEquals(boolean.class, pushText.getReturnType());
        assertEquals(List.of(pushText), List.of(LegacySmsClient.class.getDeclaredMethods()).stream()
                .filter(method -> Modifier.isPublic(method.getModifiers()))
                .toList());
    }

    @Test
    void adapterCanReplaceEmailInNoticeListenerWithoutChangingListenerOrWorkflow() {
        LegacySmsClient client = new LegacySmsClient();
        SmsNoticeAdapter adapter = new SmsNoticeAdapter(client);
        NoticeListener listener = new NoticeListener(adapter);
        BorrowRecord record = new BorrowRecord("S-01", "B-001", 14);

        listener.onBorrowSucceeded(new BorrowSucceededEvent(record));

        assertEquals(1, client.getPushCount());
        assertEquals(List.of(new LegacySmsClient.PushedText("S-01", "借阅成功:B-001:14天")),
                client.getPushedTexts());
        assertEquals(1, listener.getReceivedCount());
    }
}
