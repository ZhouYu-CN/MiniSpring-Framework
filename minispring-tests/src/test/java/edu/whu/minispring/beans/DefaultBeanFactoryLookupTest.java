package edu.whu.minispring.beans;

import edu.whu.minispring.exception.BeanException;
import org.junit.jupiter.api.Test;

import static edu.whu.minispring.scope.ScopeType.SINGLETON;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class DefaultBeanFactoryLookupTest {
    private final DefaultBeanFactory factory = new DefaultBeanFactory(new BeanDefinitionRegistry());

    @Test
    void t01FindsRegisteredBeanByExactNameAndInterfaceOnDemand() {
        CountingGreeting.constructions = 0;

        factory.register("greeting", CountingGreeting.class, SINGLETON);
        assertEquals(0, CountingGreeting.constructions);
        factory.start();
        assertEquals(0, CountingGreeting.constructions);

        assertInstanceOf(CountingGreeting.class, factory.getBean("greeting"));
        assertEquals(1, CountingGreeting.constructions);
        assertInstanceOf(CountingGreeting.class, factory.getBean(Greeting.class));
    }

    @Test
    void e01RejectsDuplicateRegistrationAndPreservesFirstDefinition() {
        factory.register("greeting", BasicGreeting.class, SINGLETON);

        BeanException error = assertThrows(BeanException.class,
                () -> factory.register("greeting", OtherGreeting.class, SINGLETON));
        assertMessageContains(error, "greeting");

        factory.start();
        assertInstanceOf(BasicGreeting.class, factory.getBean("greeting"));
    }

    @Test
    void rejectsRegistrationAfterStart() {
        factory.start();

        BeanException error = assertThrows(BeanException.class,
                () -> factory.register("greeting", BasicGreeting.class, SINGLETON));
        assertMessageContains(error, "register", "RUNNING");
    }

    @Test
    void rejectsBothLookupsBeforeStart() {
        factory.register("greeting", BasicGreeting.class, SINGLETON);

        BeanException byName = assertThrows(BeanException.class, () -> factory.getBean("greeting"));
        BeanException byType = assertThrows(BeanException.class, () -> factory.getBean(Greeting.class));
        assertMessageContains(byName, "getBean", "NEW");
        assertMessageContains(byType, "getBean", "NEW");
    }

    @Test
    void rejectsRepeatedStart() {
        factory.start();

        BeanException error = assertThrows(BeanException.class, factory::start);
        assertMessageContains(error, "start", "RUNNING");
    }

    @Test
    void reportsMissingNameAndType() {
        factory.register("greeting", BasicGreeting.class, SINGLETON);
        factory.start();

        BeanException byName = assertThrows(BeanException.class, () -> factory.getBean("Greeting"));
        BeanException byType = assertThrows(BeanException.class, () -> factory.getBean(Runnable.class));
        assertMessageContains(byName, "Greeting");
        assertMessageContains(byType, "Runnable");
    }

    @Test
    void reportsAmbiguousTypeAndCandidateNames() {
        factory.register("firstGreeting", BasicGreeting.class, SINGLETON);
        factory.register("secondGreeting", OtherGreeting.class, SINGLETON);
        factory.start();

        BeanException error = assertThrows(BeanException.class, () -> factory.getBean(Greeting.class));
        assertMessageContains(error, "Greeting", "firstGreeting", "secondGreeting");
    }

    private static void assertMessageContains(BeanException error, String... fragments) {
        for (String fragment : fragments) {
            assertTrue(error.getMessage().contains(fragment),
                    () -> "Expected error to mention " + fragment + ": " + error.getMessage());
        }
    }

    public interface Greeting {}

    public static final class BasicGreeting implements Greeting {}

    public static final class OtherGreeting implements Greeting {}

    public static final class CountingGreeting implements Greeting {
        private static int constructions;

        public CountingGreeting() {
            constructions++;
        }
    }
}
