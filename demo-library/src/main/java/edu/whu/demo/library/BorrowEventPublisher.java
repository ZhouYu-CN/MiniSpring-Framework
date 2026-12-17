package edu.whu.demo.library;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** 同步发布借阅成功事件，依次调用已订阅的通知与审计监听器。 */
public final class BorrowEventPublisher {
    private final List<BorrowListener> listeners = new ArrayList<>();

    public void addListener(BorrowListener listener) {
        Objects.requireNonNull(listener, "listener");
        if (listeners.contains(listener)) {
            throw new IllegalArgumentException("监听器不能重复订阅: " + listener.getClass().getName());
        }
        listeners.add(listener);
    }

    public void publish(BorrowSucceededEvent event) {
        Objects.requireNonNull(event, "event");
        for (BorrowListener listener : List.copyOf(listeners)) {
            listener.onBorrowSucceeded(event);
        }
    }

    public int getListenerCount() {
        return listeners.size();
    }
}
