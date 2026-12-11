package edu.whu.demo.venue;

/** 向活动负责人发送场地登记回执。 */
public interface NoticeSender {
    void send(String recipient, String message);
}
