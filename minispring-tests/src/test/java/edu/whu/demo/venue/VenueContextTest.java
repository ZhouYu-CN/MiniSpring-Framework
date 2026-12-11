package edu.whu.demo.venue;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import edu.whu.demo.venue.RecordingNoticeSender.SentNotice;
import edu.whu.minispring.aop.JdkProxyFactory;
import edu.whu.minispring.context.MiniApplicationContext;

import static edu.whu.minispring.scope.ScopeType.SINGLETON;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VenueContextTest {
    @Test
    void t14AndV02RunRegistrationOnceThroughTheContainerProxy() {
        List<String> trace = new ArrayList<>();
        try (var context = new MiniApplicationContext(new JdkProxyFactory(trace::add))) {
            context.register("venueStore", VenueStore.class, SINGLETON);
            context.register("campusNotice", CampusNoticeSender.class, SINGLETON);
            context.register("emailNotice", EmailNoticeSender.class, SINGLETON);
            context.register("venueService", VenueService.class, SINGLETON);
            context.start();

            VenueOperations service = context.getBean(VenueOperations.class);
            assertTrue(Proxy.isProxyClass(service.getClass()));
            assertSame(service, context.getBean(VenueOperations.class));
            assertSame(service, context.getBean("venueService"));

            String receipt = service.reserve("A-801", "教学楼 201", "小林");

            assertEquals("场地已登记:A-801:教学楼 201", receipt);
            assertEquals(List.of("A-801:教学楼 201"), context.getBean(VenueStore.class).getRecords());
            assertEquals(List.of(new SentNotice("小林", receipt)),
                    context.getBean(EmailNoticeSender.class).getSentNotices());
            assertTrue(context.getBean(CampusNoticeSender.class).getSentNotices().isEmpty());
            assertEquals(List.of("log-enter", "timer-start", "timer-end", "log-exit"), trace);

            trace.clear();
            assertEquals(1, service.getRegisteredCount());
            assertTrue(trace.isEmpty());
        }
    }
}
