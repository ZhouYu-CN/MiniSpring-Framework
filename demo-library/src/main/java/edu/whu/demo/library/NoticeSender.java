package edu.whu.demo.library;

/** 借阅成功通知渠道的抽象，由邮件实现或短信适配器实现。 */
public interface NoticeSender {
    void send(String recipient, String message);
}
