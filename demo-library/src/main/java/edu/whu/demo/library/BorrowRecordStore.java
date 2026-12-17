package edu.whu.demo.library;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** 内存借阅记录存储：只保存成功借阅产生的记录。 */
public final class BorrowRecordStore {
    private final List<BorrowRecord> records = new ArrayList<>();

    public void add(BorrowRecord record) {
        records.add(Objects.requireNonNull(record, "record"));
    }

    public List<BorrowRecord> getRecords() {
        return List.copyOf(records);
    }

    public int count() {
        return records.size();
    }
}
