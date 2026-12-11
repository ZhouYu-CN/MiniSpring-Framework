package edu.whu.minispring.aop;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import edu.whu.minispring.annotation.Monitored;
import edu.whu.minispring.exception.BeanException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JdkProxyFactoryTest {
    private static final List<String> EXPECTED_TRACE = List.of("log-enter", "timer-start", "target", "timer-end",
            "log-exit");

    private final List<String> events = new ArrayList<>();
    private final JdkProxyFactory factory = new JdkProxyFactory(events::add);
    private final GreetingService target = new GreetingService(events);

    @Test
    void t09RunsTheChainOncePerCallAndSkipsUnmonitoredOverload() {
        Greeting proxy = (Greeting) factory.createProxyIfNecessary(target);
        assertTrue(Proxy.isProxyClass(proxy.getClass()));

        assertEquals("你好，小林", proxy.greet("小林"));
        assertEquals(EXPECTED_TRACE, events);
        assertEquals(1, target.calls);

        events.clear();
        assertEquals("你好，小周", proxy.greet("小周"));
        assertEquals(EXPECTED_TRACE, events);
        assertEquals(2, target.calls);

        events.clear();
        assertEquals("你好", proxy.greet());
        assertTrue(events.isEmpty());
    }

    @Test
    void t10PropagatesTheOriginalExceptionAfterBothInterceptorsExit() {
        Greeting proxy = (Greeting) factory.createProxyIfNecessary(target);
        IllegalStateException thrown = assertThrows(IllegalStateException.class, proxy::fail);

        assertSame(target.failure, thrown);
        assertEquals(EXPECTED_TRACE, events);
        assertEquals(1, target.calls);
    }

    @Test
    void monitorsMethodsExposedThroughASuperclassInterface() {
        Greeting proxy = (Greeting) factory.createProxyIfNecessary(new GreetingService(events) {
        });

        assertEquals("你好，小林", proxy.greet("小林"));
        assertEquals(EXPECTED_TRACE, events);
    }

    @Test
    void skipsObjectMethodsAndKeepsProxyIdentity() {
        Object proxy = factory.createProxyIfNecessary(target);
        assertTrue(proxy.equals(proxy));
        assertEquals(System.identityHashCode(proxy), proxy.hashCode());
        assertEquals(target.toString(), proxy.toString());
        assertTrue(events.isEmpty());
    }

    @Test
    void returnsTheOriginalObjectWhenNoMethodIsMonitored() {
        Object plain = new Object();
        assertSame(plain, new JdkProxyFactory().createProxyIfNecessary(plain));
    }

    @Test
    void rejectsMonitoredTargetsWithoutAnInterface() {
        BeanException failure = assertThrows(BeanException.class,
                () -> factory.createProxyIfNecessary(new MissingInterface()));
        assertTrue(failure.getMessage().contains(MissingInterface.class.getName()));
    }

    @Test
    void reportsMonitoredMethodsMissingFromTheInterface() {
        BeanException failure = assertThrows(BeanException.class,
                () -> factory.createProxyIfNecessary(new MissingMethod()));
        assertTrue(failure.getMessage().contains("unreachable"));
    }

    interface Greeting {
        String greet(String name);

        String greet();

        void fail();
    }

    static class GreetingService implements Greeting {
        private final List<String> events;
        private final IllegalStateException failure = new IllegalStateException("业务异常");
        private int calls;

        GreetingService(List<String> events) {
            this.events = events;
        }

        @Override
        @Monitored
        public String greet(String name) {
            calls++;
            events.add("target");
            return "你好，" + name;
        }

        @Override
        public String greet() {
            return "你好";
        }

        @Override
        @Monitored
        public void fail() {
            calls++;
            events.add("target");
            throw failure;
        }
    }

    static final class MissingInterface {
        @Monitored
        public void run() {
        }
    }

    static final class MissingMethod implements Runnable {
        @Override
        public void run() {
        }

        @Monitored
        public void unreachable() {
        }
    }
}
