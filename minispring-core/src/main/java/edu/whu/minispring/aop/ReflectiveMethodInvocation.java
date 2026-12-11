package edu.whu.minispring.aop;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;

import edu.whu.minispring.exception.BeanException;

/** 每次代理调用独享一个上下文，拦截器通过 proceed() 依次推进。 */
final class ReflectiveMethodInvocation implements MethodInvocation {
    private final Object target;
    private final Method method;
    private final Object[] arguments;
    private final List<MethodInterceptor> interceptors;
    private int nextIndex;

    ReflectiveMethodInvocation(Object target, Method method, Object[] arguments,
            List<MethodInterceptor> interceptors) {
        this.target = target;
        this.method = method;
        this.arguments = arguments == null ? new Object[0] : arguments;
        this.interceptors = interceptors;
    }

    @Override
    public Object getTarget() {
        return target;
    }

    @Override
    public Method getMethod() {
        return method;
    }

    @Override
    public Object[] getArguments() {
        return arguments;
    }

    @Override
    public Object proceed() throws Throwable {
        if (nextIndex < interceptors.size()) {
            MethodInterceptor interceptor = interceptors.get(nextIndex++);
            return interceptor.invoke(this);
        }
        if (nextIndex > interceptors.size()) {
            throw new IllegalStateException("目标方法已经执行过：" + method);
        }
        nextIndex++;
        try {
            return method.invoke(target, arguments);
        } catch (InvocationTargetException failure) {
            // 调用方应收到业务方法抛出的原始异常。
            throw failure.getCause();
        } catch (IllegalAccessException failure) {
            throw new BeanException("无法访问目标方法：" + method, failure);
        }
    }
}
