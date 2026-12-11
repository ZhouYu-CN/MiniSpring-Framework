package edu.whu.demo.venue;

import java.util.ArrayList;
import java.util.List;

/** 按登记顺序保存场地记录，查询时返回只读快照。 */
public final class VenueStore {
    private final List<String> records = new ArrayList<>();

    public void save(String registration) {
        records.add(registration);
    }

    public int getRegisteredCount() {
        return records.size();
    }

    public List<String> getRecords() {
        return List.copyOf(records);
    }
}
