package edu.whu.minispring.context;

import edu.whu.minispring.annotation.Destroy;
import edu.whu.minispring.annotation.Init;
import edu.whu.minispring.annotation.Monitored;
import edu.whu.minispring.aop.JdkProxyFactory;
import edu.whu.minispring.aop.ProxyFactory;
import edu.whu.minispring.exception.BeanException;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import static edu.whu.minispring.scope.ScopeType.SINGLETON;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class MiniApplicationContextAopTest {
    @Test
    void t11InjectsAndReusesTheProxyWhileManagingTheOriginalTarget() {
        List<MonitoredService> targets = new ArrayList<>();
        ProxyFactory proxies = target -> {
            if (target instanceof MonitoredService service) {
                assertEquals(1, service.initializations);
                targets.add(service);
                return createProxy(service);
            }
            return target;
        };

        MonitoredService target;
        try (MiniApplicationContext context = new MiniApplicationContext(proxies)) {
            context.register("service", MonitoredService.class, SINGLETON);
            context.register("client", Client.class, SINGLETON);
            context.start();

            Client client = context.getBean(Client.class);
            Operations injected = client.operations();
            assertTrue(Proxy.isProxyClass(injected.getClass()));
            assertSame(injected, context.getBean("service"));
            assertSame(injected, context.getBean(Operations.class));

            assertEquals("完成", client.execute());
            target = targets.getFirst();
            assertEquals(List.of("log-enter", "timer-start", "target", "timer-end", "log-exit"), target.trace);

            BeanException failure = assertThrows(BeanException.class, () -> context.getBean(MonitoredService.class));
            assertTrue(failure.getMessage().contains(MonitoredService.class.getSimpleName()), failure::getMessage);
            assertTrue(failure.getMessage().contains(Operations.class.getSimpleName()), failure::getMessage);
            assertSame(injected, context.getBean(Operations.class));
            assertSame(injected, context.getBean("service"));
            assertEquals(1, targets.size());
            assertEquals(0, target.destructions);
        }

        assertEquals(1, target.destructions);
    }

    @Test
    void retriesAfterProxyCreationFailsBeforeCachingTheSingleton() {
        List<MonitoredService> targets = new ArrayList<>();
        BeanException proxyFailure = new BeanException("首次代理创建失败");
        ProxyFactory proxies = target -> {
            MonitoredService service = (MonitoredService) target;
            assertEquals(1, service.initializations);
            targets.add(service);
            if (targets.size() == 1) {
                throw proxyFailure;
            }
            return createProxy(service);
        };

        try (MiniApplicationContext context = new MiniApplicationContext(proxies)) {
            context.register("service", MonitoredService.class, SINGLETON);
            context.start();

            assertSame(proxyFailure, assertThrows(BeanException.class, () -> context.getBean(Operations.class)));
            assertEquals(1, targets.size());
            assertEquals(1, targets.getFirst().destructions);

            Operations recovered = context.getBean(Operations.class);
            assertTrue(Proxy.isProxyClass(recovered.getClass()));
            assertSame(recovered, context.getBean("service"));
            assertEquals(2, targets.size());
            assertNotSame(targets.getFirst(), targets.getLast());
            assertEquals(0, targets.getLast().destructions);
        }

        assertEquals(1, targets.getFirst().destructions);
        assertEquals(1, targets.getLast().destructions);
    }

    private static Object createProxy(MonitoredService service) {
        return new JdkProxyFactory(service.trace::add).createProxyIfNecessary(service);
    }

    public interface Operations {
        String execute();
    }

    public record Client(Operations operations) {
        public String execute() {
            return operations.execute();
        }
    }

    public static final class MonitoredService implements Operations {
        private final List<String> trace = new ArrayList<>();
        private int initializations;
        private int destructions;

        @Init
        public void initialize() {
            initializations++;
        }

        @Override
        @Monitored
        public String execute() {
            trace.add("target");
            return "完成";
        }

        @Destroy
        public void releaseTarget() {
            destructions++;
        }
    }
}
