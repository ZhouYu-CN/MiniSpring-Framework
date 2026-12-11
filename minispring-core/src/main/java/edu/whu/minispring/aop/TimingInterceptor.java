package edu.whu.minispring.aop;

import java.lang.reflect.Method;
import java.util.function.Consumer;

/** 单独输出实际耗时，调用轨迹只记录固定的开始和结束标记。 */
final class TimingInterceptor implements MethodInterceptor {
    private final Consumer<String> trace;

    TimingInterceptor(Consumer<String> trace) {
        this.trace = trace;
    }

    @Override
    public Object invoke(MethodInvocation invocation) throws Throwable {
        trace.accept("timer-start");
        long start = System.nanoTime();
        try {
            return invocation.proceed();
        } finally {
            long elapsed = System.nanoTime() - start;
            trace.accept("timer-end");
            Method method = invocation.getMethod();
            System.out.printf("%s.%s elapsed=%d ns%n",
                    method.getDeclaringClass().getSimpleName(), method.getName(), elapsed);
        }
    }
}
