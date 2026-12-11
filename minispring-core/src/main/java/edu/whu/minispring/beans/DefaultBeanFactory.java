package edu.whu.minispring.beans;

import edu.whu.minispring.exception.BeanException;
import edu.whu.minispring.scope.ScopeType;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Modifier;
import java.util.List;
import java.util.Objects;

/** Supports explicit registration and lazy construction of beans with no dependencies. */
public final class DefaultBeanFactory implements BeanFactory {
    private enum State {
        NEW,
        RUNNING
    }

    private final BeanDefinitionRegistry registry;
    private State state = State.NEW;

    public DefaultBeanFactory(BeanDefinitionRegistry registry) {
        this.registry = Objects.requireNonNull(registry, "registry");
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
        return createBean(registry.getByName(name));
    }

    @Override
    public <T> T getBean(Class<T> requiredType) {
        requireState(State.RUNNING, "getBean");
        List<BeanDefinition> candidates = registry.findAssignableTo(requiredType);
        if (candidates.isEmpty()) {
            throw new BeanException("No bean matches type " + requiredType.getName());
        }
        if (candidates.size() > 1) {
            List<String> names = candidates.stream().map(BeanDefinition::name).toList();
            throw new BeanException("Type " + requiredType.getName() + " matches multiple beans " + names);
        }
        return requiredType.cast(createBean(candidates.getFirst()));
    }

    private void requireState(State requiredState, String operation) {
        if (state != requiredState) {
            throw new BeanException(operation + " requires state " + requiredState + " but current state is " + state);
        }
    }

    private Object createBean(BeanDefinition definition) {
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
        if (constructor.getParameterCount() != 0) {
            throw new BeanException(beanDescription + " requires a no-argument public constructor at this stage");
        }

        try {
            if (!constructor.canAccess(null) && !constructor.trySetAccessible()) {
                throw new BeanException(beanDescription + " has an inaccessible constructor");
            }
            return constructor.newInstance();
        } catch (InvocationTargetException failure) {
            throw new BeanException("Could not create " + beanDescription, failure.getCause());
        } catch (ReflectiveOperationException failure) {
            throw new BeanException("Could not create " + beanDescription, failure);
        }
    }
}
