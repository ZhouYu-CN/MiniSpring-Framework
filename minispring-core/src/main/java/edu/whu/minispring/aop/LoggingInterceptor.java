package edu.whu.minispring.aop;

import java.util.function.Consumer;

/** 日志位于最外层，记录整条调用链的进入与退出。 */
final class LoggingInterceptor implements MethodInterceptor {
    private final Consumer<String> trace;

    LoggingInterceptor(Consumer<String> trace) {
        this.trace = trace;
    }

    @Override
    public Object invoke(MethodInvocation invocation) throws Throwable {
        trace.accept("log-enter");
        try {
            return invocation.proceed();
        } finally {
            trace.accept("log-exit");
        }
    }
}
