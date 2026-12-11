package edu.whu.minispring.context;

import edu.whu.minispring.annotation.Monitored;
import edu.whu.minispring.aop.JdkProxyFactory;
import edu.whu.minispring.exception.BeanException;
import edu.whu.minispring.metrics.BeanAccessStats;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;

import static edu.whu.minispring.scope.ScopeType.PROTOTYPE;
import static edu.whu.minispring.scope.ScopeType.SINGLETON;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MiniApplicationContextMetricsTest {
    @Test
    void t12CountsNameAndTypeLookupsAndKeepsEarlierSnapshotsUnchanged() {
        try (MiniApplicationContext context = new MiniApplicationContext()) {
            registerService(context);
            context.start();
            BeanAccessStats initial = context.getBeanAccessStats();

            StatusService service = context.getBean(StatusService.class);
            assertSame(service, context.getBean("statusService"));
            BeanAccessStats beforeFailure = context.getBeanAccessStats();

            BeanException failure = assertThrows(BeanException.class, () -> context.getBean("missing"));
            assertTrue(failure.getMessage().contains("missing"));
            BeanAccessStats current = context.getBeanAccessStats();

            assertEquals(new BeanAccessStats(0, 0, 0), initial);
            assertEquals(new BeanAccessStats(2, 2, 0), beforeFailure);
            assertEquals(new BeanAccessStats(3, 2, 1), current);
            assertEquals(current, context.getBeanAccessStats());
        }
    }

    @Test
    void t13CountsOnlyExternalLookupsAndPreservesProxyAndPrototypeBehavior() {
        try (MiniApplicationContext context = new MiniApplicationContext(new JdkProxyFactory(event -> { }))) {
            registerService(context);
            context.register("prototype", Prototype.class, PROTOTYPE);
            context.start();

            StatusService service = context.getBean(StatusService.class);
            assertEquals(new BeanAccessStats(1, 1, 0), context.getBeanAccessStats());
            assertTrue(Proxy.isProxyClass(service.getClass()));
            assertEquals("ready", service.status());
            assertEquals(new BeanAccessStats(1, 1, 0), context.getBeanAccessStats());

            Prototype first = context.getBean(Prototype.class);
            Prototype second = assertInstanceOf(Prototype.class, context.getBean("prototype"));
            assertNotSame(first, second);
            assertEquals(new BeanAccessStats(3, 3, 0), context.getBeanAccessStats());
        }
    }

    @Test
    void countsEachLookupRejectedInNewAndClosedStates() {
        try (MiniApplicationContext context = new MiniApplicationContext()) {
            context.register("source", Source.class, SINGLETON);
            assertEquals(new BeanAccessStats(0, 0, 0), context.getBeanAccessStats());

            assertTrue(assertThrows(BeanException.class, () -> context.getBean("source"))
                    .getMessage().contains("NEW"));
            assertEquals(new BeanAccessStats(1, 0, 1), context.getBeanAccessStats());
            assertTrue(assertThrows(BeanException.class, () -> context.getBean(Source.class))
                    .getMessage().contains("NEW"));
            assertEquals(new BeanAccessStats(2, 0, 2), context.getBeanAccessStats());

            context.start();
            assertEquals(new BeanAccessStats(2, 0, 2), context.getBeanAccessStats());
            context.close();
            assertEquals(new BeanAccessStats(2, 0, 2), context.getBeanAccessStats());

            assertTrue(assertThrows(BeanException.class, () -> context.getBean("source"))
                    .getMessage().contains("CLOSED"));
            assertEquals(new BeanAccessStats(3, 0, 3), context.getBeanAccessStats());
            assertTrue(assertThrows(BeanException.class, () -> context.getBean(Source.class))
                    .getMessage().contains("CLOSED"));
            assertEquals(new BeanAccessStats(4, 0, 4), context.getBeanAccessStats());
        }
    }

    @Test
    void eachContextKeepsItsOwnCounters() {
        try (MiniApplicationContext first = new MiniApplicationContext();
             MiniApplicationContext second = new MiniApplicationContext()) {
            first.register("source", Source.class, SINGLETON);
            first.start();
            second.start();

            first.getBean(Source.class);
            assertEquals(new BeanAccessStats(0, 0, 0), second.getBeanAccessStats());
            assertThrows(BeanException.class, () -> second.getBean("source"));
            assertEquals(new BeanAccessStats(1, 1, 0), first.getBeanAccessStats());
            assertEquals(new BeanAccessStats(1, 0, 1), second.getBeanAccessStats());
        }
    }

    private static void registerService(MiniApplicationContext context) {
        context.register("source", Source.class, SINGLETON);
        context.register("store", StatusStore.class, SINGLETON);
        context.register("statusService", DefaultStatusService.class, SINGLETON);
    }

    public static final class Source {
        String status() {
            return "ready";
        }
    }

    public static final class StatusStore {
        private final Source source;

        public StatusStore(Source source) {
            this.source = source;
        }
    }

    public interface StatusService {
        String status();
    }

    public static final class DefaultStatusService implements StatusService {
        private final StatusStore store;

        public DefaultStatusService(StatusStore store) {
            this.store = store;
        }

        @Override
        @Monitored
        public String status() {
            return store.source.status();
        }
    }

    public static final class Prototype {
    }
}
