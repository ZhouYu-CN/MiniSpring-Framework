package edu.whu.demo.venue;

import edu.whu.minispring.annotation.Monitored;
import edu.whu.minispring.annotation.Qualifier;

/** 保存活动的场地记录，并将同一份回执发送给负责人、返回给调用方。 */
public final class VenueService implements VenueOperations {
    private final VenueStore store;
    private final NoticeSender sender;

    public VenueService(VenueStore store, @Qualifier("emailNotice") NoticeSender sender) {
        this.store = store;
        this.sender = sender;
    }

    @Override
    @Monitored
    public String reserve(String activityId, String room, String leader) {
        String registration = activityId + ":" + room;
        store.save(registration);
        String receipt = "场地已登记:" + registration;
        sender.send(leader, receipt);
        return receipt;
    }

    @Override
    public int getRegisteredCount() {
        return store.getRegisteredCount();
    }
}
