package edu.whu.minispring.beans;

import edu.whu.minispring.annotation.Qualifier;
import edu.whu.minispring.exception.BeanException;
import org.junit.jupiter.api.Test;

import static edu.whu.minispring.scope.ScopeType.PROTOTYPE;
import static edu.whu.minispring.scope.ScopeType.SINGLETON;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class DefaultBeanFactoryInjectionTest {
    private final DefaultBeanFactory factory = new DefaultBeanFactory(new BeanDefinitionRegistry());

    @Test
    void t02ReusesSingletonByName() {
        factory.register("first", PrimaryDependency.class, SINGLETON);
        factory.register("second", PrimaryDependency.class, SINGLETON);
        factory.start();

        Object first = factory.getBean("first");
        assertSame(first, factory.getBean("first"));
        assertNotSame(first, factory.getBean("second"));
    }

    @Test
    void t03CreatesNewPrototypesAndKeepsInjectedReferenceInSingleton() {
        factory.register("dependency", PrimaryDependency.class, PROTOTYPE);
        factory.register("service", Service.class, SINGLETON);
        factory.start();

        Dependency injected = factory.getBean(Service.class).dependency();
        Dependency firstLookup = factory.getBean(Dependency.class);
        assertNotSame(injected, firstLookup);
        assertNotSame(firstLookup, factory.getBean("dependency"));
        assertSame(injected, factory.getBean(Service.class).dependency());
    }

    @Test
    void t04RecursivelyResolvesConstructorsAndReusesSingletonDependency() {
        factory.register("dependency", PrimaryDependency.class, SINGLETON);
        factory.register("service", Service.class, PROTOTYPE);
        factory.register("entry", EntryPoint.class, SINGLETON);
        factory.start();

        EntryPoint entry = factory.getBean(EntryPoint.class);
        Object dependency = factory.getBean("dependency");
        assertSame(dependency, entry.service().dependency());
        assertSame(dependency, factory.getBean(Service.class).dependency());
    }

    @Test
    void t05ReportsAmbiguousConstructorDependency() {
        factory.register("primary", PrimaryDependency.class, SINGLETON);
        factory.register("secondary", SecondaryDependency.class, SINGLETON);
        factory.register("service", Service.class, SINGLETON);
        factory.start();

        BeanException error = assertThrows(BeanException.class, () -> factory.getBean(Service.class));
        assertMessageContains(error, "Dependency", "primary", "secondary");
    }

    @Test
    void rejectsUnregisteredConcreteConstructorDependency() {
        factory.register("entry", EntryPoint.class, SINGLETON);
        factory.start();

        BeanException error = assertThrows(BeanException.class, () -> factory.getBean(EntryPoint.class));
        assertMessageContains(error, "Service");
    }

    @Test
    void t06QualifierSelectsExactNameAmongMatchingTypes() {
        factory.register("primary", PrimaryDependency.class, SINGLETON);
        factory.register("secondary", SecondaryDependency.class, SINGLETON);
        factory.register("service", QualifiedService.class, SINGLETON);
        factory.start();

        QualifiedService service = factory.getBean(QualifiedService.class);
        assertSame(factory.getBean("secondary"), service.dependency());
    }

    @Test
    void t06RejectsMissingQualifiedNameEvenWithAnAssignableCandidate() {
        factory.register("primary", PrimaryDependency.class, SINGLETON);
        factory.register("service", QualifiedService.class, SINGLETON);
        factory.start();

        BeanException error = assertThrows(BeanException.class, () -> factory.getBean(QualifiedService.class));
        assertMessageContains(error, "secondary");
    }

    @Test
    void t06RejectsIncompatibleQualifiedNameEvenWithAnAssignableCandidate() {
        factory.register("primary", PrimaryDependency.class, SINGLETON);
        factory.register("secondary", Object.class, SINGLETON);
        factory.register("service", QualifiedService.class, SINGLETON);
        factory.start();

        BeanException error = assertThrows(BeanException.class, () -> factory.getBean(QualifiedService.class));
        assertMessageContains(error, "secondary", "Dependency", "Object");
    }

    @Test
    void t07ReportsCompleteCycleAndResetsPathForTheNextRequest() {
        factory.register("entry", CycleEntry.class, SINGLETON);
        factory.register("alpha", CycleAlpha.class, SINGLETON);
        factory.register("beta", CycleBeta.class, SINGLETON);
        factory.start();

        BeanException first = assertThrows(BeanException.class, () -> factory.getBean("entry"));
        assertCyclePath(first, "entry->alpha->beta->alpha");

        BeanException next = assertThrows(BeanException.class, () -> factory.getBean("beta"));
        assertCyclePath(next, "beta->alpha->beta");
        assertFalse(next.getMessage().contains("entry"), next::getMessage);
    }

    @Test
    void retriesFailedConstructionAndPreservesSuccessfullyCreatedDependency() {
        factory.register("dependency", AttemptCounter.class, SINGLETON);
        factory.register("service", RetryableService.class, SINGLETON);
        factory.start();

        assertThrows(BeanException.class, () -> factory.getBean(RetryableService.class));
        AttemptCounter dependency = factory.getBean(AttemptCounter.class);
        assertEquals(1, dependency.attempts);

        RetryableService service = factory.getBean(RetryableService.class);
        assertSame(dependency, service.dependency());
        assertEquals(2, dependency.attempts);
    }

    private static void assertCyclePath(BeanException error, String expected) {
        String path = error.getMessage().replace("→", "->").replace(" ", "");
        assertTrue(path.contains(expected), error::getMessage);
    }

    private static void assertMessageContains(BeanException error, String... fragments) {
        for (String fragment : fragments) {
            assertTrue(error.getMessage().contains(fragment),
                    () -> "错误信息应包含 " + fragment + "，实际为 " + error.getMessage());
        }
    }

    public interface Dependency {}

    public static final class PrimaryDependency implements Dependency {}

    public static final class SecondaryDependency implements Dependency {}

    public record Service(Dependency dependency) {}

    public record EntryPoint(Service service) {}

    public record QualifiedService(Dependency dependency) {
        public QualifiedService(@Qualifier("secondary") Dependency dependency) {
            this.dependency = dependency;
        }
    }

    public record CycleEntry(CycleAlpha alpha) {}

    public record CycleAlpha(CycleBeta beta) {}

    public record CycleBeta(CycleAlpha alpha) {}

    public static final class AttemptCounter {
        private int attempts;
    }

    public record RetryableService(AttemptCounter dependency) {
        public RetryableService(AttemptCounter dependency) {
            dependency.attempts++;
            if (dependency.attempts == 1) {
                throw new IllegalStateException("首次尝试构造失败");
            }
            this.dependency = dependency;
        }
    }
}
