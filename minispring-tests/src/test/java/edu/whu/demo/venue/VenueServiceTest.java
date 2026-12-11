package edu.whu.demo.venue;

import java.util.ArrayList;
import java.util.List;

import edu.whu.demo.venue.RecordingNoticeSender.SentNotice;
import edu.whu.minispring.aop.JdkProxyFactory;
import edu.whu.minispring.beans.BeanDefinitionRegistry;
import edu.whu.minispring.beans.DefaultBeanFactory;
import org.junit.jupiter.api.Test;

import static edu.whu.minispring.scope.ScopeType.SINGLETON;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VenueServiceTest {
    @Test
    void v01SavesRegistrationAndEmailsTheReceiptToTheLeader() {
        try (var factory = new DefaultBeanFactory(new BeanDefinitionRegistry())) {
            factory.register("venueStore", VenueStore.class, SINGLETON);
            factory.register("campusNotice", CampusNoticeSender.class, SINGLETON);
            factory.register("emailNotice", EmailNoticeSender.class, SINGLETON);
            factory.register("venueService", VenueService.class, SINGLETON);
            factory.start();

            VenueOperations service = factory.getBean(VenueOperations.class);
            VenueStore store = factory.getBean(VenueStore.class);
            EmailNoticeSender email = factory.getBean(EmailNoticeSender.class);
            CampusNoticeSender campus = factory.getBean(CampusNoticeSender.class);

            assertEquals(0, service.getRegisteredCount());
            String receipt = service.reserve("A-801", "教学楼 201", "小林");

            assertEquals("场地已登记:A-801:教学楼 201", receipt);
            assertEquals(List.of("A-801:教学楼 201"), store.getRecords());
            assertEquals(1, service.getRegisteredCount());
            assertEquals(List.of(new SentNotice("小林", receipt)), email.getSentNotices());
            assertEquals(1, email.getSendCount());
            assertEquals(0, campus.getSendCount());
        }
    }

    @Test
    void savesEachRegistrationBeforeSendingItsNotice() {
        VenueStore store = new VenueStore();
        List<List<String>> recordsAtSend = new ArrayList<>();
        NoticeSender observer = (recipient, message) -> recordsAtSend.add(store.getRecords());
        VenueOperations service = new VenueService(store, observer);

        service.reserve("A-801", "教学楼 201", "小林");
        service.reserve("A-802", "报告厅", "小周");

        assertEquals(List.of(
                List.of("A-801:教学楼 201"),
                List.of("A-801:教学楼 201", "A-802:报告厅")), recordsAtSend);
        assertEquals(2, service.getRegisteredCount());
    }

    @Test
    void monitorsRegistrationAndSkipsTheCountQuery() {
        List<String> events = new ArrayList<>();
        CampusNoticeSender campus = new CampusNoticeSender();
        VenueService target = new VenueService(new VenueStore(), campus);
        VenueOperations proxy = (VenueOperations) new JdkProxyFactory(events::add)
                .createProxyIfNecessary(target);

        String receipt = proxy.reserve("A-802", "报告厅", "小周");
        assertEquals(List.of("log-enter", "timer-start", "timer-end", "log-exit"), events);
        assertEquals(List.of(new SentNotice("小周", receipt)), campus.getSentNotices());

        events.clear();
        assertEquals(1, proxy.getRegisteredCount());
        assertTrue(events.isEmpty());
    }
}
