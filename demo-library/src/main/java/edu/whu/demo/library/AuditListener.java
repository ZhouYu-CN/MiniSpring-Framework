package edu.whu.demo.library;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** 借阅成功事件的审计监听器：保存收到的借阅记录作为审计轨迹。 */
public final class AuditListener implements BorrowListener {
    private final List<BorrowRecord> auditedRecords = new ArrayList<>();

    @Override
    public void onBorrowSucceeded(BorrowSucceededEvent event) {
        Objects.requireNonNull(event, "event");
        auditedRecords.add(event.record());
    }

    public List<BorrowRecord> getAuditedRecords() {
        return List.copyOf(auditedRecords);
    }

    public int getAuditCount() {
        return auditedRecords.size();
    }
}
