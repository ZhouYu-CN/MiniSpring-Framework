package edu.whu.minispring.beans;

import edu.whu.minispring.annotation.Destroy;
import edu.whu.minispring.annotation.Init;
import edu.whu.minispring.exception.BeanException;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import static edu.whu.minispring.scope.ScopeType.PROTOTYPE;
import static edu.whu.minispring.scope.ScopeType.SINGLETON;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class DefaultBeanFactoryLifecycleTest {
    private final DefaultBeanFactory factory = new DefaultBeanFactory(new BeanDefinitionRegistry());

    @Test
    void t02InitializesSingletonOnceAfterItsDependency() {
        factory.register("events", DestroyEvents.class, SINGLETON);
        factory.register("resource", TrackedResource.class, SINGLETON);
        factory.register("service", DependentService.class, SINGLETON);
        factory.start();

        DependentService service = factory.getBean(DependentService.class);

        assertSame(service, factory.getBean("service"));
        assertEquals(1, service.initializations);
        assertEquals(1, service.dependencyInitializationsAtInit);
        assertEquals(1, factory.getBean(TrackedResource.class).initializations);
    }

    @Test
    void t03InitializesEachPrototypeAndLeavesItsDestructionToTheCaller() {
        factory.register("events", DestroyEvents.class, SINGLETON);
        factory.register("resource", TrackedResource.class, PROTOTYPE);
        factory.start();

        DestroyEvents events = factory.getBean(DestroyEvents.class);
        TrackedResource first = factory.getBean(TrackedResource.class);
        TrackedResource second = (TrackedResource) factory.getBean("resource");

        assertNotSame(first, second);
        assertEquals(1, first.initializations);
        assertEquals(1, second.initializations);
        factory.close();
        assertTrue(events.names.isEmpty());
    }

    @Test
    void t08DestroysCreatedSingletonsInReverseInitializationOrder() {
        factory.register("service", DependentService.class, SINGLETON);
        factory.register("unusedService", DependentService.class, SINGLETON);
        factory.register("resource", TrackedResource.class, SINGLETON);
        factory.register("events", DestroyEvents.class, SINGLETON);
        factory.start();
        factory.getBean("service");
        DestroyEvents events = factory.getBean(DestroyEvents.class);

        factory.close();
        factory.close();

        assertEquals(List.of("service", "resource"), events.names);
    }

    @Test
    void t08ReportsAllDestroyFailuresAndStillDestroysRemainingSingletons() {
        factory.register("events", DestroyEvents.class, SINGLETON);
        factory.register("healthy", TrackedResource.class, SINGLETON);
        factory.register("firstBroken", TrackedResource.class, SINGLETON);
        factory.register("secondBroken", TrackedResource.class, SINGLETON);
        factory.start();

        DestroyEvents events = factory.getBean(DestroyEvents.class);
        TrackedResource healthy = (TrackedResource) factory.getBean("healthy");
        TrackedResource first = (TrackedResource) factory.getBean("firstBroken");
        TrackedResource second = (TrackedResource) factory.getBean("secondBroken");
        healthy.name = "healthy";
        first.name = "firstBroken";
        second.name = "secondBroken";
        RuntimeException firstFailure = new IllegalStateException("first failure");
        RuntimeException secondFailure = new IllegalStateException("second failure");
        first.duringDestroy = () -> { throw firstFailure; };
        second.duringDestroy = () -> { throw secondFailure; };

        BeanException error = assertThrows(BeanException.class, factory::close);

        assertEquals(List.of("secondBroken", "firstBroken", "healthy"), events.names);
        List<Throwable> reported = relatedErrors(error).toList();
        assertTrue(reported.contains(firstFailure));
        assertTrue(reported.contains(secondFailure));
        assertTrue(reported.stream().anyMatch(cause -> Objects.toString(cause.getMessage(), "").contains("firstBroken")));
        assertTrue(reported.stream().anyMatch(cause -> Objects.toString(cause.getMessage(), "").contains("secondBroken")));
        assertDoesNotThrow(factory::close);
        assertEquals(List.of("secondBroken", "firstBroken", "healthy"), events.names);
    }

    @Test
    void e02RejectsBothLookupsDuringAndAfterClose() {
        factory.register("events", DestroyEvents.class, SINGLETON);
        factory.register("resource", TrackedResource.class, SINGLETON);
        factory.start();
        TrackedResource resource = factory.getBean(TrackedResource.class);
        resource.duringDestroy = this::assertClosedLookups;

        factory.close();

        assertEquals(List.of("resource"), resource.events.names);
        assertClosedLookups();
    }

    @Test
    void failedInitializationCanBeRetriedAndOnlySuccessfulInstanceIsDestroyed() {
        factory.register("control", RetryControl.class, SINGLETON);
        factory.register("resource", RetryingResource.class, SINGLETON);
        factory.start();
        RetryControl control = factory.getBean(RetryControl.class);

        BeanException error = assertThrows(BeanException.class, () -> factory.getBean("resource"));
        assertTrue(relatedErrors(error).anyMatch(cause -> cause == control.failure));
        assertEquals(1, control.constructions);
        assertEquals(0, control.destructions);

        RetryingResource successful = factory.getBean(RetryingResource.class);
        assertSame(successful, factory.getBean("resource"));
        assertEquals(2, control.constructions);
        assertEquals(2, control.initializations);
        factory.close();
        assertEquals(1, control.destructions);
    }

    @Test
    void reportsInvalidInitializationCallbackSignature() {
        factory.register("invalid", InvalidInitializer.class, SINGLETON);
        factory.start();

        BeanException error = assertThrows(BeanException.class, () -> factory.getBean("invalid"));

        assertTrue(relatedErrors(error).anyMatch(cause ->
                Objects.toString(cause.getMessage(), "").contains("invalidInit")));
    }

    private void assertClosedLookups() {
        BeanException byName = assertThrows(BeanException.class, () -> factory.getBean("resource"));
        BeanException byType = assertThrows(BeanException.class, () -> factory.getBean(TrackedResource.class));
        assertTrue(byName.getMessage().contains("CLOSED"));
        assertTrue(byType.getMessage().contains("CLOSED"));
    }

    private static Stream<Throwable> relatedErrors(Throwable error) {
        if (error == null) {
            return Stream.empty();
        }
        Stream<Throwable> suppressed = Arrays.stream(error.getSuppressed())
                .flatMap(DefaultBeanFactoryLifecycleTest::relatedErrors);
        return Stream.concat(Stream.of(error), Stream.concat(relatedErrors(error.getCause()), suppressed));
    }

    public static final class DestroyEvents {
        private final List<String> names = new ArrayList<>();
    }

    public static final class TrackedResource {
        private final DestroyEvents events;
        private String name = "resource";
        private int initializations;
        private Runnable duringDestroy = () -> { };

        public TrackedResource(DestroyEvents events) {
            this.events = events;
        }

        @Init
        public void initialize() {
            initializations++;
        }

        @Destroy
        public void destroy() {
            events.names.add(name);
            duringDestroy.run();
        }
    }

    public static final class DependentService {
        private final TrackedResource resource;
        private int initializations;
        private int dependencyInitializationsAtInit;

        public DependentService(TrackedResource resource) {
            this.resource = resource;
        }

        @Init
        public void initialize() {
            initializations++;
            dependencyInitializationsAtInit = resource.initializations;
        }

        @Destroy
        public void destroy() {
            resource.events.names.add("service");
        }
    }

    public static final class RetryControl {
        private final RuntimeException failure = new IllegalStateException("initialization failure");
        private int constructions;
        private int initializations;
        private int destructions;
    }

    public static final class RetryingResource {
        private final RetryControl control;

        public RetryingResource(RetryControl control) {
            this.control = control;
            control.constructions++;
        }

        @Init
        public void initialize() {
            if (++control.initializations == 1) {
                throw control.failure;
            }
        }

        @Destroy
        public void destroy() {
            control.destructions++;
        }
    }

    public static final class InvalidInitializer {
        @Init
        private void invalidInit() {
        }
    }
}
