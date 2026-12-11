package edu.whu.demo.venue;

/** 场地登记与登记数量查询的业务入口。 */
public interface VenueOperations {
    String reserve(String activityId, String room, String leader);

    int getRegisteredCount();
}
