package edu.whu.demo.library;

/** 表示通知渠道发送失败，例如第三方短信接口返回 false。 */
public class NotificationException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public NotificationException(String message) {
        super(message);
    }

    public NotificationException(String message, Throwable cause) {
        super(message, cause);
    }
}
