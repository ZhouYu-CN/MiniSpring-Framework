package edu.whu.minispring.aop;

/**
 * 方法拦截器通过调用一次 {@link MethodInvocation#proceed()} 推进拦截器链，
 * 并可在调用前后执行增强逻辑。
 */
@FunctionalInterface
public interface MethodInterceptor {
    Object invoke(MethodInvocation invocation) throws Throwable;
}
