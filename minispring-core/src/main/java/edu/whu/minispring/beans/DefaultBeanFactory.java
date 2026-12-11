package edu.whu.minispring.beans;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Modifier;
import java.lang.reflect.Parameter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.Objects;

import edu.whu.minispring.annotation.Qualifier;
import edu.whu.minispring.aop.ProxyFactory;
import edu.whu.minispring.exception.BeanException;
import edu.whu.minispring.lifecycle.BeanLifecycle;
import edu.whu.minispring.scope.PrototypeScope;
import edu.whu.minispring.scope.Scope;
import edu.whu.minispring.scope.ScopeType;
import edu.whu.minispring.scope.SingletonScope;

/** 负责 Bean 的显式注册、按需创建和关闭清理。 */
public final class DefaultBeanFactory implements BeanFactory, AutoCloseable {
    private enum State {
        NEW,
        RUNNING,
        CLOSED
    }

    private final BeanDefinitionRegistry registry;
    private final ProxyFactory proxyFactory;
    private final SingletonScope singletonScope = new SingletonScope();
    private final Scope prototypeScope = new PrototypeScope();
    private final Deque<String> creationPath = new ArrayDeque<>();
    private State state = State.NEW;

    public DefaultBeanFactory(BeanDefinitionRegistry registry) {
        this(registry, target -> target);
    }

    public DefaultBeanFactory(BeanDefinitionRegistry registry, ProxyFactory proxyFactory) {
        this.registry = Objects.requireNonNull(registry, "registry");
        this.proxyFactory = Objects.requireNonNull(proxyFactory, "proxyFactory");
    }

    public void register(String name, Class<?> implClass, ScopeType scope) {
        requireState(State.NEW, "register");
        registry.register(new BeanDefinition(name, implClass, scope));
    }

    public void start() {
        requireState(State.NEW, "start");
        state = State.RUNNING;
    }

    @Override
    public Object getBean(String name) {
        requireState(State.RUNNING, "getBean");
        return getInstance(registry.getByName(name)).exposed();
    }

    @Override
    public <T> T getBean(Class<T> requiredType) {
        requireState(State.RUNNING, "getBean");
        return getExposed(findByType(requiredType), requiredType);
    }

    @Override
    public void close() {
        if (state == State.CLOSED) {
            return;
        }
        state = State.CLOSED;

        var singletons = singletonScope.drain();
        List<BeanException> failures = new ArrayList<>();
        try {
            for (var entry : singletons.reversed().entrySet()) {
                try {
                    BeanLifecycle.destroy(entry.getKey(), entry.getValue().target());
                } catch (BeanException failure) {
                    failures.add(failure);
                }
            }
        } finally {
            registry.clear();
        }
        if (!failures.isEmpty()) {
            BeanException firstFailure = failures.getFirst();
            BeanException error = new BeanException("Failed to destroy " + failures.size() + " of "
                    + singletons.size() + " singleton beans. " + firstFailure.getMessage(), firstFailure);
            failures.stream().skip(1).forEach(error::addSuppressed);
            throw error;
        }
    }

    private BeanDefinition findByType(Class<?> requiredType) {
        List<BeanDefinition> candidates = registry.findAssignableTo(requiredType);
        if (candidates.isEmpty()) {
            throw new BeanException("No bean matches type " + requiredType.getName());
        }
        if (candidates.size() > 1) {
            List<String> names = candidates.stream().map(BeanDefinition::name).toList();
            throw new BeanException("Type " + requiredType.getName() + " matches multiple beans " + names);
        }
        return candidates.getFirst();
    }

    private <T> T getExposed(BeanDefinition definition, Class<T> requiredType) {
        Object exposed = getInstance(definition).exposed();
        if (!requiredType.isInstance(exposed)) {
            List<String> interfaces = Arrays.stream(exposed.getClass().getInterfaces()).map(Class::getName).toList();
            throw new BeanException("Bean '" + definition.name() + "' cannot supply required type "
                    + requiredType.getName() + " (exposed type " + exposed.getClass().getName()
                    + ", available interfaces " + interfaces + ")");
        }
        return requiredType.cast(exposed);
    }

    private BeanInstance getInstance(BeanDefinition definition) {
        Scope scope = switch (definition.scope()) {
            case SINGLETON -> singletonScope;
            case PROTOTYPE -> prototypeScope;
        };
        return scope.get(definition.name(), () -> createBean(definition));
    }

    private BeanInstance createBean(BeanDefinition definition) {
        String name = definition.name();
        if (creationPath.contains(name)) {
            throw new BeanException("Circular dependency: " + String.join(" → ", creationPath) + " → " + name);
        }

        creationPath.addLast(name);
        try {
            Object target = instantiate(definition);
            BeanLifecycle.initialize(name, target);
            return new BeanInstance(target, createExposed(definition, target));
        } finally {
            creationPath.removeLast();
        }
    }

    private Object createExposed(BeanDefinition definition, Object target) {
        try {
            Object exposed = proxyFactory.createProxyIfNecessary(target);
            if (exposed == null) {
                throw new BeanException("ProxyFactory returned null for bean '" + definition.name() + "'");
            }
            return exposed;
        } catch (RuntimeException | Error failure) {
            if (definition.scope() == ScopeType.SINGLETON) {
                // 目标已初始化，但代理创建失败，单例缓存不会接管这个对象。
                try {
                    BeanLifecycle.destroy(definition.name(), target);
                } catch (BeanException cleanupFailure) {
                    failure.addSuppressed(cleanupFailure);
                }
            }
            throw failure;
        }
    }

    private Object resolveDependency(Parameter parameter) {
        Class<?> requiredType = parameter.getType();
        Qualifier qualifier = parameter.getAnnotation(Qualifier.class);
        if (qualifier == null) {
            return getExposed(findByType(requiredType), requiredType);
        }

        BeanDefinition definition = registry.getByName(qualifier.value());
        if (!requiredType.isAssignableFrom(definition.implClass())) {
            throw new BeanException("Bean '" + definition.name() + "' of type " + definition.implClass().getName()
                    + " cannot supply dependency of type " + requiredType.getName());
        }
        return getExposed(definition, requiredType);
    }

    private void requireState(State requiredState, String operation) {
        if (state != requiredState) {
            throw new BeanException(operation + " requires state " + requiredState + " but current state is " + state);
        }
    }

    private Object instantiate(BeanDefinition definition) {
        Class<?> implClass = definition.implClass();
        String beanDescription = "Bean '" + definition.name() + "' (" + implClass.getName() + ")";
        if (Modifier.isAbstract(implClass.getModifiers())) {
            throw new BeanException(beanDescription + " must be a concrete class");
        }

        Constructor<?>[] constructors = implClass.getConstructors();
        if (constructors.length != 1) {
            throw new BeanException(beanDescription + " must have exactly one public constructor, found "
                    + constructors.length);
        }
        Constructor<?> constructor = constructors[0];
        if (!constructor.canAccess(null) && !constructor.trySetAccessible()) {
            throw new BeanException(beanDescription + " has an inaccessible constructor");
        }
        Object[] arguments = Arrays.stream(constructor.getParameters()).map(this::resolveDependency).toArray();

        try {
            return constructor.newInstance(arguments);
        } catch (InvocationTargetException failure) {
            throw new BeanException("Could not create " + beanDescription, failure.getCause());
        } catch (ReflectiveOperationException failure) {
            throw new BeanException("Could not create " + beanDescription, failure);
        }
    }
}
