package edu.whu.minispring.aop;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

import edu.whu.minispring.annotation.Monitored;
import edu.whu.minispring.exception.BeanException;

/**
 * 为带有监控方法的目标创建 JDK 接口代理。容器初始化目标后，保留原始对象用于销毁，
 * 将工厂返回的引用用于依赖注入和对外获取。
 * 
 * <pre>{@code
 * ProxyFactory proxies = new JdkProxyFactory();
 * Object exposed = proxies.createProxyIfNecessary(target);
 * }</pre>
 */
public final class JdkProxyFactory implements ProxyFactory {
    private final List<MethodInterceptor> interceptors;

    public JdkProxyFactory() {
        this(System.out::println);
    }

    /** 测试时可传入 events::add，将拦截标记和目标方法的执行记录放入同一列表。 */
    public JdkProxyFactory(Consumer<String> trace) {
        Objects.requireNonNull(trace, "trace");
        interceptors = List.of(new LoggingInterceptor(trace), new TimingInterceptor(trace));
    }

    @Override
    public Object createProxyIfNecessary(Object target) {
        Class<?> type = target.getClass();
        List<Method> monitored = Arrays.stream(type.getMethods())
                .filter(method -> !method.getDeclaringClass().isInterface())
                .filter(method -> method.isAnnotationPresent(Monitored.class))
                .toList();
        if (monitored.isEmpty()) {
            return target;
        }

        // getInterfaces() 仅返回当前类直接声明的接口，子类还可能沿用父类的业务接口。
        Set<Class<?>> interfaces = new LinkedHashSet<>();
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            interfaces.addAll(Arrays.asList(current.getInterfaces()));
        }
        if (interfaces.isEmpty()) {
            throw new BeanException(type.getName() + " 包含 @Monitored 方法，但没有实现业务接口");
        }
        for (Method method : monitored) {
            if (interfaces.stream().noneMatch(contract -> exposes(contract, method))) {
                throw new BeanException(type.getName() + " 的监控方法未在业务接口中声明：" + method);
            }
        }

        return Proxy.newProxyInstance(type.getClassLoader(), interfaces.toArray(Class<?>[]::new),
                (proxy, method, args) -> {
                    if (method.getDeclaringClass() == Object.class) {
                        return invokeObjectMethod(proxy, target, method, args);
                    }
                    Method implementation = type.getMethod(method.getName(), method.getParameterTypes());
                    if (!implementation.canAccess(target) && !implementation.trySetAccessible()) {
                        throw new BeanException("无法访问目标方法：" + implementation);
                    }
                    List<MethodInterceptor> chain = monitored.contains(implementation) ? interceptors : List.of();
                    return new ReflectiveMethodInvocation(target, implementation, args, chain).proceed();
                });
    }

    private static boolean exposes(Class<?> contract, Method method) {
        try {
            Method declared = contract.getMethod(method.getName(), method.getParameterTypes());
            return !Modifier.isStatic(declared.getModifiers());
        } catch (NoSuchMethodException missing) {
            return false;
        }
    }

    private static Object invokeObjectMethod(Object proxy, Object target, Method method, Object[] args) {
        return switch (method.getName()) {
            case "equals" -> proxy == args[0];
            case "hashCode" -> System.identityHashCode(proxy);
            case "toString" -> target.toString();
            default -> throw new IllegalStateException("未知的 Object 方法：" + method);
        };
    }
}
