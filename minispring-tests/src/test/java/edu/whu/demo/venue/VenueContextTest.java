package edu.whu.demo.venue;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import edu.whu.demo.venue.RecordingNoticeSender.SentNotice;
import edu.whu.minispring.aop.JdkProxyFactory;
import edu.whu.minispring.context.MiniApplicationContext;
import edu.whu.minispring.exception.BeanException;
import edu.whu.minispring.metrics.BeanAccessStats;
import edu.whu.minispring.scope.ScopeType;

import static edu.whu.minispring.scope.ScopeType.PROTOTYPE;
import static edu.whu.minispring.scope.ScopeType.SINGLETON;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VenueContextTest {
    @Test
    void t11AndT13KeepTheInjectedProxyAfterAFailedConcreteLookup() {
        try (var context = new MiniApplicationContext()) {
            registerVenue(context, SINGLETON);
            context.register("venueClient", VenueClient.class, SINGLETON);
            context.start();

            // 仅请求一次客户端，场地服务、存储器和通知组件由容器递归装配。
            VenueOperations injected = context.getBean(VenueClient.class).service();
            assertTrue(Proxy.isProxyClass(injected.getClass()));
            assertEquals(new BeanAccessStats(1, 1, 0), context.getBeanAccessStats());

            BeanException failure = assertThrows(BeanException.class, () -> context.getBean(VenueService.class));
            assertTrue(failure.getMessage().contains(VenueOperations.class.getSimpleName()), failure::getMessage);
            assertEquals(new BeanAccessStats(2, 1, 1), context.getBeanAccessStats());

            assertSame(injected, context.getBean("venueService"));
            assertEquals("场地已登记:A-801:教学楼 201", injected.reserve("A-801", "教学楼 201", "小林"));
            assertEquals(1, injected.getRegisteredCount());
            assertEquals(new BeanAccessStats(3, 2, 1), context.getBeanAccessStats());
        }
    }

    @Test
    void t13KeepsProxiedPrototypeServicesAndTheirStoresIndependent() {
        try (var context = new MiniApplicationContext()) {
            registerVenue(context, PROTOTYPE);
            context.start();

            VenueOperations first = context.getBean(VenueOperations.class);
            VenueOperations second = context.getBean(VenueOperations.class);
            assertTrue(Proxy.isProxyClass(first.getClass()));
            assertTrue(Proxy.isProxyClass(second.getClass()));
            assertNotSame(first, second);

            first.reserve("A-802", "报告厅", "小周");
            assertEquals(1, first.getRegisteredCount());
            assertEquals(0, second.getRegisteredCount());
            assertEquals(new BeanAccessStats(2, 2, 0), context.getBeanAccessStats());
        }
    }

    @Test
    void t14AndV02RunRegistrationOnceThroughTheContainerProxy() {
        List<String> trace = new ArrayList<>();
        try (var context = new MiniApplicationContext(new JdkProxyFactory(trace::add))) {
            registerVenue(context, SINGLETON);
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

    private static void registerVenue(MiniApplicationContext context, ScopeType serviceAndStoreScope) {
        context.register("venueStore", VenueStore.class, serviceAndStoreScope);
        context.register("campusNotice", CampusNoticeSender.class, SINGLETON);
        context.register("emailNotice", EmailNoticeSender.class, SINGLETON);
        context.register("venueService", VenueService.class, serviceAndStoreScope);
    }

    public record VenueClient(VenueOperations service) {}
}
